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
package com.balugaq.rebaremc.core.diagnostics;

import com.balugaq.rebaremc.core.mappers.BaselineEmcMapper;
import com.balugaq.rebaremc.core.mappers.CraftingMapper;
import com.balugaq.rebaremc.core.stack.ItemStackKey;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 一次 EMC 映射的覆盖率与孤岛诊断快照：哪些物品没有 EMC、基线里哪些锚点没落地、哪些配方被跳过。
 *
 * @author balugaq
 */
@Getter
@NullMarked
public final class EmcDiagnostics {
    private final int mappedMaterials;
    private final int totalItemMaterials;
    private final int emcEntries;
    private final List<String> unmappedItems;

    private final boolean baselineEnabled;
    private final int baselineItemAnchors;
    private final int baselineTagAnchors;
    private final int baselineExpandedTagEntries;
    private final List<String> baselineUnknownItems;
    private final List<String> baselineUnknownTags;

    private final boolean craftingEnabled;
    private final int mappedRecipes;
    private final int skippedRecipes;
    private final int unhandledRecipes;
    private final List<String> skippedRecipeDetails;
    private final List<String> unhandledRecipeDetails;

    private final long durationMs;

    private EmcDiagnostics(int mappedMaterials, int totalItemMaterials, int emcEntries, List<String> unmappedItems,
                           boolean baselineEnabled, int baselineItemAnchors, int baselineTagAnchors,
                           int baselineExpandedTagEntries, List<String> baselineUnknownItems,
                           List<String> baselineUnknownTags, boolean craftingEnabled, int mappedRecipes,
                           int skippedRecipes, int unhandledRecipes, List<String> skippedRecipeDetails,
                           List<String> unhandledRecipeDetails, long durationMs) {
        this.mappedMaterials = mappedMaterials;
        this.totalItemMaterials = totalItemMaterials;
        this.emcEntries = emcEntries;
        this.unmappedItems = unmappedItems;
        this.baselineEnabled = baselineEnabled;
        this.baselineItemAnchors = baselineItemAnchors;
        this.baselineTagAnchors = baselineTagAnchors;
        this.baselineExpandedTagEntries = baselineExpandedTagEntries;
        this.baselineUnknownItems = baselineUnknownItems;
        this.baselineUnknownTags = baselineUnknownTags;
        this.craftingEnabled = craftingEnabled;
        this.mappedRecipes = mappedRecipes;
        this.skippedRecipes = skippedRecipes;
        this.unhandledRecipes = unhandledRecipes;
        this.skippedRecipeDetails = skippedRecipeDetails;
        this.unhandledRecipeDetails = unhandledRecipeDetails;
        this.durationMs = durationMs;
    }

    /**
     * 基于本次映射结果汇总诊断；未启用的映射器对应统计保持为零、列表为空。
     */
    public static EmcDiagnostics collect(Map<ItemStackKey, Long> emcMap,
                                         @Nullable BaselineEmcMapper baseline,
                                         @Nullable CraftingMapper crafting,
                                         long durationMs) {
        Set<Material> mappedMaterials = EnumSet.noneOf(Material.class);
        for (ItemStackKey key : emcMap.keySet()) {
            if (!key.hasComponents()) {
                mappedMaterials.add(key.getMaterial());
            }
        }
        int totalItems = 0;
        List<String> unmapped = new ArrayList<>();
        for (Material material : Registry.MATERIAL) {
            if (material == null || material.isAir() || !material.isItem()) {
                continue;
            }
            totalItems++;
            if (!mappedMaterials.contains(material)) {
                unmapped.add(material.getKey().toString());
            }
        }
        Collections.sort(unmapped);
        int mapped = totalItems - unmapped.size();

        return new EmcDiagnostics(
                mapped,
                totalItems,
                emcMap.size(),
                List.copyOf(unmapped),
                baseline != null,
                baseline == null ? 0 : baseline.getAppliedItems(),
                baseline == null ? 0 : baseline.getAppliedTags(),
                baseline == null ? 0 : baseline.getExpandedTagEntries(),
                baseline == null ? List.of() : List.copyOf(baseline.getUnknownItems()),
                baseline == null ? List.of() : List.copyOf(baseline.getUnknownTags()),
                crafting != null,
                crafting == null ? 0 : crafting.getMappedRecipes(),
                crafting == null ? 0 : crafting.getSkippedRecipes(),
                crafting == null ? 0 : crafting.getUnhandledRecipes(),
                crafting == null ? List.of() : List.copyOf(crafting.getSkippedDetails()),
                crafting == null ? List.of() : List.copyOf(crafting.getUnhandledDetails()),
                durationMs
        );
    }
}
