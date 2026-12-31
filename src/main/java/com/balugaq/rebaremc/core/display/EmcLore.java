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

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 展示用 EMC Lore 的识别与剥离工具。
 * <p>
 * EMC 展示只改出站封包里的物品副本，绝不写入真实物品；但创造模式客户端会把带展示 Lore 的副本
 * 经创造槽位包原样回传。为了在任何回传路径（组件结构被归一化、零宽标记丢失等）下都能剥掉
 * 展示行，这里同时识别行尾/行内隐形标记与各语言下已渲染的 EMC 文本行。
 *
 * @author balugaq
 */
@NullMarked
public final class EmcLore {
    /**
     * 追加到 EMC 展示行的零宽空格标记，跟着物品走，用于稳定识别。
     */
    public static final String MARKER = "\u200B";
    // 未渲染的翻译组件经 PlainText 序列化后得到的是翻译键，同样视为展示行
    private static final String EMC_KEY_PREFIX = "rebaremc.message.emc.";
    // 兼容旧版本已追加且无标记的行，以及丢失标记后的已渲染文本行（覆盖内置中英文格式与带千分位的数字）
    private static final Pattern LEGACY_EMC_LORE =
            Pattern.compile("^(?:EMC|总\\s*EMC|Total\\s*EMC)\\s*[:：]\\s*[0-9][0-9,]*$");

    private EmcLore() {
    }

    public static boolean isEmcLoreLine(Component line) {
        String plain = PlainTextComponentSerializer.plainText().serialize(line);
        // 标记不再只认行尾：组件结构经客户端/序列化转换后标记可能落到行内
        if (plain.indexOf(MARKER) >= 0) {
            return true;
        }
        return LEGACY_EMC_LORE.matcher(plain.trim()).matches() || containsEmcTranslation(line);
    }

    private static boolean containsEmcTranslation(Component component) {
        if (component instanceof TranslatableComponent translatable && translatable.key().startsWith(EMC_KEY_PREFIX)) {
            return true;
        }
        for (Component child : component.children()) {
            if (containsEmcTranslation(child)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 剥离已有 EMC 展示行，保留物品原本的 Lore。
     */
    public static List<Component> baseLore(@Nullable ItemLore lore) {
        return lore == null ? new ArrayList<>() : baseLines(lore.lines());
    }

    /**
     * 剥离列表中的 EMC 展示行（纯组件逻辑，便于脱离服务端单测）。
     */
    public static List<Component> baseLines(List<Component> loreLines) {
        List<Component> lines = new ArrayList<>();
        for (Component line : loreLines) {
            if (!isEmcLoreLine(line)) {
                lines.add(line);
            }
        }
        return lines;
    }

    /**
     * 判断 Lore 是否只由 EMC 展示行组成（即这些行是插件注入的展示残留，不算物品自身属性）。
     */
    public static boolean isOnlyDisplayLore(@Nullable ItemLore lore) {
        return lore != null && isOnlyDisplayLines(lore.lines());
    }

    public static boolean isOnlyDisplayLines(List<Component> loreLines) {
        if (loreLines.isEmpty()) {
            return false;
        }
        for (Component line : loreLines) {
            if (!isEmcLoreLine(line)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 返回剥离 EMC 展示行后的物品副本；没有需要剥离的行时返回 null。
     */
    public static @Nullable ItemStack strip(@Nullable ItemStack source) {
        if (source == null || source.isEmpty()) {
            return null;
        }
        ItemLore lore = source.getData(DataComponentTypes.LORE);
        if (lore == null) {
            return null;
        }
        List<Component> base = baseLore(lore);
        if (base.size() == lore.lines().size()) {
            return null;
        }
        ItemStack copy = source.clone();
        if (base.isEmpty()) {
            copy.unsetData(DataComponentTypes.LORE);
        } else {
            copy.setData(DataComponentTypes.LORE, ItemLore.lore(base));
        }
        return copy;
    }
}
