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

import com.balugaq.rebaremc.core.stack.ItemStackKey;
import com.balugaq.rebaremc.implementation.RebarEMCPlugin;
import com.balugaq.rebaremc.utils.Debug;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 玩家转化状态：已存储 EMC + 已学习物品原型，数据落盘到 data/transmutation.yml。
 *
 * @author balugaq
 */
@NullMarked
public class TransmutationManager implements IManager {
    private static final long SAVE_INTERVAL_TICKS = 600L;

    public enum Status {
        DISABLED,
        EMPTY_HAND,
        NO_EMC,
        NOT_LEARNED,
        INSUFFICIENT_EMC,
        INVALID_AMOUNT,
        STORAGE_FULL,
        SUCCESS
    }

    public record BurnResult(Status status, ItemStack item, int amount, long valueEach, long total, long added) {
    }

    public record TakeResult(Status status, ItemStack item, int requested, int taken, long cost, long balance) {
    }

    private static final class PlayerData {
        long emc;
        final Map<ItemStackKey, ItemStack> learned = new LinkedHashMap<>();
    }

    private final RebarEMCPlugin plugin;
    private final File dataFile;
    private final Map<UUID, PlayerData> players = new HashMap<>();
    private @Nullable BukkitTask saveTask;
    private boolean dirty;

