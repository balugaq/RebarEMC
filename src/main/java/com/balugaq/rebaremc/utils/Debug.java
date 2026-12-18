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
package com.balugaq.rebaremc.utils;

import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import org.jspecify.annotations.NullMarked;

/**
 * 日志封装，转发到插件 logger（logger 自带插件名前缀，不重复添加）。
 *
 * @author balugaq
 */
@SuppressWarnings("unused")
@NullMarked
public final class Debug {
    private static RebarEMCPlugin plugin;

    private Debug() {
    }

    public static void init(RebarEMCPlugin plugin) {
        Debug.plugin = plugin;
    }

    public static void info(String message) {
        if (plugin != null) {
            plugin.getLogger().info(message);
        }
    }

    public static void info(Object object) {
        info(String.valueOf(object));
    }

    public static void warning(String message) {
        if (plugin != null) {
            plugin.getLogger().warning(message);
        }
    }

    public static void warning(Object object) {
        warning(String.valueOf(object));
    }

    public static void severe(String message) {
        if (plugin != null) {
            plugin.getLogger().severe(message);
        }
    }

    public static void severe(Throwable throwable) {
        if (plugin != null) {
            plugin.getLogger().severe(java.util.Arrays.toString(throwable.getStackTrace()));
        }
    }

    /**
     * 调试日志复用 info 输出，仅在 config 的 debug 开关打开时打印。
     */
    public static void debug(String message) {
        if (plugin != null && plugin.getConfigManager() != null && plugin.getConfigManager().isDebug()) {
            info("[DEBUG] " + message);
        }
    }
}
