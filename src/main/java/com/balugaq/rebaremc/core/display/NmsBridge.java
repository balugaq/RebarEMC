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

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Paper 26.3（Mojang 映射运行时）内部类的反射桥接：从出战包里取出物品、替换成展示了 EMC Lore 的副本。
 * <p>
 * 不引用任何 NMS 类型到编译期；定位不到内部类时整体降级，不影响插件其它功能。
 *
 * @author balugaq
 */
@NullMarked
final class NmsBridge {
    private final Class<?> itemStackClass;
    private final Method asBukkitCopy;
    private final Method asNMSCopy;

    private final Class<?> pairClass;
    private final Method pairFirst;
    private final Method pairSecond;
    private final Constructor<?> pairCtor;

    private final Class<?> dataValueClass;
    private final Method dataValueId;
    private final Method dataValueSerializer;
    private final Method dataValueValue;
    private final Constructor<?> dataValueCtor;

    private final Class<?> contentClass;
    private final Method contentId;
    private final Method contentState;
    private final Method contentItems;
    private final Method contentCarried;
    private final Constructor<?> contentCtor;

    private final Class<?> slotClass;
    private final Method slotContainerId;
    private final Method slotStateId;
    private final Method slotSlot;
    private final Method slotItem;
    private final Constructor<?> slotCtor;

    private final Class<?> cursorClass;
    private final Method cursorContents;
    private final Constructor<?> cursorCtor;

    private final Class<?> playerInventoryClass;
    private final Method playerInventorySlot;
    private final Method playerInventoryContents;
    private final Constructor<?> playerInventoryCtor;

    private final Class<?> equipmentClass;
    private final Method equipmentEntity;
    private final Method equipmentSlots;
    private final Constructor<?> equipmentCtor;

    private final Class<?> bundleClass;
    private final Method bundleSubPackets;
    private final Constructor<?> bundleCtor;

    private final Class<?> entityDataClass;
    private final Method entityDataId;
    private final Method entityDataItems;
    private final Constructor<?> entityDataCtor;

    private NmsBridge() throws Exception {
        Class<?> craftItemStack = Class.forName("org.bukkit.craftbukkit.inventory.CraftItemStack");
        itemStackClass = Class.forName("net.minecraft.world.item.ItemStack");
        asNMSCopy = craftItemStack.getMethod("asNMSCopy", ItemStack.class);
        Method copyMethod = null;
        for (Method method : craftItemStack.getMethods()) {
            if (method.getName().equals("asBukkitCopy")
                    && method.getParameterCount() == 1
                    && method.getReturnType() == ItemStack.class) {
                copyMethod = method;
                break;
            }
        }
        if (copyMethod == null) {
            throw new NoSuchMethodException("CraftItemStack.asBukkitCopy");
        }
        asBukkitCopy = copyMethod;

        pairClass = Class.forName("com.mojang.datafixers.util.Pair");
        pairFirst = pairClass.getMethod("getFirst");
        pairSecond = pairClass.getMethod("getSecond");
        pairCtor = pairClass.getConstructor(Object.class, Object.class);

        dataValueClass = Class.forName("net.minecraft.network.syncher.SynchedEntityData$DataValue");
        dataValueId = dataValueClass.getMethod("id");
        dataValueSerializer = dataValueClass.getMethod("serializer");
        dataValueValue = dataValueClass.getMethod("value");
        dataValueCtor = dataValueClass.getConstructor(
                int.class, Class.forName("net.minecraft.network.syncher.EntityDataSerializer"), Object.class);

        contentClass = Class.forName("net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket");
        contentId = contentClass.getMethod("containerId");
        contentState = contentClass.getMethod("stateId");
        contentItems = contentClass.getMethod("items");
        contentCarried = contentClass.getMethod("carriedItem");
        contentCtor = contentClass.getConstructor(int.class, int.class, List.class, itemStackClass);

        slotClass = Class.forName("net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket");
        slotContainerId = slotClass.getMethod("getContainerId");
        slotStateId = slotClass.getMethod("getStateId");
        slotSlot = slotClass.getMethod("getSlot");
        slotItem = slotClass.getMethod("getItem");
        slotCtor = slotClass.getConstructor(int.class, int.class, int.class, itemStackClass);

        cursorClass = Class.forName("net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket");
        cursorContents = cursorClass.getMethod("contents");
        cursorCtor = cursorClass.getConstructor(itemStackClass);

        playerInventoryClass = Class.forName("net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket");
        playerInventorySlot = playerInventoryClass.getMethod("slot");
        playerInventoryContents = playerInventoryClass.getMethod("contents");
        playerInventoryCtor = playerInventoryClass.getConstructor(int.class, itemStackClass);

        equipmentClass = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket");
        equipmentEntity = equipmentClass.getMethod("getEntity");
        equipmentSlots = equipmentClass.getMethod("getSlots");
        equipmentCtor = equipmentClass.getConstructor(int.class, List.class);

        bundleClass = Class.forName("net.minecraft.network.protocol.game.ClientboundBundlePacket");
        bundleSubPackets = bundleClass.getMethod("subPackets");
        bundleCtor = bundleClass.getConstructor(Iterable.class);

        entityDataClass = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket");
        entityDataId = entityDataClass.getMethod("id");
        entityDataItems = entityDataClass.getMethod("packedItems");
        entityDataCtor = entityDataClass.getConstructor(int.class, List.class);
    }

