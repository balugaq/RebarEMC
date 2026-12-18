/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: src/api/java/moze_intel/projecte/api/mapper/collector/IMappingCollector.java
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

import java.util.Map;

/**
 * 映射收集器：映射器把配方（边）和固定值（原子值）喂进来，图推导器消费它们。
 *
 * @param <T> 节点类型
 * @param <V> 数值类型
 */
public interface IMappingCollector<T, V> {

    /**
     * 添加一条转换关系：{@code ingredientsWithAmount} 的材料总和 / outnumber = output 的价值。
     * 材料数量可以为负（容器回收物以 -1 计入成本）。
     */
    void addConversion(int outnumber, T output, Map<T, Integer> ingredientsWithAmount);

    /**
     * 推导前注入的固定值（原子值/配置值），默认不可被推导覆盖。
     */
    void setValueBefore(T something, V value);

    /**
     * 推导结束后强制覆盖的值。
     */
    void setValueAfter(T something, V value);

    /**
     * 用一条明确的转换关系覆盖该物品的所有其它转换。
     */
    void setValueFromConversion(int outnumber, T something, Map<T, Integer> ingredientsWithAmount);
}
