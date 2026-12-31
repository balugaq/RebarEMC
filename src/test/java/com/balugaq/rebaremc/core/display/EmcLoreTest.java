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
package com.balugaq.rebaremc.core.display;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EMC Lore 行识别与剥离单测：确保回传/残留的展示行在任何形式下都能被剥掉，且不误伤普通 Lore。
 *
 * @author balugaq
 */
class EmcLoreTest {

    private static Component marked(String value) {
        return Component.textOfChildren(
                Component.text("EMC: " + value).decoration(TextDecoration.ITALIC, false),
                Component.text(EmcLore.MARKER)
        ).decoration(TextDecoration.ITALIC, false);
    }

    @Test
    void recognizesMarkedLines() {
        assertTrue(EmcLore.isEmcLoreLine(marked("48")));
        // 标记在行内而非行尾时同样识别
        assertTrue(EmcLore.isEmcLoreLine(Component.text("EMC: 48" + EmcLore.MARKER + " extra")));
    }

    @Test
    void recognizesLegacyRenderedLines() {
        assertTrue(EmcLore.isEmcLoreLine(Component.text("EMC: 48")));
        assertTrue(EmcLore.isEmcLoreLine(Component.text("EMC: 1,024")));
        assertTrue(EmcLore.isEmcLoreLine(Component.text("总 EMC: 3072")));
        assertTrue(EmcLore.isEmcLoreLine(Component.text("总EMC：3,072")));
        assertTrue(EmcLore.isEmcLoreLine(Component.text("Total EMC: 3072")));
    }

    @Test
    void recognizesUnrenderedTranslationLines() {
        Component translatable = Component.textOfChildren(
                Component.translatable("rebaremc.message.emc.value", Component.text("48")),
                Component.text(EmcLore.MARKER)
        );
        assertTrue(EmcLore.isEmcLoreLine(translatable));
        assertTrue(EmcLore.isEmcLoreLine(Component.translatable("rebaremc.message.emc.total")));
    }

    @Test
    void ignoresNormalLoreLines() {
        assertFalse(EmcLore.isEmcLoreLine(Component.text("→ Right click to open")));
        assertFalse(EmcLore.isEmcLoreLine(Component.text("EMC: 48 extra")));
        assertFalse(EmcLore.isEmcLoreLine(Component.text("EMC: ")));
        assertFalse(EmcLore.isEmcLoreLine(Component.text("")));
    }

    @Test
    void stripsOnlyEmcRowsKeepingBaseLore() {
        Component note = Component.text("→ Right click to open");
        List<Component> stripped = EmcLore.baseLines(List.of(
                marked("48"),
                note,
                Component.text("Total EMC: 1,536")
        ));
        assertEquals(List.of(note), stripped);
        assertTrue(EmcLore.baseLines(List.of(marked("48"), Component.text("EMC: 48"))).isEmpty());
    }

    @Test
    void detectsOnlyDisplayLore() {
        assertTrue(EmcLore.isOnlyDisplayLines(List.of(marked("48"), Component.text("Total EMC: 9,999"))));
        assertFalse(EmcLore.isOnlyDisplayLines(List.of()));
        assertFalse(EmcLore.isOnlyDisplayLines(List.of(marked("48"), Component.text("玩家备注"))));
        assertFalse(EmcLore.isOnlyDisplayLines(List.of(Component.text("玩家备注"))));
    }
}
