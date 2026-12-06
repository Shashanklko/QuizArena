# QuizArena – System Architecture & 3-Day Implementation Blueprint

## 1. Executive Summary & Project Overview

**QuizArena** is an Android-based quiz platform engineered for academic institutions, classrooms, and study groups. The system addresses two primary workflows without requiring heavy user authentication:

1. **Host / Creator Workflow**:
   - Create, edit, and organize question sets (MCQs and Fill-in-the-Blanks).
   - Fast-track question creation via **JSON file import** and **Bulk Structured Text paste**.
   - Save sets into a persistent local Question Bank.
   - Configure quiz rules (timers, negative marking, randomized order).
   - Publish a quiz session to generate a unique 6-character **Room ID** (e.g., `QA-4829`).
   - Monitor real-time submissions on a Host Leaderboard.

2. **Participant / Student Workflow**:
   - Join a quiz instantly by entering the 6-character Room ID and a display name.
   - Preview quiz metadata (host, duration, question count, scoring rules).
   - Attempt questions with an active countdown timer.
   - Submit answers to receive immediate scoring and itemized answer review.

---

## 2. Fast-Track Question Input Strategy

Instead of brittle PDF/DOCX parsers that take weeks to build and fail on complex layouts, QuizArena adopts two fast, 100% reliable input alternatives:

### Method 1: Standardized JSON File Import
Users can pick a `.json` file from device storage using the Android Storage Access Framework (`ActivityResultContracts.GetContent()`).

#### JSON Schema
```json
[
  {
    "text": "What is the primary architectural pattern recommended by Google for modern Android development?",
    "type": "MCQ",
    "options": ["MVC", "MVP", "MVVM", "Monolithic"],
    "correctAnswer": "MVVM"
  },
  {
    "text": "The reactive stream component in Kotlin Coroutines used for UI state emission is State____.",
    "type": "FILL_BLANK",
    "options": [],
    "correctAnswer": "Flow"
  }
]
```

### Method 2: Bulk Structured Text Field Parser
Users can paste raw text directly into a text field in the app. The parser splits blocks by double line breaks and extracts fields using key-value prefixes.

#### Supported Format
```text
Q: What is the declarative UI toolkit for Android?
A: XML
B: Jetpack Compose
C: Flutter
D: React Native
ANS: B

Q: The primary database abstraction library in Android Jetpack is ____.
ANS: Room
```

#### Parsing Algorithm
1. Split input string by blank lines (`\n\s*\n`).
2. For each block:
   - Lines starting with `Q:` or `q:` &rarr; Question text.
   - Lines starting with `A:`, `B:`, `C:`, `D:` &rarr; MCQ options.
   - Line starting with `ANS:` or `Ans:` &rarr; Correct answer (Option letter or verbatim text).
   - If options exist &rarr; Type is `MCQ`. If no options exist &rarr; Type is `FILL_BLANK`.

---

## 3. Architecture Comparison: Local vs. Cloud vs. Hybrid

| Dimension | Option 1: Fully Local (Room SQLite) | Option 2: Pure Cloud (Firebase) | Option 3: Hybrid Architecture (Selected) |
| :--- | :--- | :--- | :--- |
| **Multi-Device Joining** | ❌ Fails (Requires Bluetooth/Wi-Fi Direct P2P which is notoriously unstable). |  Seamless via Firestore lookup. |  Seamless via Firestore lookup. |
| **Offline Capability** |  100% offline. | ⚠️ Limited (requires active connection to create/join). |  **High**: Question Bank & Solo Practice work offline; Cloud only used for rooms. |
| **Implementation Risk** | Low (standard Room DB). | Low to Medium. | Low (Room for simple local persistence + 1 Firestore collection for active rooms). |
| **Academic Value** | Looks like a standard single-device app. | Demonstrates cloud capabilities. | Demonstrates separation of concerns (local caching vs cloud sessions). |

