# EYRA

**Executive Intelligence and Reminder Assistant**

> Never miss what matters in your messages.

EYRA is a native Android app that works as a personal communication-intelligence assistant. It reads the notifications from your messaging apps, works out which ones need action, and turns them into reminders, deadlines and opportunities you can approve with one tap. It is not a chatbot and not a plain reminder app. It is the layer that sits between your inbox and your to-do list.

---

## The Problem

Important things get buried in message streams. A deadline in a college group chat, an internship link in an email, a "call me back" in a WhatsApp thread: all of them scroll past in a flood of notifications. Most people either check everything constantly or miss something that mattered.

## Our Vision

A world where no important message gets lost.

EYRA aims to be the assistant that reads the noise so you don't have to. It should:

- **Understand** what each message means, not just that it arrived
- **Surface** only what needs your attention: deadlines, tasks, opportunities, follow-ups
- **Remind** you at the right time, with your approval
- **Respect** your privacy, with you in control of every permission and every reminder

We want EYRA to feel like a calm, capable executive assistant that works quietly in the background and gives you back your attention.

---

## Features

| Feature | Description |
|---|---|
| Message intelligence | Reads notifications from WhatsApp (personal), Gmail, SMS and other apps and extracts what is actionable |
| Smart reminders | AI-suggested reminders that the user approves before they are created |
| Opportunities | Highlights internships, events, hackathons and other time-sensitive chances |
| Home dashboard | One view of today's priorities, upcoming deadlines and pending suggestions |
| Connected apps | Choose which apps EYRA is allowed to listen to |
| AI assistant | Ask questions about your messages and schedule |
| Privacy controls | Clear permissions, easy revoke, and on-device storage where possible |
| Bilingual | English and Hindi |
| Themes | Dark-first futuristic design with a light mode |
| Demo mode | A clearly labelled demo mode for presentations |

> **Status:** EYRA is under active development. Features are being built in stages (see the roadmap). Anything unfinished is labelled as unavailable in the app.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Authentication:** Firebase Auth (email and Google Sign-In, password reset, email verification)
- **Cloud data:** Cloud Firestore
- **Local storage:** Room
- **Message ingestion:** Android `NotificationListenerService`
- **Reminders:** WorkManager and AlarmManager, with Firebase Cloud Messaging
- **AI:** LLM accessed through a secure backend (FastAPI or Node/TypeScript). No API keys are stored in the app.

---

## Privacy and Safety Principles

- EYRA uses only official Android mechanisms. It does **not** use unofficial WhatsApp APIs.
- Notification access is opt-in and can be turned off at any time.
- AI-extracted reminders are **never created without user approval**.
- Secrets and API keys never ship inside the app.
- Users choose which apps EYRA may read.

---

## Roadmap

- [ ] **Stage 1:** Project setup, authentication, design system, navigation, home dashboard
- [ ] **Stage 2:** Notification listener and local database
- [ ] **Stage 3:** AI analysis of messages
- [ ] **Stage 4:** Reminders and connected apps
- [ ] **Stage 5:** Security hardening, tests and polish

---

## Getting Started

### Prerequisites

- Android Studio (latest stable)
- JDK 17 or newer
- An Android device or emulator running a recent Android version
- A Firebase project

### Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/aviraltyagimrt-glitch/EYRA-NVR-QUIT-.git
   cd EYRA-NVR-QUIT-
   ```
2. Open the project in Android Studio and let Gradle sync.
3. Create a Firebase project, enable **Authentication** (Email/Password and Google) and **Firestore**.
4. Download `google-services.json` from your Firebase project and place it in the `app/` folder.
5. Run the `app` configuration on your device or emulator.

> `google-services.json` and any API keys should not be committed. Add them to `.gitignore`.

---

## Project Structure

```
eyra/
├── app/
│   └── src/main/java/com/example/
│       ├── MainActivity.kt      # entry point and navigation routes
│       ├── AuthHelpers.kt       # authentication helpers
│       └── SettingsScreen.kt    # settings UI
├── build.gradle.kts
└── README.md
```

---

## Contributing

Contributions and suggestions are welcome.

1. Fork the repository
2. Create a branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m "Add your feature"`
4. Push the branch: `git push origin feature/your-feature`
5. Open a Pull Request

---

## Author

**Aviral Tyagi**
GitHub: [@aviraltyagimrt-glitch](https://github.com/aviraltyagimrt-glitch)

---

## License

This project is licensed under the MIT License. Add a `LICENSE` file if you want to publish it under these terms.
