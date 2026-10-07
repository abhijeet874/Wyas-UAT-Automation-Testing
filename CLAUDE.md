# mobile-automation

Appium + TestNG (Java 17, Maven) UI automation for our mobile app.

## The app under test
- Records audio and generates a transcript.
- Works with a small external hardware device that connects to the phone over Bluetooth.
- The device is paired and connected **manually** before running scripts; automation starts from an already-connected state.

## Test target
- Run on a **real Android device** (emulators can't reach the physical Bluetooth device, and their mic doesn't behave like a real phone's).
- Current phone: Redmi Note 7 Pro, Android 10, MIUI 12.5.1.
  - MIUI needs Developer options → "USB debugging", "Install via USB" and "USB debugging (Security settings)" turned on, or Appium can't install its helper app or tap on screen.

## Machine setup (Mac)
- Appium 2.19.0 with the `uiautomator2` (4.2.9) and `xcuitest` (9.2.4) drivers installed.
- Android SDK and adb at `~/Library/Android/sdk/platform-tools/adb`; Java on the machine is OpenJDK 25 (the project compiles for Java 17); Maven via Homebrew.
- Start the server with `appium` before running `mvn test`.
- The xcuitest (iOS) driver install is broken (missing build/index.js); reinstall it only if iOS testing is needed.

## App facts (found 2026-10-07)
- Package `com.fastor7.one`, activity `.MainActivity`, version 1.0.5 (minSdk 24, targetSdk 36).
- Built with **React Native (Expo, Hermes, Reanimated)**. The bundle has almost no `testID`s, so locators fall back to text/accessibility labels until the devs add `testID`/`accessibilityLabel` to key elements.
- Animations stop UiAutomator from going idle, hence `waitForIdleTimeout=0` in DriverManager.
- `RECORD_AUDIO` was not granted on the phone, and `autoGrantPermissions` does not grant it when `noReset=true`. Grant it once by hand (or `adb shell pm grant com.fastor7.one android.permission.RECORD_AUDIO`).
- `@smoke` scenario passes on the Redmi (2026-10-07).

## Code layout (Cucumber + TestNG + Allure)
- `src/test/resources/features/*.feature`: scenarios in plain English; tag them (`@smoke`, ...).
- `steps/`: step definitions; they use page classes, never the driver directly.
- `pages/`: one class per app screen, extending `BasePage` (wait/tap helpers).
- `hooks/Hooks.java`: starts the app before each scenario, attaches a screenshot on failure, quits after.
- `driver/DriverManager.java`: builds the AndroidDriver from config (ThreadLocal).
- `runners/TestRunner.java`: Cucumber runner for TestNG. Surefire finds it by its default `Test*` name pattern; `testng.xml` is only for running from the IDE (surefire 3.6 no longer supports suiteXmlFiles, and custom `<includes>` found no tests).
- `utils/Config.java`: reads config.properties, `-D` overrides.
- Versions: Cucumber 7.34.9 (not 8.x, because Allure only has `allure-cucumber7-jvm`), Allure 3.0.0, allure-maven 3.1.0.

## Commands (Makefile)
- `make appium` (separate terminal), `make devices`, `make test [TAGS="@smoke"] [UDID=xxx]`, `make smoke`, `make report` (opens Allure), `make report-build`, `make clean`, `make help`.

## App details (TODO: fill in)
- Login needed? (yes/no, which method: OTP, email/password, Google):
- Bluetooth device name as shown in the app:
- How the app shows that the device is connected (text or icon):
- Recording flow (screen-by-screen steps: start → stop → transcript):
- How long transcript generation takes; does it need internet?
- Where the transcript appears, and what counts as a "pass":
- Test cases to automate first (priority list):

## Conventions
- Fixed values (device, app, account, timeouts) live in `src/test/resources/config.properties`. When the user supplies a new detail, save it there or in "App details" above.
- **Never hardcode device details** (udid, platformVersion, deviceName) in Java code. Read them from `src/test/resources/config.properties`, which `-D` system properties can override (e.g. `mvn test -Dudid=XXXX`). If udid is empty, Appium uses the single connected device.
- Use `noReset=true` and `fullReset=false` so the app's login and data are kept; use `autoGrantPermissions=true` for Bluetooth and mic permissions.
- Appium server: `http://127.0.0.1:4723`.
- New tests = a scenario in a .feature file, plus steps in `steps/` and the screen logic in `pages/`.
