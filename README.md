<div align="center">

<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&color=0:EA580C,50:E11D48,100:7C3AED&height=200&section=header&text=NH%20OpenCode&fontSize=54&fontColor=ffffff&animation=fadeIn&fontAlignY=38&desc=AI%20Coding%20Studio%20%26%20Native%20Mobile%20OpenCode%20Environment&descAlignY=62&descSize=18" alt="NH OpenCode Banner"/>

<p align="center">
  <img src="https://img.shields.io/badge/Version-v1.0.2-EA580C?style=for-the-badge&logo=android&logoColor=white" alt="Version"/>
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Jetpack_Compose-Warm_Paper_UI-D97757?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Compose"/>
  <img src="https://img.shields.io/badge/AI_Providers-200%2B_Models-10B981?style=for-the-badge&logo=openai&logoColor=white" alt="AI Models"/>
  <img src="https://img.shields.io/badge/Gradle-8.7-02303A?style=for-the-badge&logo=gradle&logoColor=white" alt="Gradle"/>
  <img src="https://img.shields.io/badge/Open_Source-GitHub-181717?style=for-the-badge&logo=github&logoColor=white" alt="Open Source"/>
</p>

<p align="center">
  <a href="https://t.me/htmlmovievg">
    <img src="https://img.shields.io/badge/Join_Official_Telegram-NH_Developer-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Official Telegram"/>
  </a>
</p>

**Your mobile AI coding powerhouse — native ARM64 OpenCode CLI, Warm-Paper 4-Tab Studio UI, GitHub repo sync, Autopilot APK Builder, and 200+ AI models right on Android.**

</div>

---

## ✨ Key Highlights

<table>
  <tr>
    <td width="50%">
      <h3>🤖 Native ARM64 OpenCode CLI</h3>
      Run OpenCode directly on Android with free built-in models + <b>200+ AI providers</b> (OpenRouter, Gemini, Groq, Claude, OpenAI) and an optional local server (<code>127.0.0.1:4096</code>).
    </td>
    <td width="50%">
      <h3>🎨 Warm-Paper 4-Tab Studio UI</h3>
      Clean, distraction-free Material 3 interface across <b>Chat, Projects, Code Editor, and Artifacts</b> with live syntax highlighting and theme customization.
    </td>
  </tr>
  <tr>
    <td width="50%">
      <h3>🚀 GitHub Sync &amp; Autopilot Builder</h3>
      Connect your GitHub repositories, inspect files, auto-fix Gradle/Kotlin errors with <b>Build Doctor</b>, and trigger one-tap APK builds.
    </td>
    <td width="50%">
      <h3>🧠 Pro Developer Toolkit</h3>
      Includes <b>APK X-Ray Inspector</b>, <b>Screenshot UI Doctor</b>, <b>UI Sketchpad</b>, <b>Floating Terminal Overlay</b>, and voice-assisted build status alerts.
    </td>
  </tr>
</table>

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | ![Kotlin](https://img.shields.io/badge/Kotlin_2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white) &nbsp; ![C++](https://img.shields.io/badge/Native_JNI_C%2B%2B-00599C?style=flat-square&logo=cplusplus&logoColor=white) |
| **UI Framework** | ![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white) &nbsp; ![Material 3](https://img.shields.io/badge/Material_3-D97757?style=flat-square&logo=materialdesign&logoColor=white) |
| **Networking &amp; Crypto** | ![OkHttp](https://img.shields.io/badge/OkHttp_4.12-000000?style=flat-square) &nbsp; ![Firebase](https://img.shields.io/badge/Firebase_RTDB-FFCA28?style=flat-square&logo=firebase&logoColor=black) &nbsp; ![Libsodium](https://img.shields.io/badge/LazySodium-10B981?style=flat-square) |
| **Build System** | ![Gradle](https://img.shields.io/badge/Gradle_8.7-02303A?style=flat-square&logo=gradle&logoColor=white) &nbsp; ![AGP](https://img.shields.io/badge/AGP_8.5.2-3DDC84?style=flat-square&logo=android&logoColor=black) &nbsp; ![JDK 17](https://img.shields.io/badge/JDK_17-ED8B00?style=flat-square&logo=openjdk&logoColor=white) |
| **Android Config** | `minSdk 26` • `targetSdk 28` (proot + glibc + CLI exec) • `compileSdk 35` • `arm64-v8a` &amp; `armeabi-v7a` |

---

## 🚀 Quick Build with GitHub Actions

1. **Fork** or **Upload** this repository to your GitHub account.
2. *(Optional)* Replace `app/google-services.json` with your own Firebase Realtime Database config if you want custom cloud sync.
3. Open the **Actions** tab → select **Build NH OpenCode APK**.
4. Click **Run workflow** (or push to `main`) and download your **Debug APK** &amp; **Release APK** from **Artifacts**.

> **Custom Signing (Optional):** Provide `NH_KS_PATH`, `NH_KS_PASS`, `NH_KEY_ALIAS`, `NH_KEY_PASS` or `app/signing/release.jks`. Otherwise Release builds automatically sign cleanly for zero-error open-source compilation.

---

## 📂 Project Structure

```text
NHOpenCode/
├── .github/workflows/
│   └── android-build.yml            # Ready-to-run GitHub Actions APK builder
├── app/
│   ├── google-services.json         # Clean placeholder Firebase config template
│   ├── libs/
│   │   └── nhopencode-core-release.aar  # Prebuilt native core integrity module
│   └── src/main/java/com/nh/opencode/
│       ├── data/                    # GitHubClient, LocalStore
│       ├── runtime/                 # AgentForegroundService, AntigravityCliBridge, VoiceAlertManager
│       ├── ui/                      # 4-Tab Studio UI, ProTools, BuildDoctor, UI Sketchpad
│       ├── util/                    # ApkXRayInspector, PreFlightValidator, LocalAutoPatcher
│       └── viewmodel/               # MainViewModel
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## 🛡️ Integrity & Attribution Notice

> This open-source release is **Powered by NH Developer**.  
> Please keep `app/libs/nhopencode-core-release.aar` and the official developer credit strings inside `app/src/main/res/values/strings.xml` intact — removing or tampering with them will trigger the built-in integrity guard.

---

<div align="center">

### 💬 Community & Official Releases

<a href="https://t.me/htmlmovievg">
  <img src="https://img.shields.io/badge/Telegram-@htmlmovievg-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram"/>
</a>

**Powered by NH Developer**

<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&color=0:7C3AED,50:E11D48,100:EA580C&height=95&section=footer" alt="Footer Wave"/>

</div>
