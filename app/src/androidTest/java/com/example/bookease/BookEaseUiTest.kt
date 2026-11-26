package com.example.bookease

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.bookease.data.BookEaseRepository
import com.example.bookease.ui.navigation.BookEaseMainApp
import com.example.bookease.ui.theme.BookeaseTheme
import com.example.bookease.viewmodel.BookEaseViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookEaseUiTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testSplashScreenContentDisplayed() {
        composeTestRule.onNodeWithText("BookEase").assertIsDisplayed()
        composeTestRule.onNodeWithText("Beauty & Appointment Booking Made Effortless").assertIsDisplayed()
    }

    @Test
    fun testLoginScreenFlowAndLogin() {
        // Wait for splash auto transition or tap to splash
        composeTestRule.onNodeWithText("BookEase").performClick()

        // Verify Login Screen Header
        composeTestRule.onNodeWithText("Welcome Back! 👋").assertIsDisplayed()

        // Verify Role Switcher Segmented Buttons
        composeTestRule.onNodeWithText("Customer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Business Admin").assertIsDisplayed()

        // Fill credentials & submit
        composeTestRule.onNodeWithText("Username / Email").performTextInput("client")
        composeTestRule.onNodeWithText("Password").performTextInput("client")
        composeTestRule.onNodeWithText("Log In").performClick()

        // Verify Navigation to Customer Home Portal
        composeTestRule.onNodeWithText("Customer Portal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Available Businesses (4)").assertIsDisplayed()
    }

    @Test
    fun testCategoryFilteringOnCustomerHome() {
        // Log in first
        composeTestRule.onNodeWithText("BookEase").performClick()
        composeTestRule.onNodeWithText("Username / Email").performTextInput("client")
        composeTestRule.onNodeWithText("Password").performTextInput("client")
        composeTestRule.onNodeWithText("Log In").performClick()

        // Click Nail Tech Filter Chip
        composeTestRule.onNodeWithText("Nail Tech").performClick()
        composeTestRule.onNodeWithText("Polished & Pretty Nail Studio").assertIsDisplayed()
    }
}
