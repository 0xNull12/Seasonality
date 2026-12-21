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
package com.oxnull.seasonality.config;

import com.oxnull.seasonality.core.Seasonality;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = Seasonality.MOD_ID, name = "seasonality/climate", category = "")
@Mod.EventBusSubscriber(modid = Seasonality.MOD_ID)
public class ClimateConfig {
    public static General general = new General();

    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (event.getModID().equals(Seasonality.MOD_ID)) {
            ConfigManager.sync(Seasonality.MOD_ID, Config.Type.INSTANCE);
            Seasonality.LOGGER.info("ClimateConfig reloaded in-game: shouldRecalculateSnow={}, chunksPerTick={}, enableSnowAccumulation={}",
                    general.shouldRecalculateSnow, general.timeToRecalculateSnow, general.chunksPerTick, general.enableSnowAccumulation);
        }
    }

    public static class General {
        @Config.Comment("If true, the server recalculates snow/ice on chunk load to match the current season")
        public boolean shouldRecalculateSnow = true;

        @Config.Comment("Minutes that must pass since a chunk's las recalculation before it can be recalculated again. 0 = always recalculate")
        @Config.RangeInt(min = 0, max = 1440)
        public int timeToRecalculateSnow = 20;
        
        @Config.Comment("Max chunks processed per world tick for snow/ice recalculation. Lower = smoother TPS, slower spread.")
		@Config.RangeInt(min = 1, max = 64)
		public int chunksPerTick = 4;

        @Config.RequiresMcRestart
        @Config.Comment("If you want to enable the Serene Seasons Season Clock, you can do so here")
        @Config.Name("Serene Seasons Clock")
        public boolean sereneseasonsclock = false;

        @Config.Name("Snow Accumulation")
        @Config.Comment("If true, snow layers stack over time while the seasonal temperature stays below freezing (0.15). Works in winter and during cold snaps in other seasons")
        public boolean enableSnowAccumulation = false;

        @Config.Name("Max Snow Layers")
        @Config.Comment("Maximum layers snow can reach by accumulating. 1 = vanilla single layer, 8 = full block height")
        @Config.RangeInt(min = 1, max = 8)
        public int maxSnowLayers = 3;

        @Config.Name("Snow Accumulation Chance")
        @Config.Comment("1 in N chance per loaded chunk each tick to attempt snow accumulation. Lower = faster piles, higher = lighter CPU usage")
        @Config.RangeInt(min = 1, max = 1024)
        public int snowAccumulationChance = 16;

        @Config.Name("Gradual Snow Melt")
        @Config.Comment("If true, stacked snow melts one layer at a time when the seasonal temperature rises, instead of vanishing instantly")
        public boolean gradualSnowMelt = true;
    }
}
