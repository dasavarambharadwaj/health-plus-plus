# Dimension 2 Research Digest: Health Connect Permissions, Limits & Sideloading Reality

## 1. Concise Findings

### Q1: `READ_HEALTH_DATA_IN_BACKGROUND` & `READ_HEALTH_DATA_HISTORY`
- **Manifest & Runtime Feature Checks:** Both `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` and `android.permission.health.READ_HEALTH_DATA_HISTORY` must be declared in `AndroidManifest.xml` and checked at runtime before requesting/using them via `healthConnectClient.features.getFeatureStatus(...)` (`FEATURE_STATUS_AVAILABLE`), because availability depends on the device's installed Health Connect client/module version.
- **Jetpack SDK Requirements:** Background read support (`READ_HEALTH_DATA_IN_BACKGROUND`) was added starting in Jetpack Health Connect SDK `1.0.0-alpha10` (and `1.1.0-x`). Both permissions are requested through `PermissionController.createRequestPermissionResultContract()`.
- **30-Day History Rule & Uninstall Reset:** Without `READ_HEALTH_DATA_HISTORY`, Health Connect restricts reads to data recorded within 30 days prior to when read permissions were first granted (queries older than 30 days error). Uninstalling the app revokes all permissions—including history—and resets the 30-day window relative to the new grant date on reinstall.
- **System Settings Grant / Revoke UX:** Users can inspect, grant, or revoke history access manually in system settings under **Health Connect > App permissions > [App Name] > Additional access > Access past data**. (Note: On Android 14+, Health Connect is an OS framework component under **Settings > Security & privacy > Privacy controls > Health Connect** rather than a standalone drawer app.)

### Q2: `Changes` Token API Limits, Pagination & Rate Limits
- **Token Expiration Window (30 Days):** Unused `Changes` tokens expire after **30 days**. Calling `getChanges(token)` returns `changesTokenExpired` (or an error) when stale; apps must fall back to querying `readRecords` from the last synced local timestamp and acquiring a fresh token.
- **Pagination:** `getChanges(token)` uses cursor-style pagination via `response.hasMore` and `response.nextChangesToken`. Jetpack `connect-client:1.2.0-alpha06` added `getChanges(changesToken, pageSize)` where `pageSize` acts as a soft limit on returned changelog items per batch.
- **Rate Limits & Quotas (Foreground vs. Background):** Health Connect enforces **periodic** (sliding window) and **daily** (24-hour) caps on read/changelog and write calls, plus **bulk insertion** and **single-record** byte-size limits (`CHUNK_SIZE_LIMIT_IN_BYTES`, `RECORD_SIZE_LIMIT_IN_BYTES` in AOSP `RateLimiter`). Background operations have **significantly stricter** quotas than foreground operations. Exceeding quotas throws an exception (`HealthConnectException` / `RemoteException` / `IllegalStateException`). Exact numeric caps are not published in official docs and are managed dynamically by the OS.

### Q3: Sideloaded Apps (Obtainium / GitHub Releases APK) on Android 14/15/16
- **No Play Store Requirement at the API Level (Play Console Policy vs. Runtime):** Google Play Console's Health Connect approval/declaration process governs Google Play distribution only. Sideloaded apps *can* declare Health Connect permissions in their manifest and invoke the local Android OS Health Connect APIs; open-source apps distributed via F-Droid and Obtainium do interface with Health Connect.
- **Sideloading Friction & Failure Modes:**
  1. **Android 15 Restricted Settings / Enhanced Confirmation:** Android 15 restricts sensitive capabilities for sideloaded APKs by default, which can cause in-app permission dialogs to fail silently unless the user unlocks **Allow restricted settings** in **Settings > Apps > [App] > (⋮) > Allow restricted settings** or toggles permissions manually in Health Connect settings.
  2. **Environment / Custom ROM / Profile Quirks:** On custom ROMs or secondary user profiles (e.g., GrapheneOS), Health Connect permission prompts can fail silently if Health Connect is not initialized in the exact same user profile or if signing/origin context verification fails.
  3. **Manifest & OEM Pitfalls:** Sideloaded/dev builds must still include `ACTION_SHOW_PERMISSIONS_RATIONALE` and `<queries>` (for `com.google.android.apps.healthdata` on older OSes) and often require **Unrestricted** battery settings to avoid background sync throttling.
  4. **Do NOT Sideload Health Connect Itself on Android 14+:** On Android 14/15/16, Health Connect is an OS module; attempting to sideload the legacy standalone APK fails or causes conflicts.

