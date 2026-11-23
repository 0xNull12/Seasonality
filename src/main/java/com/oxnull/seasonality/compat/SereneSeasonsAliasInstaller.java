package com.oxnull.seasonality.compat;

import com.oxnull.seasonality.core.Seasonality;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * Registers the sereneseasons mod after Forge has finished sorting the mods
 */
public final class SereneSeasonsAliasInstaller {
    private static boolean installed;
    private SereneSeasonsAliasInstaller() {}
    public static void install() {
        if(installed) return;
        installed = true;
        if(Loader.isModLoaded("sereneseasons")) return;

        Loader loader = Loader.instance();
        Map<String, ModContainer> indexed = loader.getIndexedModList();
        if(indexed == null) return;

        SereneSeasonsAliasContainer alias = new SereneSeasonsAliasContainer();
        try {
            indexed.put("sereneseasons", alias);
            Seasonality.LOGGER.info("[Seasonality-Compat] Modid sereneseasons has been registered");
            return;
        } catch (Throwable ignored) {}
		
		// It seems that CleanroomMC made some changes, and the method I was using stopped working
        try {
            for(Field f : Loader.class.getDeclaredFields()) {
                if(!Map.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                if(f.get(loader) != indexed) continue;

                Map<String, ModContainer> copy = new HashMap<>(indexed);
                copy.put("sereneseasons", alias);
                f.set(loader, copy);

                Seasonality.LOGGER.info("[Seasonality-Compat] The sereneseasons modid was recorded (field "{}").", f.getName());
                return;
            }
            Seasonality.LOGGER.warn("[Seasonality-Compat] The indexed mod map for Forge was not found; compatibility with Serene Seasons is disabled");
        } catch (Throwable t) {
            Seasonality.LOGGER.warn("[Seasonality-Compat] Could not register the modid sereneseasons: {}", t.toString());
        }
    }
}
