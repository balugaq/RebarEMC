/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/main/java/moze_intel/projecte/emc/arithmetic/HiddenBigFractionArithmetic.java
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

import org.apache.commons.math3.fraction.BigFraction;

/**
 * 有界分数算术：0 与 1 之间保留分数精度（如 1/9），>= 1 的结果截掉小数部分。
 * 这样小材料分摊不会因取整损失精度，大值又不会被无限细分的分母拖慢收敛。
 */
public class HiddenBigFractionArithmetic extends FullBigFractionArithmetic {

    @Override
    public BigFraction div(BigFraction a, long b) {
        BigFraction result = super.div(a, b);
        // 0 <= result < 1：保留分数
        if (isGreaterThanEqualZero(result) && isLessThanOne(result)) {
            return result;
        }
        // result >= 1：舍弃小数部分
        return new BigFraction(result.getNumerator().divide(result.getDenominator()));
    }

    private boolean isLessThanOne(BigFraction result) {
        return result.getNumerator().signum() != 1 || result.getNumerator().compareTo(result.getDenominator()) < 0;
    }
}