### Recommended Architecture: Pragmatic Hybrid
- **Jetpack Room (Local)**: Serves as the user's permanent **Question Bank**. Teachers can create, save, and edit question sets offline without worrying about cloud latency or connectivity.
- **Firebase Firestore (Cloud)**: Serves as the **Live Room Exchange**. When a user hosts a quiz, the question set and rules are pushed to Firestore under `/rooms/{roomId}`. Participants read this document and write their submission back.

---

## 4. Technology Stack & Technical Justifications

| Component | Library / Tool | Justification |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.2+ | Standard language for Android; strong type safety, coroutines, and serialization. |
| **UI Framework** | Jetpack Compose (Material 3) | Declarative UI, state-driven rendering, zero XML layout maintenance. |
| **Architecture** | MVVM + Repository Pattern | Clean separation between UI state, business logic, and data sources. |
| **Local Database** | Jetpack Room | Compile-time SQL verification, coroutine-native DAOs. |
| **Cloud Database** | Firebase Firestore | Serverless NoSQL document store, real-time snapshot listeners for live host leaderboard. |
| **Cloud Auth** | Firebase Anonymous Auth | Zero sign-up friction; provides a unique UID for each student without passwords. |
| **Asynchronous State** | Kotlin Coroutines & `StateFlow` | Predictable, lifecycle-aware state handling for timers and quiz navigation. |
| **JSON Serialization** | `kotlinx.serialization` | Fast, lightweight JSON parsing for file imports. |

---

## 5. End-to-End Application Workflow

```mermaid
flowchart TD
    Start([User Opens QuizArena]) --> Choice{Choose Mode}

    %% Creator Flow
    Choice -->|Create / Manage| Bank[Question Bank]
    Bank --> InputMethod{Input Method}
    InputMethod -->|Manual Entry| ManualForm[Add MCQ or Fill-in-Blank]
    InputMethod -->|Import File| JsonImport[Pick .json File via SAF]
    InputMethod -->|Bulk Paste| TextPaste[Paste Formatted Text]
    ManualForm --> SaveLocal[Save to Room Database]
    JsonImport --> SaveLocal
    TextPaste --> SaveLocal
    SaveLocal --> ConfigRules[Configure Quiz Rules]
    ConfigRules --> HostAction[Publish Room to Firestore]
    HostAction --> LiveHostScreen[Display Room ID e.g., QA-4829\nShow Real-Time Leaderboard]

    %% Participant Flow
    Choice -->|Join Quiz| EnterCode[Enter 6-Digit Room ID & Name]
    EnterCode --> QueryFirestore{Room Exists & Open?}
    QueryFirestore -->|No| ErrorMsg[Show 'Invalid or Closed Room']
    QueryFirestore -->|Yes| QuizPreview[Preview Quiz Info & Rules]
    QuizPreview --> PlayQuiz[Start Quiz & Launch Countdown Timer]
    PlayQuiz --> AnswerUI[Answer MCQs & Fill-in-the-Blanks]
    AnswerUI --> SubmitQuiz[Calculate Score with Negative Marking]
    SubmitQuiz --> PushResult[Post Result to Firestore]
    PushResult --> ResultUI[Display Score, Accuracy & Review]
    PushResult -.->|Real-time update| LiveHostScreen
```

---

## 6. Database Schemas

### A. Local Room Database (SQLite) Schema

```mermaid
erDiagram
    QUESTION_SET ||--o{ QUESTION : contains

    QUESTION_SET {
        long id PK
        string title
        string description
        long createdAt
    }

    QUESTION {
        long id PK
        long setId FK
        string questionText
        string questionType "MCQ | FILL_BLANK"
        string optionA
        string optionB
        string optionC
        string optionD
        string correctAnswer
    }
```

#### Room Entities Definition
```kotlin
@Entity(tableName = "question_sets")
data class QuestionSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = QuestionSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["setId"])]
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val setId: Long,
    val questionText: String,
    val questionType: String, // "MCQ" or "FILL_BLANK"
    val optionA: String? = null,
    val optionB: String? = null,
    val optionC: String? = null,
    val optionD: String? = null,
    val correctAnswer: String
)
```

---

### B. Firebase Firestore Cloud Data Structure