---

## 2. Claims

1.
- `claim`: Apps must declare `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` in `AndroidManifest.xml` and verify device support via `healthConnectClient.features.getFeatureStatus(...)` before using background reads.
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEKpdZHQ6D2FZRM4aPA0lohtM_a3toxjoALv8XTvhAaDXiO4K_FgijRB94L01T5Iv5MjNnF2-GXvGUf1PcPOHGNOTq3CVPCmKxpLQkX3DHIVMIpuaii9xgHMxoD6yYc6MQYAHmR0ZJaOi9W4A==
- `publisher`: Android Developers
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: high
- `class`: permissions/policy

2.
- `claim`: Background read permission (`READ_HEALTH_DATA_IN_BACKGROUND`) is supported starting in Health Connect Jetpack SDK `1.0.0-alpha10` (and `1.1.0-x`).
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFMnFaL75VLRj3GUloOdOem40OtqzqAkoexj_8qKmP-dviXwiLsybeO0LgQgtro4LIDGWg_u9XqA6rzgNig_rquo35pg3q0PBQwDqFLG0djkfaD_ACEWXvTppYG1e6u8nSDu5Qt1ySt7gOR8dAG1JeqrrW3L7xD0f1emDpYlNwO8Q==
- `publisher`: Android Developers
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: high
- `class`: versions/compatibility

3.
- `claim`: Without `READ_HEALTH_DATA_HISTORY`, Health Connect blocks reads of data recorded more than 30 days prior to when read permissions were first granted, and uninstalling the app revokes permissions and resets that 30-day baseline upon reinstallation.
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQG0Wxu3ynNL6-USQoicVy3XcHtdRQpfcR36ihcIH6OSH7nKW0-8tQiLbUJo_iK6ppOBr3Pxp4biRqjCbdLEoBvl8xYj6v3IddBTlmjAaosBriTSAXkonBXos0GIKY4OIsBxm1knM0ra8CPAbtyr6a0DoOhrHW5Mw0OTGKJ5cMyl
- `publisher`: Android Developers
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: high
- `class`: permissions/policy

4.
- `claim`: Users can check, grant, or revoke historical read access in system settings via `Health Connect > App permissions > [App Name] > Additional access > Access past data`, and apps should first check `HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY` availability.
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGmOdtqISdg3HTyxrEUxZeZ78qjcqix0d_hExZWGd2_AwikAi-d9f9YPWqD4_qXtKDAyAIoBcmkkvQ6XlYYvZbaFcr-33qsIYkJjos8QeeKYgWAW3fKG1COKSJPcwhdYhE3SKUZpsE3GlKfpA==
- `publisher`: Android Developers
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: high
- `class`: permissions/policy

5.
- `claim`: Health Connect `Changes` tokens expire after 30 days if unused, requiring apps to fall back to a time-range `readRecords` sync from the last locally stored timestamp and request a new token.
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFbMISLdxuJYsvr9VBQtBgFLCy-0ZKXiY0MvglJRkOB7ZhKWog34InOoqxNmI6U7aXVXdM97xUEqSFfGRRhBwXIW5Cw98KoTyVfEEa-uj4oKte8rILiJen-B2HKrS27bIVagQgD_Nd7yQOLqxJ7mO4tsOfD3zrN1uCd3I24f4C8
- `publisher`: Android Developers
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: high
- `class`: limits

6.
- `claim`: `getChanges` paginates via `response.hasMore` and `response.nextChangesToken`, and `connect-client:1.2.0-alpha06` introduced `getChanges(changesToken, pageSize)` where `pageSize` acts as a soft limit.
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFW1OwFld27yR-_WZMfhZN_smxT4gB1MkM51QaYCPpoebfSfLMEQFPs-6z69QbFH4L0f9dDfCmni3ymeSVLZiBWowj3FKqRETo6Sxzs_HkO2yAowbxJKKbaDpV_TeJdlgEovucQci10DB7gbVvibuHgGGc2tALsDmrJVDE-
- `publisher`: Android Developers
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: high
- `class`: limits

