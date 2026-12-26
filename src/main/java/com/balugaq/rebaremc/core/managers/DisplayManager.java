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

import com.balugaq.rebaremc.core.display.PacketDisplayService;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Debug;
import com.balugaq.rebaremc.utils.Messages;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * EMC 显示：通过出站封包替换玩家看到的物品副本来追加 EMC Lore，绝不改动服务端的真实物品。
 * <p>
 * 文本走 Rebar 的 Translator，按观看者 {@link Player#locale()} 渲染；底层封包拦截在
 * {@link PacketDisplayService}，初始化失败时只降级为不显示，不影响其它功能。
 *
 * @author balugaq
 */
@SuppressWarnings("unused")
@NullMarked
public class DisplayManager implements IManager, Listener {
    private final RebarEMCPlugin plugin;
    private @Nullable PacketDisplayService packets;

    public DisplayManager(RebarEMCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void setup() {
        packets = new PacketDisplayService();
        if (!packets.isAvailable()) {
            Debug.warning("EMC packet display disabled: NMS bridge unavailable");
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (Player player : Bukkit.getOnlinePlayers()) {
            registerPlayer(player);
        }
    }

    @Override
    public void shutdown() {
        HandlerList.unregisterAll(this);
        if (packets != null) {
            packets.shutdown();
            packets = null;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        registerPlayer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (packets != null) {
            packets.unregister(event.getPlayer());
        }
    }

    private void registerPlayer(Player player) {
        if (packets == null) {
            return;
        }
        packets.register(player, stack -> isEnabled() ? decorateForDisplay(stack, player) : null);
        Debug.debug("Registered EMC display handler for " + player.getName());
        // 加入事件时初始背包包可能已经发出，补发一次让登录时就看到 EMC
        player.updateInventory();
    }

    public boolean isEnabled() {
        return plugin.getConfigManager() != null && plugin.getConfigManager().isEnableDisplay();
    }

    /**
     * 生成带 EMC 显示的物品副本，原物品不受影响；用于命令/后续 GUI 等需要 Bukkit 物品的场景。
     *
     * @param source 真实物品，仅读取不修改
     * @param viewer 观看者，决定语言；null 时用插件默认语言渲染
     * @return 追加了 EMC Lore 的副本
     */
    public ItemStack decorate(ItemStack source, @Nullable Player viewer) {
        ItemStack copy = source.clone();
        long emc = emcOf(copy);
        Locale locale = viewer == null ? null : viewer.locale();
        List<Component> lines = new ArrayList<>();
        if (emc > 0) {
            lines.add(loreLine(Messages.render(locale, Messages.KEY_EMC_VALUE, "value", emc)));
            int amount = copy.getAmount();
            if (amount > 1) {
                lines.add(loreLine(Messages.render(locale, Messages.KEY_EMC_TOTAL, "total", emc * amount)));
            }
        } else {
            lines.add(loreLine(Messages.render(locale, Messages.KEY_EMC_NONE)));
        }
        appendLore(copy, lines);
        return copy;
    }

    /**
     * 封包路径用：传入的是已经与真实物品分离的副本，直接在副本上追加 Lore。
     *
     * @return 改好的同一副本；无 EMC（或显示关闭）时返回 null 表示不改写
     */
    public @Nullable ItemStack decorateForDisplay(ItemStack view, @Nullable Player viewer) {
        if (!isEnabled()) {
            return null;
        }
        long emc = emcOf(view);
        if (emc <= 0) {
            return null;
        }
        Locale locale = viewer == null ? null : viewer.locale();
        List<Component> lines = new ArrayList<>();
        lines.add(loreLine(Messages.render(locale, Messages.KEY_EMC_VALUE, "value", emc)));
        int amount = view.getAmount();
        if (amount > 1) {
            lines.add(loreLine(Messages.render(locale, Messages.KEY_EMC_TOTAL, "total", emc * amount)));
        }
        appendLore(view, lines);
        return view;
    }

    private long emcOf(ItemStack stack) {
        EmcGraphManager graph = plugin.getEmcGraphManager();
        return graph == null ? 0L : graph.getEmc(stack);
    }

    // 原版 Lore 默认斜体，显式关掉让 EMC 行保持正体
    private static Component loreLine(Component line) {
        return line.decoration(TextDecoration.ITALIC, false);
    }

    private static void appendLore(ItemStack target, List<Component> newLines) {
        ItemLore lore = target.getData(DataComponentTypes.LORE);
        List<Component> lines = new ArrayList<>();
        if (lore != null) {
            lines.addAll(lore.lines());
        }
        lines.addAll(newLines);
        target.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
    }
}