```text
/rooms/{roomId}   (e.g., "QA-4829")
  ├── title: "Mobile Computing Midterm"
  ├── hostId: "anon_uid_99182"
  ├── hostName: "Prof. Alan"
  ├── status: "OPEN"   // "OPEN", "CLOSED"
  ├── createdAt: 1732439000000
  ├── rules: {
  │     timeLimitMinutes: 15,
  │     negativeMarking: true,
  │     penalty: 0.25,
  │     shuffleQuestions: true,
  │     shuffleOptions: true,
  │     preventBacktrack: false
  │   }
  ├── questions: [
  │     {
  │       id: 1,
  │       text: "What is an Activity in Android?",
  │       type: "MCQ",
  │       options: ["UI Container", "Database", "Background Worker", "Network API"],
  │       correctAnswer: "UI Container"
  │     },
  │     {
  │       id: 2,
  │       text: "In Jetpack Compose, state is preserved across configuration changes using remember____.",
  │       type: "FILL_BLANK",
  │       options: [],
  │       correctAnswer: "Saveable"
  │     }
  │   ]
  │
  └── /participants/{participantId}
        ├── participantName: "Rahul Sharma"
        ├── submittedAt: 1732439800000
        ├── score: 9.5
        ├── totalQuestions: 10
        ├── correctCount: 9
        ├── wrongCount: 1
        └── unattemptedCount: 0
```

---

## 7. Predefined Quiz Rules Specification

1. **Overall Quiz Time Limit**:
   - Creator configures duration (1 to 60 minutes).
   - Client countdown timer runs in `QuizPlayViewModel`. When it reaches `00:00`, the quiz forces an automatic submission.
2. **Negative Marking**:
   - Creator toggles negative marking (e.g., +1 for correct, -0.25 for incorrect, 0 for unattempted).
   - Prevents blind guessing.
3. **Random Question Order**:
   - `questions.shuffled()` executes on client quiz initialization.
4. **Random Option Order**:
   - `options.shuffled()` executes for each MCQ so neighboring students do not see options in the same order.
5. **Prevent Backtracking / Changing Answers**:
   - Disables the "Previous" button; once an answer is submitted/selected, it is committed for that question.

---

## 8. Screen-by-Screen UI Architecture

| Screen | Primary Purpose | Key Components |
| :--- | :--- | :--- |
| **`HomeScreen`** | Navigation hub | "Host Quiz" Card, "Join Quiz" Card, "Question Bank" Card. |
| **`QuestionBankScreen`** | Manage saved sets | List of sets, question count badges, "New Set", "Import JSON", "Bulk Paste". |
| **`CreateSetScreen`** | Manual question entry | Set title field, question list, add MCQ dialog, add Fill-in-Blank dialog. |
| **`BulkImportDialog`** | Fast question import | Multi-line text field for structured paste or file picker trigger. |
| **`ConfigureRoomScreen`** | Set quiz rules | Rule switches (Timer, Penalty, Shuffling, Backtrack), "Launch Room" button. |
| **`HostRoomScreen`** | Live host session | Large 6-digit Room ID badge with copy action, real-time participant leaderboard. |
| **`JoinRoomScreen`** | Participant entry | Room code input field, Participant Name input field, "Join Room" button. |
| **`QuizPreviewScreen`** | Pre-quiz check | Summary of title, duration, total questions, rules, "Start Quiz" button. |
| **`QuizPlayScreen`** | Taking the quiz | Sticky countdown timer pill, progress indicator, question card, options / text field, Next/Submit buttons. |
| **`ResultScreen`** | Post-quiz performance | Score banner, percentage circle, accuracy breakdown, itemized question review. |

---

## 9. Project Directory & Package Structure

