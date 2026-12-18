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

package org.connectbot.ui.screens.console

import org.connectbot.data.EntityIds
import org.connectbot.util.HostConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class SessionSwipeNavigationTest {
    @Test
    fun sessionSwipeTarget_leftSwipe_selectsNextSession() {
        assertEquals(
            1,
            sessionSwipeTarget(
                currentIndex = 0,
                sessionCount = 3,
                dragX = -220f,
                dragY = 20f,
                viewportWidth = 1000,
                touchSlop = 20f,
            ),
        )
    }

    @Test
    fun sessionSwipeTarget_rightSwipe_selectsPreviousSession() {
        assertEquals(
            1,
            sessionSwipeTarget(
                currentIndex = 2,
                sessionCount = 3,
                dragX = 220f,
                dragY = 20f,
                viewportWidth = 1000,
                touchSlop = 20f,
            ),
        )
    }

    @Test
    fun sessionSwipeTarget_doesNotMovePastBounds() {
        assertNull(
            sessionSwipeTarget(
                currentIndex = 0,
                sessionCount = 3,
                dragX = 220f,
                dragY = 20f,
                viewportWidth = 1000,
                touchSlop = 20f,
            ),
        )

        assertNull(
            sessionSwipeTarget(
                currentIndex = 2,
                sessionCount = 3,
                dragX = -220f,
                dragY = 20f,
                viewportWidth = 1000,
                touchSlop = 20f,
            ),
        )
    }

    @Test
    fun sessionSwipeTarget_ignoresSmallOrVerticalDrags() {
        assertNull(
            sessionSwipeTarget(
                currentIndex = 1,
                sessionCount = 3,
                dragX = -100f,
                dragY = 0f,
                viewportWidth = 1000,
                touchSlop = 20f,
            ),
        )

        assertNull(
            sessionSwipeTarget(
                currentIndex = 1,
                sessionCount = 3,
                dragX = -220f,
                dragY = 180f,
                viewportWidth = 1000,
                touchSlop = 20f,
            ),
        )
    }

    @Test
    fun sessionSwipeTarget_ignoresDragsWhileSelectionActive() {
        assertNull(
            sessionSwipeTarget(
                currentIndex = 1,
                sessionCount = 3,
                dragX = -220f,
                dragY = 20f,
                viewportWidth = 1000,
                touchSlop = 20f,
                selectionActive = true,
            ),
        )
    }

    @Test
    fun directSessionSwitchTarget_withTwoSessions_selectsTheOtherOne() {
        assertEquals(1, directSessionSwitchTarget(currentIndex = 0, sessionCount = 2))
        assertEquals(0, directSessionSwitchTarget(currentIndex = 1, sessionCount = 2))
    }

    @Test
    fun directSessionSwitchTarget_otherwiseLeavesItToThePicker() {
        assertNull(directSessionSwitchTarget(currentIndex = 0, sessionCount = 1))
        assertNull(directSessionSwitchTarget(currentIndex = 0, sessionCount = 3))
        assertNull(directSessionSwitchTarget(currentIndex = 2, sessionCount = 3))
        // A stale index while the bridge list shrinks must not pick a session
        assertNull(directSessionSwitchTarget(currentIndex = 2, sessionCount = 2))
    }

    @Test
    fun shouldShowSoftwareKeyboardForSessionOpen_showsOnlyForSameBridgeOpening() {
        assertTrue(
            shouldShowSoftwareKeyboardForSessionOpen(
                previousBridgeId = UUID(0, 1),
                previousSessionOpen = false,
                currentBridgeId = UUID(0, 1),
                sessionOpen = true,
                hasHardwareKeyboard = false,
            ),
        )

        assertFalse(
            shouldShowSoftwareKeyboardForSessionOpen(
                previousBridgeId = UUID(0, 1),
                previousSessionOpen = true,
                currentBridgeId = UUID(0, 2),
                sessionOpen = true,
                hasHardwareKeyboard = false,
            ),
        )
    }

    @Test
    fun shouldShowSoftwareKeyboardForSessionOpen_ignoresHardwareKeyboard() {
        assertFalse(
            shouldShowSoftwareKeyboardForSessionOpen(
                previousBridgeId = UUID(0, 1),
                previousSessionOpen = false,
                currentBridgeId = UUID(0, 1),
                sessionOpen = true,
                hasHardwareKeyboard = true,
            ),
        )
    }

    @Test
    fun shouldPreserveSoftwareKeyboardForBridgeChange_preservesOnlyVisibleSoftKeyboard() {
        assertTrue(
            shouldPreserveSoftwareKeyboardForBridgeChange(
                previousBridgeId = UUID(0, 1),
                currentBridgeId = UUID(0, 2),
                showSoftwareKeyboard = true,
                hasHardwareKeyboard = false,
            ),
        )

        assertFalse(
            shouldPreserveSoftwareKeyboardForBridgeChange(
                previousBridgeId = UUID(0, 1),
                currentBridgeId = UUID(0, 2),
                showSoftwareKeyboard = false,
                hasHardwareKeyboard = false,
            ),
        )

        assertFalse(
            shouldPreserveSoftwareKeyboardForBridgeChange(
                previousBridgeId = UUID(0, 1),
                currentBridgeId = UUID(0, 2),
                showSoftwareKeyboard = true,
                hasHardwareKeyboard = true,
            ),
        )
    }

    @Test
    fun shouldSuppressSoftwareKeyboardOnResume_suppressesOnlyKeyboardFoldedBeforePause() {
        assertTrue(
            shouldSuppressSoftwareKeyboardOnResume(
                restoreKeyboardOnResume = false,
                keyboardVisibleBeforePause = false,
            ),
        )

        assertFalse(
            shouldSuppressSoftwareKeyboardOnResume(
                restoreKeyboardOnResume = false,
                keyboardVisibleBeforePause = true,
            ),
        )
    }

    @Test
    fun shouldSuppressSoftwareKeyboardOnResume_ignoresAConsoleThatNeverPaused() {
        // A console just opened gets a resume too, but it is not returning from anywhere
        assertFalse(
            shouldSuppressSoftwareKeyboardOnResume(
                restoreKeyboardOnResume = false,
                keyboardVisibleBeforePause = null,
            ),
        )
    }

    @Test
    fun shouldHideRestoredSoftwareKeyboard_keepsTheKeyboardOfAPromptOrDialog() {
        assertTrue(
            shouldHideRestoredSoftwareKeyboard(
                suppressRestoredIme = true,
                showSoftwareKeyboard = false,
                promptOrDialogActive = false,
            ),
        )

        // A password prompt brings the keyboard up for its own field
        assertFalse(
            shouldHideRestoredSoftwareKeyboard(
                suppressRestoredIme = true,
                showSoftwareKeyboard = false,
                promptOrDialogActive = true,
            ),
        )
    }

    @Test
    fun shouldHideRestoredSoftwareKeyboard_keepsAKeyboardTheTerminalWants() {
        assertFalse(
            shouldHideRestoredSoftwareKeyboard(
                suppressRestoredIme = true,
                showSoftwareKeyboard = true,
                promptOrDialogActive = false,
            ),
        )

        assertFalse(
            shouldHideRestoredSoftwareKeyboard(
                suppressRestoredIme = false,
                showSoftwareKeyboard = false,
                promptOrDialogActive = false,
            ),
        )
    }

    @Test
    fun softwareKeyboardAfterTerminalTap_bringsTheKeyboardUpByDefault() {
        assertTrue(
            softwareKeyboardAfterTerminalTap(
                showKeyboardOnTap = true,
                showSoftwareKeyboard = false,
            ),
        )
    }

    @Test
    fun softwareKeyboardAfterTerminalTap_keepsAFoldedKeyboardFoldedWhenDisabled() {
        assertFalse(
            softwareKeyboardAfterTerminalTap(
                showKeyboardOnTap = false,
                showSoftwareKeyboard = false,
            ),
        )

        // A keyboard already showing is not folded by the tap either
        assertTrue(
            softwareKeyboardAfterTerminalTap(
                showKeyboardOnTap = false,
                showSoftwareKeyboard = true,
            ),
        )
    }

    @Test
    fun shouldSuppressSoftwareKeyboardOnResume_neverSuppressesWhenRestoreEnabled() {
        assertFalse(
            shouldSuppressSoftwareKeyboardOnResume(
                restoreKeyboardOnResume = true,
                keyboardVisibleBeforePause = false,
            ),
        )

        assertFalse(
            shouldSuppressSoftwareKeyboardOnResume(
                restoreKeyboardOnResume = true,
                keyboardVisibleBeforePause = true,
            ),
        )
    }
}
