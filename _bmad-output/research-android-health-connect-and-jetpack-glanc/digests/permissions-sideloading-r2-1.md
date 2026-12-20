# Research Digest: Sideloading (Obtainium / APK) + Android 14/15/16 Restricted Settings & Health Connect

## 1. Answers to Leads 1–3

### Lead 1: Enhanced Confirmation Mode / Restricted Settings vs. Health Connect (Android 14/15/16)
* **What Restricted Settings / ECM blocks:** Android 13 introduced **Restricted Settings**, and Android 15 introduced **Enhanced Confirmation Mode (ECM)**, which replaces/tightens installer checks with a factory-preloaded allowlist (`/system/etc/sysconfig`) of trusted installers plus anti-coaching blocks during active phone calls (e.g., blocking `REQUEST_INSTALL_PACKAGES` and security toggles). Documented ECM/Restricted Settings targets are high-risk system privileges such as **Accessibility Services**, **Notification Listener**, and **install packages** for APKs sideloaded from untrusted sources (browsers, file managers, unverified channels).
* **Health Connect intersection (gap):** Retrieved sources did **not** confirm that ECM or Restricted Settings directly gates Health Connect data permissions (`android.permission.health.READ_*`), `READ_HEALTH_DATA_IN_BACKGROUND`, or `READ_HEALTH_DATA_HISTORY`. Health Connect permissions are managed separately under **Settings > Security and privacy > Privacy controls > Health Connect** (Android 14+) or **Settings > Apps > Health Connect** (Android 13).
* **User recovery flow (`Allow restricted settings`):**
  1. Attempt to toggle the restricted permission so Android triggers the *"Restricted setting — For your security, this setting is currently unavailable"* prompt (tap **OK**).
  2. Open **Settings > Apps > [App Name]** (on the sideloaded app itself, not Obtainium if Obtainium only installed it).
  3. Tap the **three-dot menu** (top-right) > **Allow restricted settings**, and authenticate with PIN/pattern/biometric.
  4. Return to the permission screen to grant access.
  *Note:* On some OEM skins (e.g., OxygenOS/ColorOS), the three-dot option may be missing for raw APK installs.
* **Open-source / GitHub community workarounds:** GitHub issues and discussions document installing via **ADB** (`adb install app.apk` / `adb shell pm grant ...`) or using an alternative installer like **SAI (Split APKs Installer)** to avoid raw file-manager restriction flags. For Health Connect specifically on Android 13 and lower, GitHub reports note that if Health Connect is sideloaded/installed *after* the target app, stale package-manager state can break registration until both apps are force-stopped/cleared or the device is restarted. Specific in-app UX handling by named F-Droid/Obtainium Health Connect apps was not found (see §3).

### Lead 2: Android 16 / 17 Sideloading & Developer Verification Mandates (GitHub Releases + Obtainium)
* **Developer Verification Mandate:** Google's **Android Developer Verification** program requires every app package name and signing key installed on certified Android devices (affecting modern Android 16/17 devices, and enforced down to Android 8+ in initial regions) to be tied to a verified developer identity.
  * **Impact on GitHub Releases + Obtainium:** While >99% of Play Store apps were auto-registered, apps distributed via alternative stores, websites, or direct APKs (e.g., GitHub Releases + Obtainium) must explicitly register their package names and signing keys (standard $25 fee + government ID/org docs, or a free **Limited Distribution** tier for hobbyists/students covering ~20–50 devices). Otherwise, standard installation is blocked by default.
* **Rollout Timeline:** Regional enforcement started **September 30, 2026** in pilot countries (Brazil, Indonesia, Singapore, Thailand), with global expansion across **2027 and beyond**.
* **User Bypass ("Advanced Flow") & ADB:** Sideloading of unverified packages remains possible via an opt-in **Advanced Flow**:
  1. Enable **Developer Options**.
  2. Complete anti-coercion and risk-acknowledgment prompts.
  3. Complete device re-authentication, a restart, and a **24-hour cooling-off ("circuit breaker") delay**, after which unverified installs are unlocked (e.g., for a 7-day window or indefinitely).
  4. **ADB** (`adb install`) remains unaffected and bypasses these cloud verification delays.

