package com.fitzy.fitpulse

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import com.fitzy.fitpulse.ui.theme.Palette
import com.fitzy.fitpulse.ui.theme.palette
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import android.os.Looper
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Robolectric does not run the androidx.startup provider that initializes WorkManager on a phone. */
class SmokeApp : FitPulseApp() {
    override fun onCreate() {
        WorkManagerTestInitHelper.initializeTestWorkManager(this)
        super.onCreate()
    }
}

/** The real activity starts and every tab composes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SmokeApp::class)
class SmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun everyTabOpensAndAThemeRepaints() {
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Skip for now").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Skip for now").performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText(Tab.MOVE.label).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Settings and Health Connect").performClick()
        compose.onNodeWithText(Palette.EMBER.label).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            palette == Palette.EMBER
        }
        compose.mainClock.autoAdvance = false
        Tab.entries.forEach {
            compose.onAllNodesWithText(it.label).onLast().performClick()
            compose.mainClock.advanceTimeBy(500)
        }
    }
}
