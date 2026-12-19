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

import com.balugaq.rebaremc.core.managers.EmcGraphManager;
import com.balugaq.rebaremc.core.managers.TransmutationManager;
import com.balugaq.rebaremc.core.stack.ItemStackKey;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Messages;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import xyz.xenondevs.invui.Click;
import xyz.xenondevs.invui.gui.Markers;
import xyz.xenondevs.invui.gui.PagedGui;
import xyz.xenondevs.invui.item.AbstractItem;
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemProvider;
import xyz.xenondevs.invui.window.Window;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 转化桌界面：燃烧主手物品换 EMC、分页浏览已学习物品并花费 EMC 取出。
 * 使用 Rebar 运行时提供的 invui，不额外 shade 依赖。
 *
 * @author balugaq
 */
@NullMarked
public final class TransmutationGui {
    private static final int HEADER_SLOT_BALANCE = 0;
    private static final int HEADER_SLOT_BURN = 4;
    private static final int HEADER_SLOT_INFO = 8;

    private final RebarEMCPlugin plugin;
    private final Player player;
    private final PagedGui<Item> gui;

    private TransmutationGui(RebarEMCPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.gui = PagedGui.itemsBuilder()
                .setStructure(
                        "x x x x x x x x x",
                        ". . . . . . . . .",
                        ". . . . . . . . .",
                        ". . . . . . . . .",
                        ". . . . . . . . .",
                        "x x p x x x n x x")
                .addIngredient('x', GuiItems.background())
                .addIngredient('.', Markers.CONTENT_LIST_SLOT_HORIZONTAL)
                .addIngredient('p', GuiItems.pagePrevious())
                .addIngredient('n', GuiItems.pageNext())
                .setContent(buildContent())
                .build();
        gui.setItem(HEADER_SLOT_BALANCE, new BalanceItem());
        gui.setItem(HEADER_SLOT_BURN, new BurnItem());
        gui.setItem(HEADER_SLOT_INFO, new InfoItem());
    }

    public static void open(Player player) {
        RebarEMCPlugin plugin = RebarEMCPlugin.getInstance();
        TransmutationManager manager = plugin.getTransmutationManager();
        if (manager == null || !manager.isEnabled()) {
            return;
        }
        new TransmutationGui(plugin, player).show();
    }

    private void show() {
        Window.builder()
                .setUpperGui(gui)
                .setTitle(Messages.render(player.locale(), Messages.KEY_GUI_TITLE))
                .setViewer(player)
                .build()
                .open();
    }

    private List<Item> buildContent() {
        List<ItemStack> prototypes = collectPrototypes();
        prototypes.sort(Comparator.<ItemStack>comparingLong(this::emcOf).reversed()
                .thenComparing(stack -> stack.getType().name()));
        List<Item> items = new ArrayList<>(prototypes.size());
        for (ItemStack prototype : prototypes) {
            items.add(new EntryItem(prototype));
        }
        return items;
    }

    private List<ItemStack> collectPrototypes() {
        TransmutationManager manager = plugin.getTransmutationManager();
        if (manager == null) {
            return new ArrayList<>();
        }
        if (manager.isRequireLearned()) {
            return new ArrayList<>(manager.getLearnedItems(player.getUniqueId()));
        }
        List<ItemStack> all = new ArrayList<>();
        EmcGraphManager graph = plugin.getEmcGraphManager();
        if (graph == null) {
            return all;
        }
        for (Map.Entry<ItemStackKey, Long> entry : graph.getEmcMap().entrySet()) {
            Long value = entry.getValue();
            if (value == null || value <= 0L) {
                continue;
            }
            ItemStackKey key = entry.getKey();
            if (key.hasComponents()) {
                continue;
            }
            Material material = key.getMaterial();
            if (!material.isItem() || material.isAir()) {
                continue;
            }
            all.add(new ItemStack(material));
        }
        return all;
    }

    private long emcOf(ItemStack stack) {
        EmcGraphManager graph = plugin.getEmcGraphManager();
        return graph == null ? 0L : graph.getEmc(stack);
    }

    private void refreshContent() {
        int page = gui.getPage();
        gui.setContent(buildContent());
        int maxPage = Math.max(0, gui.getPageCount() - 1);
        gui.setPage(Math.min(page, maxPage));
        gui.notifyWindows();
    }

    private static ItemStack withLore(ItemStack source, List<Component> extraLines) {
        ItemStack copy = source.clone();
        List<Component> lines = new ArrayList<>();
        ItemLore existing = copy.getData(DataComponentTypes.LORE);
        if (existing != null) {
            lines.addAll(existing.lines());
        }
        lines.addAll(extraLines);
        copy.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
        return copy;
    }

