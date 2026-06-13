# DashboardDemo — multi-process IPC reproduction

A Gradle multi-module project with **three independent Android apps** that
communicate over Binder (AIDL). It exists to reproduce a hard-to-diagnose
stall in the user-facing app whose root cause lives two processes away.

> **Demo-only security note.** The three services are declared
> `android:exported="true"` with **no signature permission**. This is
> deliberate to keep the setup simple for a demo. Do **not** ship this
> pattern — a real product must guard cross-app services with a
> `signature`-level permission or a shared signing key.

## Modules / apps

| Module          | Package                 | Role                                            |
|-----------------|-------------------------|-------------------------------------------------|
| `:app-viewer`   | `com.example.viewer`    | User-facing dashboard (app **A**).              |
| `:app-provider` | `com.example.provider`  | Data provider, exposes an AIDL service (app **B**). |
| `:app-indexer`  | `com.example.indexer`   | Content indexer, exposes an AIDL service (app **C**). |

Each app is a separate APK that runs in its own process. `A` binds `B`'s
service; `B` binds `C`'s service. The only thing shared between apps is the
AIDL **interface declaration** (the same `.aidl` file is present in the caller
and the callee module so Binder marshalling lines up).

Requirements: JDK 17+, Android SDK with API 34, a device/emulator on API 26+.

## 1. Build the three APKs

```bash
# from the project root
./gradlew :app-indexer:assembleDebug :app-provider:assembleDebug :app-viewer:assembleDebug
```

Outputs:

```
app-indexer/build/outputs/apk/debug/app-indexer-debug.apk
app-provider/build/outputs/apk/debug/app-provider-debug.apk
app-viewer/build/outputs/apk/debug/app-viewer-debug.apk
```

> If Gradle reports an invalid `JAVA_HOME`, point it at a JDK 17+ explicitly,
> e.g. `JAVA_HOME="C:/Program Files/Java/jdk-21" ./gradlew ...`.

## 2. Install — order matters: C → B → A

Install the apps **bottom-up** so each dependency is present before the app
that binds it:

```bash
adb install -r app-indexer/build/outputs/apk/debug/app-indexer-debug.apk
adb install -r app-provider/build/outputs/apk/debug/app-provider-debug.apk
adb install -r app-viewer/build/outputs/apk/debug/app-viewer-debug.apk
```

Why this order: `A` binds `B` and `B` binds `C` by **explicit component**.
If a target app is not installed yet, the bind silently fails and the chain
cannot form. Installing C → B → A guarantees every link is resolvable the
first time it is exercised. (Each app also declares a `<queries>` entry for
its dependency, required for package visibility on targetSdk 30+.)

Optional — pre-warm C so its background refresh is already cycling before you
start A (otherwise it starts cycling the moment B first binds it):

```bash
adb shell am start -n com.example.indexer/.MainActivity
```

## 3. Reproduce the stall

1. Launch **Dashboard (A)**:
   ```bash
   adb shell am start -n com.example.viewer/.MainActivity
   ```
2. Tap **Refresh** to trigger a content update.
3. While the screen is updating, **tap anywhere on the screen** a few times.
4. If the update does not stall on the first try, repeat steps 2–3. The
   reproduction is timing-dependent; a few attempts within ~30s are usually
   enough.
5. The system shows an **"Dashboard isn't responding"** (ANR) dialog.

Keep `adb logcat` running in another terminal during the repro — each app logs
its own activity under tags like `MainActivity`, `ProviderService`,
`UpstreamClient`, `IndexerService`, `IndexCache`, `RebuildScheduler`.

## 4. Capture the ANR traces from all three processes

When an input-dispatch ANR fires, the platform dumps stacks for the app that
ANR'd **and** for processes it depends on. Collect them:

**a) Full bug report (most reliable — contains `/data/anr` traces):**
```bash
adb bugreport dashboard-anr-bugreport.zip
```
Inside the zip, look under `FS/data/anr/` for the `anr_*` /
`traces.txt`-style file. A single dump file contains stacks for **multiple
processes**; search it for all three PIDs / package names:
`com.example.viewer`, `com.example.provider`, `com.example.indexer`.

**b) Live process state (snapshot while it is stuck):**
```bash
adb shell dumpsys activity processes > processes.txt
# map package names to PIDs:
adb shell ps -A | grep example
```

**c) On-demand stack dump per process (if you want a fresh capture):**
```bash
adb shell kill -3 <PID_of_com.example.viewer>
adb shell kill -3 <PID_of_com.example.provider>
adb shell kill -3 <PID_of_com.example.indexer>
adb pull /data/anr/  ./anr-traces/        # may require root/userdebug
```

> Confirm that the captured trace contains **all three** of A, B and C. If it
> only contains A, take a fresh `adb bugreport` immediately after the ANR
> dialog appears, or use the `kill -3` route above for B and C.

## 5. Capture a Perfetto trace (Binder transactions)

A Perfetto capture is what lets you follow the request across process
boundaries. The `binder_driver` category is **required** — it records the
sender/receiver of every Binder transaction.

```bash
adb shell perfetto -o /data/misc/perfetto-traces/trace.perfetto-trace \
  -t 30s \
  sched freq idle am wm view binder_driver input
adb pull /data/misc/perfetto-traces/trace.perfetto-trace ./trace.perfetto-trace
```

Start the capture, then perform the repro (section 3) inside the capture
window. Open the resulting trace at <https://ui.perfetto.dev>.

---

*The analysis key (what each capture reveals, the full causal chain, and the
fix) is intentionally kept out of this README and out of the build, so the
demo's debugging exercise is not spoiled.*
