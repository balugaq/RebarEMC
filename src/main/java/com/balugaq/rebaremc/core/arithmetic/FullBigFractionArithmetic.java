/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/main/java/moze_intel/projecte/emc/arithmetic/FullBigFractionArithmetic.java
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

import java.math.BigInteger;

/**
 * BigFraction 算术（完整分数，不提前取整）。
 * 「free」用 {@code Long.MIN_VALUE} 的分数表示，对应 ProjectE 的 FREE_ARITHMETIC_VALUE。
 */
public class FullBigFractionArithmetic implements IValueArithmetic<BigFraction> {

    private static final BigInteger MAX_LONG = BigInteger.valueOf(Long.MAX_VALUE);
    private static final BigInteger FREE_BIG_INT_VALUE = BigInteger.valueOf(Long.MIN_VALUE);
    private static final BigFraction FREE_FRACTION_VALUE = new BigFraction(FREE_BIG_INT_VALUE);

    @Override
    public BigFraction getZero() {
        return BigFraction.ZERO;
    }

    @Override
    public boolean isZero(BigFraction value) {
        return value.getNumerator().signum() == 0;
    }

    @Override
    public boolean isLessThanZero(BigFraction value) {
        return value.getNumerator().signum() == -1;
    }

    @Override
    public boolean isLessThanEqualZero(BigFraction value) {
        return value.getNumerator().signum() != 1;
    }

    @Override
    public boolean isGreaterThanEqualZero(BigFraction value) {
        return value.getNumerator().signum() != -1;
    }

    @Override
    public boolean isGreaterThanZero(BigFraction value) {
        return value.getNumerator().signum() == 1;
    }

    @Override
    public BigFraction add(BigFraction a, BigFraction b) {
        if (isZero(a)) {
            return b;
        } else if (isZero(b)) {
            return a;
        }
        if (isFree(a)) {
            return b;
        } else if (isFree(b)) {
            return a;
        }
        return a.add(b);
    }

    @Override
    public BigFraction mul(long a, BigFraction b) {
        if (a == 1 || isZeroOrFree(b)) {
            return b;
        }
        return b.multiply(a);
    }

    @Override
    public BigFraction div(BigFraction a, long b) {
        if (b == 1 || isZeroOrFree(a)) {
            return a;
        } else if (b == 0) {
            return getZero();
        }
        BigFraction result = a.divide(b);
        if (isGreaterThanLong(result.getDenominator())) {
            // 分母超出 long：相当于「(某个 >1 的值) 除以无穷」，结果视为 0
            return getZero();
        }
        return result;
    }

    @Override
    public BigFraction getFree() {
        return FREE_FRACTION_VALUE;
    }

    protected boolean isGreaterThanLong(BigInteger bigInt) {
        return bigInt.compareTo(MAX_LONG) > 0;
    }

    private boolean isZeroOrFree(BigFraction value) {
        if (value == getFree()) {
            return true;
        }
        int sign = value.getNumerator().signum();
        if (sign == 0) {
            return true;
        } else if (sign == 1) {
            return false;
        }
        return value.getNumerator().equals(FREE_BIG_INT_VALUE);
    }

    @Override
    public boolean isFree(BigFraction value) {
        if (value == getFree()) {
            return true;
        } else if (isGreaterThanEqualZero(value)) {
            return false;
        }
        return value.getNumerator().equals(FREE_BIG_INT_VALUE);
    }
}
