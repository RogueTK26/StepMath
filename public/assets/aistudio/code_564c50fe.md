# AI PROJECT INSTRUCTIONS: STEPMATH

> **Inheritance:** Obey all Global AI Studio System Instructions alongside this file. Any PII, secret, or data-loss rule is non-negotiable.

## 1. IDENTITY, BUILD CONTRACTS & SCOPE
- **App Name:** `StepMath` (`settings.gradle.kts`: `rootProject.name = "StepMath"`, `strings.xml`: `app_name = "StepMath"`).
- **Immutable Build Identity (`app/build.gradle.kts`):**
  - `applicationId = "com.aistudio.stepmath.kxrqvn"` (NEVER change).
  - `namespace = "com.example"`.
  - `minSdk = 24`, `targetSdk = 36`.
- **Metadata (`metadata.json`):** Preserve `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`.
- **Target Scope:** Photo/upload math tutor & solver spanning **Pre-K through 12th grade** (standard arithmetic, geometry, Common Core strategies, trigonometry, pre-calc, advanced calculus) plus **college-level algebra**.

---

## 2. CORE PRODUCT & ARCHITECTURAL RULES

### 2.1 Firebase AI Logic & App Check (Zero Raw Client Keys)
- Route all multimodal vision + math reasoning strictly through **Firebase AI Logic (`Firebase.ai`)** protected by **Firebase App Check**.
- **NEVER** embed raw `GEMINI_API_KEY` values in client Kotlin code, `BuildConfig`, or `.env` leaks (remove unused `GEMINI_API_KEY` boilerplate from `.env.example` when configuring Firebase AI Logic).
- Call `configureAppCheck(this, intent)` in `MainActivity.onCreate()` **strictly before** `setContent` or ViewModel initialization.
- Enforce structured JSON outputs using `Schema.obj(...)` and wrap all AI calls in `withTimeout(60_000L)` with user-friendly retry/error UI states.
- Provision Firebase config files (`app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml`) through the provisioned Firebase project (`gen-lang-client-0496755315`) and verify the debug keystore SHA-1 `certificate_hash` is registered without hardcoding private keys into source code.

### 2.2 Capture, Upload & Multi-Problem Worksheet Engine
- **Input Flows:** Support both live photo capture (**CameraX**) and gallery import (**Android Photo Picker**), with `CAMERA` and `INTERNET` permissions declared in `AndroidManifest.xml`.
- **Worksheet Detection & Ordering:** Detect multiple problems on a single worksheet image, default to solving all detected problems in **left-to-right, top-to-bottom** spatial order, and allow the user to pick a specific problem or cycle smoothly through all saved solutions from that worksheet.
- **Step-by-Step Pedagogical Output:** Render every intermediate algebraic/arithmetic/calculus transformation with grade-appropriate explanations (including Common Core conceptual phrasing when applicable), never skipping straight to a bare final answer.

### 2.3 Two-Tier Practice Problem Generator
1. **Similar Mode:** Generate a structurally equivalent problem testing the exact same concept/operations with fresh numbers/variables.
2. **Challenge / Test Mode:** Restructure the problem into a more complex equivalent form to test deeper understanding (e.g., transforming `4 + 4` into `(2 * 2) + 4`, or introducing multi-step equivalent expressions).

### 2.4 Persistence, Adaptive UI & Visual Assets
- **Local Room Persistence:** Save solved individual problems, full multi-problem worksheet sessions, and generated practice items in Room SQLite with clean DAO/Repository layering (lossless migrations on any future version bump).
- **Adaptive Layouts:** Design Jetpack Compose Material 3 screens to scale cleanly across **Compact** (phones), **Medium** (foldables/small tablets), and **Expanded** (tablets/landscape) window size classes.
- **Bundled Typography & Artwork:** Bundle Google Fonts (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`) locally under `app/src/main/res/font/`, maintain custom adaptive launcher icons (replacing default template `.webp` mipmaps), and keep static drawable hero artwork under `app/src/main/res/drawable/`.

---

## 3. CURRENT RESUMPTION CHECKLIST & VERIFICATION
When resuming from the current workspace state, verify disk presence before coding new features:
1. Confirm `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` exist on disk with valid SHA-1 App Check binding.
2. Confirm bundled fonts (`res/font/`), adaptive launcher icons, hero drawable, and enabled Gradle dependencies (`coil-compose`, `navigation-compose`, `camera-*`, `datastore-preferences`, `room-*`) are configured cleanly.
3. Verify compilation via Gradle (`compile_applet` / `./gradlew :app:assembleDebug` and unit tests where present); remember there is no live ADB/emulator shell inside the cloud build loop.
