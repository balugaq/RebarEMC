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
package com.balugaq.rebaremc.core.stack;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 物品节点：Material + 数据组件指纹。
 * 无额外组件的普通物品按 Material 归一化缓存；带组件/自定义名称的物品以序列化字节为指纹。
 * 数量不参与身份判定（取指纹前先归一为 1）。
 *
 * @author balugaq
 */
public final class ItemStackKey implements EmcStack {
    private static final Map<Material, ItemStackKey> PLAIN_CACHE = new EnumMap<>(Material.class);
    // 用 ByteBuffer 作 key 是因为它按内容做 equals/hashCode
    private static final Map<Fingerprint, ItemStackKey> COMPONENT_CACHE = new ConcurrentHashMap<>();

    private final Material material;
    // null 表示无额外数据组件（纯 Material 节点）
    private final byte @Nullable [] fingerprint;
    private final int hash;

    private ItemStackKey(Material material, byte @Nullable [] fingerprint) {
        this.material = material;
        this.fingerprint = fingerprint;
        this.hash = 31 * material.hashCode() + Arrays.hashCode(fingerprint);
    }

    /**
     * 返回物品对应的节点；空物品返回 null。
     */
    public static @Nullable ItemStackKey of(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Material type = stack.getType();
        ItemStack copy = stack.asOne();
        if (!copy.hasItemMeta()) {
            return plain(type);
        }
        byte[] bytes = copy.serializeAsBytes();
        Fingerprint fingerprint = new Fingerprint(type, ByteBuffer.wrap(bytes));
        return COMPONENT_CACHE.computeIfAbsent(fingerprint, fp -> new ItemStackKey(fp.material(), bytes));
    }

    public static ItemStackKey of(Material material) {
        return plain(material);
    }

    private static ItemStackKey plain(Material material) {
        return PLAIN_CACHE.computeIfAbsent(material, m -> new ItemStackKey(m, null));
    }

    public Material getMaterial() {
        return material;
    }

    public boolean hasComponents() {
        return fingerprint != null;
    }

    @Override
    public String describe() {
        String base = material.getKey().toString();
        return fingerprint == null ? base : base + "#" + Integer.toHexString(Arrays.hashCode(fingerprint));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ItemStackKey other)) {
            return false;
        }
        return material == other.material && Arrays.equals(fingerprint, other.fingerprint);
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public String toString() {
        return describe();
    }

    private record Fingerprint(Material material, ByteBuffer data) {
        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            return o instanceof Fingerprint other && material == other.material && data.equals(other.data);
        }

        @Override
        public int hashCode() {
            return Objects.hash(material, data);
        }
    }
}
