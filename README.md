# 🏆 QuizArena – Android Quiz Application

**QuizArena** is a modern Android quiz application engineered for academic institutions, classrooms, and study groups. It provides a flexible dual-workflow system for quiz creators (teachers/hosts) and participants (students) using a robust **Hybrid Architecture** (Local SQLite via Room Database + Cloud via Firebase Firestore).

---

## 📌 Project Overview

QuizArena separates quiz activities into two streamlined experiences without complex login requirements:

- **Host / Creator**: Create question sets manually (MCQs & Fill-in-the-Blanks), import question papers via **JSON files** or **Bulk Structured Text**, configure exam rules, generate a unique 6-character **Room ID** (e.g., `QA-4829`), and track live submissions on a real-time leaderboard.
- **Participant / Student**: Join a quiz room using the 6-character Room ID, preview quiz rules, take the quiz with an interactive countdown timer, and receive instant performance scoring and itemized answer reviews.

---

## 🏗️ Architecture & Technology Stack

QuizArena follows modern Android development standards with **MVVM (Model-View-ViewModel)** and Clean Architecture separation:

```
┌──────────────────────────────────────────────────────────┐
│                   Jetpack Compose UI                     │
│  (HomeScreen, QuestionBank, HostRoom, Play, Result, etc.)│
└────────────────────────────┬─────────────────────────────┘
                             │ Observes StateFlow / Events
┌────────────────────────────▼─────────────────────────────┐
│                       ViewModels                         │
│  (QuestionBankVM, CreateSetVM, HostRoomVM, QuizPlayVM)   │
└────────────────────────────┬─────────────────────────────┘
                             │ Coroutines / Business Logic
┌────────────────────────────▼─────────────────────────────┐
│                    Repository Layer                      │
│     QuestionRepository         QuizRoomRepository (Cloud) │
└─────────────┬──────────────────────────────┬─────────────┘
              │                              │
┌─────────────▼──────────────┐ ┌─────────────▼─────────────┐
│   Local Storage (Room DB)  │ │   Cloud Backend (Firestore)│
│  - Question sets & bank    │ │  - Active Room sessions   │
│  - 100% Offline capability │ │  - Multi-device sync      │
│  - Solo Practice mode      │ │  - Live Leaderboard       │
└────────────────────────────┘ └───────────────────────────┘
```

### Technology Highlights
* **Language**: Kotlin 2.2+ (Idiomatic, Coroutines, StateFlow)
* **UI Framework**: Jetpack Compose with Material 3 design tokens
* **Local Database**: Android Jetpack Room (2.8.5) with Kotlin Symbol Processing (KSP)
* **Navigation**: Jetpack Navigation Compose (2.10.2)
* **Serialization**: Kotlinx Serialization JSON (1.9.0)
* **Cloud Infrastructure**: Firebase Firestore & Anonymous Auth (Free Spark Plan)

---

## 📂 Project Structure

