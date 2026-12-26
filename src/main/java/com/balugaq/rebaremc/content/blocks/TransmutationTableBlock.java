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
package com.balugaq.rebaremc.content.blocks;

import com.balugaq.rebaremc.core.gui.TransmutationGui;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.InteractRebarBlockHandler;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import org.bukkit.block.Block;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.NullMarked;

/**
 * 转换桌方块：右键打开现有转化桌 GUI（{@link TransmutationGui}）。
 *
 * @author balugaq
 */
@NullMarked
public class TransmutationTableBlock extends RebarBlock implements InteractRebarBlockHandler {
    public TransmutationTableBlock(Block block, BlockCreateContext context) {
        super(block, context);
    }

    public TransmutationTableBlock(Block block, PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    @MultiHandler(priorities = {EventPriority.NORMAL, EventPriority.MONITOR})
    public void onInteractedWith(PlayerInteractEvent event, EventPriority priority) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getHand() != EquipmentSlot.HAND
                || event.useInteractedBlock() == Event.Result.DENY
                || (event.getPlayer().isSneaking() && event.isBlockInHand())) {
            return;
        }
        if (priority == EventPriority.NORMAL) {
            event.setUseInteractedBlock(Event.Result.DENY);
            event.setUseItemInHand(Event.Result.DENY);
            return;
        }
        TransmutationGui.open(event.getPlayer());
    }
}
