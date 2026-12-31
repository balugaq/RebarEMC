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

import com.balugaq.rebaremc.core.display.EmcLore;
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
import org.bukkit.event.inventory.InventoryCreativeEvent;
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

    // 创造模式客户端会把收到的展示副本（含 EMC Lore）原样回传，落库前剥掉，避免污染真实物品
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCreativeSlot(InventoryCreativeEvent event) {
        if (event.isCancelled()) {
            return;
        }
        ItemStack cursor = event.getCursor();
        if (cursor == null || cursor.isEmpty()) {
            return;
        }
        ItemStack cleaned = EmcLore.strip(cursor);
        if (cleaned != null) {
            event.setCursor(cleaned);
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
        ItemStack cleaned = EmcLore.strip(source);
        ItemStack copy = cleaned != null ? cleaned : source.clone();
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
     * 封包路径用：先剥离任何来源的 EMC 展示行，再在独立副本上追加本次唯一的一组 EMC 行。
     * <p>
     * 每次都以「剥净后的物品」为基准重新计算和追加，所以即使客户端把带展示 Lore 的副本
     * 原样回传、或旧版本把多行残留写进了真实物品，显示结果也不会继续叠加。
     *
     * @param view 出站包里的物品（可能仍与真实物品共享底层句柄），本方法不修改它
     * @return 改好的独立副本；无 EMC、显示关闭且没有残留可剥时返回 null 表示不改写
     */
    public @Nullable ItemStack decorateForDisplay(ItemStack view, @Nullable Player viewer) {
        if (!isEnabled()) {
            return null;
        }
        ItemStack stripped = EmcLore.strip(view);
        ItemStack copy = stripped != null ? stripped : view.clone();
        long emc = emcOf(copy);
        if (emc <= 0) {
            // 无 EMC 时不追加新行，但若剥离了旧展示行仍返回干净副本，让客户端上的残留消失
            return stripped;
        }
        Locale locale = viewer == null ? null : viewer.locale();
        List<Component> lines = new ArrayList<>();
        lines.add(loreLine(Messages.render(locale, Messages.KEY_EMC_VALUE, "value", emc)));
        int amount = copy.getAmount();
        if (amount > 1) {
            lines.add(loreLine(Messages.render(locale, Messages.KEY_EMC_TOTAL, "total", emc * amount)));
        }
        appendLore(copy, lines);
        return copy;
    }

    private long emcOf(ItemStack stack) {
        EmcGraphManager graph = plugin.getEmcGraphManager();
        return graph == null ? 0L : graph.getEmc(stack);
    }

    // 原版 Lore 默认斜体，显式关掉让 EMC 行保持正体
    private static Component loreLine(Component line) {
        return Component.textOfChildren(
                line.decoration(TextDecoration.ITALIC, false),
                Component.text(EmcLore.MARKER)
        ).decoration(TextDecoration.ITALIC, false);
    }

    private static void appendLore(ItemStack target, List<Component> newLines) {
        ItemLore lore = target.getData(DataComponentTypes.LORE);
        List<Component> lines = EmcLore.baseLore(lore);
        lines.addAll(newLines);
        target.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
    }
}