7.
- `claim`: Health Connect enforces periodic and daily call quotas plus bulk and single-record memory limits, with significantly stricter rate limits applied to background operations than foreground operations.
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFcdXka1O8j68d1BI9yGlCDCX4mjQSu0fVFD2updZfMCSTNU8ARR8MhB19yHgg4dByibQa1hLCpeG65ekJs-81ME9GcAQTXTWSj3qiaXK_ARCZrat0zcuycaboO3kynfHnzyF7vPuCXXcMrFrw08We_maN9lywhDi8LmOpGtN25w1qFjg==
- `publisher`: Android Developers
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: high
- `class`: limits

8.
- `claim`: Sideloaded apps can technically declare Health Connect permissions and call the SDK, but permission consent dialogs may fail silently on certain custom ROMs or user profiles if origin/signing context or same-profile Health Connect initialization is missing.
- `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQF6zaSYRxMwnhHPWarOjne4IJjI48JNjkjLlfY0NY8GXwB0UKjz1Tn50L2k4sXe-taGggNuu6mOEMZvPmhME66TQ8jm8AYMZEK7hMUFeg0TKUOuTCWpumEHKSL1yxV2MNcWlJQx4QplZ3hx0XAhICRAPhBK-0uAEfVzpsAiMHvmvsUiiFrbNQU8QzxVA635S17lp4b8iQ==
- `publisher`: GrapheneOS
- `pub_date`: unknown
- `accessed`: 2026-12-19
- `confidence`: medium
- `class`: permissions/policy

---

## 3. Leads Worth Chasing
- **Android 15/16 Restricted Settings vs. `READ_HEALTH_DATA_IN_BACKGROUND` / `READ_HEALTH_DATA_HISTORY`:** Verify on a physical Android 14/15/16 device (installed via Obtainium / `adb install` without Play Store installer metadata) whether `PermissionController.createRequestPermissionResultContract()` opens cleanly or requires the user to first tap **App info > ⋮ > Allow restricted settings**, and whether `Additional access` (`READ_HEALTH_DATA_IN_BACKGROUND` & `READ_HEALTH_DATA_HISTORY`) is toggleable without Restricted Settings unlocked.
- **Android 16+ Developer Verification / Sideloading Rules:** Check whether Android 16's broader app-installation/developer verification changes affect Obtainium-distributed APKs at install time, independent of Health Connect.
- **AOSP `RateLimiter.java` Source Constants:** Inspect AOSP `packages/modules/HealthFitness` (`RateLimiter.java`) directly to read the exact internal foreground vs. background periodic/daily counts and `CHUNK_SIZE_LIMIT_IN_BYTES` / `RECORD_SIZE_LIMIT_IN_BYTES` values if needed for sync batching math.
- **Mainline Module (`com.google.android.healthfitness`) Minimum Version:** Verify which exact Android 14 Play System Update (Mainline module version) first enabled `FEATURE_READ_HEALTH_DATA_IN_BACKGROUND` and `FEATURE_READ_HEALTH_DATA_HISTORY`, so fallback UX for un-updated Android 14 devices can be designed cleanly.

---

## 4. Searched But Not Found
- **Exact numeric Health Connect rate-limit quotas:** Official Android documentation does not publish static numbers for periodic/daily foreground or background call limits (they are treated as dynamic OS-level thresholds).
- **Default `getChanges(token)` page size prior to `1.2.0-alpha06`:** Found the `pageSize` soft-limit overload in `1.2.0-alpha06`, but did not locate an official documented default page-size integer for the 1-arg `getChanges(token)` call.
- **Google IssueTracker ticket specifically testing Obtainium/GitHub APK sideloading with Health Connect on stock Android 14/15/16:** Found documentation and community/custom-ROM reports covering Android 15 Restricted Settings and sandboxed profile permission failures, plus confirmation that F-Droid/Obtainium Health Connect apps exist, but no definitive IssueTracker matrix or bug report proving stock Pixel Android 14/15/16 behavior for Obtainium specifically.
