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
package com.balugaq.rebaremc.core;

import com.balugaq.rebaremc.core.arithmetic.HiddenBigFractionArithmetic;
import com.balugaq.rebaremc.core.arithmetic.IValueArithmetic;
import com.balugaq.rebaremc.core.collector.LongToBigFractionCollector;
import com.balugaq.rebaremc.core.collector.SimpleGraphMapper;
import com.balugaq.rebaremc.core.generator.BigFractionToLongGenerator;
import com.balugaq.rebaremc.core.stack.FakeEmcStack;
import org.apache.commons.math3.fraction.BigFraction;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 图推导算法单测（纯 Java，不依赖 Bukkit 运行时）。
 *
 * @author balugaq
 */
class SimpleGraphMapperTest {

    private static final FakeEmcStack A = new FakeEmcStack("A");
    private static final FakeEmcStack B = new FakeEmcStack("B");
    private static final FakeEmcStack C = new FakeEmcStack("C");
    private static final FakeEmcStack D = new FakeEmcStack("D");
    private static final FakeEmcStack X = new FakeEmcStack("X");

    private static SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> newMapper() {
        return new SimpleGraphMapper<>(new HiddenBigFractionArithmetic());
    }

    private static Map<FakeEmcStack, Long> generate(SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper) {
        return new BigFractionToLongGenerator<>(mapper).generateValues();
    }

    private static Map<FakeEmcStack, Integer> ingredients(Object... nodeAmountPairs) {
        Map<FakeEmcStack, Integer> map = new HashMap<>();
        for (int i = 0; i < nodeAmountPairs.length; i += 2) {
            map.put((FakeEmcStack) nodeAmountPairs[i], (Integer) nodeAmountPairs[i + 1]);
        }
        return map;
    }

    @Test
    void simpleChain() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.setValueBefore(A, 1L);
        collector.addConversion(1, B, ingredients(A, 4));
        collector.addConversion(1, C, ingredients(B, 2));

        Map<FakeEmcStack, Long> values = generate(mapper);
        assertEquals(1L, values.get(A));
        assertEquals(4L, values.get(B));
        assertEquals(8L, values.get(C));
    }

    @Test
    void minimumAcrossRecipes() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.setValueBefore(A, 1L);
        collector.setValueBefore(X, 10L);
        collector.addConversion(1, B, ingredients(A, 5));
        collector.addConversion(1, B, ingredients(X, 1));

        Map<FakeEmcStack, Long> values = generate(mapper);
        assertEquals(5L, values.get(B));
    }

    @Test
    void isolatedIngredientBlocksPropagation() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.setValueBefore(A, 1L);
        // C 是孤岛（没有任何值来源），B 无法推导
        collector.addConversion(1, B, ingredients(A, 2, C, 1));

        Map<FakeEmcStack, Long> values = generate(mapper);
        assertNull(values.get(B));
    }

    @Test
    void fixedValueIsNotOverriddenByCheaperRecipe() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.setValueBefore(A, 1L);
        collector.setValueBefore(X, 100L);
        collector.addConversion(1, X, ingredients(A, 1));

        Map<FakeEmcStack, Long> values = generate(mapper);
        // 原子锚点不可被推导覆盖
        assertEquals(100L, values.get(X));
    }

    @Test
    void fractionDivisionKeepsPrecision() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.setValueBefore(A, 1L);
        // 1 个 A 做成 9 个 B：B = 1/9（内部保留分数，对外截断成 0）
        collector.addConversion(9, B, ingredients(A, 1));
        // 9 个 B 做成 1 个 C：C = 9 * 1/9 = 1（若提前取整这里会变成 0）
        collector.addConversion(1, C, ingredients(B, 9));

        Map<FakeEmcStack, Long> values = generate(mapper);
        assertNull(values.get(B));
        assertEquals(1L, values.get(C));
    }

    @Test
    void containerReturningIngredientReducesCost() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.setValueBefore(A, 10L);
        collector.setValueBefore(C, 3L);
        // 容器回收物以 -1 计入成本：2*10 + (-1)*3 = 17
        collector.addConversion(1, B, ingredients(A, 2, C, -1));

        Map<FakeEmcStack, Long> values = generate(mapper);
        assertEquals(17L, values.get(B));
    }

    @Test
    void cycleWithAnchorConverges() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.setValueBefore(A, 1L);
        collector.setValueBefore(B, 100L);
        collector.addConversion(1, C, ingredients(B, 1));
        collector.addConversion(1, B, ingredients(C, 1));
        collector.addConversion(1, D, ingredients(C, 2, A, 1));

        Map<FakeEmcStack, Long> values = generate(mapper);
        assertEquals(100L, values.get(B));
        assertEquals(100L, values.get(C));
        assertEquals(201L, values.get(D));
    }

    @Test
    void cycleWithoutAnchorRemainsUnmapped() {
        SimpleGraphMapper<FakeEmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper = newMapper();
        LongToBigFractionCollector<FakeEmcStack> collector = new LongToBigFractionCollector<>(mapper);
        collector.addConversion(1, B, ingredients(C, 1));
        collector.addConversion(1, C, ingredients(B, 1));

        Map<FakeEmcStack, Long> values = generate(mapper);
        assertNull(values.get(B));
        assertNull(values.get(C));
    }
}
