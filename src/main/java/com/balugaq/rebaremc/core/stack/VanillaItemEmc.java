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

import com.balugaq.rebaremc.core.display.EmcLore;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemEnchantments;
import io.papermc.paper.datacomponent.item.ItemLore;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 原版物品 EMC 判定与耐久 / 附魔价值修正。
 * <p>
 * 只有「纯粹的原版物品」才有 EMC：物品的组件补丁里除耐久（{@code damage}）与附魔
 * （{@code enchantments} / {@code stored_enchantments}）外不能有任何其它覆盖，自定义名称、
 * Lore、属性修饰、自定义数据等一律视为无 EMC。插件自己注入且仅由 EMC 展示行组成的 Lore
 * 不算物品属性，会被忽略。
 * <p>
 * 耐久与附魔的修正算法参考 ProjectE（MIT）的 {@code DamageProcessor} 与
 * {@code EnchantmentProcessor}：耐久先按剩余耐久比例缩放，再按附魔权重与等级加固定奖励。
 *
 * @author balugaq
 */
@NullMarked
public final class VanillaItemEmc {
    /**
     * ProjectE EnchantmentProcessor 的默认附魔价值奖励（每级按 5000 / 附魔权重 计算）。
     */
    public static final long ENCHANTMENT_EMC_BONUS = 5_000L;

    private VanillaItemEmc() {
    }

    /**
     * 组件类型引用放到嵌套类里延迟初始化：{@code DataComponentTypes} 的静态字段依赖服务端注册表，
     * 直接写在主类静态字段里会让纯算术单测在加载类时就失败。
     */
    private static final class Components {
        // 豁免的覆盖组件：耐久与附魔（附魔书使用 stored_enchantments）
        static final Set<DataComponentType> ALLOWED_OVERRIDES = Set.of(
                DataComponentTypes.DAMAGE,
                DataComponentTypes.ENCHANTMENTS,
                DataComponentTypes.STORED_ENCHANTMENTS
        );
        static final List<DataComponentType> KNOWN_TYPES = collectKnownTypes();

        private Components() {
        }
    }

