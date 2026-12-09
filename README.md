# Sicnorp Dialer

A minimal Android phone app whose incoming-call screen has three buttons:
**Decline** (top), **Accept** (bottom left) and **sicnorp** (bottom right).
The sicnorp button is visual only for now — it does nothing when tapped.

Android does not let apps add buttons to the built-in call screen, so this app
replaces it: once you make it your **default phone app**, every call uses this screen.
Ringing is still handled by the system.

## Build the APK

**Option A — GitHub (works from a phone):**
1. Create a new GitHub repository and upload all files from this folder
   (keep the `.github` folder).
2. Open the repo's **Actions** tab. The "Build APK" workflow runs on every push
   (or press *Run workflow*).
3. When it finishes, download the `sicnorp-dialer-apk` artifact (a zip containing
   `app-debug.apk`).

**Option B — Android Studio:** open this folder, let Gradle sync, then
*Build → Build APK(s)*. Or from a terminal: `./gradlew assembleDebug`.

## Install and use
1. Install `app-debug.apk` (allow "install unknown apps" when asked).
2. Open **Sicnorp Dialer**, allow the permissions, then tap
   **Set as default phone app** and confirm.
3. Tap **Preview incoming call screen** to see it without a real call,
   or ask someone to call you.

The app also has a basic dialpad so you can still place calls while it is the
default. To go back to your normal phone app: *Settings → Apps → Default apps →
Phone app*.

## Where things are
- `CallActivity.java` + `res/layout/activity_call.xml` — the call screen.
  The sicnorp click handler is the empty block marked
  `// sicnorp: visual only for now`; put future behaviour there.
- `CallService.java` — the `InCallService` Telecom binds to; opens the screen.
- `MainActivity.java` — setup screen and dialpad.

Requires Android 10 or newer.
