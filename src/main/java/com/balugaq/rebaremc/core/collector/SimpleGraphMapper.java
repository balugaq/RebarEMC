/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/main/java/moze_intel/projecte/emc/SimpleGraphMapper.java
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
import com.balugaq.rebaremc.core.generator.IValueGenerator;
import com.balugaq.rebaremc.utils.Debug;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 图推导器：迭代松弛求最小值 + 产物价值大于材料成本时归零（EMC Exploit 防护）。
 * 见 docs/architecture/emc-model.md §5。
 */
public class SimpleGraphMapper<T, V extends Comparable<V>, A extends IValueArithmetic<V>> extends MappingCollector<T, V, A> implements IValueGenerator<T, V> {

    private static final boolean DEBUG_GRAPHMAPPER = false;
    private static final boolean OVERWRITE_FIXED_VALUES = false;

    private final V ZERO;

    private static boolean logFoundExploits = true;

    public SimpleGraphMapper(A arithmetic) {
        super(arithmetic);
        ZERO = arithmetic.getZero();
    }

    public static void setLogFoundExploits(boolean log) {
        logFoundExploits = log;
    }

    private static void debugFormat(String format, Object... args) {
        if (DEBUG_GRAPHMAPPER) {
            Debug.debug(String.format(format, args));
        }
    }

    private boolean updateMapWithMinimum(Map<T, V> m, T key, V value) {
        V stored = m.get(key);
        if (stored == null || stored.compareTo(value) > 0) {
            // 没有值，或比现有值更小
            m.put(key, value);
            return true;
        }
        return false;
    }

    private boolean canOverride(T something, V value) {
        if (OVERWRITE_FIXED_VALUES) {
            return true;
        }
        V valueBeforeInherit = fixValueBeforeInherit.get(something);
        return valueBeforeInherit == null || valueBeforeInherit.compareTo(value) == 0;
    }

    private boolean canOverrideZero(T something) {
        if (OVERWRITE_FIXED_VALUES) {
            return true;
        }
        V valueBeforeInherit = fixValueBeforeInherit.get(something);
        return valueBeforeInherit == null || arithmetic.isZero(valueBeforeInherit);
    }

    @Override
    public Map<T, V> generateValues() {
        Map<T, V> values = new HashMap<>();

        // 上一轮发生变化的条目；依赖它的转换需要重新计算
        @Nullable Map<T, V> changedValues = new HashMap<>(fixValueBeforeInherit);

        while (changedValues != null && !changedValues.isEmpty()) {
            while (changedValues != null && !changedValues.isEmpty()) {
                // 处理当前变化时产生的新变化
                @Nullable Map<T, V> nextChangedValues = null;

                for (Map.Entry<T, V> entry : changedValues.entrySet()) {
                    T key = entry.getKey();
                    V value = entry.getValue();
                    if (canOverride(key, value) && updateMapWithMinimum(values, key, value)) {
                        // 新值已写入 values；重新计算所有以它为材料的转换
                        Set<Conversion> usesFor = usedIn.get(key);
                        if (usesFor == null) {
                            continue;
                        }
                        for (Conversion conversion : usesFor) {
                            Conversion oldConversion = overwriteConversion.get(conversion.output);
                            if (oldConversion != null && oldConversion != conversion) {
                                // 该产物被「强制转换」覆盖，其它转换跳过
                                continue;
                            }
                            // 用新的材料值计算这条转换的产物价值
                            V ingredientValue = valueForConversion(values, conversion);
                            V resultValueConversion = conversion.arithmeticForConversion.div(ingredientValue, conversion.outnumber);
                            if (arithmetic.isGreaterThanZero(resultValueConversion) || conversion.arithmeticForConversion.isFree(resultValueConversion)) {
                                // 产物目前没有值，或新值更小
                                V storedValue = values.get(conversion.output);
                                if (storedValue == null || storedValue.compareTo(resultValueConversion) > 0) {
                                    if (nextChangedValues == null) {
                                        nextChangedValues = new HashMap<>();
                                    }
                                    updateMapWithMinimum(nextChangedValues, conversion.output, resultValueConversion);
                                }
                            }
                        }
                    }
                }

                changedValues = nextChangedValues;
            }
            // 遍历每个产物的全部转换，做反刷与「全部转换失效」检查
            for (Map.Entry<T, Set<Conversion>> entry : conversionsFor.entrySet()) {
                T key = entry.getKey();
                @Nullable V minConversionValue = null;
                @Nullable V resultValueActual = values.get(key);
                if (resultValueActual != null && arithmetic.isZero(resultValueActual)) {
                    // 实际值为 0 时当作没有值参与比较
                    resultValueActual = null;
                }
                // 所有转换产物相同
                for (Conversion conversion : entry.getValue()) {
                    // 材料成本合计
                    V ingredientValue = valueForConversion(values, conversion);
                    // 若采用这条转换，产物该值多少
                    V resultValueConversion = conversion.arithmeticForConversion.div(ingredientValue, conversion.outnumber);
                    // 找该产物的最小转换值
                    if (arithmetic.isGreaterThanZero(resultValueConversion) || conversion.arithmeticForConversion.isFree(resultValueConversion)) {
                        if (minConversionValue == null || minConversionValue.compareTo(resultValueConversion) > 0) {
                            minConversionValue = resultValueConversion;
                        }
                    }
                    // 材料成本 > 0，但产物的现有价值比成本还低：EMC Exploit，把产物值归零
                    if (arithmetic.isGreaterThanZero(ingredientValue) && isLessThan(resultValueConversion, resultValueActual)) {
                        Conversion oldConversion = overwriteConversion.get(conversion.output);
                        if (oldConversion != null && oldConversion != conversion) {
                            if (logFoundExploits) {
                                Debug.warning("EMC Exploit: \"" + conversion + "\" ingredient cost: " + ingredientValue +
                                              " value of result: " + valueOrZero(resultValueActual) + " setValueFromConversion: " + oldConversion);
                            }
                        } else if (canOverrideZero(key)) {
                            if (DEBUG_GRAPHMAPPER) {
                                debugFormat("Setting %s to 0 because result (%s) > cost (%s): %s", key, valueOrZero(resultValueActual), ingredientValue, conversion);
                            }
                            if (changedValues == null) {
                                changedValues = new HashMap<>();
                            }
                            changedValues.put(conversion.output, ZERO);
                        } else if (logFoundExploits) {
                            Debug.warning("EMC Exploit: ingredients (" + conversion + ") cost " + ingredientValue + " but output value is " + valueOrZero(resultValueActual));
                        }
                    }
                }
                if (minConversionValue == null) {
                    // 找不到任何有效转换：产物现有值 > 0 且可覆盖时归零
                    if (resultValueActual != null && arithmetic.isGreaterThanZero(resultValueActual) && canOverrideZero(key)) {
                        debugFormat("Removing Value for %s because it does not have any nonzero-conversions anymore.", key);
                        if (changedValues == null) {
                            changedValues = new HashMap<>();
                        }
                        changedValues.put(key, ZERO);
                    }
                }
            }
        }
        values.putAll(fixValueAfterInherit);
        // 剔除所有 'free' 条目
        values.entrySet().removeIf(something -> arithmetic.isFree(something.getValue()));
        return values;
    }

