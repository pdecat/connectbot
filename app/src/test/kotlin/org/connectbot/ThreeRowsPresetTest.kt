/*
 * ConnectBot: simple, powerful, open-source SSH client for Android
 * Copyright 2026 Kenny Root
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.connectbot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.connectbot.data.keyboard.KeyboardDefaults
import org.connectbot.data.keyboard.KeyboardLayers
import org.connectbot.data.keyboard.KeyboardPreset
import org.connectbot.data.keyboard.KeyboardPresets
import org.connectbot.data.keyboard.repeatsOnHold
import org.connectbot.ui.components.KeyboardGrid
import org.connectbot.ui.theme.ConnectBotTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w443dp-h961dp")
class ThreeRowsPresetTest {
    @get:Rule
    val rule = createComposeRule()

    private val draft = KeyboardPresets.create(KeyboardPreset.THREE_ROWS, "Three Rows", Int::toString)

    @Test fun isListedFirstAndFitsTheWidthOnThirtyDpRows() {
        assertEquals(KeyboardPreset.THREE_ROWS, KeyboardPreset.entries.first())
        assertEquals("three_rows", draft.layout.presetKey)
        assertTrue(draft.layout.fitToWidth)
        assertEquals(30f, draft.layout.buttonHeight)
        assertTrue(draft.macros.isEmpty())
        KeyboardDefaults.validate(draft.layout, draft.items)
    }

    @Test fun keepsEveryKeyOnTheFirstLayerWithoutLayerButtons() {
        assertEquals(listOf(0), KeyboardLayers.populated(draft.items))
        assertTrue(draft.items.none { it.kind == "layer" })
    }

    @Test fun rowsKeepTheBarsKeyOrder() {
        assertEquals(
            listOf("ctrl", "shift", "alt", "escape", "tab", "home", "end", "page_up", "page_down"),
            targets(row = 0),
        )
        assertEquals((1..10).map { "f$it" } + "toggle_ime", targets(row = 1))
        assertEquals(
            listOf("arrow_up", "arrow_down", "arrow_left", "arrow_right", "backspace", "character_32", "enter"),
            targets(row = 2),
        )
        assertEquals(3, draft.items.maxOf { it.row + it.rowSpan })
    }

    @Test fun everyRowFillsTheSameGridWithoutGaps() {
        (0..2).forEach { row ->
            var column = 0
            draft.items.filter { it.row == row }.sortedBy { it.column }.forEach { item ->
                assertEquals("row $row, ${item.target}", column, item.column)
                column += item.columnSpan
            }
            assertEquals("row $row", 45, column)
        }
    }

    @Test fun backspaceRepeatsOnHoldLikeTheArrows() {
        val repeating = draft.items.filter { it.repeatsOnHold() }.map { it.target }
        assertEquals(listOf("arrow_up", "arrow_down", "arrow_left", "arrow_right", "backspace"), repeating)
    }

    @Test fun drawsThreeRowsWithinPhoneWidthsWithoutScrolling() {
        val containerWidth = mutableIntStateOf(443)
        rule.setContent {
            ConnectBotTheme {
                Box(Modifier.width(containerWidth.intValue.dp).testTag("container")) {
                    KeyboardGrid(draft.layout, draft.items, draft.macros, onPress = {}, modifier = Modifier.fillMaxWidth().testTag("grid"))
                }
            }
        }
        for (width in listOf(360, 411, 443)) {
            rule.runOnIdle { containerWidth.intValue = width }
            assertFalse(rule.onNodeWithTag("grid").fetchSemanticsNode().config.contains(SemanticsActions.ScrollBy))
            val bounds = rule.onNodeWithTag("container").fetchSemanticsNode().boundsInRoot
            val rects = draft.items.associateWith { item ->
                val node = rule.onNodeWithTag("keyboard_button_${item.id}")
                node.assertIsDisplayed()
                node.fetchSemanticsNode().boundsInRoot
            }
            assertEquals(3, rects.values.map { it.top }.distinct().size)
            rects.values.forEach { rect ->
                assertTrue(rect.left >= bounds.left && rect.right <= bounds.right)
            }
            // Each row ends flush with the right edge, so no row leaves part of the width empty.
            (0..2).forEach { row ->
                val right = rects.filterKeys { it.row == row }.values.maxOf { it.right }
                assertTrue("row $row at $width dp ends at $right of ${bounds.right}", abs(bounds.right - right) <= 1f)
            }
        }
    }

    private fun targets(row: Int) = draft.items.filter { it.row == row }.sortedBy { it.column }.map { it.target }
}
