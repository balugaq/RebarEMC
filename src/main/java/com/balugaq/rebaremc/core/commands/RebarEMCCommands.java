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
package com.balugaq.rebaremc.core.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CatchUnknown;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.Subcommand;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Debug;
import com.balugaq.rebaremc.utils.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jspecify.annotations.NullMarked;

/**
 * 根命令：{@code /rebaremc}（别名 {@code /remc}）。
 *
 * @author balugaq
 */
@CommandAlias("rebaremc|remc")
@SuppressWarnings("unused")
@NullMarked
public class RebarEMCCommands extends BaseCommand {

    @Default
    @CatchUnknown
    @Description("Show RebarEMC command help")
    public void onHelp(CommandSender sender) {
        sender.sendMessage(Component.text("RebarEMC - /remc reload"));
    }

    @Subcommand("reload")
    @CommandPermission("rebaremc.reload")
    @Description("Reload RebarEMC config and EMC graph")
    public void onReload(CommandSender sender) {
        try {
            RebarEMCPlugin.getInstance().reload();
            sender.sendMessage(Messages.render(sender instanceof org.bukkit.entity.Player
                ? ((org.bukkit.entity.Player) sender).locale() : null, Messages.KEY_RELOADED));
        } catch (Exception e) {
            Debug.severe(e);
            sender.sendMessage(Messages.render(sender instanceof org.bukkit.entity.Player
                ? ((org.bukkit.entity.Player) sender).locale() : null,
                Messages.KEY_RELOAD_FAILED, "error", e.getMessage()));
        }
    }
}
