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

import com.balugaq.rebaremc.core.arithmetic.HiddenBigFractionArithmetic;
import com.balugaq.rebaremc.core.arithmetic.IValueArithmetic;
import com.balugaq.rebaremc.core.collector.LongToBigFractionCollector;
import com.balugaq.rebaremc.core.collector.SimpleGraphMapper;
import com.balugaq.rebaremc.core.generator.BigFractionToLongGenerator;
import com.balugaq.rebaremc.core.mappers.CraftingMapper;
import com.balugaq.rebaremc.core.mappers.CustomEmcMapper;
import com.balugaq.rebaremc.core.mappers.IEmcMapper;
import com.balugaq.rebaremc.core.stack.EmcStack;
import com.balugaq.rebaremc.core.stack.ItemStackKey;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Debug;
import org.apache.commons.math3.fraction.BigFraction;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 持有 EMC 图并提供查询。流水线：收集器聚合映射 → 图推导 → 截断为 long → 只保留物品节点。
 *
 * @author balugaq
 */
@NullMarked
public class EmcGraphManager implements IManager {
    private final RebarEMCPlugin plugin;
    private final CraftingMapper craftingMapper = new CraftingMapper();
    private Map<ItemStackKey, Long> emcMap = Map.of();

    public EmcGraphManager(RebarEMCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void setup() {
        map();
    }

    @Override
    public void shutdown() {
        emcMap = Map.of();
    }

    /**
     * 重跑整条 EMC 映射流水线（启动时与 reload 时调用）。
     */
    public void map() {
        long start = System.currentTimeMillis();
        SimpleGraphMapper<EmcStack, BigFraction, IValueArithmetic<BigFraction>> mapper =
                new SimpleGraphMapper<>(new HiddenBigFractionArithmetic());
        BigFractionToLongGenerator<EmcStack> generator = new BigFractionToLongGenerator<>(mapper);
        LongToBigFractionCollector<EmcStack> collector = new LongToBigFractionCollector<>(mapper);

        ConfigManager config = plugin.getConfigManager();
        List<IEmcMapper> mappers = new ArrayList<>();
        if (config.isEnableCustomEmcMapper()) {
            mappers.add(new CustomEmcMapper(config.getCustomEmc()));
        }
        if (config.isEnableCraftingMapper()) {
            mappers.add(craftingMapper);
        }
        for (IEmcMapper emcMapper : mappers) {
            try {
                emcMapper.addMappings(collector);
                Debug.debug("Collected mappings from " + emcMapper.getName());
            } catch (Exception e) {
                Debug.severe("Mapper " + emcMapper.getName() + " failed: " + e);
                Debug.severe(e);
            }
        }

        Map<EmcStack, Long> generated = generator.generateValues();
        Map<ItemStackKey, Long> map = new HashMap<>();
        for (Map.Entry<EmcStack, Long> entry : generated.entrySet()) {
            if (entry.getKey() instanceof ItemStackKey key && entry.getValue() != null && entry.getValue() > 0) {
                map.put(key, entry.getValue());
            }
        }
        emcMap = Map.copyOf(map);
        Debug.info("EMC mapping finished: " + emcMap.size() + " items in " + (System.currentTimeMillis() - start) + " ms");
    }

    /**
     * 查询物品 EMC，未映射返回 0。
     */
    public long getEmc(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0L;
        }
        try {
            ItemStackKey key = ItemStackKey.of(stack);
            if (key == null) {
                return 0L;
            }
            Long value = emcMap.get(key);
            return value == null ? 0L : value;
        } catch (Exception e) {
            Debug.debug("Failed to resolve EMC for " + stack + ": " + e);
            return 0L;
        }
    }

    public boolean hasEmc(@Nullable ItemStack stack) {
        return getEmc(stack) > 0L;
    }

    public Map<ItemStackKey, Long> getEmcMap() {
        return emcMap;
    }

    public int size() {
        return emcMap.size();
    }

    public CraftingMapper getCraftingMapper() {
        return craftingMapper;
    }
}