```text
QuizArena/
├── app/
│   ├── src/main/
│   │   ├── assets/
│   │   │   └── sample_quiz.json               # Pre-bundled sample quiz dataset
│   │   ├── java/com/example/quizarena/
│   │   │   ├── QuizArenaApplication.kt        # App class initializing singleton DB & Repos
│   │   │   ├── MainActivity.kt                # Single Activity hosting Compose NavGraph
│   │   │   │
│   │   │   ├── data/                          # Data Layer
│   │   │   │   ├── local/                     # Room SQLite Persistence
│   │   │   │   │   ├── QuizDatabase.kt        # Room database definition
│   │   │   │   │   ├── dao/
│   │   │   │   │   │   └── QuestionDao.kt     # Room DAO with reactive Flow queries
│   │   │   │   │   └── entity/
│   │   │   │   │       ├── QuestionSetEntity.kt
│   │   │   │   │       └── QuestionEntity.kt
│   │   │   │   └── repository/
│   │   │   │       ├── QuestionRepository.kt  # Local question bank repository
│   │   │   │       └── QuizRoomRepository.kt  # Live room management & submission sync
│   │   │   │
│   │   │   ├── model/                         # Domain Models
│   │   │   │   ├── Question.kt                # Question data class
│   │   │   │   ├── QuestionType.kt            # Enum: MCQ, FILL_BLANK
│   │   │   │   ├── QuestionSet.kt             # Set metadata & question list
│   │   │   │   ├── QuizRules.kt               # Timer, negative marking & shuffle rules
│   │   │   │   ├── QuizRoom.kt                # Live room model & RoomStatus (OPEN/CLOSED)
│   │   │   │   ├── ParticipantSubmission.kt   # Participant score & stats for leaderboard
│   │   │   │   └── QuizResult.kt              # Score, breakdown & itemized review items
│   │   │   │
│   │   │   ├── ui/                            # Presentation Layer
│   │   │   │   ├── navigation/
│   │   │   │   │   ├── Screen.kt              # Sealed route definitions
│   │   │   │   │   └── NavGraph.kt            # Compose NavHost navigation tree
│   │   │   │   ├── screens/
│   │   │   │   │   ├── home/
│   │   │   │   │   │   └── HomeScreen.kt      # Main Dashboard & workflow launcher
│   │   │   │   │   ├── bank/
│   │   │   │   │   │   ├── QuestionBankScreen.kt # Sets list, JSON picker, Bulk paste
│   │   │   │   │   │   └── QuestionBankViewModel.kt
│   │   │   │   │   ├── create/
│   │   │   │   │   │   ├── CreateSetScreen.kt # Manual MCQ & Fill-in-Blank creation
│   │   │   │   │   │   └── CreateSetViewModel.kt
│   │   │   │   │   ├── host/
│   │   │   │   │   │   ├── ConfigureRoomScreen.kt # Rule sliders/toggles & Room ID generator
│   │   │   │   │   │   ├── HostRoomScreen.kt      # Real-time leaderboard & active Room ID
│   │   │   │   │   │   └── HostRoomViewModel.kt
│   │   │   │   │   ├── join/
│   │   │   │   │   │   ├── JoinRoomScreen.kt      # 6-character Room ID entry
│   │   │   │   │   │   └── QuizPreviewScreen.kt   # Pre-quiz check & exam rules summary
│   │   │   │   │   └── play/
│   │   │   │   │       ├── QuizPlayScreen.kt      # Active quiz engine with timer & progress
│   │   │   │   │       ├── QuizPlayViewModel.kt   # Countdown ticker & score calculator
│   │   │   │   │       └── ResultScreen.kt        # Visual score card & itemized review
│   │   │   │   └── theme/                         # Material 3 Theme & Color Palette
│   │   │   │       ├── Color.kt
│   │   │   │       ├── Theme.kt
│   │   │   │       └── Type.kt
│   │   │   │
│   │   │   └── util/                          # Utility Layer
│   │   │       ├── CodeGenerator.kt           # Generates random QA-XXXX room IDs
│   │   │       └── QuestionParser.kt          # JSON & Bulk Text parsing engines
│   │   │
│   │   └── res/                               # Android resources (icons, strings)
│   └── build.gradle.kts                       # App-level dependencies & plugins
│
├── gradle/
│   └── libs.versions.toml                     # Centralized version catalog
├── sample_quiz.json                           # Standalone sample quiz for testing
├── QUIZ_ARENA_ARCHITECTURE_PLAN.md            # Detailed architecture design document
└── README.md                                  # Project documentation & structure
```

---

## ⚡ Fast-Track Question Input Methods

### 1. JSON File Import
Creators can import `.json` files directly from device storage via the Android Storage Access Framework (SAF).

```json
[
  {
    "text": "What is the declarative UI toolkit for modern Android development?",
    "type": "MCQ",
    "options": ["XML Layouts", "Jetpack Compose", "Flutter", "React Native"],
    "correctAnswer": "Jetpack Compose"
  },
  {
    "text": "The primary database abstraction in Android Jetpack is named ____.",
    "type": "FILL_BLANK",
    "options": [],
    "correctAnswer": "Room"
  }
]
```

### 2. Bulk Text Field Paste
Paste formatted text directly into the in-app editor:
```text
Q: What is the declarative UI toolkit for modern Android?
A: XML Layouts
B: Jetpack Compose
C: Flutter
D: React Native
ANS: B

Q: The primary database abstraction in Android Jetpack is named ____.
ANS: Room
```

### 3. In-App Format Guide & 1-Click Sample Loader
- Tap the **(?)** icon on the Question Bank screen to view formatting rules and copy sample templates with one click.
- An empty question bank provides a **"Load Sample Quiz"** button to instantly populate 5 comprehensive Android questions.

---

## ⚙️ Predefined Quiz Rules

The room creator can configure the following rules before hosting:

