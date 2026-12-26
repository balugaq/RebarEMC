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
package com.balugaq.rebaremc.implementation;

import com.balugaq.rebaremc.content.RebarEMCContent;
import com.balugaq.rebaremc.core.managers.CommandManager;
import com.balugaq.rebaremc.core.managers.ConfigManager;
import com.balugaq.rebaremc.core.managers.EmcGraphManager;
import com.balugaq.rebaremc.core.managers.DisplayManager;
import com.balugaq.rebaremc.core.managers.TransmutationManager;
import com.balugaq.rebaremc.utils.Debug;
import io.github.pylonmc.rebar.addon.RebarAddon;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NullMarked;

import java.util.Locale;

/**
 * RebarEMC 插件入口。
 *
 * @author balugaq
 */
@SuppressWarnings({"unused", "NotNullFieldNotInitialized"})
@NullMarked
public class RebarEMCPlugin extends JavaPlugin implements RebarAddon {
    @Getter
    private static RebarEMCPlugin instance;
    private @Getter ConfigManager configManager;
    private @Getter EmcGraphManager emcGraphManager;
    private @Getter CommandManager commandManager;
    private @Getter DisplayManager displayManager;
    private @Getter TransmutationManager transmutationManager;

    @Override
    public void onEnable() {
        instance = this;
        registerWithRebar();

        Debug.init(this);
        Debug.info("Registering ProjectE content");
        RebarEMCContent.register();

        Debug.info("Loading config");
        configManager = new ConfigManager(this);
        configManager.setup();

        Debug.info("Building EMC graph");
        emcGraphManager = new EmcGraphManager(this);
        emcGraphManager.setup();

        Debug.info("Loading transmutation manager");
        transmutationManager = new TransmutationManager(this);
        transmutationManager.setup();

        Debug.info("Registering commands");
        commandManager = new CommandManager(this);
        commandManager.setup();

        Debug.info("Loading display manager");
        displayManager = new DisplayManager(this);
        displayManager.setup();

        Debug.info("RebarEMC Done!");
    }

    public void reload() {
        onDisable();
        onEnable();
    }

    @SuppressWarnings("ConstantValue")
    @Override
    public void onDisable() {
        if (displayManager != null) displayManager.shutdown();
        if (commandManager != null) commandManager.shutdown();
        if (transmutationManager != null) transmutationManager.shutdown();
        if (emcGraphManager != null) emcGraphManager.shutdown();
        if (configManager != null) configManager.shutdown();
        Debug.info("Disabled RebarEMC!");
    }

    @Override
    public JavaPlugin getJavaPlugin() {
        return this;
    }

    @Override
    public Material getMaterial() {
        return Material.EMERALD;
    }

    @Override
    public Locale getDefaultLanguage() {
        return Locale.of("zh", "CN");
    }
}
