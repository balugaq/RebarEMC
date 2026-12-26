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
package com.balugaq.rebaremc.utils;

import io.github.pylonmc.rebar.i18n.RebarArgument;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.translation.GlobalTranslator;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 多语言入口，翻译键由 Rebar 注册的 Translator 解析。
 *
 * @author balugaq
 */
@SuppressWarnings("unused")
@NullMarked
public final class Messages {
    public static final String PREFIX = "rebaremc.message.";

    public static final String KEY_RELOADED = PREFIX + "reloaded";
    public static final String KEY_NO_PERMISSION = PREFIX + "no-permission";
    public static final String KEY_RELOAD_FAILED = PREFIX + "reload-failed";
    public static final String KEY_EMC_HEADER = PREFIX + "emc.header";
    public static final String KEY_EMC_VALUE = PREFIX + "emc.value";
    public static final String KEY_EMC_TOTAL = PREFIX + "emc.total";
    public static final String KEY_EMC_NONE = PREFIX + "emc.none";
    public static final String KEY_DIAGNOSE_UNAVAILABLE = PREFIX + "diagnose.unavailable";
    public static final String KEY_DIAGNOSE_HEADER = PREFIX + "diagnose.header";
    public static final String KEY_DIAGNOSE_ITEMS = PREFIX + "diagnose.items";
    public static final String KEY_DIAGNOSE_BASELINE = PREFIX + "diagnose.baseline";
    public static final String KEY_DIAGNOSE_RECIPES = PREFIX + "diagnose.recipes";
    public static final String KEY_DIAGNOSE_UNMAPPED_HEADER = PREFIX + "diagnose.unmapped-header";
    public static final String KEY_DIAGNOSE_SKIPPED_HEADER = PREFIX + "diagnose.skipped-header";
    public static final String KEY_DIAGNOSE_ENTRY = PREFIX + "diagnose.entry";
    public static final String KEY_DIAGNOSE_UNKNOWN_TOPIC = PREFIX + "diagnose.unknown-topic";
    public static final String KEY_QUERY_USAGE = PREFIX + "query.usage";
    public static final String KEY_QUERY_EMPTY_HAND = PREFIX + "query.empty-hand";
    public static final String KEY_QUERY_UNKNOWN_ITEM = PREFIX + "query.unknown-item";
    public static final String KEY_QUERY_RESULT = PREFIX + "query.result";
    public static final String KEY_QUERY_NO_EMC = PREFIX + "query.no-emc";

    public static final String KEY_TRANSMUTE_DISABLED = PREFIX + "transmute.disabled";
    public static final String KEY_TRANSMUTE_PLAYER_ONLY = PREFIX + "transmute.player-only";
    public static final String KEY_TRANSMUTE_BALANCE = PREFIX + "transmute.balance";
    public static final String KEY_TRANSMUTE_BURN_SUCCESS = PREFIX + "transmute.burn-success";
    public static final String KEY_TRANSMUTE_BURN_EMPTY_HAND = PREFIX + "transmute.burn-empty-hand";
    public static final String KEY_TRANSMUTE_BURN_NO_EMC = PREFIX + "transmute.burn-no-emc";
    public static final String KEY_TRANSMUTE_BURN_FULL = PREFIX + "transmute.burn-full";
    public static final String KEY_TRANSMUTE_TAKE_SUCCESS = PREFIX + "transmute.take-success";
    public static final String KEY_TRANSMUTE_TAKE_NOT_LEARNED = PREFIX + "transmute.take-not-learned";
    public static final String KEY_TRANSMUTE_TAKE_NO_EMC = PREFIX + "transmute.take-no-emc";
    public static final String KEY_TRANSMUTE_TAKE_INSUFFICIENT = PREFIX + "transmute.take-insufficient";
    public static final String KEY_TRANSMUTE_TAKE_UNKNOWN_ITEM = PREFIX + "transmute.take-unknown-item";
    public static final String KEY_TRANSMUTE_TAKE_INVALID_AMOUNT = PREFIX + "transmute.take-invalid-amount";

