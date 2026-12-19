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
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/**
 * 单个玩家的出站封包拦截：把包里的物品副本换成带 EMC Lore 的副本，连接侧永不感知真实物品被改动。
 *
 * @author balugaq
 */
@NullMarked
public final class PacketDisplayHandler extends ChannelDuplexHandler {
    public static final String HANDLER_NAME = "rebaremc_display";

    private final NmsBridge bridge;
    private final Channel channel;
    private final Function<ItemStack, @Nullable ItemStack> decorator;
    private final AtomicBoolean failedOnce = new AtomicBoolean();

    PacketDisplayHandler(NmsBridge bridge, Channel channel, Function<ItemStack, @Nullable ItemStack> decorator) {
        this.bridge = bridge;
        this.channel = channel;
        this.decorator = decorator;
    }

    public void register() {
        var pipeline = channel.pipeline();
        if (pipeline.get(HANDLER_NAME) != null) {
            pipeline.remove(HANDLER_NAME);
        }
        if (pipeline.get("packet_handler") == null) {
            Debug.debug("packet_handler not ready, skip EMC display handler registration");
            return;
        }
        pipeline.addBefore("packet_handler", HANDLER_NAME, this);
    }

    public void unregister() {
        try {
            channel.eventLoop().execute(() -> {
                try {
                    var pipeline = channel.pipeline();
                    if (pipeline.get(HANDLER_NAME) == this) {
                        pipeline.remove(this);
                    }
                } catch (Throwable ignored) {
                    // 连接已断开时管线可能已销毁
                }
            });
        } catch (Throwable ignored) {
            // channel 已关闭
        }
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        Object outgoing = msg;
        try {
            Object rewritten = bridge.rewritePacket(msg, decorator);
            if (rewritten != null) {
                outgoing = rewritten;
            }
        } catch (Throwable t) {
            // 任何反射/数据错误都只降级为原包直发，绝不能让玩家掉线
            if (failedOnce.compareAndSet(false, true)) {
                Debug.warning("EMC display packet rewrite failed, falling back to pass-through: " + t);
            } else {
                Debug.debug("EMC display packet rewrite failed: " + t);
            }
        }
        super.write(ctx, outgoing, promise);
    }
}
