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
package com.balugaq.rebaremc.core.stack;

/**
 * EMC 图的节点标识。
 * 节点表示「一个物品（含数据组件指纹）或推导过程中的虚拟节点」，数量不属于节点身份
 * ——数量在转换关系的材料计数里表达。
 *
 * @author balugaq
 */
public interface EmcStack {
    /**
     * 供日志与诊断展示的稳定描述。
     */
    String describe();
}
