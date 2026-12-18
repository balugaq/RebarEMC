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
package com.balugaq.rebaremc.core.managers;

import co.aikar.commands.PaperCommandManager;
import com.balugaq.rebaremc.core.commands.RebarEMCCommands;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import lombok.Getter;
import org.jspecify.annotations.NullMarked;

/**
 * 基于 ACF 注解驱动的命令注册，卸载时对称反注册，避免 reload 残留重复命令。
 *
 * @author balugaq
 */
@Getter
@NullMarked
public class CommandManager implements IManager {
    private final RebarEMCPlugin plugin;
    private PaperCommandManager acf;

    public CommandManager(RebarEMCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void setup() {
        acf = new PaperCommandManager(plugin);
        acf.registerCommand(new RebarEMCCommands());
    }

    @Override
    public void shutdown() {
        if (acf != null) {
            acf.unregisterCommands();
            acf = null;
        }
    }
}
