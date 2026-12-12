package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("GoldyLive", appName)
  }

  @Test
  fun `main activity launches and navigates across all tabs`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("GoldyLive").assertExists()

    composeTestRule.onNodeWithTag("nav_tab_charts").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Price history charts").assertExists()

    composeTestRule.onNodeWithTag("nav_tab_alerts").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Price alerts & monitor").assertExists()
  }
}
