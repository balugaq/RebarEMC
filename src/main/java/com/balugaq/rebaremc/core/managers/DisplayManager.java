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
import com.balugaq.rebaremc.utils.Messages;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * EMC 显示：只生成用于发包展示的物品副本，绝不改动玩家背包/容器里的真实物品。
 * <p>
 * 显示文本走 Rebar 的 Translator（{@link Messages} 的 translatable key），按观看者
 * {@link Player#locale()} 渲染。发包注入点（出战包拦截 + 副本替换）在阶段 7 玩家功能接入，
 * 届时复用 Rebar 的 Netty handler 思路，本类保持与具体发包实现解耦。
 *
 * @author balugaq
 */
@SuppressWarnings("unused")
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

    public boolean isEnabled() {
        return plugin.getConfigManager() != null && plugin.getConfigManager().isEnableDisplay();
    }

    /**
     * 生成带 EMC 显示的物品副本，原物品不受影响。
     *
     * @param source 真实物品，仅读取不修改
     * @param viewer 观看者，决定语言；null 时用插件默认语言渲染
     * @return 追加了 EMC Lore 的副本
     */
    public ItemStack decorate(ItemStack source, @Nullable Player viewer) {
        ItemStack copy = source.clone();
        Locale locale = viewer == null ? null : viewer.locale();
        long emc = plugin.getEmcGraphManager() == null ? 0L : plugin.getEmcGraphManager().getEmc(copy);

        Component line = emc > 0
            ? Messages.render(locale, Messages.KEY_EMC_VALUE, "value", emc)
            : Messages.render(locale, Messages.KEY_EMC_NONE);

        ItemLore lore = copy.getData(DataComponentTypes.LORE);
        List<Component> lines = new ArrayList<>();
        if (lore != null) {
            lines.addAll(lore.lines());
        }
        lines.add(line);
        copy.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
        return copy;
    }
}