```text
com.example.quizarena/
│
├── QuizArenaApplication.kt         # Application base class
├── MainActivity.kt                 # Single Activity hosting Navigation
│
├── data/
│   ├── local/
│   │   ├── QuizDatabase.kt         # Room DB definition
│   │   ├── dao/QuestionDao.kt      # DAOs for sets and questions
│   │   └── entity/                 # Room entities
│   ├── remote/
│   │   ├── FirebaseService.kt      # Firestore read/write & listeners
│   │   └── model/                  # Firestore DTO models
│   └── repository/
│       ├── QuestionRepository.kt   # Local question sets repository
│       └── QuizRoomRepository.kt   # Remote room publishing/joining repository
│
├── model/                          # Domain models
│   ├── Question.kt
│   ├── QuestionType.kt             # MCQ, FILL_BLANK
│   ├── QuizRules.kt
│   ├── QuizRoom.kt
│   └── QuizResult.kt
│
├── ui/
│   ├── components/                 # Reusable UI widgets
│   ├── navigation/                 # Screen destinations and NavHost
│   ├── screens/
│   │   ├── home/
│   │   ├── bank/                   # Question Bank & Set Creation
│   │   ├── host/                   # Rule Configuration & Live Host Room
│   │   ├── join/                   # Room Join & Preview
│   │   └── play/                   # Active Quiz Engine & Results
│   └── theme/                      # Material 3 colors, typography
│
└── util/
    ├── CodeGenerator.kt            # Unique 6-character room code generator
    └── QuestionParser.kt           # JSON & Bulk Text parsing utilities
```

---

## 10. Realistic 3-Day Development Plan

### Day 1: Foundation, Local Storage & Question Authoring
- [ ] Add dependencies (Room, Navigation Compose, Firebase BoM, Kotlinx Serialization).
- [ ] Implement Room entities, DAOs, and `QuizDatabase`.
- [ ] Implement `QuestionParser.kt` for JSON file import and Bulk Text parsing.
- [ ] Build `HomeScreen`, `QuestionBankScreen`, and `CreateSetScreen`.
- [ ] Verify manual question creation, JSON import, and bulk text paste saving into Room.

### Day 2: Cloud Integration, Room Creation & Quiz Player
- [ ] Set up Firebase Anonymous Authentication and Firestore.
- [ ] Implement `QuizRoomRepository` (room publication and lookup by 6-digit code).
- [ ] Build `ConfigureRoomScreen` and `HostRoomScreen` (with Room ID display).
- [ ] Build `JoinRoomScreen` and `QuizPreviewScreen`.
- [ ] Build `QuizPlayScreen` UI (rendering MCQs and Fill-in-the-Blank inputs).

### Day 3: Timer, Scoring, Host Leaderboard & Final Polish
- [ ] Implement Coroutine-based countdown timer in `QuizPlayViewModel` with auto-submit.
- [ ] Implement scoring logic (calculating correct, incorrect, and negative marking penalty).
- [ ] Build `ResultScreen` with performance breakdown and question review.
- [ ] Hook up real-time Firestore snapshot listener on `HostRoomScreen` to show incoming submissions.
- [ ] End-to-end testing across two devices/emulators, error handling, and visual polish.

---

## 11. Technical Challenges & Risk Mitigation

1. **State Preservation Across Screen Rotation**:
   - *Risk*: Rotating the phone causes the countdown timer to restart or selected answers to vanish.
   - *Mitigation*: All quiz state, selected options, and timer seconds reside in `QuizPlayViewModel`. The Compose UI only observes `StateFlow`.
2. **Text Answer Inconsistencies (Fill-in-the-Blank)**:
   - *Risk*: Student types `" kotlin "` or `"KOTLIN"`, while answer is `"Kotlin"`.
   - *Mitigation*: Sanitize both strings using `.trim().lowercase()` before comparison.
3. **Room Code Collision**:
   - *Risk*: Duplicate 6-character room codes.
   - *Mitigation*: Format code as `QA-` followed by 4 random uppercase alphanumeric characters (over 1.6 million combinations). Check existence in Firestore before writing.

---

## 12. Verification & Next Steps

This plan provides a clear, high-performance, and manageable path to a complete working application in 3 days.

**Ready to start?**
The first implementation step will be adding the required dependencies to [libs.versions.toml](file:///D:/Andriod-Project/QuizArena/gradle/libs.versions.toml) and [build.gradle.kts](file:///D:/Andriod-Project/QuizArena/app/build.gradle.kts).
