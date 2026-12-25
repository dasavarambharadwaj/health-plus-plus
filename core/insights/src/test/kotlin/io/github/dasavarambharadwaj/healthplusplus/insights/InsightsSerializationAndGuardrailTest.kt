package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ActivityRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightResult
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.SerializedInsightEnvelope
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.toEnvelope
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.time.LocalDate

class InsightsSerializationAndGuardrailTest {

    private val json = Json { encodeDefaults = true }

    @Test
    fun citationBaselineResultAndEnvelopeRoundTripViaJson() {
        val citation = InstitutionalCitationCatalog.requireById(InstitutionalCitationCatalog.WHO_PA_2020)
        val decodedCitation = json.decodeFromString(
            io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitation.serializer(),
            json.encodeToString(citation),
        )
        assertEquals(citation, decodedCitation)

        val window = BaselineWindow(dayCount = 35, minimumSamples = 3)
        val decodedWindow = json.decodeFromString(BaselineWindow.serializer(), json.encodeToString(window))
        assertEquals(window, decodedWindow)

        val eval = ActivityRules.evaluateMvpaWeekly(
            ActivityRules.MvpaWeeklyInput(
                dailyRecords = listOf(ActivityRules.DailyIntensityMinutes(LocalDate.of(2026, 12, 25), 160.0, 20.0)),
                referenceDate = LocalDate.of(2026, 12, 25),
            ),
        )
        val envelope = eval.toEnvelope(
            payloadEncoder = { json.encodeToString(ActivityRules.MvpaWeeklyPayload.serializer(), it) },
            evaluatedAtEpochMillis = 1_766_672_800_000L,
        )
        val rawEnvelopeJson = json.encodeToString(SerializedInsightEnvelope.serializer(), envelope)
        val decodedEnvelope = json.decodeFromString(SerializedInsightEnvelope.serializer(), rawEnvelopeJson)
        assertEquals(envelope, decodedEnvelope)

        val result = (eval as io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation.Computed<ActivityRules.MvpaWeeklyPayload>).result
        val decodedResult = json.decodeFromString(InsightResult.serializer(), json.encodeToString(result))
        assertEquals(result, decodedResult)
    }

    @Test
    fun coreInsightsMainSourcesStayPureJvmWithZeroForbiddenTokens() {
        val repoRoot = listOf(File("."), File(".."), File("../.."))
            .first { File(it, "settings.gradle.kts").exists() }
        val mainDir = File(repoRoot, "core/insights/src/main")
        val forbidden = listOf(
            "import android.",
            "import androidx.",
            "HealthConnectClient",
            "PERMISSION_WRITE_",
            "runBlocking",
            "java.net.HttpURLConnection",
            "okhttp3",
            "retrofit2",
            "Clock.systemDefaultZone",
            "ZoneId.systemDefault",
        )
        mainDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val text = file.readText()
                for (token in forbidden) {
                    assertFalse(
                        "Forbidden token '$token' found in ${file.name}",
                        text.contains(token),
                    )
                }
            }
    }
}
