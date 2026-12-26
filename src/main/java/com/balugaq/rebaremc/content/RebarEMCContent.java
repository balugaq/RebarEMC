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
package com.balugaq.rebaremc.content;

import org.jspecify.annotations.NullMarked;

/**
 * 内容注册入口：Rebar 注册表重复键会抛异常，而 {@code /remc reload} 走的是 onDisable+onEnable
 * （不触发 Rebar 的反注册监听），所以只在首次启动注册一次。
 *
 * @author balugaq
 */
@NullMarked
public final class RebarEMCContent {
    private RebarEMCContent() {
    }

    private static boolean registered;

    public static void register() {
        if (registered) {
            return;
        }
        RebarEMCItems.initialize();
        RebarEMCPages.initialise();
        registered = true;
    }
}
