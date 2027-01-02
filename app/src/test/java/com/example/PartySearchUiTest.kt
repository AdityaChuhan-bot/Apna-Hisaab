package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.local.ThemeMode
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.PartyType
import com.example.ui.screens.CustomersScreen
import com.example.ui.theme.KhataProTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class PartySearchUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchableAccountsRecoverFromEmptySearchAndArchive() {
        composeRule.setContent {
            KhataProTheme(themeMode = ThemeMode.LIGHT) {
                CustomersScreen(
                    activeParties = listOf(
                        PartyWithSummary(
                            party = PartyEntity(id = 1L, name = "Sharma Store"),
                            totalGivenPaise = 1000L,
                            totalReceivedPaise = 0L,
                            transactionCount = 1,
                            lastTransactionTimestamp = null
                        )
                    ),
                    archivedParties = emptyList(),
                    onOpenParty = {},
                    onSaveParty = { _, _, _ -> },
                    fixedPartyType = PartyType.CUSTOMER
                )
            }
        }

        composeRule.onNodeWithTag("party_row_1").assertIsDisplayed()
        composeRule.onNodeWithTag("party_search_input").performTextInput("No such account")
        composeRule.onNodeWithText("No matching accounts").assertIsDisplayed()
        composeRule.onNodeWithText("Clear Search").performScrollTo().performClick()
        composeRule.onNodeWithTag("party_row_1").assertIsDisplayed()

        composeRule.onNodeWithText("Archived").performScrollTo().performClick()
        composeRule.onNodeWithText("No archived accounts").assertIsDisplayed()
        composeRule.onNodeWithText("Show Active Accounts").performScrollTo().performClick()
        composeRule.onNodeWithTag("party_row_1").assertIsDisplayed()
    }
}
