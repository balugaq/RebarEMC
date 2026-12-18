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
package com.balugaq.rebaremc.utils;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Tag;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 物品键与物品标签的统一解析：接受命名空间 id、Bukkit 枚举名以及 {@code #命名空间:标签} 写法。
 *
 * @author balugaq
 */
@NullMarked
public final class Materials {
    private Materials() {
    }

    /**
     * 解析单个物品键；无法解析返回 null。
     */
    public static @Nullable Material resolve(String rawKey) {
        String normalized = rawKey.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return null;
        }
        NamespacedKey key = NamespacedKey.fromString(normalized);
        if (key != null) {
            Material material = Registry.MATERIAL.get(key);
            if (material != null) {
                return material;
            }
        }
        return Material.matchMaterial(rawKey.trim());
    }

    /**
     * 解析物品标签为其中的物品材料；标签不存在返回 null，存在但不含物品返回空集合。
     */
    public static @Nullable Set<Material> resolveItemTag(String rawTag) {
        String normalized = rawTag.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isEmpty()) {
            return null;
        }
        NamespacedKey key = NamespacedKey.fromString(normalized);
        if (key == null) {
            return null;
        }
        Tag<Material> tag = Bukkit.getTag(Tag.REGISTRY_ITEMS, key, Material.class);
        if (tag == null) {
            return null;
        }
        Set<Material> result = new LinkedHashSet<>();
        for (Material material : tag.getValues()) {
            if (material != null && !material.isAir() && material.isItem()) {
                result.add(material);
            }
        }
        return result;
    }
}
