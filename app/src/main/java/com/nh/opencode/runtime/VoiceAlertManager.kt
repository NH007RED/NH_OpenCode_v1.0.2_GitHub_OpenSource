package com.nh.opencode.runtime

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Base64
import com.nh.opencode.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class BabySpeakingState(
    val isSpeaking: Boolean = false,
    val caption: String = "",
    val mouthLevel: Int = 0, // 0 = closed, 1 = half-open, 2 = open
    val isBlinking: Boolean = false,
)

enum class BabyVoiceClip(val rawResId: Int) {
    AUTOPILOT_ON(R.raw.baby_autopilot_on),
    ASK_SAVE(R.raw.baby_ask_save),
    GENERATING(R.raw.baby_generating),
    UPLOADING(R.raw.baby_uploading),
    BUILDING(R.raw.baby_building),
    FIXING(R.raw.baby_fixing),
    PLANNING(R.raw.baby_planning),
    GEN_25(R.raw.baby_gen_25),
    GEN_50(R.raw.baby_gen_50),
    GEN_75(R.raw.baby_gen_75),
    BUILD_40(R.raw.baby_build_40),
    BUILD_80(R.raw.baby_build_80),
    DOWNLOADING(R.raw.baby_downloading),
    COMPLETE_CLEAN(R.raw.baby_complete_clean),
    COMPLETE_FIXED(R.raw.baby_complete_fixed),
    FAILED(R.raw.baby_failed),
}

class VoiceAlertManager(context: Context) {

    private val appContext = context.applicationContext
    private val cacheFolder = File(appContext.cacheDir, "baby_voice_cache").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val _speakingState = MutableStateFlow(BabySpeakingState())
    val speakingState: StateFlow<BabySpeakingState> = _speakingState.asStateFlow()

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var onlineMode: Boolean = false

    @Volatile
    var geminiApiKey: String = ""

    private val playerLock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var activeJob: Job? = null
    private var lipSyncJob: Job? = null
    private val generation = AtomicLong(0L)

    fun speak(
        message: String,
        clip: BabyVoiceClip = BabyVoiceClip.AUTOPILOT_ON,
    ) {
        if (!enabled) return
        val myGen = generation.incrementAndGet()
        activeJob?.cancel()
        lipSyncJob?.cancel()

        val apiKey = geminiApiKey.trim()
        val isFinalSummaryClip = (clip == BabyVoiceClip.COMPLETE_CLEAN || clip == BabyVoiceClip.COMPLETE_FIXED)
        val shouldUseOnline = onlineMode && isFinalSummaryClip && apiKey.isNotBlank() && message.isNotBlank()

        activeJob = scope.launch {
            if (shouldUseOnline) {
                val cached = getCachedWav(message)
                if (cached.exists() && cached.length() > 44L) {
                    if (myGen == generation.get()) playFileSync(cached, message, myGen)
                    return@launch
                }
                val wavFile = synthesizeGeminiLedaWav(apiKey, message, cached)
                if (myGen != generation.get()) return@launch
                if (wavFile != null && wavFile.exists()) {
                    playFileSync(wavFile, message, myGen)
                    return@launch
                }
            }
            // Instant (<20ms) Studio Leda MP3 for every tap & step — zero network lag!
            if (myGen == generation.get()) {
                playRawClipSync(clip.rawResId, message, myGen)
            }
        }
    }

    fun testBabyVoice(): String {
        val sampleText = "Baby, aapka project complete ho gaya hai! Final APK download ho chuka hai, aap check kar lo Baby!"
        val apiKey = geminiApiKey.trim()
        return if (onlineMode && apiKey.isNotBlank()) {
            speak(
                "Baby, online live voice bilkul ready hai! Ab har project ka naam aur summary main live bolungi Baby.",
                BabyVoiceClip.COMPLETE_CLEAN,
            )
            "Testing Online Live Baby Voice..."
        } else {
            val myGen = generation.incrementAndGet()
            activeJob?.cancel()
            lipSyncJob?.cancel()
            activeJob = scope.launch {
                playRawClipSync(BabyVoiceClip.COMPLETE_CLEAN.rawResId, sampleText, myGen)
            }
            "Testing Offline Studio Baby Voice"
        }
    }