    public static final String KEY_GUI_TITLE = PREFIX + "transmute.gui.title";
    public static final String KEY_GUI_BALANCE_NAME = PREFIX + "transmute.gui.balance-name";
    public static final String KEY_GUI_BALANCE_EMC = PREFIX + "transmute.gui.balance-emc";
    public static final String KEY_GUI_BALANCE_LEARNED = PREFIX + "transmute.gui.balance-learned";
    public static final String KEY_GUI_BURN_NAME = PREFIX + "transmute.gui.burn-name";
    public static final String KEY_GUI_BURN_LORE_EMPTY = PREFIX + "transmute.gui.burn-lore-empty";
    public static final String KEY_GUI_BURN_LORE_HAND = PREFIX + "transmute.gui.burn-lore-hand";
    public static final String KEY_GUI_BURN_LORE_VALUE = PREFIX + "transmute.gui.burn-lore-value";
    public static final String KEY_GUI_BURN_LORE_TOTAL = PREFIX + "transmute.gui.burn-lore-total";
    public static final String KEY_GUI_BURN_LORE_NO_EMC = PREFIX + "transmute.gui.burn-lore-no-emc";
    public static final String KEY_GUI_BURN_LORE_HINT = PREFIX + "transmute.gui.burn-lore-hint";
    public static final String KEY_GUI_ITEM_LORE_VALUE = PREFIX + "transmute.gui.item-lore-value";
    public static final String KEY_GUI_ITEM_LORE_LEFT = PREFIX + "transmute.gui.item-lore-left";
    public static final String KEY_GUI_ITEM_LORE_RIGHT = PREFIX + "transmute.gui.item-lore-right";
    public static final String KEY_GUI_ITEM_LORE_SHIFT = PREFIX + "transmute.gui.item-lore-shift";
    public static final String KEY_GUI_ITEM_LORE_LOCKED = PREFIX + "transmute.gui.item-lore-locked";
    public static final String KEY_GUI_INFO_NAME = PREFIX + "transmute.gui.info-name";
    public static final String KEY_GUI_INFO_LORE_1 = PREFIX + "transmute.gui.info-lore-1";
    public static final String KEY_GUI_INFO_LORE_2 = PREFIX + "transmute.gui.info-lore-2";
    public static final String KEY_GUI_INFO_LORE_3 = PREFIX + "transmute.gui.info-lore-3";
    public static final String KEY_GUI_INFO_LORE_4 = PREFIX + "transmute.gui.info-lore-4";

    private Messages() {
    }

    /**
     * 构造可翻译组件，交给 Adventure 在发送时按接收者语言渲染。
     */
    public static Component translatable(String key, Object... args) {
        List<RebarArgument> pargs = new ArrayList<>();
        for (int i = 0; i + 1 < args.length; i += 2) {
            String argKey = String.valueOf(args[i]);
            Object value = args[i + 1];
            RebarArgument arg = switch (value) {
                case ComponentLike componentLike -> RebarArgument.of(argKey, componentLike);
                case String string -> RebarArgument.of(argKey, string);
                case Integer integer -> RebarArgument.of(argKey, integer);
                case Long longValue -> RebarArgument.of(argKey, longValue);
                case Double doubleValue -> RebarArgument.of(argKey, doubleValue);
                case Float floatValue -> RebarArgument.of(argKey, floatValue);
                case Boolean booleanValue -> RebarArgument.of(argKey, booleanValue);
                default -> null;
            };
            if (arg != null) {
                pargs.add(arg);
            }
        }
        return Component.translatable(key, pargs);
    }

    /**
     * 指定语言立即渲染，用于写入 ItemStack Lore 等需要固定 Component 的场景。
     */
    public static Component render(@Nullable Locale locale, String key, Object... args) {
        Component component = translatable(key, args);
        return locale == null ? component : GlobalTranslator.render(component, locale);
    }
}
