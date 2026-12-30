package com.fitzy.fitpulse.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.fitzy.fitpulse.FitPulseApp
import com.fitzy.fitpulse.MainActivity
import com.fitzy.fitpulse.ui.theme.Palette
import com.fitzy.fitpulse.core.database.WaterEntity
import com.fitzy.fitpulse.Tab
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.Button
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.fitzy.fitpulse.core.prefs.Settings

class FitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as FitPulseApp
        provideContent {
            // Collected inside the content: a live widget session recomposes without calling provideGlance again.
            val since = app.startOfToday()
            val water by remember { app.dao.waterSince(since) }.collectAsState(0)
            val meals by remember { app.dao.meals() }.collectAsState(emptyList())
            val settings by remember { app.prefs.settings }.collectAsState(Settings())
            var steps by remember { mutableStateOf<Long?>(null) }
            LaunchedEffect(water, meals) { steps = app.health.snapshot().steps }
            val colors = Palette.of(settings.theme)
            val kcal = meals.filter { it.atMillis >= since }.sumOf { it.calories }
            Column(
                GlanceModifier.fillMaxSize().background(colors.background).padding(16.dp).clickable(actionStartActivity<MainActivity>()),
            ) {
                Text("$water mL water", style = TextStyle(ColorProvider(colors.water), fontSize = 18.sp))
                Text("$kcal kcal eaten", style = TextStyle(ColorProvider(colors.accent), fontSize = 18.sp))
                Text("${steps ?: "no data"} steps", style = TextStyle(ColorProvider(colors.ink), fontSize = 18.sp))
                Row(GlanceModifier.padding(top = 8.dp)) {
                    Button("+250 mL", actionRunCallback<AddWater>())
                    Spacer(GlanceModifier.width(8.dp))
                    Button("Add meal", actionStartActivity<MainActivity>(actionParametersOf(tabKey to Tab.FOOD.name)))
                }
            }
        }
    }
}

/** The parameter name becomes the intent extra MainActivity reads. */
private val tabKey = ActionParameters.Key<String>(MainActivity.EXTRA_TAB)

class AddWater : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as FitPulseApp
        app.dao.addWater(WaterEntity(ml = 250, atMillis = System.currentTimeMillis()))
        refreshWidget(app)
    }
}

class FitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FitWidget()
}

suspend fun refreshWidget(context: Context) = FitWidget().updateAll(context)
