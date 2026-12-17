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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the+
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 */
package com.oxnull.seasonality.core;

import com.oxnull.seasonality.assets.RuntimeAssets;
import com.oxnull.seasonality.command.SeasonalityCommand;
import com.oxnull.seasonality.compat.SereneSeasonsAliasInstaller;
import com.oxnull.seasonality.config.ClimateConfig;
import com.oxnull.seasonality.handler.client.SeasonColorRefreshHandler;
import com.oxnull.seasonality.init.ConfigLoader;
import com.oxnull.seasonality.init.BlockRegistry;
import com.oxnull.seasonality.init.CropFertilityCache;
import com.oxnull.seasonality.init.EventBusRegistrar;
import com.oxnull.seasonality.init.ItemRegistry;
import com.oxnull.seasonality.proxy.CommonProxy;
import com.oxnull.seasonality.command.CommandSeasonDuration;
import com.oxnull.seasonality.Tags;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLConstructionEvent;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;

@Mod(
    modid = Tags.MOD_ID,
    name = Tags.MOD_NAME,
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.12.2]",
    dependencies = "required-after:mixinbooter@[10.13,);"
)
public class Seasonality {
	public static final String MOD_ID = "seasonality";
    public static final String MOD_NAME = "Seasonality";
    public static final String VERSION = Tags.VERSION;
    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    @Mod.Instance(MOD_ID)
    public static Seasonality INSTANCE;

    @SidedProxy(
        clientSide = "com.oxnull.seasonality.proxy.ClientProxy",
        serverSide = "com.oxnull.seasonality.proxy.CommonProxy"
    )
    public static CommonProxy proxy;

    public static File configDirectory;

    @Mod.EventHandler
    public void construct(FMLConstructionEvent event){
        SereneSeasonsAliasInstaller.install();
        if (event.getSide().isClient() && ClimateConfig.general.sereneseasonsclock) {
            RuntimeAssets.checkAssets();
        }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configDirectory = new File(event.getModConfigurationDirectory(), MOD_ID);
        if (!configDirectory.exists()) configDirectory.mkdirs();

        ConfigLoader.preInit(configDirectory);
        BlockRegistry.registerBlocks();
        ItemRegistry.registerItems();
        EventBusRegistrar.registerPreInitHandlers();

        proxy.registerRenderers();
        if(event.getSide().isClient() && ClimateConfig.general.sereneseasonsclock) {
            RuntimeAssets.registerGeneratedResourcePack();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.registerEventListeners();
        LOGGER.info("Seasonality loaded, enjoy the seasons of the year! Does anyone actually read the game log? And if so. How are you?");
        ConfigLoader.init(configDirectory);
        if(event.getSide().isClient()) {
            MinecraftForge.EVENT_BUS.register(new SeasonColorRefreshHandler());
        }
    }

    @Mod.EventHandler
	public void postInit(FMLPostInitializationEvent event) {
		proxy.registerPostEventListeners();
		EventBusRegistrar.registerPostInitHandlers();
        try {
            CropFertilityCache.init();
        } catch(Exception e) {
            Seasonality.LOGGER.error("Failed to initialize CropFertilityCache", e);
        }

		// Compatibility with mods that modify the Serene Seasons configuration to add their own crops
		try {
			Class<?> fertilityConfigClass = Class.forName("sereneseasons.config.FertilityConfig");
			Field seasonalFertilityField = fertilityConfigClass.getDeclaredField("seasonal_fertility");
			seasonalFertilityField.setAccessible(true);
			
			Object ssConfig = seasonalFertilityField.get(null);
			if(ssConfig != null) {
				Class<?> seasonFertilityClass = Class.forName("sereneseasons.config.FertilityConfig$SeasonFertility");
				Field springField = seasonFertilityClass.getDeclaredField("spring_crops");
				Field summerField = seasonFertilityClass.getDeclaredField("summer_crops");
				Field autumnField = seasonFertilityClass.getDeclaredField("autumn_crops");
				Field winterField = seasonFertilityClass.getDeclaredField("winter_crops");
				
				springField.setAccessible(true);
				summerField.setAccessible(true);
				autumnField.setAccessible(true);
				winterField.setAccessible(true);
				
				String[] ssSpring = (String[]) springField.get(ssConfig);
				String[] ssSummer = (String[]) summerField.get(ssConfig);
				String[] ssAutumn = (String[]) autumnField.get(ssConfig);
				String[] ssWinter = (String[]) winterField.get(ssConfig);
				
				Method initCropsMethod = CropFertilityCache.class.getDeclaredMethod(
					"initSeasonCrops", String[].class, Set.class, int.class
				);
				initCropsMethod.setAccessible(true);
				
				Field springPlantsField = CropFertilityCache.class.getDeclaredField("springPlants");
				Field summerPlantsField = CropFertilityCache.class.getDeclaredField("summerPlants");
				Field autumnPlantsField = CropFertilityCache.class.getDeclaredField("autumnPlants");
				Field winterPlantsField = CropFertilityCache.class.getDeclaredField("winterPlants");
				
				springPlantsField.setAccessible(true);
				summerPlantsField.setAccessible(true);
				autumnPlantsField.setAccessible(true);
				winterPlantsField.setAccessible(true);
				
				initCropsMethod.invoke(null, ssSpring, (Set<String>) springPlantsField.get(null), 1);
				initCropsMethod.invoke(null, ssSummer, (Set<String>) summerPlantsField.get(null), 2);
				initCropsMethod.invoke(null, ssAutumn, (Set<String>) autumnPlantsField.get(null), 4);
				initCropsMethod.invoke(null, ssWinter, (Set<String>) winterPlantsField.get(null), 8);
				
				System.out.println("[Seasonality-compat] The configuration files for mods that depend on Serene Seasons have been updated");
			}
		} catch (Throwable e) {
			Seasonality.LOGGER.warn("Error merging agricultural compatibility: " + e.getMessage());
			e.printStackTrace();
		}
	}

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new SeasonalityCommand());
        event.registerServerCommand(new CommandSeasonDuration());
    }
}
