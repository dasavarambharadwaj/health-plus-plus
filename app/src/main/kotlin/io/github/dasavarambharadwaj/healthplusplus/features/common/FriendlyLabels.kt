package io.github.dasavarambharadwaj.healthplusplus.features.common

/**
 * Shared human-readable label mappers preventing raw Android package IDs, Health Connect integer
 * constants, or Kotlin enum names from leaking into user-facing UI across the app.
 */
object FriendlyLabels {
    fun appLabel(packageName: String): String {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return "Unknown source"
        return when {
            pkg == "com.sec.android.app.shealth" || pkg == "com.samsung.android.shealth" -> "Samsung Health"
            pkg == "com.fitbit.FitbitMobile" -> "Fitbit"
            pkg == "com.google.android.apps.fitness" -> "Google Fit"
            pkg == "com.google.android.healthdata" || pkg == "com.google.android.apps.healthdata" -> "Health Connect"
            pkg == "com.garmin.android.apps.connectmobile" -> "Garmin Connect"
            pkg == "com.ouraring.oura" -> "Oura"
            pkg == "com.whoop.android" -> "WHOOP"
            pkg == "com.strava" -> "Strava"
            pkg == "com.myfitnesspal.android" -> "MyFitnessPal"
            pkg == "com.withings.wiscale2" -> "Withings"
            pkg == "com.xiaomi.wearable" || pkg == "com.huami.watch.hmwatchmanager" -> "Zepp / Mi Fitness"
            pkg == "com.polar.polarflow" -> "Polar Flow"
            pkg == "com.huawei.health" -> "Huawei Health"
            pkg == "group:phone_sensors" || pkg.startsWith("com.android.healthconnect") -> "Phone sensors"
            else -> {
                val tail = pkg.substringAfterLast('.').replace('_', ' ')
                if (tail.length >= 2) tail.replaceFirstChar { it.uppercase() } else "Connected app"
            }
        }
    }

    fun exerciseType(code: Int): String = when (code) {
        2 -> "Badminton"
        5 -> "Basketball"
        8 -> "Cycling"
        10 -> "Boot camp"
        14 -> "Calisthenics"
        16 -> "Dancing"
        25 -> "Elliptical"
        29 -> "HIIT"
        31 -> "Gymnastics"
        37 -> "Hiking"
        44 -> "Martial arts"
        46 -> "Meditation"
        53 -> "Rowing"
        56 -> "Run"
        57 -> "Treadmill run"
        70 -> "Strength training"
        73 -> "Stretching"
        74 -> "Swimming"
        76 -> "Tennis"
        79 -> "Walking"
        80 -> "Weightlifting"
        83 -> "Yoga"
        else -> "Workout"
    }

    fun segmentType(code: Int): String = when (code) {
        1 -> "Back extension"
        2 -> "Ball toss"
        3 -> "Barbell shoulder press"
        4 -> "Bench press"
        5 -> "Bench sit-up"
        6 -> "Biking"
        10 -> "Burpee"
        14 -> "Crunch"
        16 -> "Deadlift"
        20 -> "Elliptical"
        24 -> "Forward twist"
        26 -> "High-intensity interval"
        29 -> "Jump rope"
        31 -> "Kettlebell swing"
        32 -> "Lat pull-down"
        35 -> "Lunge"
        37 -> "Plank"
        39 -> "Pull-up"
        40 -> "Push-up"
        43 -> "Rest"
        45 -> "Rowing"
        46 -> "Running"
        52 -> "Squat"
        55 -> "Stretching"
        57 -> "Walking"
        58 -> "Weightlifting"
        60 -> "Yoga"
        else -> "Interval"
    }

    fun skinTempLocation(code: Int): String = when (code) {
        1 -> "Finger"
        2 -> "Toe"
        3 -> "Wrist"
        else -> "Wearable"
    }

    fun bodyTempLocation(code: Int): String = when (code) {
        1 -> "Armpit"
        2 -> "Finger"
        3 -> "Forehead"
        4 -> "Mouth"
        5 -> "Rectum"
        6 -> "Temporal"
        7 -> "Toe"
        8 -> "Ear"
        9 -> "Wrist"
        else -> "Other"
    }

    fun recordingMethodLabel(method: Int): String = when (method) {
        1 -> "Recorded actively"
        2 -> "Auto-tracked"
        3 -> "Manual entry"
        else -> "Synced"
    }
}
