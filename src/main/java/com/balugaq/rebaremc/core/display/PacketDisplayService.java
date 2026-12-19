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
package com.balugaq.rebaremc.core.display;

import com.balugaq.rebaremc.utils.Debug;
import io.netty.channel.Channel;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * 按玩家维护出站封包处理器；底层 NMS 反射桥接初始化失败时整体不可用并降级。
 *
 * @author balugaq
 */
@NullMarked
public final class PacketDisplayService {
    private final @Nullable NmsBridge bridge;
    private final Map<UUID, PacketDisplayHandler> handlers = new ConcurrentHashMap<>();

    public PacketDisplayService() {
        this.bridge = NmsBridge.create();
    }

    public boolean isAvailable() {
        return bridge != null;
    }

    public void register(Player player, Function<ItemStack, @Nullable ItemStack> decorator) {
        if (bridge == null || handlers.containsKey(player.getUniqueId())) {
            return;
        }
        try {
            Channel channel = bridge.channelOf(player);
            if (channel == null) {
                Debug.debug("Player channel unavailable for " + player.getName() + ", skip EMC display");
                return;
            }
            PacketDisplayHandler handler = new PacketDisplayHandler(bridge, channel, decorator);
            handler.register();
            handlers.put(player.getUniqueId(), handler);
        } catch (Throwable t) {
            Debug.warning("Failed to register EMC display handler for " + player.getName() + ": " + t);
        }
    }

    public void unregister(Player player) {
        PacketDisplayHandler handler = handlers.remove(player.getUniqueId());
        if (handler != null) {
            handler.unregister();
        }
    }

    public void shutdown() {
        for (PacketDisplayHandler handler : handlers.values()) {
            handler.unregister();
        }
        handlers.clear();
    }
}
