/*
 * Copyright (c) 2026 balugaq
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.balugaq.rebaremc.core.managers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EMC Lore 行识别单测，确保再次装饰时能剥离旧行而不误伤普通 Lore。
 *
 * @author balugaq
 */
class DisplayManagerTest {

    @Test
    void recognizesMarkedAndLegacyEmcLines() {
        Component marked = Component.textOfChildren(Component.text("EMC: 48"), Component.text("\u200B"))
                .decoration(TextDecoration.ITALIC, false);
        assertTrue(DisplayManager.isEmcLoreLine(marked));
        assertTrue(DisplayManager.isEmcLoreLine(Component.text("EMC: 48")));
        assertTrue(DisplayManager.isEmcLoreLine(Component.text("总 EMC: 3072")));
        assertTrue(DisplayManager.isEmcLoreLine(Component.text("Total EMC: 3072")));
    }

    @Test
    void ignoresNormalLoreLines() {
        assertFalse(DisplayManager.isEmcLoreLine(Component.text("→ Right click to open")));
        assertFalse(DisplayManager.isEmcLoreLine(Component.text("EMC: 48 extra")));
        assertFalse(DisplayManager.isEmcLoreLine(Component.text("")));
    }
}
