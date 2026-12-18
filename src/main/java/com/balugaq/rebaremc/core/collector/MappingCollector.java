/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/main/java/moze_intel/projecte/emc/collector/MappingCollector.java
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.balugaq.rebaremc.core.collector;

import com.balugaq.rebaremc.core.arithmetic.IValueArithmetic;
import com.balugaq.rebaremc.utils.Debug;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 转换关系与固定值的存储结构，图推导器在它之上做迭代松弛。
 */
public abstract class MappingCollector<T, V extends Comparable<V>, A extends IValueArithmetic<V>> extends AbstractMappingCollector<T, V, A> {

    protected final A arithmetic;
    protected final Map<T, Conversion> overwriteConversion = new HashMap<>();
    protected final Map<T, Set<Conversion>> conversionsFor = new HashMap<>();
    protected final Map<T, Set<Conversion>> usedIn = new HashMap<>();
    protected final Map<T, V> fixValueBeforeInherit = new HashMap<>();
    protected final Map<T, V> fixValueAfterInherit = new HashMap<>();

    protected MappingCollector(A arithmetic) {
        super(arithmetic);
        this.arithmetic = arithmetic;
    }

    private Set<Conversion> getConversionsFor(T something) {
        return conversionsFor.computeIfAbsent(something, k -> new LinkedHashSet<>());
    }

    protected void removeUseFor(T something, Conversion conversion) {
        Set<Conversion> conversions = usedIn.get(something);
        if (conversions != null) {
            conversions.remove(conversion);
        }
    }

    protected Set<Conversion> getUsesFor(T something) {
        return usedIn.computeIfAbsent(something, k -> new LinkedHashSet<>());
    }

    private void addConversionToIngredientUsages(Conversion conversion) {
        for (T ingredient : conversion.ingredientsWithAmount.keySet()) {
            getUsesFor(ingredient).add(conversion);
        }
    }

    @Override
    public void addConversion(int outnumber, T output, Map<T, Integer> ingredientsWithAmount) {
        addConversion(outnumber, output, ingredientsWithAmount, arithmetic);
    }

    public void addConversion(int outnumber, T output, Map<T, Integer> ingredientsWithAmount, A arithmeticForConversion) {
        if (output == null || ingredientsWithAmount.containsKey(null)) {
            Debug.debug("Ignoring Recipe because of invalid ingredient or output: " + ingredientsWithAmount + " -> " + outnumber + "x" + output);
            return;
        } else if (outnumber <= 0) {
            throw new IllegalArgumentException("outnumber has to be > 0!");
        }
        // 加入 conversionsFor 与 usedIn：
        Conversion conversion = new Conversion(output, outnumber, ingredientsWithAmount, arithmeticForConversion, arithmetic.getZero());
        if (getConversionsFor(output).add(conversion)) {
            addConversionToIngredientUsages(conversion);
        }
    }

    @Override
    public void setValueBefore(T something, V value) {
        if (something == null || value == null) {
            return;
        }
        V valueBeforeInherit = fixValueBeforeInherit.get(something);
        if (valueBeforeInherit != null) {
            Debug.debug("Overwriting fixValueBeforeInherit for " + something + " from: " + valueBeforeInherit + " to " + value);
        }
        fixValueBeforeInherit.put(something, value);
        fixValueAfterInherit.remove(something);
    }

    @Override
    public void setValueAfter(T something, V value) {
        if (something == null || value == null) {
            return;
        }
        V valueAfterInherit = fixValueAfterInherit.get(something);
        if (valueAfterInherit != null) {
            Debug.debug("Overwriting fixValueAfterInherit for " + something + " from: " + valueAfterInherit + " to " + value);
        }
        fixValueAfterInherit.put(something, value);
    }

    @Override
    public void setValueFromConversion(int outnumber, T something, Map<T, Integer> ingredientsWithAmount) {
        if (something == null || ingredientsWithAmount.containsKey(null)) {
            Debug.debug("Ignoring setValueFromConversion because of invalid ingredient or output: " + ingredientsWithAmount + " -> " + outnumber + "x" + something);
            return;
        }
        if (outnumber <= 0) {
            throw new IllegalArgumentException("outnumber has to be > 0!");
        }
        Conversion conversion = new Conversion(something, outnumber, ingredientsWithAmount, this.arithmetic);
        Conversion oldConversion = overwriteConversion.get(something);
        if (oldConversion != null) {
            Debug.debug("Overwriting setValueFromConversion " + oldConversion + " with " + conversion);
            for (T ingredient : oldConversion.ingredientsWithAmount.keySet()) {
                removeUseFor(ingredient, oldConversion);
            }
        }
        addConversionToIngredientUsages(conversion);
        overwriteConversion.put(something, conversion);
    }

    /**
     * 一条转换关系：材料成本的总和除以产出数量，得到产物价值。
     */
    protected class Conversion {

        public final T output;
        public final int outnumber;
        public final V value;
        public final Map<T, Integer> ingredientsWithAmount;
        public final A arithmeticForConversion;
        private final int hash;

        Conversion(T output, int outnumber, Map<T, Integer> ingredientsWithAmount, A arithmeticForConversion) {
            this(output, outnumber, ingredientsWithAmount, arithmeticForConversion, arithmetic.getZero());
        }

        Conversion(T output, int outnumber, Map<T, Integer> ingredientsWithAmount, A arithmeticForConversion, V value) {
            this.output = output;
            this.outnumber = outnumber;
            // 数量为 0 的材料不参与成本计算
            if (ingredientsWithAmount == null || ingredientsWithAmount.isEmpty()) {
                this.ingredientsWithAmount = Map.of();
            } else {
                Map<T, Integer> filteredMap = new HashMap<>(ingredientsWithAmount.size());
                for (Map.Entry<T, Integer> ingredient : ingredientsWithAmount.entrySet()) {
                    int amount = ingredient.getValue();
                    if (amount != 0) {
                        filteredMap.put(ingredient.getKey(), amount);
                    }
                }
                this.ingredientsWithAmount = filteredMap;
            }
            this.arithmeticForConversion = arithmeticForConversion;
            this.value = value;
            this.hash = Objects.hash(this.output, this.value, this.ingredientsWithAmount);
        }

        @Override
        public String toString() {
            return value + " + " + ingredientsToString() + " => " + outnumber + "*" + output;
        }

        private String ingredientsToString() {
            if (ingredientsWithAmount.isEmpty()) {
                return "nothing";
            }
            StringBuilder ingredients = new StringBuilder();
            boolean addSeparator = false;
            for (Map.Entry<T, Integer> ingredient : ingredientsWithAmount.entrySet()) {
                if (addSeparator) {
                    ingredients.append(" + ");
                } else {
                    addSeparator = true;
                }
                ingredients.append(ingredient.getValue()).append('*').append(ingredient.getKey());
            }
            return ingredients.toString();
        }

        @Override
        public boolean equals(@Nullable Object o) {
            return o instanceof MappingCollector<?, ?, ?>.Conversion other && Objects.equals(output, other.output) && Objects.equals(value, other.value) &&
                   Objects.equals(ingredientsWithAmount, other.ingredientsWithAmount);
        }

        @Override
        public int hashCode() {
            return this.hash;
        }
    }
}
