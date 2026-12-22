# AYRA AI — Architecture Overview

```text
+----------------------------------------------------------------------+
|                    Android / Kotlin (Jetpack Compose)                |
|  Splash | Onboarding | Home Orb | Chat | Settings | API Key | Models |
|  Persona Studio (Female-Only) | Memory Centre | Skills | Privacy     |
+---------------------------------+------------------------------------+
                                  |
                     MainSessionController (StateFlow)
          +-----------------------+-----------------------+
          |                       |                       |
          v                       v                       v
  PythonBridge (Chaquopy)   GeminiProvider          Android Native
  (Dispatchers.IO + Mutex)  - ModelRegistry         - Room DB (Local)
          |                 - AuthManager (Keystore)- DataStore
          |                 - CapabilityDetector    - AudioRecord 16k
          v                 - Bidi WS Adapter       - AudioTrack 24k
  +--------------------+    - REST Adapter          - ForegroundService
  |  Embedded Python   |    - SessionManager        - NotificationList.
  |  ayra/             |    - ConnectionManager     - ActionExecutor
  |  - bridge.py       |    - ModelHealthChecker
  |  - brain/          |
  |  - agent/          |
  |  - planner/        |
  |  - skills/         |
  |  - tools/router.py |
  |  - memory/         |
  |  - context/        |
  |  - orchestration/  |
  |  - execution/      |
  +--------------------+
```

## Key Design Contracts
- **Thread safety:** `PythonRuntimeManager` runs all `Python.start()` and `callAttr()` invocations on `Dispatchers.IO` behind a Kotlin `Mutex`, never on the main thread.
- **Offline-first privacy:** All memories, conversations, personas, and execution logs reside solely inside Room (`ayra_local_memory.db`) with `android:allowBackup="false"`.
- **Honest verification:** No Python step or Android native action reports success unless `ResultValidator` and `AndroidActionExecutor` both confirm `ok/success == true`.
- **Safety gate:** `ayra/tools/router.py` validates schemas, checks skill enable toggles, rejects dangerous shell-injection patterns, and enforces confirmation dialogs for medium/high-risk Android intents (`SET_ALARM`, `CREATE_REMINDER`, `READ_NOTIFICATIONS`, `LAUNCH_INTENT`).
- **Female-only invariant:** Enforced in Python (`PersonaProfile.__post_init__`), Kotlin (`PersonaConfig.init`), and Room persistence (`PersonaRepository.save`).
