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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 原版物品耐久 / 附魔 EMC 修正的纯算术单测（对齐 ProjectE DamageProcessor / EnchantmentProcessor）。
 *
 * @author balugaq
 */
class VanillaItemEmcTest {

    @Test
    void damageScalesByRemainingDurability() {
        assertEquals(1_000L, VanillaItemEmc.applyDamage(1_000L, 0, 100));
        assertEquals(750L, VanillaItemEmc.applyDamage(1_000L, 25, 100));
        assertEquals(10L, VanillaItemEmc.applyDamage(1_000L, 99, 100));
        assertEquals(0L, VanillaItemEmc.applyDamage(1_000L, 100, 100));
        // ProjectE: 损坏值大于最大耐久时忽略该异常数据
        assertEquals(1_000L, VanillaItemEmc.applyDamage(1_000L, 120, 100));
        // 没有最大耐久信息时不缩放
        assertEquals(1_000L, VanillaItemEmc.applyDamage(1_000L, 5, 0));
        assertThrows(ArithmeticException.class, () -> VanillaItemEmc.applyDamage(Long.MAX_VALUE, 1, 10));
    }

    @Test
    void enchantmentAddsWeightBasedBonus() {
        assertEquals(5_000L, VanillaItemEmc.ENCHANTMENT_EMC_BONUS);
        // 5000 / 权重 * 等级
        assertEquals(500L, VanillaItemEmc.applyEnchantment(0L, 10, 1));
        assertEquals(3_000L, VanillaItemEmc.applyEnchantment(0L, 5, 3));
        assertEquals(3_500L, VanillaItemEmc.applyEnchantment(1_000L, 2, 1));
        // 权重 / 等级非正不叠加
        assertEquals(1_000L, VanillaItemEmc.applyEnchantment(1_000L, 0, 5));
        assertEquals(1_000L, VanillaItemEmc.applyEnchantment(1_000L, 10, 0));
        assertThrows(ArithmeticException.class, () -> VanillaItemEmc.applyEnchantment(Long.MAX_VALUE, 1, 1));
    }
}