    private V valueOrZero(@Nullable V value) {
        return value == null ? ZERO : value;
    }

    private boolean isLessThan(V resultValueConversion, @Nullable V resultValueActual) {
        // 没有实际值时直接与零比较
        return resultValueActual == null ? arithmetic.isLessThanZero(resultValueConversion) : resultValueConversion.compareTo(resultValueActual) < 0;
    }

    /**
     * 计算一条转换的材料成本合计。出错时返回 ZERO。
     */
    private V valueForConversion(Map<T, V> values, Conversion conversion) {
        try {
            return valueForConversionUnsafe(values, conversion);
        } catch (ArithmeticException e) {
            Debug.warning("Could not calculate value for " + conversion + ": " + e);
            return ZERO;
        } catch (Exception e) {
            Debug.warning("Could not calculate value for " + conversion + ": " + e);
            return ZERO;
        }
    }

    private V valueForConversionUnsafe(Map<T, V> values, Conversion conversion) {
        V value = conversion.value;
        boolean allIngredientsAreFree = true;
        boolean hasPositiveIngredientValues = false;
        for (Map.Entry<T, Integer> entry : conversion.ingredientsWithAmount.entrySet()) {
            V storedValue = values.get(entry.getKey());
            if (storedValue == null) {
                // 有不了解价值的材料 => 无法计算成本（孤岛阻断）
                return ZERO;
            }
            int amount = entry.getValue();
            // value = value + amount * ingredientCost
            V ingredientValue = conversion.arithmeticForConversion.mul(amount, storedValue);
            if (arithmetic.isZero(ingredientValue)) {
                // 材料价值为 0 => 无法计算成本
                return ZERO;
            } else {
                V newValue = conversion.arithmeticForConversion.add(value, ingredientValue);
                // 只有在值真的变化或 ingredientValue 为 0 时才计入（getFree/零 的 add 会返回原对象）
                if (value != newValue || conversion.arithmeticForConversion.isZero(ingredientValue)) {
                    value = newValue;
                    if (arithmetic.isGreaterThanZero(ingredientValue) && amount > 0) {
                        hasPositiveIngredientValues = true;
                    }
                    allIngredientsAreFree = false;
                }
            }
        }
        // 全部材料 free，或负数量材料（容器回收）把总成本压到 <= 0：该产物是 free
        if (allIngredientsAreFree || (hasPositiveIngredientValues && arithmetic.isLessThanEqualZero(value))) {
            return conversion.arithmeticForConversion.getFree();
        }
        return value;
    }
}
