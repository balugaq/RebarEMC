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
import com.balugaq.rebaremc.utils.Debug;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;

/**
 * 持有 EMC 图并提供查询。图算法实现在阶段 5 填充。
 *
 * @author balugaq
 */
@NullMarked
public class EmcGraphManager implements IManager {
    private final RebarEMCPlugin plugin;

    public EmcGraphManager(RebarEMCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void setup() {
        Debug.info("EMC graph placeholder (mapper implementation pending)");
    }

    @Override
    public void shutdown() {
    }

    /**
     * 查询物品 EMC，未映射返回 0。
     */
    public long getEmc(ItemStack stack) {
        return 0L;
    }
}
