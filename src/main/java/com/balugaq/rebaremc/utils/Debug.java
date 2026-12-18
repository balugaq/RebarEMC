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
 * @author balugaq
 */
@NullMarked
public final class Debug {
    private static final String PREFIX = "[RebarEMC] ";
    private static RebarEMCPlugin plugin;

    private Debug() {
    }

    public static void init(RebarEMCPlugin plugin) {
        Debug.plugin = plugin;
    }

    public static void log(String message) {
        if (plugin != null) {
            plugin.getLogger().info(PREFIX + message);
        }
    }

    public static void warn(String message) {
        if (plugin != null) {
            plugin.getLogger().warning(PREFIX + message);
        }
    }

    public static void debug(String message) {
        if (plugin != null && plugin.getConfigManager() != null && plugin.getConfigManager().isDebug()) {
            plugin.getLogger().info(PREFIX + "[DEBUG] " + message);
        }
    }
}
