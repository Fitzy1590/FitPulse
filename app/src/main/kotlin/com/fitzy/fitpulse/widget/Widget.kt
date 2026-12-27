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
import com.fitzy.fitpulse.ui.theme.Azure
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.Ink
import com.fitzy.fitpulse.ui.theme.Obsidian
import kotlinx.coroutines.flow.first

class FitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as FitPulseApp
        val since = app.startOfToday()
        val water = app.dao.waterSince(since).first()
        val kcal = app.dao.meals().first().filter { it.atMillis >= since }.sumOf { it.calories }
        val steps = app.health.snapshot().steps
        provideContent {
            Column(
                GlanceModifier.fillMaxSize().background(Obsidian).padding(16.dp).clickable(actionStartActivity<MainActivity>()),
            ) {
                Text("$water mL water", style = TextStyle(ColorProvider(Azure), fontSize = 18.sp))
                Text("$kcal kcal eaten", style = TextStyle(ColorProvider(Emerald), fontSize = 18.sp))
                Text("${steps ?: "no data"} steps", style = TextStyle(ColorProvider(Ink), fontSize = 18.sp))
            }
        }
    }
}

class FitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FitWidget()
}

suspend fun refreshWidget(context: Context) = FitWidget().updateAll(context)
