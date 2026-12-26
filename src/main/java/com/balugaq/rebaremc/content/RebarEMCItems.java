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

import com.balugaq.rebaremc.content.blocks.TransmutationTableBlock;
import com.balugaq.rebaremc.content.items.PortableTransmutationTable;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;

/**
 * ProjectE 内容注册（仿 Pylon 的 PylonItems）：静态字段构造模板物品，静态块按物品登记
 * Rebar 物品/方块并挂到指南分组；由 {@link RebarEMCContent#register()} 触发类初始化。
 *
 * @author balugaq
 */
@NullMarked
public final class RebarEMCItems {
    private RebarEMCItems() {
    }

    public static final ItemStack DARK_MATTER = ItemStackBuilder.rebar(Material.CLAY_BALL, RebarEMCKeys.DARK_MATTER)
            .set(DataComponentTypes.ITEM_MODEL, Material.ENDER_PEARL.getKey())
            .build();

    static {
        RebarItem.register(RebarItem.class, DARK_MATTER)
                .withGuidePage(RebarEMCPages.MATERIALS);
    }

    public static final ItemStack RED_MATTER = ItemStackBuilder.rebar(Material.CLAY_BALL, RebarEMCKeys.RED_MATTER)
            .set(DataComponentTypes.ITEM_MODEL, Material.FIRE_CHARGE.getKey())
            .build();

    static {
        RebarItem.register(RebarItem.class, RED_MATTER)
                .withGuidePage(RebarEMCPages.MATERIALS);
    }

    public static final ItemStack ALCHEMICAL_COAL = ItemStackBuilder.rebar(Material.COAL, RebarEMCKeys.ALCHEMICAL_COAL)
            .build();

    static {
        RebarItem.register(RebarItem.class, ALCHEMICAL_COAL)
                .withGuidePage(RebarEMCPages.MATERIALS);
    }

    public static final ItemStack MOBIUS_FUEL = ItemStackBuilder.rebar(Material.CHARCOAL, RebarEMCKeys.MOBIUS_FUEL)
            .build();

    static {
        RebarItem.register(RebarItem.class, MOBIUS_FUEL)
                .withGuidePage(RebarEMCPages.MATERIALS);
    }

    public static final ItemStack AETERNALIS_FUEL = ItemStackBuilder.rebar(Material.BLAZE_POWDER, RebarEMCKeys.AETERNALIS_FUEL)
            .build();

    static {
        RebarItem.register(RebarItem.class, AETERNALIS_FUEL)
                .withGuidePage(RebarEMCPages.MATERIALS);
    }

    public static final ItemStack DARK_MATTER_BLOCK = ItemStackBuilder.rebar(Material.CRYING_OBSIDIAN, RebarEMCKeys.DARK_MATTER_BLOCK)
            .build();

    static {
        RebarItem.register(RebarItem.class, DARK_MATTER_BLOCK)
                .withBlock(RebarBlock.class)
                .withGuidePage(RebarEMCPages.MATERIALS);
    }

    public static final ItemStack RED_MATTER_BLOCK = ItemStackBuilder.rebar(Material.REDSTONE_BLOCK, RebarEMCKeys.RED_MATTER_BLOCK)
            .build();

    static {
        RebarItem.register(RebarItem.class, RED_MATTER_BLOCK)
                .withBlock(RebarBlock.class)
                .withGuidePage(RebarEMCPages.MATERIALS);
    }

    public static final ItemStack PHILOSOPHERS_STONE = ItemStackBuilder.rebar(Material.AMETHYST_SHARD, RebarEMCKeys.PHILOSOPHERS_STONE)
            .build();

    static {
        RebarItem.register(RebarItem.class, PHILOSOPHERS_STONE)
                .withGuidePage(RebarEMCPages.DEVICES);
    }

    public static final ItemStack TRANSMUTATION_TABLE = ItemStackBuilder.rebar(Material.ENCHANTING_TABLE, RebarEMCKeys.TRANSMUTATION_TABLE)
            .build();

    static {
        RebarItem.register(RebarItem.class, TRANSMUTATION_TABLE)
                .withBlock(TransmutationTableBlock.class)
                .withGuidePage(RebarEMCPages.DEVICES);
    }

    public static final ItemStack PORTABLE_TRANSMUTATION_TABLE = ItemStackBuilder.rebar(Material.NETHER_STAR, RebarEMCKeys.PORTABLE_TRANSMUTATION_TABLE)
            .build();

    static {
        RebarItem.register(PortableTransmutationTable.class, PORTABLE_TRANSMUTATION_TABLE)
                .withGuidePage(RebarEMCPages.DEVICES);
    }

    public static void initialize() {
    }
}