    /**
     * 收集运行期注册的全部数据组件类型，用于枚举物品实际覆盖了哪些组件。
     * <p>
     * 优先走 {@code Registry.DATA_COMPONENT_TYPE}：{@code DataComponentTypes} 常量表没有暴露
     * {@code custom_data}（PDC 所在组件），只反射常量表会漏掉「仅带 PDC」的自定义物品。
     * 注册表不可用时退回反射常量表；两者都拿不到时返回空列表，由调用方保守拒绝。
     */
    private static List<DataComponentType> collectKnownTypes() {
        List<DataComponentType> types = new ArrayList<>();
        try {
            for (DataComponentType type : Registry.DATA_COMPONENT_TYPE) {
                if (type != null) {
                    types.add(type);
                }
            }
        } catch (Throwable ignored) {
            // 注册表不可用时尝试反射常量表
        }
        if (!types.isEmpty()) {
            return List.copyOf(types);
        }
        try {
            for (Field field : DataComponentTypes.class.getFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                if (!DataComponentType.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                Object value = field.get(null);
                if (value instanceof DataComponentType type && !types.contains(type)) {
                    types.add(type);
                }
            }
        } catch (Throwable ignored) {
            // 反射不可用时保留空列表：只要带组件补丁就不算纯原版
        }
        return List.copyOf(types);
    }

    /**
     * 物品上实际生效（与默认值不同或已被移除）的组件覆盖集合；仅由 EMC 展示行构成的 Lore 忽略。
     * <p>
     * 反射拿不到组件表时无法证明物品是纯原版，{@link #isPureVanilla} 会直接保守拒绝。
     */
    public static Set<DataComponentType> overriddenComponents(ItemStack stack) {
        if (!stack.hasItemMeta() || Components.KNOWN_TYPES.isEmpty()) {
            return Set.of();
        }
        ItemLore lore = stack.getData(DataComponentTypes.LORE);
        boolean ignoreLore = EmcLore.isOnlyDisplayLore(lore);
        Set<DataComponentType> overridden = new HashSet<>();
        for (DataComponentType type : Components.KNOWN_TYPES) {
            boolean isOverridden;
            try {
                isOverridden = stack.isDataOverridden(type);
            } catch (RuntimeException ignored) {
                // 个别组件类型不适用于物品时跳过，不影响其余组件判定
                continue;
            }
            if (!isOverridden) {
                continue;
            }
            if (ignoreLore && type == DataComponentTypes.LORE) {
                continue;
            }
            overridden.add(type);
        }
        return overridden;
    }

    /**
     * 是否只有耐久 / 附魔组件被覆盖（含完全无覆盖的纯原版物品）。
     */
    public static boolean isPureVanilla(ItemStack stack) {
        if (!stack.hasItemMeta()) {
            return true;
        }
        // 组件表不可用时无法区分豁免组件与其它属性，按非纯原版处理
        if (Components.KNOWN_TYPES.isEmpty()) {
            return false;
        }
        // PDC（custom_data）兜底：即使注册表枚举漏了该组件，也按非纯原版处理
        if (!stack.getPersistentDataContainer().getKeys().isEmpty()) {
            return false;
        }
        for (DataComponentType type : overriddenComponents(stack)) {
            if (!Components.ALLOWED_OVERRIDES.contains(type)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 对纯原版物品基于基础 Material 价值计算修正后的 EMC；非纯原版物品返回 0。
     */
    public static long calculate(ItemStack stack, long baseEmc) {
        if (baseEmc <= 0L || !isPureVanilla(stack)) {
            return 0L;
        }
        try {
            long emc = baseEmc;
            // 与 ProjectE DamageProcessor（priority = Integer.MAX_VALUE）一致：先按耐久缩放
            Integer damage = stack.getData(DataComponentTypes.DAMAGE);
            if (damage != null && damage > 0) {
                Integer maxDamage = stack.getData(DataComponentTypes.MAX_DAMAGE);
                emc = applyDamage(emc, damage, maxDamage == null ? 0 : maxDamage);
                if (emc <= 0L) {
                    return 0L;
                }
            }
            // 与 ProjectE EnchantmentProcessor 一致：再叠加附魔价值
            for (Map.Entry<Enchantment, Integer> entry : enchantmentsOf(stack).entrySet()) {
                Integer level = entry.getValue();
                if (level == null || level <= 0) {
                    continue;
                }
                emc = applyEnchantment(emc, entry.getKey().getWeight(), level);
            }
            return emc <= 0L ? 0L : emc;
        } catch (ArithmeticException overflow) {
            // ProjectE 对溢出同样按无 EMC 处理，避免浪费 EMC
            return 0L;
        }
    }

    private static Map<Enchantment, Integer> enchantmentsOf(ItemStack stack) {
        ItemEnchantments enchantments = stack.getType() == Material.ENCHANTED_BOOK
                ? stack.getData(DataComponentTypes.STORED_ENCHANTMENTS)
                : stack.getData(DataComponentTypes.ENCHANTMENTS);
        return enchantments == null ? Map.of() : enchantments.enchantments();
    }

    /**
     * ProjectE DamageProcessor：按剩余耐久 / 最大耐久比例缩放；剩余为 0 则无价值。
     */
    static long applyDamage(long emc, int damage, int maxDamage) {
        if (damage <= 0 || maxDamage <= 0) {
            return emc;
        }
        int remaining = maxDamage - damage;
        if (remaining == 0) {
            return 0L;
        }
        if (remaining == 1) {
            return emc / maxDamage;
        }
        if (remaining > 1) {
            return Math.multiplyExact(emc, (long) remaining) / maxDamage;
        }
        // 损坏值大于最大耐久时按 ProjectE 的做法忽略该异常数据
        return emc;
    }

    /**
     * ProjectE EnchantmentProcessor：价值 += (5000 / 附魔权重) * 等级，权重为 0 不叠加。
     */
    static long applyEnchantment(long emc, int weight, int level) {
        if (weight <= 0 || level <= 0) {
            return emc;
        }
        return Math.addExact(emc, Math.multiplyExact(ENCHANTMENT_EMC_BONUS / weight, (long) level));
    }
}
