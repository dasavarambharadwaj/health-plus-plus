package io.github.dasavarambharadwaj.healthplusplus.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import io.github.dasavarambharadwaj.healthplusplus.designsystem.theme.HealthPlusPlusTheme
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricDefinition
import kotlinx.coroutines.launch

/**
 * Configuration activity launched when placing ANY health ++ widget or when long-pressing
 * the widget → **Settings / Configure** (`android:widgetFeatures="reconfigurable"`).
 * Lets the user pick up to `slotCount` metrics (`1, 2, 3, 4, 6, 8, or 10`) from the entire
 * catalog in exact display order.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Default to CANCELED in case the user backs out.
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val slotCount = resolveSlotCountForWidget(appWidgetId)
        val initialSelected = WidgetMetricPrefs.getSelectedKeys(this, appWidgetId, slotCount)

        setContent {
            HealthPlusPlusTheme {
                WidgetConfigScreen(
                    slotCount = slotCount,
                    initialSelectedKeys = initialSelected,
                    onCancel = { finish() },
                    onSave = { chosenKeys ->
                        WidgetMetricPrefs.saveSelectedKeys(this, appWidgetId, chosenKeys)
                        lifecycleScope.launch {
                            updateAllHealthWidgets(this@WidgetConfigActivity)
                            val resultValue = Intent().putExtra(
                                AppWidgetManager.EXTRA_APPWIDGET_ID,
                                appWidgetId,
                            )
                            setResult(Activity.RESULT_OK, resultValue)
                            finish()
                        }
                    },
                )
            }
        }
    }

    private fun resolveSlotCountForWidget(widgetId: Int): Int {
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId) ?: return 4
        val className = info.provider.className
        return when {
            className.endsWith("MetricWidget1Receiver") -> 1
            className.endsWith("MetricWidget2Receiver") -> 2
            className.endsWith("MetricWidget3Receiver") -> 3
            className.endsWith("MetricWidget4Receiver") -> 4
            className.endsWith("MetricWidget6Receiver") -> 6
            className.endsWith("MetricWidget8Receiver") -> 8
            className.endsWith("MetricWidget10Receiver") -> 10
            else -> 4
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    slotCount: Int,
    initialSelectedKeys: List<String>,
    onCancel: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val selected = remember {
        mutableStateListOf<String>().apply { addAll(initialSelectedKeys) }
    }

    val activityKeys = remember {
        setOf(
            TodayMetricCatalog.KEY_STEPS,
            TodayMetricCatalog.KEY_DISTANCE,
            TodayMetricCatalog.KEY_ACTIVE_BURN,
            TodayMetricCatalog.KEY_TOTAL_BURN,
            TodayMetricCatalog.KEY_INTENSITY,
            TodayMetricCatalog.KEY_FLOORS,
            TodayMetricCatalog.KEY_CARDIO_LOAD,
        )
    }
    val sleepRecoveryKeys = remember {
        setOf(
            TodayMetricCatalog.KEY_SLEEP,
            TodayMetricCatalog.KEY_SLEEP_SCORE,
            TodayMetricCatalog.KEY_READINESS,
            TodayMetricCatalog.KEY_BIO_AGE,
        )
    }
    val heartVitalsKeys = remember {
        setOf(
            TodayMetricCatalog.KEY_HEART_RATE,
            TodayMetricCatalog.KEY_RESTING_HR,
            TodayMetricCatalog.KEY_HRV,
            TodayMetricCatalog.KEY_SPO2,
            TodayMetricCatalog.KEY_SKIN_TEMP,
        )
    }
    val allDefs = TodayMetricCatalog.allDefinitions
    val sections = remember(allDefs) {
        listOf(
            "Activity" to allDefs.filter { it.key in activityKeys },
            "Sleep & Recovery" to allDefs.filter { it.key in sleepRecoveryKeys },
            "Heart & Vitals" to allDefs.filter { it.key in heartVitalsKeys },
            "Body & More" to allDefs.filterNot {
                it.key in activityKeys || it.key in sleepRecoveryKeys || it.key in heartVitalsKeys
            },
        ).filter { it.second.isNotEmpty() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${selected.size} / $slotCount selected",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onSave(selected.toList()) },
                        enabled = selected.isNotEmpty(),
                    ) {
                        Text("Save widget")
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Widget metrics ($slotCount)",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .clickable(role = Role.Button, onClick = onCancel)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Text(
                        text = "Choose up to $slotCount metrics in the order you want them shown on your home screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            sections.forEach { (title, defs) ->
                item(key = "section_$title") {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
                item(key = "grid_$title") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        defs.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { def ->
                                    val orderIndex = selected.indexOf(def.key)
                                    val isSelected = orderIndex >= 0
                                    ConfigMetricTile(
                                        definition = def,
                                        orderNumber = if (isSelected) orderIndex + 1 else null,
                                        onClick = {
                                            if (isSelected) {
                                                selected.remove(def.key)
                                            } else if (selected.size < slotCount) {
                                                selected.add(def.key)
                                            } else if (slotCount == 1) {
                                                selected.clear()
                                                selected.add(def.key)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigMetricTile(
    definition: TodayMetricDefinition,
    orderNumber: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSelected = orderNumber != null
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Checkbox, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = definition.label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                ),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = orderNumber?.toString() ?: "+",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
