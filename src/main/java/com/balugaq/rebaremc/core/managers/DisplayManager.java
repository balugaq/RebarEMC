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

import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import org.jspecify.annotations.NullMarked;

/**
 * EMC 显示（Lore / 悬停提示），阶段 7 填充。
 *
 * @author balugaq
 */
@NullMarked
public class DisplayManager implements IManager {
    private final RebarEMCPlugin plugin;

    public DisplayManager(RebarEMCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void setup() {
    }

    @Override
    public void shutdown() {
    }
}
