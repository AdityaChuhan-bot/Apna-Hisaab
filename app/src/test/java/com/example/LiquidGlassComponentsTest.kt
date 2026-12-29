package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.example.data.local.AnimationPreferences
import com.example.data.local.AnimationSpeed
import com.example.data.local.AnimationStyle
import com.example.data.local.ThemeMode
import com.example.ui.components.glass.GlassBadge
import com.example.ui.components.glass.GlassBottomNavigation
import com.example.ui.components.glass.GlassBottomSheet
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassDropdownMenu
import com.example.ui.components.glass.GlassDropdownMenuItem
import com.example.ui.components.glass.GlassFAB
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassNavItem
import com.example.ui.components.glass.GlassSearchBar
import com.example.ui.components.glass.GlassSlider
import com.example.ui.components.glass.GlassSurfaceTier
import com.example.ui.components.glass.GlassSwitch
import com.example.ui.components.glass.GlassTabBar
import com.example.ui.components.glass.GlassTabItem
import com.example.ui.components.glass.GlassToolbar
import com.example.ui.theme.KhataProTheme
import com.example.ui.theme.LocalAnimationPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiquidGlassComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `glass core controls, navigation, tab bar, slider, search, and badge behave interactively`() {
        var buttonClicked = false
        var iconClicked = false
        var fabClicked = false
        var backClicked = false
        var switchChecked by mutableStateOf(false)
        var searchQuery by mutableStateOf("")
        var sliderVal by mutableFloatStateOf(0.25f)
        var selectedTab by mutableIntStateOf(0)
        var selectedNav by mutableStateOf("home")

        val navItems = listOf(
            GlassNavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home, "test_nav_home"),
            GlassNavItem("settings", "More", Icons.Filled.Settings, Icons.Outlined.Settings, "test_nav_more", badgeCount = 1)
        )
        val tabItems = listOf(
            GlassTabItem("You Gave", testTag = "tab_gave"),
            GlassTabItem("You Got", testTag = "tab_got")
        )

        composeTestRule.setContent {
            KhataProTheme(themeMode = ThemeMode.LIGHT) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    GlassToolbar(
                        title = "Apna Hisaab",
                        subtitle = "Liquid Glass",
                        onBack = { backClicked = true },
                        backTestTag = "test_toolbar_back"
                    )
                    GlassCard(
                        tier = GlassSurfaceTier.FROSTED,
                        enableBoundedBlur = true,
                        modifier = Modifier.testTag("test_glass_card")
                    ) {
                        GlassBadge(
                            text = "Receivable",
                            color = Color(0xFF0D8A62),
                            containerColor = Color(0x1F0D8A62)
                        )
                        GlassButton(
                            onClick = { buttonClicked = true },
                            variant = GlassButtonVariant.PRIMARY,
                            modifier = Modifier.testTag("test_glass_button")
                        ) {
                            Text("Save Entry")
                        }
                        GlassIconButton(
                            onClick = { iconClicked = true },
                            icon = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            modifier = Modifier.testTag("test_glass_icon_button")
                        )
                        GlassSwitch(
                            checked = switchChecked,
                            onCheckedChange = { switchChecked = it },
                            modifier = Modifier.testTag("test_glass_switch")
                        )
                        GlassSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Search parties",
                            modifier = Modifier.testTag("test_glass_search")
                        )
                        GlassSlider(
                            value = sliderVal,
                            onValueChange = { sliderVal = it },
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("test_glass_slider")
                        )
                        GlassTabBar(
                            tabs = tabItems,
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it }
                        )
                        GlassFAB(
                            onClick = { fabClicked = true },
                            icon = Icons.Filled.Add,
                            contentDescription = "Add Entry",
                            text = "Add Entry",
                            modifier = Modifier.testTag("test_glass_fab")
                        )
                    }
                    GlassBottomNavigation(
                        items = navItems,
                        selectedRoute = selectedNav,
                        onSelect = { selectedNav = it.route }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("test_glass_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Receivable").assertIsDisplayed()

        composeTestRule.onNodeWithTag("test_toolbar_back").performScrollTo().performClick()
        assertTrue(backClicked)

        composeTestRule.onNodeWithTag("test_glass_button").performScrollTo().performClick()
        assertTrue(buttonClicked)

        composeTestRule.onNodeWithTag("test_glass_icon_button").performScrollTo().performClick()
        assertTrue(iconClicked)

        composeTestRule.onNodeWithTag("test_glass_fab").performScrollTo().performClick()
        assertTrue(fabClicked)

        composeTestRule.onNodeWithTag("test_glass_switch").performScrollTo().assertIsOff().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("test_glass_switch").assertIsOn()
        assertTrue(switchChecked)

        composeTestRule.onNodeWithTag("test_glass_search").performScrollTo().performTextInput("Ramesh")
        composeTestRule.waitForIdle()
        assertEquals("Ramesh", searchQuery)

        composeTestRule.onNodeWithTag("test_glass_slider").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) {
            it(0.75f)
        }
        composeTestRule.waitForIdle()
        assertEquals(0.75f, sliderVal, 0.01f)

        composeTestRule.onNodeWithTag("tab_gave").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("tab_got").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, selectedTab)
        composeTestRule.onNodeWithTag("tab_got").assertIsSelected()

        composeTestRule.onNodeWithTag("test_nav_home").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("test_nav_more").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("settings", selectedNav)
        composeTestRule.onNodeWithTag("test_nav_more").assertIsSelected()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun `glass dialog, bottom sheet, and dropdown menu render and respond to actions`() {
        var showDialog by mutableStateOf(true)
        var showSheet by mutableStateOf(false)
        var showDropdown by mutableStateOf(true)
        var dropdownActionClicked = false
        var confirmedDialog = false

        composeTestRule.setContent {
            KhataProTheme(themeMode = ThemeMode.DARK) {
                Column {
                    GlassDropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false }
                    ) {
                        GlassDropdownMenuItem(
                            text = { Text("Export Ledger") },
                            onClick = {
                                dropdownActionClicked = true
                                showDropdown = false
                            }
                        )
                    }

                    if (showDialog) {
                        GlassDialog(
                            onDismissRequest = { showDialog = false },
                            title = { Text("Confirm Settlement") },
                            text = { Text("Mark this account as settled?") },
                            confirmButton = {
                                GlassButton(
                                    onClick = {
                                        confirmedDialog = true
                                        showDialog = false
                                        showSheet = true
                                    },
                                    modifier = Modifier.testTag("dialog_confirm_btn")
                                ) {
                                    Text("Confirm")
                                }
                            }
                        )
                    }

                    if (showSheet) {
                        GlassBottomSheet(onDismissRequest = { showSheet = false }) {
                            Text(
                                text = "Liquid Glass Entry Sheet",
                                modifier = Modifier
                                    .padding(16.dp)
                                    .testTag("sheet_title")
                            )
                        }
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Export Ledger").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(dropdownActionClicked)
        composeTestRule.onAllNodesWithText("Export Ledger").assertCountEquals(0)

        composeTestRule.onNodeWithText("Confirm Settlement").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialog_confirm_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(confirmedDialog)
        composeTestRule.onNodeWithTag("sheet_title").assertIsDisplayed()
    }

    @Test
    fun `glass components respect disabled state and reduce motion without crashing`() {
        val reduceMotionPrefs = AnimationPreferences(
            animationsEnabled = false,
            style = AnimationStyle.FADE,
            speed = AnimationSpeed.FAST,
            reduceMotion = true
        )
        var disabledClicked = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAnimationPreferences provides reduceMotionPrefs) {
                KhataProTheme(themeMode = ThemeMode.DARK) {
                    Column {
                        GlassButton(
                            onClick = { disabledClicked = true },
                            enabled = false,
                            modifier = Modifier.testTag("disabled_glass_btn")
                        ) {
                            Text("Disabled")
                        }
                        GlassTabBar(
                            tabs = listOf(
                                GlassTabItem("Slow", testTag = "tab_slow"),
                                GlassTabItem("Fast", testTag = "tab_fast")
                            ),
                            selectedIndex = 0,
                            onSelect = {},
                            enabled = false
                        )
                        GlassSwitch(
                            checked = true,
                            onCheckedChange = {},
                            enabled = false,
                            modifier = Modifier.testTag("disabled_glass_switch")
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("disabled_glass_btn").assertIsNotEnabled().performClick()
        composeTestRule.onNodeWithTag("tab_fast").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("disabled_glass_switch").assertIsNotEnabled().assertIsOn()
        assertEquals(false, disabledClicked)
    }

    @Test
    fun `optical liquid glass slider switch tabbar and bottom nav support drag to slide`() {
        var sliderVal by mutableFloatStateOf(0f)
        var steppedVal by mutableFloatStateOf(0f)
        var switchChecked by mutableStateOf(false)
        var selectedTab by mutableIntStateOf(0)
        var selectedNav by mutableStateOf("home")

        val navItems = listOf(
            GlassNavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home, "drag_nav_home"),
            GlassNavItem("settings", "More", Icons.Filled.Settings, Icons.Outlined.Settings, "drag_nav_more")
        )
        val tabItems = listOf(
            GlassTabItem("First", testTag = "drag_tab_0"),
            GlassTabItem("Second", testTag = "drag_tab_1")
        )

        composeTestRule.setContent {
            KhataProTheme(themeMode = ThemeMode.LIGHT) {
                Column(modifier = Modifier.padding(16.dp)) {
                    GlassSlider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("drag_slider")
                    )
                    GlassSlider(
                        value = steppedVal,
                        onValueChange = { steppedVal = it },
                        valueRange = 0f..4f,
                        steps = 3,
                        modifier = Modifier.testTag("drag_stepped_slider")
                    )
                    GlassSwitch(
                        checked = switchChecked,
                        onCheckedChange = { switchChecked = it },
                        modifier = Modifier.testTag("drag_switch")
                    )
                    GlassTabBar(
                        tabs = tabItems,
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        modifier = Modifier.testTag("drag_tab_bar")
                    )
                    GlassBottomNavigation(
                        items = navItems,
                        selectedRoute = selectedNav,
                        onSelect = { selectedNav = it.route },
                        modifier = Modifier.testTag("drag_bottom_nav")
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Drag continuous slider right -> value increases substantially
        composeTestRule.onNodeWithTag("drag_slider").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertTrue("Expected sliderVal > 0.5 after swipeRight, got $sliderVal", sliderVal > 0.5f)

        // Drag stepped slider right -> snaps to discrete step near max
        composeTestRule.onNodeWithTag("drag_stepped_slider").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertTrue("Expected steppedVal >= 2f after swipeRight, got $steppedVal", steppedVal >= 2f)

        // Drag switch right -> ON, drag left -> OFF
        composeTestRule.onNodeWithTag("drag_switch").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertTrue("Expected switchChecked true after swipeRight", switchChecked)
        composeTestRule.onNodeWithTag("drag_switch").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        assertEquals(false, switchChecked)

        // Drag tab bar right -> index 1 (step clock explicitly to avoid Robolectric auto-advance spin on snap->spring switch)
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.onNodeWithTag("drag_tab_bar").performTouchInput { swipeRight() }
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeBy(600L)
            composeTestRule.waitForIdle()
            assertEquals(1, selectedTab)

            // Drag bottom nav right -> "settings"
            composeTestRule.onNodeWithTag("drag_bottom_nav").performTouchInput { swipeRight() }
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeBy(600L)
            composeTestRule.waitForIdle()
            assertEquals("settings", selectedNav)
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }
}
