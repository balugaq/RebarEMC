/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/api/java/moze_intel/projecte/api/mapper/arithmetic/IValueArithmetic.java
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
package com.balugaq.rebaremc.core.arithmetic;

/**
 * 值算术契约：图推导过程中所有加减乘除都经由实现类，方便在整数与分数算术间切换。
 *
 * @param <T> 底层数值类型
 */
public interface IValueArithmetic<T extends Comparable<T>> {

    default boolean isZero(T value) {
        return getZero().equals(value);
    }

    boolean isLessThanZero(T value);

    boolean isLessThanEqualZero(T value);

    boolean isGreaterThanZero(T value);

    boolean isGreaterThanEqualZero(T value);

    T getZero();

    T add(T a, T b);

    T mul(long a, T b);

    T div(T a, long b);

    /**
     * 「免费」值：不增加成本的物品（如创造物品）的标记值。
     */
    T getFree();

    boolean isFree(T value);
}
