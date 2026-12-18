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
package com.balugaq.rebaremc.core.mappers;

import com.balugaq.rebaremc.core.collector.IMappingCollector;
import com.balugaq.rebaremc.core.stack.EmcStack;
import com.balugaq.rebaremc.core.stack.ItemStackKey;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Debug;
import com.balugaq.rebaremc.utils.Materials;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 内置原子值基线：读取随插件打包的 {@code emc/vanilla-baseline.yml}（数据提取自 ProjectE 官方锚点，
 * 版权与口径说明见该文件头部），以「推导前固定值」注入。先展开物品标签、再应用显式物品，保证显式条目优先；
 * 运行期缺失的物品/标签计入未知并上报诊断，不打断启动。
 *
 * @author balugaq
 */
@NullMarked
public class BaselineEmcMapper implements IEmcMapper {
    public static final String RESOURCE_PATH = "emc/vanilla-baseline.yml";

    private final RebarEMCPlugin plugin;
    @Getter
    private int appliedItems;
    @Getter
    private int appliedTags;
    @Getter
    private int expandedTagEntries;
    @Getter
    private final List<String> unknownItems = new ArrayList<>();
    @Getter
    private final List<String> unknownTags = new ArrayList<>();

    public BaselineEmcMapper(RebarEMCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "BaselineEMCMapper";
    }

    @Override
    public void addMappings(IMappingCollector<EmcStack, Long> mapper) {
        reset();
        YamlConfiguration baseline = loadBaseline();
        if (baseline == null) {
            return;
        }

        ConfigurationSection tags = baseline.getConfigurationSection("tags");
        if (tags != null) {
            for (String tagName : tags.getKeys(false)) {
                long emc = tags.getLong(tagName);
                if (emc <= 0) {
                    Debug.warning("Ignoring non-positive baseline tag EMC for " + tagName + ": " + emc);
                    continue;
                }
                Set<Material> values = Materials.resolveItemTag(tagName);
                if (values == null || values.isEmpty()) {
                    unknownTags.add(tagName);
                    continue;
                }
                for (Material material : values) {
                    mapper.setValueBefore(ItemStackKey.of(material), emc);
                }
                appliedTags++;
                expandedTagEntries += values.size();
            }
        }

        ConfigurationSection items = baseline.getConfigurationSection("items");
        if (items != null) {
            for (String itemName : items.getKeys(false)) {
                long emc = items.getLong(itemName);
                if (emc <= 0) {
                    Debug.warning("Ignoring non-positive baseline item EMC for " + itemName + ": " + emc);
                    continue;
                }
                Material material = Materials.resolve(itemName);
                if (material == null || material.isAir() || !material.isItem()) {
                    unknownItems.add(itemName);
                    continue;
                }
                mapper.setValueBefore(ItemStackKey.of(material), emc);
                appliedItems++;
            }
        }

        Debug.info("BaselineEMCMapper: " + appliedItems + " item anchors + " + appliedTags + " tags (expanded to "
                + expandedTagEntries + " entries)"
                + (unknownItems.isEmpty() ? "" : ", unknown items=" + unknownItems)
                + (unknownTags.isEmpty() ? "" : ", unknown tags=" + unknownTags));
        if (!unknownItems.isEmpty()) {
            Debug.debug("Unknown baseline items: " + unknownItems);
        }
        if (!unknownTags.isEmpty()) {
            Debug.debug("Unknown baseline tags: " + unknownTags);
        }
    }

    private void reset() {
        appliedItems = 0;
        appliedTags = 0;
        expandedTagEntries = 0;
        unknownItems.clear();
        unknownTags.clear();
    }

    private @Nullable YamlConfiguration loadBaseline() {
        InputStream stream = plugin.getResource(RESOURCE_PATH);
        if (stream == null) {
            Debug.severe("Missing baseline resource: " + RESOURCE_PATH);
            return null;
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (Exception e) {
            Debug.severe("Failed to read baseline resource " + RESOURCE_PATH + ": " + e);
            Debug.severe(e);
            return null;
        }
    }
}
