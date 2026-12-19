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
import co.aikar.commands.annotation.Optional;
import co.aikar.commands.annotation.Subcommand;
import com.balugaq.rebaremc.core.diagnostics.EmcDiagnostics;
import com.balugaq.rebaremc.core.gui.TransmutationFeedback;
import com.balugaq.rebaremc.core.gui.TransmutationGui;
import com.balugaq.rebaremc.core.managers.TransmutationManager;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Debug;
import com.balugaq.rebaremc.utils.Materials;
import com.balugaq.rebaremc.utils.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 根命令：{@code /rebaremc}（别名 {@code /remc}）。
 *
 * @author balugaq
 */
@CommandAlias("rebaremc|remc")
@SuppressWarnings("unused")
@NullMarked
public class RebarEMCCommands extends BaseCommand {
    private static final int LIST_LIMIT = 50;

    @Default
    @CatchUnknown
    @Description("Show RebarEMC command help")
    public void onHelp(CommandSender sender) {
        sender.sendMessage(Component.text("RebarEMC - /remc query [item] | /remc transmute | /remc burn | /remc take <item> [amount] | /remc balance | /remc reload | /remc diagnose [unmapped|skipped]"));
    }

    @Subcommand("query")
    @Description("Query the EMC value of the held item or a given item id")
    public void onQuery(CommandSender sender, @Optional @Nullable String item) {
        Locale locale = localeOf(sender);
        if (item != null) {
            Material material = Materials.resolve(item);
            if (material == null || !material.isItem()) {
                sender.sendMessage(Messages.render(locale, Messages.KEY_QUERY_UNKNOWN_ITEM, "item", item));
                return;
            }
            sendQueryResult(sender, locale, new ItemStack(material));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_QUERY_USAGE));
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.isEmpty()) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_QUERY_EMPTY_HAND));
            return;
        }
        sendQueryResult(sender, locale, hand);
    }

    private static void sendQueryResult(CommandSender sender, @Nullable Locale locale, ItemStack stack) {
        long emc = RebarEMCPlugin.getInstance().getEmcGraphManager() == null
                ? 0L
                : RebarEMCPlugin.getInstance().getEmcGraphManager().getEmc(stack);
        Component name = stack.displayName();
        if (emc <= 0) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_QUERY_NO_EMC, "item", name));
            return;
        }
        int amount = Math.max(1, stack.getAmount());
        sender.sendMessage(Messages.render(locale, Messages.KEY_QUERY_RESULT,
                "item", name, "value", emc, "amount", amount, "total", emc * amount));
    }

    @Subcommand("transmute")
    @Description("Open the transmutation table")
    public void onTransmute(CommandSender sender) {
        Locale locale = localeOf(sender);
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_PLAYER_ONLY));
            return;
        }
        TransmutationManager manager = RebarEMCPlugin.getInstance().getTransmutationManager();
        if (manager == null || !manager.isEnabled()) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_DISABLED));
            return;
        }
        TransmutationGui.open(player);
    }

    @Subcommand("burn")
    @Description("Transmute the held item into stored EMC and learn it")
    public void onBurn(CommandSender sender) {
        Locale locale = localeOf(sender);
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_PLAYER_ONLY));
            return;
        }
        TransmutationManager manager = RebarEMCPlugin.getInstance().getTransmutationManager();
        if (manager == null || !manager.isEnabled()) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_DISABLED));
            return;
        }
        TransmutationFeedback.sendBurn(player, manager.burnHeld(player));
    }

    @Subcommand("take")
    @Description("Take items from stored EMC")
    public void onTake(CommandSender sender, String item, @Optional @Nullable Integer amount) {
        Locale locale = localeOf(sender);
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_PLAYER_ONLY));
            return;
        }
        TransmutationManager manager = RebarEMCPlugin.getInstance().getTransmutationManager();
        if (manager == null || !manager.isEnabled()) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_DISABLED));
            return;
        }
        Material material = Materials.resolve(item);
        if (material == null || !material.isItem() || material.isAir()) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_TAKE_UNKNOWN_ITEM, "item", item));
            return;
        }
        int requested = amount == null ? 1 : amount;
        if (requested <= 0) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_TAKE_INVALID_AMOUNT, "amount", requested));
            return;
        }
        TransmutationFeedback.sendTake(player, manager.take(player, new ItemStack(material), requested));
    }

    @Subcommand("balance")
    @Description("Show stored transmutation EMC balance")
    public void onBalance(CommandSender sender) {
        Locale locale = localeOf(sender);
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_PLAYER_ONLY));
            return;
        }
        TransmutationManager manager = RebarEMCPlugin.getInstance().getTransmutationManager();
        if (manager == null || !manager.isEnabled()) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_DISABLED));
            return;
        }
        sender.sendMessage(Messages.render(locale, Messages.KEY_TRANSMUTE_BALANCE,
                "emc", manager.getStoredEmc(player.getUniqueId()),
                "learned", manager.getLearnedCount(player.getUniqueId())));
    }

    @Subcommand("reload")
    @CommandPermission("rebaremc.reload")
    @Description("Reload RebarEMC config and EMC graph")
    public void onReload(CommandSender sender) {
        Locale locale = localeOf(sender);
        try {
            RebarEMCPlugin.getInstance().reload();
            sender.sendMessage(Messages.render(locale, Messages.KEY_RELOADED));
        } catch (Exception e) {
            Debug.severe(e);
            sender.sendMessage(Messages.render(locale, Messages.KEY_RELOAD_FAILED, "error", e.getMessage()));
        }
    }

    @Subcommand("diagnose")
    @CommandPermission("rebaremc.diagnose")
    @Description("Show EMC mapping diagnostics")
    public void onDiagnose(CommandSender sender, @Optional @Nullable String topic) {
        Locale locale = localeOf(sender);
        EmcDiagnostics diagnostics = RebarEMCPlugin.getInstance().getEmcGraphManager() == null
                ? null
                : RebarEMCPlugin.getInstance().getEmcGraphManager().getDiagnostics();
        if (diagnostics == null) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_DIAGNOSE_UNAVAILABLE));
            return;
        }
        String key = topic == null ? "" : topic.trim().toLowerCase(Locale.ROOT);
        switch (key) {
            case "" -> sendSummary(sender, locale, diagnostics);
            case "unmapped" -> sendList(sender, locale, Messages.KEY_DIAGNOSE_UNMAPPED_HEADER, diagnostics.getUnmappedItems());
            case "skipped" -> sendList(sender, locale, Messages.KEY_DIAGNOSE_SKIPPED_HEADER, combinedSkipped(diagnostics));
            default -> sender.sendMessage(Messages.render(locale, Messages.KEY_DIAGNOSE_UNKNOWN_TOPIC, "topic", topic));
        }
    }

    private static void sendSummary(CommandSender sender, @Nullable Locale locale, EmcDiagnostics d) {
        int total = d.getTotalItemMaterials();
        int mapped = d.getMappedMaterials();
        String percent = total == 0 ? "0.0%" : String.format(Locale.ROOT, "%.1f%%", mapped * 100.0 / total);
        sender.sendMessage(Messages.render(locale, Messages.KEY_DIAGNOSE_HEADER, "duration", d.getDurationMs()));
        sender.sendMessage(Messages.render(locale, Messages.KEY_DIAGNOSE_ITEMS,
                "mapped", mapped, "total", total, "percent", percent, "unmapped", d.getUnmappedItems().size()));
        sender.sendMessage(Messages.render(locale, Messages.KEY_DIAGNOSE_BASELINE,
                "items", d.getBaselineItemAnchors(),
                "tags", d.getBaselineTagAnchors(),
                "expanded", d.getBaselineExpandedTagEntries(),
                "unknown_items", d.getBaselineUnknownItems().size(),
                "unknown_tags", d.getBaselineUnknownTags().size()));
        sender.sendMessage(Messages.render(locale, Messages.KEY_DIAGNOSE_RECIPES,
                "mapped", d.getMappedRecipes(),
                "skipped", d.getSkippedRecipes(),
                "unhandled", d.getUnhandledRecipes()));
    }

    private static void sendList(CommandSender sender, @Nullable Locale locale, String headerKey, List<String> entries) {
        int shown = Math.min(LIST_LIMIT, entries.size());
        sender.sendMessage(Messages.render(locale, headerKey, "shown", shown, "total", entries.size()));
        for (int i = 0; i < shown; i++) {
            sender.sendMessage(Messages.render(locale, Messages.KEY_DIAGNOSE_ENTRY, "entry", entries.get(i)));
        }
    }

    private static List<String> combinedSkipped(EmcDiagnostics diagnostics) {
        List<String> combined = new ArrayList<>(diagnostics.getSkippedRecipeDetails().size() + diagnostics.getUnhandledRecipeDetails().size());
        combined.addAll(diagnostics.getSkippedRecipeDetails());
        combined.addAll(diagnostics.getUnhandledRecipeDetails());
        return combined;
    }

    private static @Nullable Locale localeOf(CommandSender sender) {
        return sender instanceof Player player ? player.locale() : null;
    }
}
