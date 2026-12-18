/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/main/java/moze_intel/projecte/emc/collector/AbstractMappingCollector.java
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

import java.util.HashMap;
import java.util.Map;

import com.balugaq.rebaremc.core.arithmetic.IValueArithmetic;

/**
 * 收集器基类：提供「材料列表 → 材料计数 Map」的便捷重载。
 */
public abstract class AbstractMappingCollector<T, V extends Comparable<V>, A extends IValueArithmetic<V>> implements IMappingCollector<T, V> {

    private final A defaultArithmetic;

    protected AbstractMappingCollector(A defaultArithmetic) {
        this.defaultArithmetic = defaultArithmetic;
    }

    public A getArithmetic() {
        return this.defaultArithmetic;
    }

    public void addConversion(int outnumber, T output, Iterable<T> ingredients) {
        addConversion(outnumber, output, listToMapOfCounts(ingredients));
    }

    public void setValueFromConversion(int outnumber, T output, Iterable<T> ingredients) {
        setValueFromConversion(outnumber, output, listToMapOfCounts(ingredients));
    }

    protected Map<T, Integer> listToMapOfCounts(Iterable<T> iterable) {
        Map<T, Integer> map = new HashMap<>();
        for (T ingredient : iterable) {
            map.merge(ingredient, 1, Integer::sum);
        }
        return map;
    }
}
