package com.oxnull.seasonality.compat.weather2;

import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.api.season.SeasonalityAPI;
import com.oxnull.seasonality.config.Weather2Config;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

public final class Weather2Compat {
    private static Boolean loaded;
    private Weather2Compat() {}
    public static boolean isLoaded() {
        if (loaded == null) loaded = Loader.isModLoaded("weather2");
        return loaded;
    }

    public static AnnualSeason season(World world) {
        try {
            return SeasonalityAPI.getTemporalState(world).getAnnualSeason();
        } catch (Exception e) {
            return null;
        }
    }

    // Seasonal wind facto
    public static float windFactor(World world) {
        if(!Weather2Config.storms.enableSeasonalWind) return 1.0F;
        AnnualSeason s = season(world);
        if(s == null) return 1.0F;
        switch (s) {
            case AUTUMN: return (float) Weather2Config.wind.autumnMultiplier;
            case WINTER: return (float) Weather2Config.wind.winterMultiplier;
            default:     return (float) Weather2Config.wind.defaultMultiplier;
        }
    }

    // Seasonal Severe Storm Factor 
    public static float stormFactor(World world) {
        if(!Weather2Config.storms.enableSeasonalStorms) return 1.0F;
        AnnualSeason s = season(world);
        if(s == null) return 1.0F;
        switch (s) {
            case SUMMER: return (float) Weather2Config.storms.summerMultiplier;
            case SPRING: return (float) Weather2Config.storms.springMultiplier;
            case WINTER: return (float) Weather2Config.storms.winterMultiplier;
            default:     return 1.0F;
        }
    }
    
    // Seasonal gust factor
    public static float gustFactor(World world) {
        if(!Weather2Config.wind.enableSeasonalGusts) return 1.0F;
        AnnualSeason s = season(world);
        if (s == null) return 1.0F;
        switch (s) {
            case AUTUMN: return (float) Weather2Config.wind.autumnGustMultiplier;
            case WINTER: return (float) Weather2Config.wind.winterGustMultiplier;
            default:     return (float) Weather2Config.wind.defaultGustMultiplier;
        }
    }
}
