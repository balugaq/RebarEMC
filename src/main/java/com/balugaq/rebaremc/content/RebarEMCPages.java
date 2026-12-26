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
package com.balugaq.rebaremc.content;

import io.github.pylonmc.rebar.content.guide.RebarGuide;
import io.github.pylonmc.rebar.guide.pages.base.SimpleStaticGuidePage;
import org.jspecify.annotations.NullMarked;

/**
 * Rebar 指南的物品分组页（仿 Pylon 的 PylonPages）：根页挂 ProjectE 分组，分组下再分材料与装置子页。
 *
 * @author balugaq
 */
@NullMarked
public final class RebarEMCPages {
    private RebarEMCPages() {
    }

    public static final SimpleStaticGuidePage PROJECTE = new SimpleStaticGuidePage(RebarEMCKeys.PAGE_PROJECTE);
    public static final SimpleStaticGuidePage MATERIALS = new SimpleStaticGuidePage(RebarEMCKeys.PAGE_PROJECTE_MATERIALS);
    public static final SimpleStaticGuidePage DEVICES = new SimpleStaticGuidePage(RebarEMCKeys.PAGE_PROJECTE_DEVICES);

    public static void initialise() {
        PROJECTE.addPage(RebarEMCItems.DARK_MATTER, MATERIALS);
        PROJECTE.addPage(RebarEMCItems.PHILOSOPHERS_STONE, DEVICES);
        RebarGuide.getRootPage().addPage(RebarEMCItems.TRANSMUTATION_TABLE, PROJECTE);
    }
}
