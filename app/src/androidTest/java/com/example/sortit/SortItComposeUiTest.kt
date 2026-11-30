package com.example.sortit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SortItComposeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreen_displaysPrimaryActionsAndTip() {
        composeRule.onNodeWithText("What are you throwing away?").assertIsDisplayed()
        composeRule.onNodeWithText("Scan an item").assertIsDisplayed()
        composeRule.onNodeWithText("TODAY'S TIP").assertIsDisplayed()
    }

    @Test
    fun learnTab_displaysPopularQuestion() {
        composeRule.onNodeWithText("Learn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Can I recycle this cup?")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Can I recycle this cup?").assertIsDisplayed()
    }

    @Test
    fun scanSampleLowConfidenceItem_showsNotSurePromptOnResultScreen() {
        composeRule.onNodeWithText("Scan").performClick()
        composeRule.onNodeWithText("Disposable coffee cup").performClick()
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithText("I'm not sure")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("I'm not sure").assertIsDisplayed()
    }
}
