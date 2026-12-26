package io.github.dasavarambharadwaj.healthplusplus.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.dasavarambharadwaj.healthplusplus.HealthPlusPlusApp
import io.github.dasavarambharadwaj.healthplusplus.MainActivity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeMode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLinks
import kotlinx.coroutines.flow.first

/**
 * Tap-to-refresh action that requests a WorkManager delta sync and refreshes all widgets
 * directly from the local cache (`INV-1`).
 */
class RefreshWidgetsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val app = context.applicationContext as? HealthPlusPlusApp ?: return
        app.container.syncTrigger.requestSync(SyncReason.MANUAL_REFRESH)
        updateAllHealthWidgets(context)
    }
}

private fun openAppIntent(context: Context): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(HealthDeepLinks.TODAY_TRACK_URI), context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

private suspend fun loadTilesAndThemeForWidget(
    context: Context,
    glanceId: GlanceId,
    slotCount: Int,
): Pair<List<WidgetMetricTile>, Boolean> {
    val manager = GlanceAppWidgetManager(context)
    val appWidgetId = runCatching { manager.getAppWidgetId(glanceId) }.getOrDefault(-1)
    val selectedKeys = if (appWidgetId != -1) {
        WidgetMetricPrefs.getSelectedKeys(context, appWidgetId, slotCount)
    } else {
        WidgetMetricPrefs.defaultsForCount(slotCount)
    }

    val app = context.applicationContext as? HealthPlusPlusApp ?: return selectedKeys.map { key ->
        WidgetMetricTile(key, key, "—", "No data")
    } to false
    val container = app.container
    container.ensureDatabasesInitialized()
    val isAmoled = runCatching {
        container.appStateRepository.observeThemePreference().first().mode == StoredThemeMode.AMOLED
    }.getOrDefault(false)
    val tiles = GlanceSnapshotCoordinator(
        healthCacheRepository = container.healthCacheRepository,
        permissionStateRepository = container.permissionStateRepository,
        appStateRepository = container.appStateRepository,
    ).loadTiles(selectedKeys)
    return tiles to isAmoled
}

suspend fun updateAllHealthWidgets(context: Context) {
    runCatching { MetricWidget1().updateAll(context) }
    runCatching { MetricWidget2().updateAll(context) }
    runCatching { MetricWidget3().updateAll(context) }
    runCatching { MetricWidget4().updateAll(context) }
    runCatching { MetricWidget6().updateAll(context) }
    runCatching { MetricWidget8().updateAll(context) }
    runCatching { MetricWidget10().updateAll(context) }
}

/**
 * Shared base for all 7 configurable metric widgets (`1, 2, 3, 4, 6, 8, 10` slots).
 * Uses `SizeMode.Exact` + [WidgetBitmapRenderer] so every widget renders pixel-perfect,
 * colorful, size-adaptive cards with progress bars, score rings, strain meters, and waves.
 */
abstract class BaseConfigurableMetricWidget(
    val slotCount: Int,
    private val columns: Int,
    private val defaultWidthDp: Float,
    private val defaultHeightDp: Float,
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (tiles, isAmoled) = loadTilesAndThemeForWidget(context, id, slotCount)
        provideContent {
            GlanceTheme {
                BitmapWidgetContent(
                    context = context,
                    tiles = tiles,
                    columns = columns,
                    defaultWidthDp = defaultWidthDp,
                    defaultHeightDp = defaultHeightDp,
                    isAmoled = isAmoled,
                )
            }
        }
    }
}

/**
 * Shared receiver base that also cleans up saved metric preferences when a widget is deleted.
 */
abstract class BaseConfigurableMetricWidgetReceiver(
    val slotCount: Int,
) : GlanceAppWidgetReceiver() {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetMetricPrefs.removeWidget(context, it) }
    }
}

class MetricWidget1 : BaseConfigurableMetricWidget(slotCount = 1, columns = 1, defaultWidthDp = 160f, defaultHeightDp = 96f)
class MetricWidget1Receiver : BaseConfigurableMetricWidgetReceiver(slotCount = 1) {
    override val glanceAppWidget: GlanceAppWidget = MetricWidget1()
}

class MetricWidget2 : BaseConfigurableMetricWidget(slotCount = 2, columns = 2, defaultWidthDp = 240f, defaultHeightDp = 120f)
class MetricWidget2Receiver : BaseConfigurableMetricWidgetReceiver(slotCount = 2) {
    override val glanceAppWidget: GlanceAppWidget = MetricWidget2()
}

class MetricWidget3 : BaseConfigurableMetricWidget(slotCount = 3, columns = 3, defaultWidthDp = 340f, defaultHeightDp = 100f)
class MetricWidget3Receiver : BaseConfigurableMetricWidgetReceiver(slotCount = 3) {
    override val glanceAppWidget: GlanceAppWidget = MetricWidget3()
}

class MetricWidget4 : BaseConfigurableMetricWidget(slotCount = 4, columns = 2, defaultWidthDp = 340f, defaultHeightDp = 190f)
class MetricWidget4Receiver : BaseConfigurableMetricWidgetReceiver(slotCount = 4) {
    override val glanceAppWidget: GlanceAppWidget = MetricWidget4()
}

class MetricWidget6 : BaseConfigurableMetricWidget(slotCount = 6, columns = 2, defaultWidthDp = 340f, defaultHeightDp = 270f)
class MetricWidget6Receiver : BaseConfigurableMetricWidgetReceiver(slotCount = 6) {
    override val glanceAppWidget: GlanceAppWidget = MetricWidget6()
}

class MetricWidget8 : BaseConfigurableMetricWidget(slotCount = 8, columns = 2, defaultWidthDp = 340f, defaultHeightDp = 350f)
class MetricWidget8Receiver : BaseConfigurableMetricWidgetReceiver(slotCount = 8) {
    override val glanceAppWidget: GlanceAppWidget = MetricWidget8()
}

class MetricWidget10 : BaseConfigurableMetricWidget(slotCount = 10, columns = 2, defaultWidthDp = 340f, defaultHeightDp = 430f)
class MetricWidget10Receiver : BaseConfigurableMetricWidgetReceiver(slotCount = 10) {
    override val glanceAppWidget: GlanceAppWidget = MetricWidget10()
}

@Composable
private fun BitmapWidgetContent(
    context: Context,
    tiles: List<WidgetMetricTile>,
    columns: Int,
    defaultWidthDp: Float,
    defaultHeightDp: Float,
    isAmoled: Boolean,
) {
    val size = LocalSize.current
    val widthDp = size.width.value.takeIf { it > 40f } ?: defaultWidthDp
    val heightDp = size.height.value.takeIf { it > 40f } ?: defaultHeightDp

    val bitmap = WidgetBitmapRenderer.renderWidgetBitmap(
        context = context,
        tiles = tiles,
        widthDp = widthDp,
        heightDp = heightDp,
        columns = columns,
        isAmoled = isAmoled,
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .clickable(actionStartActivity(openAppIntent(context))),
        contentAlignment = Alignment.TopEnd,
    ) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = "health ++ metrics",
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize(),
        )
        // Subtle top-right refresh hotspot
        Box(
            modifier = GlanceModifier
                .size(34.dp)
                .padding(top = 6.dp, end = 8.dp)
                .clickable(actionRunCallback<RefreshWidgetsAction>()),
            contentAlignment = Alignment.TopEnd,
        ) {
            Text(
                text = "↻",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}
