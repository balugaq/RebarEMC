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
package com.balugaq.rebaremc.core.mappers;

import com.balugaq.rebaremc.core.collector.IMappingCollector;
import com.balugaq.rebaremc.core.stack.EmcStack;

/**
 * EMC 映射器：把某类数据来源（原子值配置、配方等）喂给收集器。
 *
 * @author balugaq
 */
public interface IEmcMapper {

    /**
     * 映射器名称，用于日志和诊断。
     */
    String getName();

    /**
     * 收集映射并写入收集器。
     */
    void addMappings(IMappingCollector<EmcStack, Long> mapper);
}
