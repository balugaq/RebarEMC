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

import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jspecify.annotations.NullMarked;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 配置加载，缺省值补进 config.yml。
 *
 * @author balugaq
 */
@Getter
@NullMarked
public class ConfigManager implements IManager {
    private final RebarEMCPlugin plugin;
    private boolean debug;
    private boolean enableDisplay;
    private boolean enableBaselineMapper;
    private boolean enableCraftingMapper;
    private boolean enableCustomEmcMapper;
    private boolean enableTransmutation;
    private long transmutationMaxEmc;
    private boolean transmutationRequireLearned;
    private Map<String, Long> customEmc = new LinkedHashMap<>();

    public ConfigManager(RebarEMCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void setup() {
        plugin.saveDefaultConfig();
        loadConfig();
    }

    /**
     * 从磁盘重新读取 config.yml 并刷新字段；不触发其它管理器的重算。
     */
    public void reload() {
        plugin.reloadConfig();
        loadConfig();
    }

    /**
     * 把当前 FileConfiguration 的值读进字段。
     */
    public void loadConfig() {
        FileConfiguration config = plugin.getConfig();
        debug = config.getBoolean("debug", false);
        enableDisplay = config.getBoolean("display.enabled", true);
        enableBaselineMapper = config.getBoolean("mappers.baseline", true);
        enableCraftingMapper = config.getBoolean("mappers.crafting", true);
        enableCustomEmcMapper = config.getBoolean("mappers.custom-emc", true);
        enableTransmutation = config.getBoolean("transmutation.enabled", true);
        transmutationMaxEmc = config.getLong("transmutation.max-emc", 1_000_000_000L);
        transmutationRequireLearned = config.getBoolean("transmutation.require-learned", true);
        customEmc = readCustomEmc(config);
    }

    private static Map<String, Long> readCustomEmc(FileConfiguration config) {
        Map<String, Long> result = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("custom-emc");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                result.put(key, section.getLong(key));
            }
        }
        return result;
    }

    @Override
    public void shutdown() {
    }
}
