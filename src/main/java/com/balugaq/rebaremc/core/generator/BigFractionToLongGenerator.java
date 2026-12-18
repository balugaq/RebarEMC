/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/main/java/moze_intel/projecte/emc/generator/BigFractionToLongGenerator.java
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
package com.balugaq.rebaremc.core.generator;

import org.apache.commons.math3.fraction.BigFraction;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

/**
 * 把内部分数值截断（向零取整）成对外 long。
 */
public class BigFractionToLongGenerator<T> implements IValueGenerator<T, Long> {

    private static final BigInteger MAX_LONG = BigInteger.valueOf(Long.MAX_VALUE);

    private final IValueGenerator<T, BigFraction> inner;

    public BigFractionToLongGenerator(IValueGenerator<T, BigFraction> inner) {
        this.inner = inner;
    }

    @Override
    public Map<T, Long> generateValues() {
        Map<T, BigFraction> innerResult = inner.generateValues();
        Map<T, Long> myResult = new HashMap<>();
        for (Map.Entry<T, BigFraction> entry : innerResult.entrySet()) {
            T key = entry.getKey();
            BigFraction value = entry.getValue();
            BigInteger numerator = value.getNumerator();
            if (numerator.signum() == 1) {
                // 向零截断
                BigInteger bigInt = numerator.divide(value.getDenominator());
                if (bigInt.signum() == 1) {
                    int compare = bigInt.compareTo(MAX_LONG);
                    if (compare == 0) {
                        myResult.put(key, Long.MAX_VALUE);
                    } else if (compare < 0) {
                        myResult.put(key, bigInt.longValue());
                    }
                }
            }
        }
        return myResult;
    }
}