| Rule | Description |
| :--- | :--- |
| **Quiz Time Limit** | Countdown timer (1 to 60 minutes) running on the student's device. Auto-submits on `00:00`. |
| **Negative Marking** | Deducts 0.25 points for incorrect answers to discourage blind guessing. |
| **Randomize Questions** | Shuffles question sequence for every participant (`questions.shuffled()`). |
| **Randomize Options** | Shuffles MCQ options (A, B, C, D) for every participant (`options.shuffled()`). |
| **Restrict Revisiting** | Disables backtracking to prevent changing answers once chosen. |

---

## 📅 3-Day Development Tracker

- [x] **Day 1: Foundation, Local Storage & Question Bank**
  - [x] Room database setup (Entities, DAOs, Database, Repository).
  - [x] JSON parser & Bulk text parser (`QuestionParser.kt`).
  - [x] Dashboard (`HomeScreen`), Question Bank (`QuestionBankScreen`), Set Creation (`CreateSetScreen`).
  - [x] Rule Configuration (`ConfigureRoomScreen`) & Room ID generator (`CodeGenerator.kt`).

- [x] **Day 2: Cloud Sync & Room Hosting Engine**
  - [x] Room publication & lookup by 6-digit code (`QuizRoomRepository.kt`).
  - [x] Host Live Room with real-time Leaderboard (`HostRoomScreen.kt`).
  - [x] Participant room lookup & Exam Rules Preview (`QuizPreviewScreen.kt`).
  - [x] Dynamic room session dispatch (Solo Play vs Room Play).

- [x] **Day 3: Timer, Scoring, Submission Sync & Polish**
  - [x] Coroutine countdown ticker with auto-submit on `00:00` (`QuizPlayViewModel.kt`).
  - [x] Automatic participant score submission back to the host leaderboard.
  - [x] Visual results screen with stats breakdown & itemized question review (`ResultScreen.kt`).
  - [x] Negative marking penalty calculation (+1.0 for correct, -0.25 for wrong).
  - [x] End-to-end testing, error handling & zero-crash guarantee.

---

## 🔥 External Firebase Setup Guide (For Multi-Device Cloud Sync)

The application currently has a built-in repository architecture that handles hosting and joining locally with zero external setup. To enable live cloud sync between **separate physical devices over the internet**:

1. **Go to Firebase Console**: Open [console.firebase.google.com](https://console.firebase.google.com/) and create a project (e.g. `QuizArena`).
2. **Register Android App**:
   - Package Name: `com.example.quizarena`
   - Download the generated `google-services.json` file.
3. **Add `google-services.json`**:
   - Place `google-services.json` in the `QuizArena/app/` folder (adjacent to `app/build.gradle.kts`).
4. **Enable Services in Firebase Console**:
   - **Cloud Firestore**: Click *Build* &rarr; *Firestore Database* &rarr; *Create Database* &rarr; Start in **Test Mode**.
   - **Authentication**: Click *Build* &rarr; *Authentication* &rarr; *Sign-in method* &rarr; Enable **Anonymous**.
5. **Enable Plugin in `app/build.gradle.kts`**:
   - Uncomment `alias(libs.plugins.google.services)` in plugins.

---

## 🚀 How to Run & Test

1. Open the project in **Android Studio Meerkat / Ladybug** (or later).
2. Allow Gradle sync to complete automatically.
3. Select an Android device or emulator running **Android 7.0 (API 24)** or higher.
4. Click **Run ▶️** (`Shift + F10`).
5. **Recommended Quick Test Flow**:
   - **Step 1**: From Home, tap **"Question Bank & Host"** &rarr; Tap **"Load Sample Quiz"**.
   - **Step 2**: Tap **"Host Room"** on the loaded set &rarr; Adjust rules (e.g., enable Negative Marking) &rarr; Tap **"Host Room"**.
   - **Step 3**: A unique Room ID (e.g. `QA-8492`) appears. Tap **"Go to Live Room"** to view the live Host Leaderboard.
   - **Step 4**: Return to Home &rarr; Tap **"Join Quiz Room"** &rarr; Enter your name and `QA-8492` &rarr; Preview rules &rarr; Tap **"Start Quiz Now"**.
   - **Step 5**: Complete questions, test the countdown timer, and submit.
   - **Step 6**: Check the Host Room screen &rarr; Your score and stats appear on the leaderboard in real time!