    private fun startLipSyncDriver(caption: String, myGen: Long, durationMs: Int) {
        lipSyncJob?.cancel()
        lipSyncJob = scope.launch {
            val cleanText = caption.ifBlank { "Baby, aapka kaam ho raha hai..." }
            val vowels = setOf('a', 'e', 'i', 'o', 'u', 'A', 'E', 'I', 'O', 'U')
            val pauses = setOf(',', '.', '!', '?', ';', ':')
            val totalMs = durationMs.coerceIn(1800, 30_000)
            val stepMs = 68L
            var elapsed = 0L
            var blinkCounter = 0

            _speakingState.value = BabySpeakingState(
                isSpeaking = true,
                caption = cleanText,
                mouthLevel = 1,
                isBlinking = false,
            )

            while (myGen == generation.get() && elapsed < totalMs) {
                val playing = synchronized(playerLock) {
                    runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
                }
                if (!playing && elapsed > 260L) break

                val ratio = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 0.99f)
                val charIdx = (ratio * cleanText.length).toInt().coerceIn(0, (cleanText.length - 1).coerceAtLeast(0))
                val ch = cleanText.getOrElse(charIdx) { ' ' }

                val mouth = when {
                    ch in pauses -> 0
                    ch == ' ' -> if ((elapsed / stepMs) % 2L == 0L) 0 else 1
                    ch in vowels -> 2
                    else -> if ((elapsed / stepMs) % 3L == 0L) 2 else 1
                }

                blinkCounter++
                val blinking = (blinkCounter % 48 == 0 || blinkCounter % 48 == 1)

                val st = BabySpeakingState(
                    isSpeaking = true,
                    caption = cleanText,
                    mouthLevel = mouth,
                    isBlinking = blinking,
                )
                _speakingState.value = st
                SystemBabyOverlay.updateFromSpeakingState(appContext, st)

                delay(stepMs)
                elapsed += stepMs
            }

            if (myGen == generation.get()) {
                val idle = BabySpeakingState(isSpeaking = false)
                _speakingState.value = idle
                SystemBabyOverlay.updateFromSpeakingState(appContext, idle)
            }
        }
    }

    private fun getCachedWav(message: String): File {
        val md = MessageDigest.getInstance("SHA-256").digest(message.trim().toByteArray(Charsets.UTF_8))
        val hex = md.take(10).joinToString("") { "%02x".format(it) }
        return File(cacheFolder, "leda_$hex.wav")
    }

    private fun playRawClipSync(resId: Int, caption: String, myGen: Long) {
        synchronized(playerLock) {
            if (myGen != generation.get()) return
            stopPlayerLocked()
            runCatching {
                val afd = appContext.resources.openRawResourceFd(resId) ?: return
                val mp = MediaPlayer()
                try {
                    mp.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    mp.setOnCompletionListener { player ->
                        synchronized(playerLock) {
                            runCatching { player.release() }
                            if (mediaPlayer === player) mediaPlayer = null
                        }
                        if (myGen == generation.get()) {
                            _speakingState.value = BabySpeakingState(isSpeaking = false)
                        }
                    }
                    mp.setOnErrorListener { player, _, _ ->
                        synchronized(playerLock) {
                            runCatching { player.release() }
                            if (mediaPlayer === player) mediaPlayer = null
                        }
                        if (myGen == generation.get()) {
                            _speakingState.value = BabySpeakingState(isSpeaking = false)
                        }
                        true
                    }
                    mp.prepare()
                    if (myGen != generation.get()) {
                        mp.release()
                        return
                    }
                    val dur = runCatching { mp.duration }.getOrDefault(4500)
                    mediaPlayer = mp
                    mp.start()
                    startLipSyncDriver(caption, myGen, dur)
                } catch (_: Throwable) {
                    runCatching { afd.close() }
                    runCatching { mp.release() }
                }
            }
        }
    }

    private fun playFileSync(file: File, caption: String, myGen: Long) {
        synchronized(playerLock) {
            if (myGen != generation.get()) return
            stopPlayerLocked()
            runCatching {
                val mp = MediaPlayer()
                try {
                    mp.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    mp.setDataSource(file.absolutePath)
                    mp.setOnCompletionListener { player ->
                        synchronized(playerLock) {
                            runCatching { player.release() }
                            if (mediaPlayer === player) mediaPlayer = null
                        }
                        if (myGen == generation.get()) {
                            _speakingState.value = BabySpeakingState(isSpeaking = false)
                        }
                    }
                    mp.setOnErrorListener { player, _, _ ->
                        synchronized(playerLock) {
                            runCatching { player.release() }
                            if (mediaPlayer === player) mediaPlayer = null
                        }
                        if (myGen == generation.get()) {
                            _speakingState.value = BabySpeakingState(isSpeaking = false)
                        }
                        true
                    }
                    mp.prepare()
                    if (myGen != generation.get()) {
                        mp.release()
                        return
                    }
                    val dur = runCatching { mp.duration }.getOrDefault(5000)
                    mediaPlayer = mp
                    mp.start()
                    startLipSyncDriver(caption, myGen, dur)
                } catch (_: Throwable) {
                    runCatching { mp.release() }
                }
            }
        }
    }

    private fun synthesizeGeminiLedaWav(apiKey: String, message: String, targetFile: File): File? {
        return runCatching {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-tts:generateContent?key=$apiKey"
            val promptText = "Speak in a sweet, cheerful young Indian female Hinglish voice: $message"
            val payload = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", promptText))
                        )
                    )
                )
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("responseModalities", JSONArray().put("AUDIO"))
                        .put(
                            "speechConfig",
                            JSONObject().put(
                                "voiceConfig",
                                JSONObject().put(
                                    "prebuiltVoiceConfig",
                                    JSONObject().put("voiceName", "Leda")
                                )
                            )
                        )
                )

            val req = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                val root = JSONObject(body)
                val candidates = root.optJSONArray("candidates") ?: return@runCatching null
                val parts = candidates.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts") ?: return@runCatching null
                val inlineData = parts.optJSONObject(0)?.optJSONObject("inlineData") ?: return@runCatching null
                val b64 = inlineData.optString("data")
                if (b64.isBlank()) return@runCatching null
                val pcmBytes = Base64.decode(b64, Base64.DEFAULT)
                val wavBytes = wrapPcmAsWav(pcmBytes, sampleRate = 24000, channels = 1, bitsPerSample = 16)
                targetFile.writeBytes(wavBytes)
                targetFile
            }
        }.getOrNull()
    }

    private fun wrapPcmAsWav(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val dataSize = pcm.size
        val chunkSize = 36 + dataSize
        val out = ByteArrayOutputStream(44 + dataSize)
        fun writeLeInt(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeLeShort(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }
        out.write("RIFF".toByteArray(Charsets.US_ASCII))
        writeLeInt(chunkSize)
        out.write("WAVE".toByteArray(Charsets.US_ASCII))
        out.write("fmt ".toByteArray(Charsets.US_ASCII))
        writeLeInt(16)
        writeLeShort(1)
        writeLeShort(channels)
        writeLeInt(sampleRate)
        writeLeInt(byteRate)
        writeLeShort(channels * bitsPerSample / 8)
        writeLeShort(bitsPerSample)
        out.write("data".toByteArray(Charsets.US_ASCII))
        writeLeInt(dataSize)
        out.write(pcm)
        return out.toByteArray()
    }

    private fun stopPlayerLocked() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    fun stop() {
        generation.incrementAndGet()
        activeJob?.cancel()
        lipSyncJob?.cancel()
        _speakingState.value = BabySpeakingState(isSpeaking = false)
        scope.launch {
            synchronized(playerLock) { stopPlayerLocked() }
        }
    }

    fun shutdown() {
        generation.incrementAndGet()
        activeJob?.cancel()
        lipSyncJob?.cancel()
        _speakingState.value = BabySpeakingState(isSpeaking = false)
        synchronized(playerLock) { stopPlayerLocked() }
        scope.cancel()
    }
}
