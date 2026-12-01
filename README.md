<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/4196cd13-b721-4407-adda-fa090d1508e7

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.

8. # 🎮 NeonPuzzle

**NeonPuzzle** is an interactive Android puzzle gaming application designed to provide an engaging and enjoyable gaming experience. It features a modern user interface, attractive visuals, and Firebase integration.

## ✨ Features

- 🎨 Modern and attractive user interface
- 🧩 Interactive puzzle gaming experience
- 🔐 Google Authentication using Firebase
- ☁️ Firebase integration
- 📱 Android mobile application
- ⚡ Built with modern Android development technologies

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Kotlin | Main programming language |
| Jetpack Compose | UI development |
| Firebase Authentication | User authentication |
| Cloud Firestore | Cloud database |
| Android Studio | Development environment |
| Gradle | Build automation |

## 📂 Project Structure

```text
NeonPuzzle/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       ├── res/
│   │       └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 🚀 Getting Started

### Prerequisites

- Android Studio
- Android SDK
- JDK
- Git

### Installation

1. Clone the repository:

   ```bash
   git clone https://github.com/bhusarishruti02-art/NeonPuzzle.git
   ```

2. Open the project in Android Studio.

3. Configure Firebase:
   - Create or open your Firebase project.
   - Register the Android app using its application ID.
   - Download `google-services.json`.
   - Place it inside the `app/` folder.

4. Sync the project with Gradle.

5. Connect an Android device or start an emulator.

6. Click **Run** to launch the application.

## 🔥 Firebase Configuration

This project uses Firebase Authentication and Cloud Firestore.

For security, `google-services.json` is not included in this repository. Configure your own Firebase project before running the application.

## 🎯 Project Objective

The main objective of NeonPuzzle is to develop an engaging Android puzzle gaming application using modern Android technologies while providing a smooth and interactive user experience.

## 👩‍💻 Developer

**Shruti Bhusari**

GitHub: [bhusarishruti02-art](https://github.com/bhusarishruti02-art)

---

⭐ If you like this project, consider giving it a star on GitHub!

**Made with ❤️ using Kotlin and Jetpack Compose.**
