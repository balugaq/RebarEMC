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
package com.balugaq.rebaremc.content.items;

import com.balugaq.rebaremc.core.gui.TransmutationGui;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.interfaces.InteractRebarItemHandler;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;

/**
 * 便携式转换桌：手持右键直接打开转化桌 GUI（{@link TransmutationGui}），不消耗物品。
 *
 * @author balugaq
 */
@NullMarked
public class PortableTransmutationTable extends RebarItem implements InteractRebarItemHandler {
    public PortableTransmutationTable(ItemStack stack) {
        super(stack);
    }

    @Override
    @MultiHandler(priorities = EventPriority.NORMAL)
    public void onInteract(PlayerInteractEvent event, EventPriority priority) {
        if (!event.getAction().isRightClick()
                || event.getHand() != EquipmentSlot.HAND
                || event.useItemInHand() == Event.Result.DENY) {
            return;
        }
        // 右键方块时也拦掉方块本身交互，避免同时触发箱子/门等原版行为
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        TransmutationGui.open(event.getPlayer());
    }
}
