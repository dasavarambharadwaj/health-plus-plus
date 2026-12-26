package io.github.dasavarambharadwaj.healthplusplus.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.dasavarambharadwaj.healthplusplus.HealthPlusPlusApp
import io.github.dasavarambharadwaj.healthplusplus.MainActivity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLinks
import kotlinx.coroutines.flow.first

private val SIZE_2X2 = DpSize(120.dp, 110.dp)
private val SIZE_4X2 = DpSize(250.dp, 110.dp)
private val SIZE_4X3 = DpSize(250.dp, 180.dp)

private val WidgetSurface = ColorProvider(Color(0xFF14181D))
private val WidgetTealBg = ColorProvider(Color(0xFF0A3A36))
private val WidgetPurpleBg = ColorProvider(Color(0xFF281B45))
private val WidgetInk = ColorProvider(Color(0xFFF1F3F4))
private val WidgetMuted = ColorProvider(Color(0xFF9AA2AD))
private val WidgetTealAccent = ColorProvider(Color(0xFF48E0CF))
private val WidgetPurpleAccent = ColorProvider(Color(0xFFC29DFF))

/**
 * Tap-to-refresh action that enqueues `WorkManager` delta sync (`INV-1`, zero inline HC calls).
 */
class RefreshWidgetsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val app = context.applicationContext as? HealthPlusPlusApp ?: return
        app.container.syncTrigger.requestSync(SyncReason.MANUAL_REFRESH)
    }
}

private fun openDeepLinkIntent(context: Context, uriString: String): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(uriString), context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

private suspend fun loadSnapshot(context: Context): GlanceDashboardSnapshot {
    val app = context.applicationContext as? HealthPlusPlusApp ?: return GlanceDashboardSnapshot()
    val container = app.container
    container.ensureDatabasesInitialized()
    return GlanceSnapshotCoordinator(
        healthCacheRepository = container.healthCacheRepository,
        permissionStateRepository = container.permissionStateRepository,
    ).readSnapshot()
}

suspend fun updateAllHealthWidgets(context: Context) {
    runCatching { ActivityGoalWidget().updateAll(context) }
    runCatching { SleepRecoveryWidget().updateAll(context) }
    runCatching { WorkoutsTrackWidget().updateAll(context) }
}

/**
 * `E04` — Responsive Activity & Daily Goal Glance Widget (`V1` M3E Focus Tiles).
 */
class ActivityGoalWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SIZE_2X2, SIZE_4X2, SIZE_4X3))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadSnapshot(context)
        provideContent {
            GlanceTheme {
                ActivityWidgetContent(context, snap)
            }
        }
    }
}

@Composable
private fun ActivityWidgetContent(context: Context, snap: GlanceDashboardSnapshot) {
    val size = LocalSize.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetTealBg)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openDeepLinkIntent(context, HealthDeepLinks.TODAY_TRACK_URI)))
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = "STEPS · ACTIVITY",
                style = TextStyle(color = WidgetTealAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = "↻",
                style = TextStyle(color = WidgetTealAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.clickable(actionRunCallback<RefreshWidgetsAction>()),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = snap.stepsText,
            style = TextStyle(color = WidgetInk, fontSize = 24.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = "WHO MVPA: ${snap.mvpaText}",
            style = TextStyle(color = WidgetMuted, fontSize = 11.sp),
        )
        if (size.width >= SIZE_4X2.width) {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = "Active burn: ${snap.activeKcalText} · Ding 5k–7k ref",
                style = TextStyle(color = WidgetTealAccent, fontSize = 10.sp),
            )
        }
    }
}

class ActivityGoalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ActivityGoalWidget()
}

/**
 * `E05` — Responsive Sleep & Recovery Glance Widget (`V1`, unweighted count, zero vendor scores).
 */
class SleepRecoveryWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SIZE_2X2, SIZE_4X2, SIZE_4X3))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadSnapshot(context)
        provideContent {
            GlanceTheme {
                SleepRecoveryWidgetContent(context, snap)
            }
        }
    }
}

@Composable
private fun SleepRecoveryWidgetContent(context: Context, snap: GlanceDashboardSnapshot) {
    val size = LocalSize.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetPurpleBg)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openDeepLinkIntent(context, HealthDeepLinks.TODAY_TRACK_URI)))
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = "SLEEP & RECOVERY",
                style = TextStyle(color = WidgetPurpleAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = "↻",
                style = TextStyle(color = WidgetPurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.clickable(actionRunCallback<RefreshWidgetsAction>()),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = snap.sleepDurationText,
            style = TextStyle(color = WidgetInk, fontSize = 22.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = "${snap.sleepEffText} · ${snap.recoveryCountText}",
            style = TextStyle(color = WidgetMuted, fontSize = 11.sp),
        )
        if (size.width >= SIZE_4X2.width) {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = "HRV ${snap.hrvText} · RHR ${snap.rhrText} · No Score",
                style = TextStyle(color = WidgetPurpleAccent, fontSize = 10.sp),
            )
        }
    }
}

class SleepRecoveryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SleepRecoveryWidget()
}

/**
 * `E06` — Responsive Workouts & Today's Track Glance Widget (`V1`, deep-links into E03/E08).
 */
class WorkoutsTrackWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SIZE_2X2, SIZE_4X2, SIZE_4X3))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadSnapshot(context)
        provideContent {
            GlanceTheme {
                WorkoutsTrackWidgetContent(context, snap)
            }
        }
    }
}

@Composable
private fun WorkoutsTrackWidgetContent(context: Context, snap: GlanceDashboardSnapshot) {
    val size = LocalSize.current
    val deepLink = snap.latestWorkoutId?.let { HealthDeepLinks.workoutDetailUri(it) } ?: HealthDeepLinks.TODAY_TRACK_URI
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetSurface)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openDeepLinkIntent(context, deepLink)))
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.Top,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = "TODAY'S TRACK",
                style = TextStyle(color = WidgetTealAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = "↻",
                style = TextStyle(color = WidgetTealAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.clickable(actionRunCallback<RefreshWidgetsAction>()),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = snap.latestWorkoutTitle,
            style = TextStyle(color = WidgetInk, fontSize = 15.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = snap.latestWorkoutSubtitle,
            style = TextStyle(color = WidgetMuted, fontSize = 11.sp),
        )
        if (size.height >= SIZE_4X3.height && snap.trackLines.isNotEmpty()) {
            Spacer(GlanceModifier.height(6.dp))
            snap.trackLines.forEach { line ->
                Text(
                    text = line,
                    style = TextStyle(color = WidgetInk, fontSize = 10.5.sp),
                )
            }
        }
        snap.nextPlannedLabel?.let { planned ->
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = "Planned · $planned",
                style = TextStyle(color = WidgetMuted, fontSize = 10.sp),
            )
        }
    }
}

class WorkoutsTrackWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WorkoutsTrackWidget()
}