    private final class BalanceItem extends AbstractItem {
        @Override
        public ItemProvider getItemProvider(Player viewer) {
            TransmutationManager manager = plugin.getTransmutationManager();
            Locale locale = viewer.locale();
            long stored = manager == null ? 0L : manager.getStoredEmc(viewer.getUniqueId());
            int learned = manager == null ? 0 : manager.getLearnedCount(viewer.getUniqueId());
            return new ItemStackBuilder(new ItemStack(Material.EMERALD))
                    .name(Messages.render(locale, Messages.KEY_GUI_BALANCE_NAME))
                    .lore(Messages.render(locale, Messages.KEY_GUI_BALANCE_EMC, "emc", stored),
                            Messages.render(locale, Messages.KEY_GUI_BALANCE_LEARNED, "learned", learned));
        }

        @Override
        public void handleClick(ClickType clickType, Player player, Click click) {
        }
    }

    private final class BurnItem extends AbstractItem {
        @Override
        public ItemProvider getItemProvider(Player viewer) {
            Locale locale = viewer.locale();
            ItemStack hand = viewer.getInventory().getItemInMainHand();
            List<Component> lore = new ArrayList<>();
            if (hand.isEmpty()) {
                lore.add(Messages.render(locale, Messages.KEY_GUI_BURN_LORE_EMPTY));
            } else {
                lore.add(Messages.render(locale, Messages.KEY_GUI_BURN_LORE_HAND, "item", hand.displayName()));
                long value = emcOf(hand);
                if (value > 0L) {
                    lore.add(Messages.render(locale, Messages.KEY_GUI_BURN_LORE_VALUE, "value", value));
                    lore.add(Messages.render(locale, Messages.KEY_GUI_BURN_LORE_TOTAL,
                            "amount", hand.getAmount(),
                            "value", value,
                            "total", TransmutationManager.saturatedMultiply(value, hand.getAmount())));
                } else {
                    lore.add(Messages.render(locale, Messages.KEY_GUI_BURN_LORE_NO_EMC));
                }
            }
            lore.add(Messages.render(locale, Messages.KEY_GUI_BURN_LORE_HINT));
            return new ItemStackBuilder(new ItemStack(Material.FURNACE))
                    .name(Messages.render(locale, Messages.KEY_GUI_BURN_NAME))
                    .lore(lore);
        }

        @Override
        public void handleClick(ClickType clickType, Player player, Click click) {
            TransmutationManager manager = plugin.getTransmutationManager();
            if (manager == null) {
                return;
            }
            TransmutationManager.BurnResult result = manager.burnHeld(player);
            TransmutationFeedback.sendBurn(player, result);
            if (result.status() == TransmutationManager.Status.SUCCESS) {
                refreshContent();
            } else {
                gui.notifyWindows();
            }
        }
    }

    private final class InfoItem extends AbstractItem {
        @Override
        public ItemProvider getItemProvider(Player viewer) {
            Locale locale = viewer.locale();
            return new ItemStackBuilder(new ItemStack(Material.BOOK))
                    .name(Messages.render(locale, Messages.KEY_GUI_INFO_NAME))
                    .lore(Messages.render(locale, Messages.KEY_GUI_INFO_LORE_1),
                            Messages.render(locale, Messages.KEY_GUI_INFO_LORE_2),
                            Messages.render(locale, Messages.KEY_GUI_INFO_LORE_3),
                            Messages.render(locale, Messages.KEY_GUI_INFO_LORE_4));
        }

        @Override
        public void handleClick(ClickType clickType, Player player, Click click) {
        }
    }

    private final class EntryItem extends AbstractItem {
        private final ItemStack prototype;

        private EntryItem(ItemStack prototype) {
            this.prototype = prototype.asOne();
        }

        @Override
        public ItemProvider getItemProvider(Player viewer) {
            Locale locale = viewer.locale();
            long emc = emcOf(prototype);
            List<Component> lore = new ArrayList<>();
            lore.add(Messages.render(locale, Messages.KEY_GUI_ITEM_LORE_VALUE, "value", emc));
            lore.add(Messages.render(locale, Messages.KEY_GUI_ITEM_LORE_LEFT));
            lore.add(Messages.render(locale, Messages.KEY_GUI_ITEM_LORE_RIGHT));
            lore.add(Messages.render(locale, Messages.KEY_GUI_ITEM_LORE_SHIFT));
            return new ItemStackBuilder(withLore(prototype, lore));
        }

        @Override
        public void handleClick(ClickType clickType, Player player, Click click) {
            int maxStack = Math.max(1, prototype.getMaxStackSize());
            int amount = switch (clickType) {
                case LEFT -> 1;
                case RIGHT -> Math.min(16, maxStack);
                case SHIFT_LEFT -> maxStack;
                default -> 0;
            };
            if (amount <= 0) {
                return;
            }
            TransmutationManager manager = plugin.getTransmutationManager();
            if (manager == null) {
                return;
            }
            TransmutationManager.TakeResult result = manager.take(player, prototype, amount);
            TransmutationFeedback.sendTake(player, result);
            if (result.status() == TransmutationManager.Status.SUCCESS) {
                gui.notifyWindows();
            }
        }
    }
}
