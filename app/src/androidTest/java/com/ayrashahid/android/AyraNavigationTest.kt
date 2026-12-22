package com.ayrashahid.android

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class AyraNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesWithAyraBranding() {
        composeRule.onNodeWithText("AYRA AI", substring = true).assertExists()
    }
}
