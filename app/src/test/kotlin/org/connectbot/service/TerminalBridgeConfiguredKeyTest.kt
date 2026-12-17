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

package org.connectbot.service

import android.app.Application
import android.os.Looper
import kotlinx.coroutines.test.StandardTestDispatcher
import org.connectbot.data.entity.Host
import org.connectbot.data.entity.Profile
import org.connectbot.di.CoroutineDispatchers
import org.connectbot.terminal.VTermKey
import org.connectbot.transport.AbsTransport
import org.connectbot.util.TerminalKeyModifiers
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.RETURNS_DEEP_STUBS
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class TerminalBridgeConfiguredKeyTest {
    private val io = StandardTestDispatcher()
    private val main = StandardTestDispatcher(io.scheduler)

    @Test
    fun shiftReachesTheBarsTabKey() {
        val bridge = connectedBridge()
        bridge.keyHandler.metaPress(TerminalKeyListener.SHIFT_ON, true)

        bridge.sendConfiguredKey("tab")
        drain()

        verify(bridge.terminalEmulator).dispatchKey(TerminalKeyModifiers.SHIFT, VTermKey.TAB)
    }

    @Test
    fun ctrlReachesTheBarsEscapeKey() {
        val bridge = connectedBridge()
        bridge.keyHandler.metaPress(TerminalKeyListener.CTRL_ON, true)

        bridge.sendConfiguredKey("escape")
        drain()

        verify(bridge.terminalEmulator).dispatchKey(TerminalKeyModifiers.CTRL, VTermKey.ESCAPE)
    }

    @Test
    fun tabWithoutModifiersStaysPlain() {
        val bridge = connectedBridge()

        bridge.sendConfiguredKey("tab")
        drain()

        verify(bridge.terminalEmulator).dispatchKey(TerminalKeyModifiers.NONE, VTermKey.TAB)
    }

    private fun drain() {
        // Configured keys hop between the IO dispatcher and main-looper fences.
        repeat(10) {
            io.scheduler.advanceUntilIdle()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun connectedBridge(): TerminalBridge {
        val manager = mock(TerminalManager::class.java, RETURNS_DEEP_STUBS)
        val profile = Profile(name = "test")
        `when`(manager.profileRepository.getByIdOrDefaultBlocking(null)).thenReturn(profile)
        `when`(manager.colorRepository.getColorsForSchemeBlocking(profile.colorSchemeId)).thenReturn(IntArray(256))
        `when`(manager.colorRepository.getDefaultColorsForSchemeBlocking(profile.colorSchemeId)).thenReturn(intArrayOf(7, 0))
        val host = Host(nickname = "test", isTemporary = true, profileId = null)
        // Avoid loading the native terminal renderer on the JVM.
        val bridge = mockConstruction(Class.forName("org.connectbot.terminal.TerminalEmulatorImpl")).use {
            TerminalBridge(manager, host, CoroutineDispatchers(io, io, main))
        }
        val transport = mock(AbsTransport::class.java)
        `when`(transport.isConnected()).thenReturn(true)
        bridge.transport = transport
        return bridge
    }
}
