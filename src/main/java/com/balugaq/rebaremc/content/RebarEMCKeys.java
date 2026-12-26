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

import org.bukkit.NamespacedKey;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

/**
 * 内容命名空间键（物品、方块与指南页），全部挂在 addon 的 {@code rebaremc} 命名空间下。
 *
 * @author balugaq
 */
@NullMarked
public final class RebarEMCKeys {
    private RebarEMCKeys() {
    }

    private static NamespacedKey key(String name) {
        return Objects.requireNonNull(NamespacedKey.fromString("rebaremc:" + name));
    }

    public static final NamespacedKey DARK_MATTER = key("dark_matter");
    public static final NamespacedKey RED_MATTER = key("red_matter");
    public static final NamespacedKey ALCHEMICAL_COAL = key("alchemical_coal");
    public static final NamespacedKey MOBIUS_FUEL = key("mobius_fuel");
    public static final NamespacedKey AETERNALIS_FUEL = key("aeternalis_fuel");
    public static final NamespacedKey DARK_MATTER_BLOCK = key("dark_matter_block");
    public static final NamespacedKey RED_MATTER_BLOCK = key("red_matter_block");
    public static final NamespacedKey PHILOSOPHERS_STONE = key("philosophers_stone");
    public static final NamespacedKey TRANSMUTATION_TABLE = key("transmutation_table");
    public static final NamespacedKey PORTABLE_TRANSMUTATION_TABLE = key("portable_transmutation_table");

    public static final NamespacedKey PAGE_PROJECTE = key("projecte");
    public static final NamespacedKey PAGE_PROJECTE_MATERIALS = key("projecte_materials");
    public static final NamespacedKey PAGE_PROJECTE_DEVICES = key("projecte_devices");
}