    public TransmutationManager(RebarEMCPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "transmutation.yml");
    }

    @Override
    public void setup() {
        load();
        if (isEnabled() && !invuiVisible()) {
            Debug.warning("InvUI is not visible from RebarEMC classloader; transmutation GUI will not work "
                    + "(CLI /remc burn|take|balance remain available)");
        }
        saveTask = Bukkit.getScheduler().runTaskTimer(plugin, this::flushIfDirty, SAVE_INTERVAL_TICKS, SAVE_INTERVAL_TICKS);
    }

    private static boolean invuiVisible() {
        try {
            Class.forName("xyz.xenondevs.invui.gui.PagedGui", false, TransmutationManager.class.getClassLoader());
            Class.forName("xyz.xenondevs.invui.window.Window", false, TransmutationManager.class.getClassLoader());
            Class.forName("io.github.pylonmc.rebar.util.gui.GuiItems", false, TransmutationManager.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            Debug.debug("InvUI visibility check failed: " + e);
            return false;
        }
    }

    @Override
    public void shutdown() {
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        saveNow();
        players.clear();
    }

    public boolean isEnabled() {
        ConfigManager config = plugin.getConfigManager();
        return config != null && config.isEnableTransmutation();
    }

    public boolean isRequireLearned() {
        ConfigManager config = plugin.getConfigManager();
        return config == null || config.isTransmutationRequireLearned();
    }

    /**
     * 存储上限；<=0 表示不设上限。
     */
    public long maxEmc() {
        ConfigManager config = plugin.getConfigManager();
        return config == null ? 0L : config.getTransmutationMaxEmc();
    }

    public long getStoredEmc(UUID uuid) {
        PlayerData data = players.get(uuid);
        return data == null ? 0L : data.emc;
    }

    public int getLearnedCount(UUID uuid) {
        PlayerData data = players.get(uuid);
        return data == null ? 0 : data.learned.size();
    }

    public List<ItemStack> getLearnedItems(UUID uuid) {
        PlayerData data = players.get(uuid);
        if (data == null || data.learned.isEmpty()) {
            return List.of();
        }
        List<ItemStack> result = new ArrayList<>(data.learned.size());
        for (ItemStack prototype : data.learned.values()) {
            result.add(prototype.asOne());
        }
        return result;
    }

    public boolean hasLearned(UUID uuid, ItemStack prototype) {
        PlayerData data = players.get(uuid);
        if (data == null) {
            return false;
        }
        ItemStackKey key = storageKey(prototype);
        return key != null && data.learned.containsKey(key);
    }

    /**
     * 把主手整组物品转化为 EMC 并学习该物品；存储空间不足时不消耗物品。
     */
    public BurnResult burnHeld(Player player) {
        if (!isEnabled()) {
            return new BurnResult(Status.DISABLED, ItemStack.empty(), 0, 0L, 0L, 0L);
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.isEmpty()) {
            return new BurnResult(Status.EMPTY_HAND, ItemStack.empty(), 0, 0L, 0L, 0L);
        }
        ItemStack prototype = hand.asOne();
        long valueEach = emcOf(prototype);
        if (valueEach <= 0L) {
            return new BurnResult(Status.NO_EMC, prototype, hand.getAmount(), 0L, 0L, 0L);
        }
        int amount = Math.max(1, hand.getAmount());
        long total = saturatedMultiply(valueEach, amount);
        PlayerData data = dataOf(player.getUniqueId());
        long cap = maxEmc();
        if (cap > 0L && (data.emc >= cap || total > cap - data.emc)) {
            return new BurnResult(Status.STORAGE_FULL, prototype, amount, valueEach, total, 0L);
        }
        data.emc += total;
        learn(data, prototype);
        player.getInventory().setItemInMainHand(ItemStack.empty());
        dirty = true;
        return new BurnResult(Status.SUCCESS, prototype, amount, valueEach, total, total);
    }

    /**
     * 从存储的 EMC 中取出物品；数量超过单组上限时按单组上限截断。
     */
    public TakeResult take(Player player, ItemStack prototype, int requested) {
        long balance = getStoredEmc(player.getUniqueId());
        if (!isEnabled()) {
            return new TakeResult(Status.DISABLED, prototype, requested, 0, 0L, balance);
        }
        if (prototype.isEmpty()) {
            return new TakeResult(Status.NO_EMC, prototype, requested, 0, 0L, balance);
        }
        if (requested <= 0) {
            return new TakeResult(Status.INVALID_AMOUNT, prototype, requested, 0, 0L, balance);
        }
        long valueEach = emcOf(prototype);
        if (valueEach <= 0L) {
            return new TakeResult(Status.NO_EMC, prototype, requested, 0, 0L, balance);
        }
        ItemStackKey key = storageKey(prototype);
        PlayerData data = dataOf(player.getUniqueId());
        if (isRequireLearned() && (key == null || !data.learned.containsKey(key))) {
            return new TakeResult(Status.NOT_LEARNED, prototype, requested, 0, 0L, balance);
        }
        int maxStack = Math.max(1, prototype.getMaxStackSize());
        int amount = Math.min(requested, maxStack);
        long cost = saturatedMultiply(valueEach, amount);
        if (cost > data.emc) {
            return new TakeResult(Status.INSUFFICIENT_EMC, prototype, requested, 0, cost, data.emc);
        }
        data.emc -= cost;
        ItemStack output = prototype.asOne();
        output.setAmount(amount);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(output);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
        dirty = true;
        return new TakeResult(Status.SUCCESS, prototype, requested, amount, cost, data.emc);
    }

    private long emcOf(ItemStack stack) {
        EmcGraphManager graph = plugin.getEmcGraphManager();
        return graph == null ? 0L : graph.getEmc(stack);
    }

    private PlayerData dataOf(UUID uuid) {
        return players.computeIfAbsent(uuid, ignored -> new PlayerData());
    }

    // 学习条目与 EMC 查询使用同一套规范键，避免组件差异导致“有 EMC 却学不到/取不出”
    private @Nullable ItemStackKey storageKey(ItemStack prototype) {
        EmcGraphManager graph = plugin.getEmcGraphManager();
        if (graph != null) {
            ItemStackKey key = graph.resolveKey(prototype);
            if (key != null) {
                return key;
            }
        }
        return ItemStackKey.of(prototype);
    }

    private void learn(PlayerData data, ItemStack prototype) {
        ItemStackKey key = storageKey(prototype);
        if (key != null) {
            ItemStack stored = key.hasComponents() ? prototype.asOne() : new ItemStack(key.getMaterial());
            data.learned.putIfAbsent(key, stored);
        }
    }

    public static long saturatedMultiply(long value, int amount) {
        long result = value * amount;
        if (value > 0L && amount > 0 && result / amount != value) {
            return Long.MAX_VALUE;
        }
        return result;
    }

    private void flushIfDirty() {
        if (dirty) {
            saveNow();
        }
    }

    private void load() {
        players.clear();
        if (!dataFile.isFile()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection root = yaml.getConfigurationSection("players");
        if (root == null) {
            return;
        }
        for (String rawUuid : root.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(rawUuid);
            } catch (IllegalArgumentException e) {
                Debug.warning("Skipping invalid player uuid in transmutation.yml: " + rawUuid);
                continue;
            }
            ConfigurationSection section = root.getConfigurationSection(rawUuid);
            if (section == null) {
                continue;
            }
            PlayerData data = new PlayerData();
            data.emc = Math.max(0L, section.getLong("emc", 0L));
            for (String encoded : section.getStringList("learned")) {
                try {
                    ItemStack stack = ItemStack.deserializeBytes(Base64.getDecoder().decode(encoded));
                    if (stack == null || stack.isEmpty()) {
                        continue;
                    }
                    learn(data, stack.asOne());
                } catch (Exception e) {
                    Debug.debug("Skipping invalid learned item in transmutation.yml: " + e);
                }
            }
            if (data.emc > 0L || !data.learned.isEmpty()) {
                players.put(uuid, data);
            }
        }
        Debug.info("Loaded transmutation data for " + players.size() + " players");
    }

    private void saveNow() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerData> entry : players.entrySet()) {
            PlayerData data = entry.getValue();
            if (data.emc <= 0L && data.learned.isEmpty()) {
                continue;
            }
            String path = "players." + entry.getKey() + ".";
            yaml.set(path + "emc", data.emc);
            List<String> encoded = new ArrayList<>(data.learned.size());
            for (ItemStack prototype : data.learned.values()) {
                encoded.add(Base64.getEncoder().encodeToString(prototype.asOne().serializeAsBytes()));
            }
            yaml.set(path + "learned", encoded);
        }
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                Debug.warning("Failed to create plugin data folder for transmutation data");
            }
            yaml.save(dataFile);
            dirty = false;
        } catch (IOException e) {
            Debug.warning("Failed to save transmutation.yml: " + e);
        }
    }
}