    static @Nullable NmsBridge create() {
        try {
            return new NmsBridge();
        } catch (Throwable t) {
            Debug.warning("NMS display bridge unavailable: " + t);
            return null;
        }
    }

    /**
     * 从在线玩家的连接里取 Netty Channel；拿不到返回 null。
     */
    @Nullable Channel channelOf(Player player) {
        try {
            Object serverPlayer = player.getClass().getMethod("getHandle").invoke(player);
            Object listener = findField(serverPlayer,
                    type -> type.getName().endsWith("ServerGamePacketListenerImpl"));
            Object connection = findField(listener,
                    type -> type.getName().equals("net.minecraft.network.Connection"));
            Object channel = findField(connection, Channel.class::isAssignableFrom);
            return channel instanceof Channel c ? c : null;
        } catch (Throwable t) {
            Debug.debug("Failed to locate player channel: " + t);
            return null;
        }
    }

    private static Object findField(Object target, Predicate<Class<?>> typeFilter) throws Exception {
        for (Field field : target.getClass().getFields()) {
            if (typeFilter.test(field.getType())) {
                return field.get(target);
            }
        }
        throw new NoSuchFieldException("No matching field on " + target.getClass().getName());
    }

    /**
     * 重写一个出战包；包内没有可展示物品时返回 null（表示原包直发）。
     */
    @Nullable Object rewritePacket(@Nullable Object packet, Function<ItemStack, @Nullable ItemStack> decorator) {
        if (packet == null) {
            return null;
        }
        try {
            if (contentClass.isInstance(packet)) {
                List<?> items = (List<?>) contentItems.invoke(packet);
                Object carried = contentCarried.invoke(packet);
                List<Object> newItems = rewriteList(items, decorator);
                Object newCarried = rewriteValue(carried, decorator);
                if (newItems == null && newCarried == null) {
                    return null;
                }
                return contentCtor.newInstance(
                        contentId.invoke(packet),
                        contentState.invoke(packet),
                        newItems == null ? items : newItems,
                        newCarried == null ? carried : newCarried);
            }
            if (slotClass.isInstance(packet)) {
                Object newItem = rewriteValue(slotItem.invoke(packet), decorator);
                if (newItem == null) {
                    return null;
                }
                return slotCtor.newInstance(
                        slotContainerId.invoke(packet),
                        slotStateId.invoke(packet),
                        slotSlot.invoke(packet),
                        newItem);
            }
            if (cursorClass.isInstance(packet)) {
                Object newContents = rewriteValue(cursorContents.invoke(packet), decorator);
                return newContents == null ? null : cursorCtor.newInstance(newContents);
            }
            if (playerInventoryClass.isInstance(packet)) {
                Object newContents = rewriteValue(playerInventoryContents.invoke(packet), decorator);
                return newContents == null
                        ? null
                        : playerInventoryCtor.newInstance(playerInventorySlot.invoke(packet), newContents);
            }
            if (equipmentClass.isInstance(packet)) {
                List<?> slots = (List<?>) equipmentSlots.invoke(packet);
                List<Object> newSlots = rewriteList(slots, decorator);
                if (newSlots == null) {
                    return null;
                }
                return equipmentCtor.newInstance(equipmentEntity.invoke(packet), newSlots);
            }
            if (bundleClass.isInstance(packet)) {
                Iterable<?> subPackets = (Iterable<?>) bundleSubPackets.invoke(packet);
                List<Object> rewritten = new ArrayList<>();
                boolean changed = false;
                for (Object subPacket : subPackets) {
                    Object newSub = rewritePacket(subPacket, decorator);
                    if (newSub != null) {
                        changed = true;
                        rewritten.add(newSub);
                    } else {
                        rewritten.add(subPacket);
                    }
                }
                return changed ? bundleCtor.newInstance(rewritten) : null;
            }
            if (entityDataClass.isInstance(packet)) {
                List<?> packedItems = (List<?>) entityDataItems.invoke(packet);
                List<Object> newItems = rewriteList(packedItems, decorator);
                if (newItems == null) {
                    return null;
                }
                return entityDataCtor.newInstance(entityDataId.invoke(packet), newItems);
            }
        } catch (Throwable t) {
            Debug.debug("Packet rewrite failed for " + packet.getClass().getName() + ": " + t);
        }
        return null;
    }