### Lead 3: Required Manifest & Intent-Filter Entries for Health Connect (Android 9–13 vs. 14/15/16)
* **`<queries>` (all versions using `HealthConnectClient` / `getSdkStatus()`):**
  Required so package visibility restrictions do not hide the Health Connect package:
  ```xml
  <queries>
      <package android:name="com.google.android.apps.healthdata" />
  </queries>
  ```
* **Permissions (`<uses-permission>`):**
  Declare each granular data permission (e.g., `android.permission.health.READ_STEPS`) plus `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` and `android.permission.health.READ_HEALTH_DATA_HISTORY` (required to read records older than 30 days prior to permission grant/install). Check availability via `getFeatureStatus()` and request dynamically at runtime.
* **Rationale / Privacy Policy Intent Filters (strictly required):**
  Omitting these or omitting `android:exported="true"` causes Health Connect to fail to list the app or silently fail / return empty permission results:
  * **Android 13 and lower (9–13):** Exported `<activity>` handling `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE`:
    ```xml
    <activity
        android:name=".PermissionsRationaleActivity"
        android:exported="true">
        <intent-filter>
            <action android:name="androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" />
        </intent-filter>
    </activity>
    ```
  * **Android 14+ (14/15/16):** Exported `<activity-alias>` targeting the rationale activity, guarded by `android.permission.START_VIEW_PERMISSION_USAGE`, handling `android.intent.action.VIEW_PERMISSION_USAGE` with category `android.intent.category.HEALTH_PERMISSIONS`:
    ```xml
    <activity-alias
        android:name="ViewPermissionUsageActivity"
        android:targetActivity=".PermissionsRationaleActivity"
        android:permission="android.permission.START_VIEW_PERMISSION_USAGE"
        android:exported="true">
        <intent-filter>
            <action android:name="android.intent.action.VIEW_PERMISSION_USAGE" />
            <category android:name="android.intent.category.HEALTH_PERMISSIONS" />
        </intent-filter>
    </activity-alias>
    ```

---

## 2. Claims

1. **Claim:** Health Connect integrations must declare `<package android:name="com.google.android.apps.healthdata" />` in `<queries>`, use `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` on an exported `<activity>` for Android 13 and below, and use an exported `<activity-alias>` with `android:permission="android.permission.START_VIEW_PERMISSION_USAGE"`, action `android.intent.action.VIEW_PERMISSION_USAGE`, and category `android.intent.category.HEALTH_PERMISSIONS` for Android 14+.
   * **source:** `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGti6v4aio_eZ-LjcloYt6_rOWoa5KO71HdmiWNa_zZgTwiaQ91kA52X7Dlkl8UvspNzVDoPirk5_dLbOV36ziFlyRNTk4wb8KakE730zreiJgRwhFiuswzRfWvSnIvGof7paCSCy51RdZQvYVzEp5JVtVUuBZffaYPbyP3-aPoGjQ=`
   * **publisher:** Android Developers (`android.com`)
   * **pub_date:** unknown
   * **accessed:** 2026-12-19
   * **confidence:** high
   * **class:** permissions/policy

2. **Claim:** `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` and `android.permission.health.READ_HEALTH_DATA_HISTORY` (needed to read data older than 30 days prior to grant/install) must be declared via `<uses-permission>` in `AndroidManifest.xml`, checked with `getFeatureStatus()`, and requested at runtime.
   * **source:** `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGZoWAetHxMbTA4Ehc0PWJLtkQoapcdWSR1cPQRrSUCHoWKuyqTEwvoev1bKe6DF6wOjpOT3NrPidVSk5e9dLxsRHXR4yD7nxr6wbpz-W2Ieq67EsgS5y7tWNY04YmsOOn4KSqMHqnmmR80C9Q-QXi9s8PC2sSpHlb4f2SOu5I2IA==`
   * **publisher:** Android Developers (`android.com`)
   * **pub_date:** unknown
   * **accessed:** 2026-12-19
   * **confidence:** high
   * **class:** permissions/policy

