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
