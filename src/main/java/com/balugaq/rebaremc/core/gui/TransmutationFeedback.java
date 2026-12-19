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
package com.balugaq.rebaremc.core.gui;

import com.balugaq.rebaremc.core.managers.TransmutationManager;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;

import java.util.Locale;

/**
 * 转化/取出结果的本地化反馈，GUI 与命令共用。
 *
 * @author balugaq
 */
@NullMarked
public final class TransmutationFeedback {
    private TransmutationFeedback() {
    }

    public static void sendBurn(Player player, TransmutationManager.BurnResult result) {
        Locale locale = player.locale();
        Component name = result.item().isEmpty() ? Component.empty() : result.item().displayName();
        switch (result.status()) {
            case SUCCESS -> player.sendActionBar(Messages.render(locale, Messages.KEY_TRANSMUTE_BURN_SUCCESS,
                    "item", name, "amount", result.amount(), "emc", result.added()));
            case EMPTY_HAND -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_BURN_EMPTY_HAND));
            case NO_EMC -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_BURN_NO_EMC, "item", name));
            case STORAGE_FULL -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_BURN_FULL,
                    "max", maxEmc()));
            case DISABLED -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_DISABLED));
            default -> {
            }
        }
    }

    public static void sendTake(Player player, TransmutationManager.TakeResult result) {
        Locale locale = player.locale();
        Component name = result.item().isEmpty() ? Component.empty() : result.item().displayName();
        switch (result.status()) {
            case SUCCESS -> player.sendActionBar(Messages.render(locale, Messages.KEY_TRANSMUTE_TAKE_SUCCESS,
                    "item", name, "amount", result.taken(), "cost", result.cost()));
            case NOT_LEARNED -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_TAKE_NOT_LEARNED, "item", name));
            case NO_EMC -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_TAKE_NO_EMC, "item", name));
            case INSUFFICIENT_EMC -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_TAKE_INSUFFICIENT,
                    "cost", result.cost(), "emc", result.balance()));
            case INVALID_AMOUNT -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_TAKE_INVALID_AMOUNT,
                    "amount", result.requested()));
            case DISABLED -> player.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_DISABLED));
            default -> {
            }
        }
    }

    private static long maxEmc() {
        TransmutationManager manager = RebarEMCPlugin.getInstance().getTransmutationManager();
        return manager == null ? 0L : manager.maxEmc();
    }
}