3. **Claim:** Android 15 introduced Enhanced Confirmation Mode (ECM), tightening Android 13's Restricted Settings by relying on a factory-preloaded allowlist (`/system/etc/sysconfig`) of trusted installers and blocking sensitive permissions (such as Accessibility Services) for sideloaded apps outside those channels, with a manual Settings > Apps > [App] > three-dot menu > "Allow restricted settings" bypass.
   * **source:** `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGle2-7Y1cr_SmExub7AxMhnkVmWaFc3ak3XoLP-AgHz_Xo8ny6oiuHAJbLwAVVAYh-pA8egQkwWn6gOk6pVyz3I5iWYxOatzVtw43XkfChWIP9E2kDXcI8ywin0TmiouUSCXF8tIYajzJDvrsNB0w5jpOnRrtXyKjbHjpW7A6L99a1RYQ=`
   * **publisher:** Android Authority (`androidauthority.com`)
   * **pub_date:** unknown
   * **accessed:** 2026-12-19
   * **confidence:** medium-high
   * **class:** permissions/policy

4. **Claim:** Android Developer Verification requires package names and signing keys distributed outside Google Play to be registered to a verified developer identity ($25 fee, or free Limited Distribution tier for ~20–50 devices); regional enforcement began September 30, 2026 (Brazil, Indonesia, Singapore, Thailand) on Android 8+ with global expansion in 2027+.
   * **source:** `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGt8bWhiSyaFxkX5dqGy9lJ1Ac85oqzs5igUMcmCrLP2vaYEJxXOFuhdIvtqKCjBOGaQ7uIVtztdKkt0v1GviRUTQH4Z4pudFDkdUYDbm_SDDfpeAvmcU_IHGN2P3n9PoW2L14WKa0ptHBk`
   * **publisher:** Android Developers (`android.com`)
   * **pub_date:** unknown
   * **accessed:** 2026-12-19
   * **confidence:** high
   * **class:** permissions/policy

5. **Claim:** Unverified sideloaded APKs can still be installed via Android's opt-in "Advanced Flow", which requires enabling Developer Options, passing anti-coercion and risk prompts, and completing device re-authentication, a restart, and a one-day (24-hour) cooling-off delay (for a 7-day or indefinite window); ADB workflows remain unaffected.
   * **source:** `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFNTgjTfPz9c3OeTywW14ob2MHQ5MQPczLWnqOaZyM46HSglOj5wxQ04jF9sM1PoHeo_y1cDByPpumqKx9wgsXA0k8vXDnMJbaQ5TeXN95jcau987hQXCnDB9-FrptSiLpT9dZyJSXsO-YnyCzKm8K7YGcELeJr-247YwIfSad-z3IXnvXGmk45Iks=`
   * **publisher:** Android Developers Blog (`googleblog.com`)
   * **pub_date:** unknown
   * **accessed:** 2026-12-19
   * **confidence:** high
   * **class:** permissions/policy

6. **Claim:** On Android 13 and lower, if Health Connect is sideloaded/installed after a calling app is already running, stale package-manager state can break calling-app registration until both apps are force-stopped/cleared or the device is restarted.
   * **source:** `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQE1D9tkwLxHzK29JyD6mKang5Rax8UAlKITzCy4AkHC1eniCukyDddgmJvX-wUq9lmQ48s9FHFv0mYcfZtZKEbbJnSAAKmMXS1Rs9OTXmzqWUfo3Hxel-FfeXtLOFCB5hGAd_C2LaJi`
   * **publisher:** GitHub (`github.com`)
   * **pub_date:** unknown
   * **accessed:** 2026-12-19
   * **confidence:** medium
   * **class:** ecosystem

---

## 3. Searched but not found
* **Direct ECM / Restricted Settings gating of Health Connect permissions:** Queries `Enhanced Confirmation Mode health connect`, `Health Connect restricted settings sideload`, and `Obtainium Health Connect restricted settings` did not return any primary AOSP source or documentation confirming that `android.permission.health.*`, `READ_HEALTH_DATA_IN_BACKGROUND`, or `READ_HEALTH_DATA_HISTORY` are included in ECM's restricted-permission set (unlike Accessibility, Notification Listener, or `REQUEST_INSTALL_PACKAGES`).
* **Real open-source Health Connect app UX for Restricted Settings:** No specific open-source Health Connect app repository or release notes (e.g., on F-Droid/Obtainium/GitHub) surfaced documenting custom UI or onboarding flows specifically handling `Allow restricted settings` for Health Connect permissions.
* **Exact `pub_date` metadata and direct un-redirected URLs:** `search_web` returned `vertexaisearch.cloud.google.com` redirect links and did not expose article publication timestamps.
