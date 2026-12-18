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
import com.balugaq.rebaremc.utils.Debug;
import com.balugaq.rebaremc.utils.Materials;
import org.bukkit.Material;
import org.jspecify.annotations.NullMarked;

import java.util.Map;
import java.util.Set;

/**
 * 把配置里的自定义 EMC 值注入为「推导前固定值」（原子锚点），在基线表之后应用，因此可覆盖基线值。
 * 键支持物品键（如 {@code minecraft:iron_ingot}）与物品标签（如 {@code #minecraft:planks}），值为正整数 EMC。
 *
 * @author balugaq
 */
@NullMarked
public class CustomEmcMapper implements IEmcMapper {

    private final Map<String, Long> customEmc;

    public CustomEmcMapper(Map<String, Long> customEmc) {
        this.customEmc = customEmc;
    }

    @Override
    public String getName() {
        return "CustomEMCMapper";
    }

    @Override
    public void addMappings(IMappingCollector<EmcStack, Long> mapper) {
        for (Map.Entry<String, Long> entry : customEmc.entrySet()) {
            String rawKey = entry.getKey().trim();
            long emc = entry.getValue();
            if (emc <= 0) {
                Debug.warning("Ignoring non-positive custom EMC for " + rawKey + ": " + emc);
                continue;
            }
            if (rawKey.startsWith("#")) {
                Set<Material> materials = Materials.resolveItemTag(rawKey);
                if (materials == null || materials.isEmpty()) {
                    Debug.warning("Unknown item tag in custom-emc: " + rawKey);
                    continue;
                }
                for (Material material : materials) {
                    mapper.setValueBefore(ItemStackKey.of(material), emc);
                }
                Debug.debug("Custom EMC tag " + rawKey + " = " + emc + " (" + materials.size() + " items)");
                continue;
            }
            Material material = Materials.resolve(rawKey);
            if (material == null || material.isAir() || !material.isItem()) {
                Debug.warning("Unknown item in custom-emc: " + rawKey);
                continue;
            }
            mapper.setValueBefore(ItemStackKey.of(material), emc);
            Debug.debug("Custom EMC " + rawKey + " = " + emc);
        }
    }
}
