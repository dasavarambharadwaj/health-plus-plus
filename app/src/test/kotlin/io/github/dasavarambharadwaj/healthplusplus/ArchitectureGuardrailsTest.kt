package io.github.dasavarambharadwaj.healthplusplus

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Enforces repository-wide architectural, offline, read-only, and concurrency guardrails
 * (`INV-1`, `INV-2`, `AD-1`, `AD-2`, `AD-6`, `E01-REQ-15`, `E01-REQ-16`).
 */
class ArchitectureGuardrailsTest {

    private fun repoRoot(): File {
        val candidates = listOf(File("."), File(".."))
        return candidates.firstOrNull { File(it, "settings.gradle.kts").exists() }
            ?: error("Could not locate repository root from ${File(".").absolutePath}")
    }

    private fun mainKotlinFiles(modulePath: String): List<File> {
        val srcDir = File(repoRoot(), "$modulePath/src/main")
        if (!srcDir.exists()) return emptyList()
        return srcDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()
    }

    private fun stripComments(source: String): String {
        val out = StringBuilder(source.length)
        var i = 0
        val n = source.length
        while (i < n) {
            when {
                i + 1 < n && source[i] == '/' && source[i + 1] == '*' -> {
                    val end = source.indexOf("*/", startIndex = i + 2)
                    i = if (end == -1) n else end + 2
                }
                i + 1 < n && source[i] == '/' && source[i + 1] == '/' -> {
                    val end = source.indexOf('\n', startIndex = i + 2)
                    if (end == -1) {
                        i = n
                    } else {
                        out.append('\n')
                        i = end + 1
                    }
                }
                i + 2 < n && source[i] == '"' && source[i + 1] == '"' && source[i + 2] == '"' -> {
                    val end = source.indexOf("\"\"\"", startIndex = i + 3)
                    val stop = if (end == -1) n else end + 3
                    out.append(source, i, stop)
                    i = stop
                }
                source[i] == '"' -> {
                    out.append('"')
                    i++
                    while (i < n) {
                        val c = source[i]
                        out.append(c)
                        i++
                        if (c == '\\' && i < n) {
                            out.append(source[i])
                            i++
                        } else if (c == '"') {
                            break
                        }
                    }
                }
                source[i] == '\'' -> {
                    out.append('\'')
                    i++
                    while (i < n) {
                        val c = source[i]
                        out.append(c)
                        i++
                        if (c == '\\' && i < n) {
                            out.append(source[i])
                            i++
                        } else if (c == '\'') {
                            break
                        }
                    }
                }
                else -> {
                    out.append(source[i])
                    i++
                }
            }
        }
        return out.toString()
    }

    @Test
    fun healthConnectClientStaysInternalToCoreHealthData() {
        val restrictedModules = listOf("app", "core/insights", "core/designsystem")
        for (module in restrictedModules) {
            for (file in mainKotlinFiles(module)) {
                val code = stripComments(file.readText())
                assertFalse(
                    "HealthConnectClient must not be referenced in $module/${file.name}",
                    code.contains("HealthConnectClient"),
                )
                assertFalse(
                    "androidx.health.connect references are forbidden outside :core:healthdata ($module/${file.name})",
                    code.contains("androidx.health.connect"),
                )
            }
        }
    }

    @Test
    fun zeroRunBlockingInProductionMainSources() {
        val allModules = listOf("app", "core/healthdata", "core/insights", "core/designsystem")
        val runBlockingPattern = Regex("""\brunBlocking(?:\s*<[^>]*>)?\s*[(\{]""")
        for (module in allModules) {
            for (file in mainKotlinFiles(module)) {
                val code = stripComments(file.readText())
                assertFalse(
                    "runBlocking is forbidden in production source $module/${file.name}",
                    runBlockingPattern.containsMatchIn(code),
                )
            }
        }
    }

    @Test
    fun zeroWriteOrDeleteHealthConnectApisAnywhere() {
        val allModules = listOf("app", "core/healthdata", "core/insights", "core/designsystem")
        val forbiddenWriteCalls = listOf(
            "insertRecords",
            "updateRecords",
            "deleteRecords",
            "getWritePermission",
            "createWritePermission",
            "PERMISSION_WRITE_",
            "upsertMedicalResources",
            "deleteMedicalResources",
            "createMedicalDataSource",
            "deleteMedicalDataSource",
            "WRITE_MEDICAL_DATA",
            "WRITE_EXERCISE_ROUTE",
        )
        for (module in allModules) {
            for (file in mainKotlinFiles(module)) {
                val code = stripComments(file.readText())
                for (token in forbiddenWriteCalls) {
                    assertFalse(
                        "Write/delete Health Connect API '$token' forbidden in $module/${file.name}",
                        code.contains(token),
                    )
                }
            }
        }
    }

    @Test
    fun coreHealthDataAndCoreInsightsRemainDecoupledAndInsightsStaysPureJvm() {
        val root = repoRoot()
        val healthDataGradle = File(root, "core/healthdata/build.gradle.kts").readText()
        val insightsGradle = File(root, "core/insights/build.gradle.kts").readText()

        assertFalse(
            ":core:healthdata must not depend on :core:insights",
            healthDataGradle.contains(":core:insights"),
        )
        assertFalse(
            ":core:insights must not depend on :core:healthdata",
            insightsGradle.contains(":core:healthdata"),
        )
        assertTrue(
            ":core:insights must apply pure kotlin.jvm plugin",
            insightsGradle.contains("kotlin.jvm"),
        )
        assertFalse(
            ":core:insights must not apply Android plugins",
            insightsGradle.contains("android.library") || insightsGradle.contains("android.application"),
        )
        assertFalse(
            ":core:insights must have zero AndroidX dependencies",
            insightsGradle.contains("androidx"),
        )
        for (file in mainKotlinFiles("core/insights")) {
            val code = stripComments(file.readText())
            assertFalse(
                "Android imports forbidden in pure JVM :core:insights (${file.name})",
                code.contains("import android.") || code.contains("import androidx."),
            )
        }
    }

    @Test
    fun zeroLargeHeapReflectionShimsOrDestructiveMigrations() {
        val root = repoRoot()
        val manifests = listOf(
            File(root, "app/src/main/AndroidManifest.xml"),
            File(root, "core/healthdata/src/main/AndroidManifest.xml"),
        )
        for (manifest in manifests) {
            assertFalse(
                "android:largeHeap is forbidden in ${manifest.path}",
                manifest.readText().contains("largeHeap"),
            )
        }
        for (file in mainKotlinFiles("core/healthdata") + mainKotlinFiles("app")) {
            val code = stripComments(file.readText())
            assertFalse(
                "fallbackToDestructiveMigration forbidden in ${file.name}",
                code.contains("fallbackToDestructiveMigration"),
            )
            assertFalse(
                "Restricted-API Java reflection forbidden in ${file.name}",
                code.contains("getDeclaredConstructor") || code.contains("getDeclaredMethod"),
            )
        }
    }
}
