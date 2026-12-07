<p align="center">
  <img src="docs/icon.png" alt="SłowoMIR logo" width="200">
</p>

<h1 align="center">SłowoMIR</h1>

<p align="center">
  <b>Hands-free control of your Android phone with your voice, in Polish.</b>
</p>

<p align="center">
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android%2013%2B-3DDC84">
  <img alt="Language" src="https://img.shields.io/badge/language-Kotlin-7F52FF">
  <img alt="UI" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4">
</p>

---

## About

SłowoMIR is an Android app that lets you operate your phone entirely by voice. Say the wake word,
then speak a
command: tap the screen, navigate between apps, dictate and edit text, control music, handle phone
calls or play
back your own macros. Every piece of data is processed **on the device**, so it works offline and keeps your information safe.

## Features

| Area               | What you can do                                                                                                                                     |
|--------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------|
| **Screen control** | Show a numbered grid over the screen, select and subdivide cells, then tap, long-press, swipe or zoom. Press UI elements by their on-screen labels. |
| **Navigation**     | Back, home, recent apps, app library, notifications, quick settings, screenshot, lock screen, open an app by name.                                  |
| **Text**           | Dictate into any text field with automatic punctuation, move the cursor by character or word, delete, edit and insert punctuation.                  |
| **Media**          | Play, pause, next and previous track, skip a number of seconds, volume up and down.                                                                 |
| **Phone**          | Call a contact, write an SMS, answer, decline or end a call, toggle the speaker.                                                                    |
| **Macros**         | Record a sequence of commands, play it back by voice and manage saved or suggested macros.                                                          |
| **Predictions**    | Navigate faster through your phone with help of suggestions based on your previous behaviour                                                        |
| **Context aware**  | Commands that make no sense in the current situation (text commands without a text field, call commands without a call) are ignored quietly.        |

## How it works

```mermaid
flowchart LR
    MIC([Microphone]) --> KWS["Wake word<br/>(KWS)"]
    KWS --> STT["Speech to text<br/>(Vosk)"]
    STT --> INTENT["Intent recognition"]
    INTENT --> EXEC["Action execution"]
    EXEC --> OVL([Status overlay])
```

<p align="center">
  <sup>Simplified model: it shows only the path of a successful command.</sup>
</p>

- **Wake word:** a small ONNX keyword-spotting model, based
  on [multilingual_kws](https://github.com/harvard-edge/multilingual_kws), listens continuously with
  low battery use.
- **Speech to text:** [Vosk](https://alphacephei.com/vosk/) Polish model speech recognition model.
- **Intent recognition:** rule-based parsing with a Polish DistilRoBERTa model as fallback.
- **Action suggestions:** the app learns which actions you repeat and can suggest them.
- **Execution:** an accessibility service performs gestures and text input, and an overlay shows the
  current state.
  

## Requirements

- Android 13 (API 33) or newer
- Android Studio with JDK 11+ and the NDK and CMake 3.22.1
- A device or emulator with a working microphone

## Build and run

```powershell
git clone https://github.com/Barabasz1/Slowomir.git
cd Slowomir
./gradlew assembleDebug
./gradlew installDebug
```

Run the unit tests with:

```powershell
./gradlew testDebugUnitTest
```

## First start

The app guides you through onboarding. For everything to work, grant permissions:

1. **Microphone**, to hear you.
2. **Accessibility service**, to tap, swipe and type for you.
3. **Display over other apps**, to draw the grid and the status overlay.
4. **Notifications**, for the foreground service that keeps listening.
5. **Notification access**, so media can be controlled.
6. **Phone and contacts**, for calls and SMS.

Then press **Rozpocznij nasłuchiwanie** on the home screen and say the wake word.

## Project structure

```
app/src/main/java/com/zpi/slowomir/
├── kws/          wake word detection
├── voice/        speech recognition, session state machine, intent parsing, mediator
├── overlay/      commands, executors, accessibility service, overlays
├── prediction/   action suggestions
├── ml/           ONNX models and tokenizer
├── db/           Room database (action log, macros)
├── ui/           Compose screens: home, macros, settings, onboarding, permissions
└── utils/        helpers
```

## Credits and licences

- Speech recognition uses [Vosk](https://alphacephei.com/vosk/).
- The app uses the Lato typeface (SIL Open Font License).
- Keyword spotting is based on [multilingual_kws](https://github.com/harvard-edge/multilingual_kws)
  by Harvard Edge.
- Keyword spotting audio feature extraction uses [TensorFlow Lite Micro Frontend](https://github.com/tensorflow/tensorflow/tree/master/tensorflow/lite/experimental/microfrontend/lib) by Google ([Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)).
- Keyword spotting FFT processing uses [KISS FFT](https://github.com/mborgerding/kissfft) by Mark Borgerding ([BSD 3-Clause License](https://opensource.org/licenses/BSD-3-Clause)).
