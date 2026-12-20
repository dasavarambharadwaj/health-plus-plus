# Verification Spot-Check Digest (`normal` validation)

### Claim 1
**Claim:** `androidx.health.connect:connect-client` latest stable is `1.1.0` (requiring `compileSdk = 36`, AGP `8.9.1+`), and `1.2.0-alpha06` is available.
- **Verdict:** `verified` (confirmed `1.1.0` stable released `2025-10-08` and `1.2.0-alpha06` released `2026-08-26`, without ruling out post-Aug-2026 releases)
- **Sources:**
  1. Android Developers (`android.com`) — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGLjDLAR1GCjaAy1EYDsuKN-IRFlyl3q3kElYRrPxP-isIvYRQNb1mdIWf6vDxtPfMUOH9PyoZbFpomU_sJPZMxGCiUYlyvXUSgK6d1ccUHwwq8cvF1hMyjqZ0iH75fhtKeGblmL5-RUsxBsz6iT4_0e4nXzXq48jRje-VosJcs4uU=
  2. Android Developers (`android.com`, `2026-08-26`) — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFmTAUvA9PK1S3-GLed-RtvfPjHFPMMuKX6QnutwW8LwFBIdjSj6UZCfpQD0L23tROdWLfDnlJBintm7b7vq_VDcA-IhX7swJXxxgc9Q1AeSXWceY-v0cBS8HNp_LkmrhcS2Eue2rgnINOmEqLweoPPsRcZY9fRGrn0a9ZB
  3. MVN Repository (`mvnrepository.com`, `2025-10-08`) & Android Developers Blog — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQECQRNFsCENGdsUvk6HZTkVwZ0CHj7JXeUa6XPes-cZXCD7COZ7WW31P8_11LHynkZAt1OwZAdK1xxDjSP_rxTx99bOPGmYiB10va4iaIM6iqR4kCaemE21VgxmImwh1yZpUIx9XHyt6-ONDVwcYQe1I2YWDusg967v1r4-_Eg=

### Claim 2
**Claim:** `androidx.glance:glance-appwidget` latest stable is `1.2.0` (`2026-08-26`) and `1.3.0-alpha02` (`2026-07-01`) exists.
- **Verdict:** `verified`
- **Sources:**
  1. Android Developers (`developer.android.com/jetpack/androidx/releases/glance`, `2026-08-26`) — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEyeBaPzlcsWSqXBli7s_bZ048IeKZxNsK9Ejx3GipzhGuKXUKDYZEewdRLyxsFnd7LO2MVfoW8wOjj2UbL1VwXdLmrov_Xdr0RkMv19FTlFbhsxkk2By15XZ5I7F6rvxq9euu775vD5EAnBKqp_kO0XF5-
  2. MVN Repository (`mvnrepository.com`, `2026-08-26` / `2026-07-01`) — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFAz30NQg0dKdzLMYN1PRYtj9EG9z8dCSCjfmvw5f5VLIM8GyrN7hCerK2G1iOC8ZHEWpsWh8gwP2XmTHJ24eqEs6mRhwfFDxQXZmMjoMfqBKwbYaT0n15TK6OKlnulXwDi0ZtQjFAdIWoly-dYWZNgpjSuEHrh3Hv5JUPNgWbtdScp

### Claim 3
**Claim:** Health Connect `Changes` tokens expire after 30 days, and without `READ_HEALTH_DATA_HISTORY`, reads are restricted to 30 days prior to permission grant.
- **Verdict:** `verified` (primary docs confirmation across sync & historical data guides)
- **Sources:**
  1. Android Developers (`developer.android.com`) — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFVKvehPwsSY9VulLDcBVJNuPKqDMyDL28-YxcO6Oc-cEipYgJteSMq7c_usiXNvI6NAi5W_zVgSlWbTBlq0ZzdEhWi8wa0LVWpXWq49_yKVpXKx15yTCIISEqx_MwWjN9u6X7OFAlz4KvG5WVV1TkN06FwoICCBc-v2fYDlQho
  2. Android Developers (`developer.android.com`) — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHAMVtTIvQfpGgyUC9v9ztNhTCM6bxFsHpBgZW_D1OuBQuf5jGnyRe6CZ2-eisnE5GN5-Sw2rE_8oMel9QThBIRbp3jhv69b46m4FoPcPsQSKED16iavTQNKKUt2jBwpjS44LaUDhSZ9IsMoQmbDf62DH8vqC6M8t7sRvgO1_jA

### Claim 4
**Claim:** `Vico` (`patrykandpatrick/vico`) provides `com.patrykandpatrick.vico:compose-glance` (`CartesianChartImage` and `PieChartImage`) in `3.x` (`3.3.0`, `3.3.1`, `3.4.0`).
- **Verdict:** `verified`
- **Sources:**
  1. Patryk & Patrick (`patrykandpatrick.com`) — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEJE6OCAjYgODEN4gCWk3QImrSRvf88DsfnaHtJCC9F-fzfPgnDYAUBR67dogGTRh6h-Cdqr4o8fixiZUozUDcWFozwzXNV6JmAguNon8boCuNAFgb-vGe-j5IF36JZsI8CVxBzsA8CnfqwvWicJ8PI5FpmsOri6vhU7_0h3gNwKg==
  2. GitHub (`github.com/patrykandpatrick/vico`) & MVN Repository — https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQE0kzIXHRGgaeCK52hwSsccpRyeBsaOPZcdgJsDmvnjnXPWQRxio198s2aiXxzLRL_Ew-MJzeJCqHaJp8hPNTAT5lhOLxN4hAR1SMRb2Mjsw-1tPUgGXv-WHHDxKuFC