    private @Nullable Object rewriteValue(@Nullable Object value, Function<ItemStack, @Nullable ItemStack> decorator) {
        if (value == null) {
            return null;
        }
        if (itemStackClass.isInstance(value)) {
            return decorateItem(value, decorator);
        }
        if (dataValueClass.isInstance(value)) {
            try {
                Object inner = dataValueValue.invoke(value);
                Object newInner = rewriteValue(inner, decorator);
                if (newInner == null) {
                    return null;
                }
                return dataValueCtor.newInstance(
                        dataValueId.invoke(value), dataValueSerializer.invoke(value), newInner);
            } catch (Throwable t) {
                Debug.debug("DataValue rewrite failed: " + t);
                return null;
            }
        }
        if (pairClass.isInstance(value)) {
            try {
                Object first = pairFirst.invoke(value);
                Object second = pairSecond.invoke(value);
                Object newFirst = rewriteValue(first, decorator);
                Object newSecond = rewriteValue(second, decorator);
                if (newFirst == null && newSecond == null) {
                    return null;
                }
                return pairCtor.newInstance(
                        newFirst == null ? first : newFirst,
                        newSecond == null ? second : newSecond);
            } catch (Throwable t) {
                Debug.debug("Pair rewrite failed: " + t);
                return null;
            }
        }
        if (value instanceof Iterable<?> iterable) {
            List<Object> elements = new ArrayList<>();
            for (Object element : iterable) {
                elements.add(element);
            }
            return rewriteList(elements, decorator);
        }
        return null;
    }

    private @Nullable List<Object> rewriteList(@Nullable List<?> list, Function<ItemStack, @Nullable ItemStack> decorator) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        List<Object> result = null;
        for (int i = 0; i < list.size(); i++) {
            Object element = list.get(i);
            Object rewritten = rewriteValue(element, decorator);
            if (rewritten != null) {
                if (result == null) {
                    result = new ArrayList<>(list.size());
                    for (int j = 0; j < i; j++) {
                        result.add(list.get(j));
                    }
                }
                result.add(rewritten);
            } else if (result != null) {
                result.add(element);
            }
        }
        return result;
    }

    /**
     * 出站物品可能是服务端真实物品的引用：先转成 Bukkit 侧独立副本（再 clone 一次，防 asBukkitCopy
     * 返回镜像/共享句柄时装饰写回真实物品），交给装饰器，最后生成新的 NMS 副本回填，绝不改原物品。
     */
    private @Nullable Object decorateItem(Object nmsStack, Function<ItemStack, @Nullable ItemStack> decorator) {
        try {
            Object bukkitCopy = asBukkitCopy.invoke(null, nmsStack);
            if (!(bukkitCopy instanceof ItemStack stack) || stack.isEmpty()) {
                return null;
            }
            ItemStack decorated = decorator.apply(stack.clone());
            if (decorated == null) {
                return null;
            }
            return asNMSCopy.invoke(null, decorated);
        } catch (Throwable t) {
            Debug.debug("Item decoration failed: " + t);
            return null;
        }
    }
}
