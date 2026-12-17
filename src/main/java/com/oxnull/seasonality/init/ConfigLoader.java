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
package com.oxnull.seasonality.init;

import com.oxnull.seasonality.Tags;
import com.oxnull.seasonality.config.BiomeClimateRegistry;
import com.oxnull.seasonality.config.ClimateConfig;
import com.oxnull.seasonality.config.TemporalConfig;
import com.oxnull.seasonality.config.Weather2Config;
import com.oxnull.seasonality.core.Seasonality;
import com.oxnull.seasonality.handler.NetworkDispatcher;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.io.File;
import java.util.List;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID) 
public class ConfigLoader {
    public static void preInit(File configDir) {
        ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
        TemporalConfig.bake();
    }

    public static void init(File configDir) {
        // Load JSON biome profiles
        BiomeClimateRegistry.init(configDir);
    }

    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if(event.getModID().equals(Tags.MOD_ID)) {
            ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
            TemporalConfig.bake();
            Weather2Config.bake();
            broadcastConfigToClients();
            Seasonality.LOGGER.info("Configs reloaded: shouldRecalculateSnow={}, delay={}min", ClimateConfig.general.shouldRecalculateSnow, 
                ClimateConfig.general.timeToRecalculateSnow);
        }
    }

    private static void broadcastConfigToClients() {
        if(FMLCommonHandler.instance().getEffectiveSide().isServer()) {
            List<EntityPlayerMP> players = FMLCommonHandler.instance().getMinecraftServerInstance().getPlayerList().getPlayers();
            for(EntityPlayerMP player : players) {
                NetworkDispatcher.dispatchSyncedConfigs(player);
            }
            Seasonality.LOGGER.debug("Broadcast config sync to {} players", players.size());
        }
    }
}