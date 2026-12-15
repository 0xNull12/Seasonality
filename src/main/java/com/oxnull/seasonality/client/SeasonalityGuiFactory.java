/*
 * Copyright (C) 2026 0xNull
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 */
package com.oxnull.seasonality.client;

import com.oxnull.seasonality.config.AgriculturalConfig;
import com.oxnull.seasonality.config.TemporalConfig;
import com.oxnull.seasonality.config.Weather2Config;
import com.oxnull.seasonality.core.Seasonality;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SeasonalityGuiFactory implements IModGuiFactory {
    private static final Class<?>[] ANNOTATED_CONFIGS = {
            AgriculturalConfig.class,
            Weather2Config.class
    };
    private static final List<Configuration> LIVE = new ArrayList<>();
    @Override public void initialize(Minecraft minecraftInstance) {}
    @Override public boolean hasConfigGui() { return true; }
    @Override public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() { return null; }
    @Override
    public GuiScreen createConfigGui(GuiScreen parentScreen) {
        List<IConfigElement> elements = new ArrayList<>();
        if(TemporalConfig.instance != null) {
            addCategories(TemporalConfig.instance.getConfiguration(), elements);
        }

        LIVE.clear();
        discoverLiveConfigs();
        for(Configuration cfg : LIVE) {
            addCategories(cfg, elements);
        }
        return new GuiConfig(parentScreen, elements, Seasonality.MOD_ID, null, false, false, "Seasonality") {
            @Override
            public void onGuiClosed() {
                super.onGuiClosed();
                for(Configuration c : LIVE) {
                    if(c.hasChanged()) {    
                        c.save();
                    }
                }
                ConfigManager.sync(Seasonality.MOD_ID, Config.Type.INSTANCE);
            }
        };
    }

    private static void discoverLiveConfigs() {
        Set<String> wanted = new HashSet<>();
        for(Class<?> clazz : ANNOTATED_CONFIGS) {
            Config ann = clazz.getAnnotation(Config.class);
            if(ann == null) {
                continue;
            }
            wanted.add((ann.name().isEmpty() ? ann.modid() : ann.name()) + ".cfg");
        }

        Set<Configuration> found = Collections.newSetFromMap(new IdentityHashMap<Configuration, Boolean>());
        Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        try {
            for(Field f : ConfigManager.class.getDeclaredFields()) {
                if(!Modifier.isStatic(f.getModifiers())) { 
                    continue;
                }
                f.setAccessible(true);
                walk(f.get(null), found, visited, 0);
            }
        } catch (Throwable t) {
            Seasonality.LOGGER.warn("[Config] Scan failed: {}", t.toString());
        }

        for(Configuration c : found) {
            try {
                String fileName = c.getConfigFile().getName();
                if(wanted.contains(fileName)) {
                    LIVE.add(c);
                    Seasonality.LOGGER.info("[Config] Using real-time settings: {}", fileName);
                }
            } catch (Throwable ignored) {}
        }

        if(LIVE.size() < wanted.size()) {
            Seasonality.LOGGER.error("[Config] Only {}/{} active configurations were found. " +
                    "The missing ones aren't shown to prevent you from losing changes without realizing it. Although this is rare", LIVE.size(), wanted.size());
        }
    }

    private static void walk(Object o, Set<Configuration> found, Set<Object> visited, int depth) {
        if(o == null || depth > 6 || !visited.add(o)) {
            return;
        }

        if(o instanceof Configuration) { 
            found.add((Configuration) o); 
            return; 
        }

        if(o instanceof Map) {
            for (Object v : ((Map<?, ?>) o).values()) walk(v, found, visited, depth + 1);
            return;
        }
        if(o instanceof Iterable) {
            for (Object v : (Iterable<?>) o) walk(v, found, visited, depth + 1);
            return;
        }

        Class<?> c = o.getClass();
        if(c.getName().startsWith("java.") || c.isEnum()) {
            return;
        }
        for(Field f : c.getDeclaredFields()) {
            if(Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            try {
                f.setAccessible(true);
                walk(f.get(o), found, visited, depth + 1);
            } catch (Throwable ignored) {}
        }
    }

    private static void addCategories(Configuration cfg, List<IConfigElement> out) {
        if(cfg == null) {
            return;
        }
        for(String name : cfg.getCategoryNames()) {
            ConfigCategory cat = cfg.getCategory(name);
            if(cat.isChild()) {
                continue;
            }
            out.add(new ConfigElement(cat));
        }
    }
}
