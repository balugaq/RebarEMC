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
 * 以任意字符串为身份的节点。
 * 用于配方的「多选一」候选集合（如标签材料）——对应 ProjectE 的 NSSFake。
 *
 * @author balugaq
 */
public record FakeEmcStack(String key) implements EmcStack {
    @Override
    public String describe() {
        return "fake:" + key;
    }
}
