/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/main/java/moze_intel/projecte/emc/collector/LongToBigFractionCollector.java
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
import org.apache.commons.math3.fraction.BigFraction;

import java.util.Map;

/**
 * 把映射器使用的 long 值输入适配成内部 BigFraction 值。
 */
public class LongToBigFractionCollector<T> implements IMappingCollector<T, Long> {

    private final MappingCollector<T, BigFraction, IValueArithmetic<BigFraction>> inner;

    public LongToBigFractionCollector(MappingCollector<T, BigFraction, IValueArithmetic<BigFraction>> inner) {
        this.inner = inner;
    }

    @Override
    public void setValueFromConversion(int outnumber, T something, Map<T, Integer> ingredientsWithAmount) {
        inner.setValueFromConversion(outnumber, something, ingredientsWithAmount);
    }

    @Override
    public void addConversion(int outnumber, T output, Map<T, Integer> ingredientsWithAmount) {
        inner.addConversion(outnumber, output, ingredientsWithAmount);
    }

    @Override
    public void setValueBefore(T something, Long value) {
        inner.setValueBefore(something, new BigFraction(value));
    }

    @Override
    public void setValueAfter(T something, Long value) {
        inner.setValueAfter(something, new BigFraction(value));
    }
}
