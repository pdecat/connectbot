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

package org.connectbot.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.KeyboardTab
import org.connectbot.data.keyboard.KeyboardItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class KeyFaceIconTest {
    private val layoutId = UUID.randomUUID()

    private fun key(target: String, kind: String = "key", macroId: UUID? = null) = KeyboardItem(layoutId = layoutId, kind = kind, target = target, macroId = macroId)

    @Test fun backspaceEnterAndTabDrawIcons() {
        assertEquals(Icons.AutoMirrored.Filled.Backspace, keyFaceIcon(key("backspace")))
        assertEquals(Icons.AutoMirrored.Filled.KeyboardReturn, keyFaceIcon(key("enter")))
        assertEquals(Icons.AutoMirrored.Filled.KeyboardTab, keyFaceIcon(key("tab")))
    }

    @Test fun aKeyLabelledByItsMacroKeepsTheLabel() {
        assertNull(keyFaceIcon(key("tab", macroId = UUID.randomUUID())))
    }

    @Test fun otherKeysAndKindsKeepTheirFaces() {
        assertNull(keyFaceIcon(key("escape")))
        assertNull(keyFaceIcon(key("character_32")))
        assertNull(keyFaceIcon(key("enter", kind = "macro", macroId = UUID.randomUUID())))
        assertNull(keyFaceIcon(key("shift", kind = "modifier")))
    }
}
