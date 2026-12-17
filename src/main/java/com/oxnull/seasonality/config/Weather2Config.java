package com.oxnull.seasonality.config;

import com.oxnull.seasonality.api.config.SeasonalityOption;
import com.oxnull.seasonality.api.config.SyncedConfig;
import com.oxnull.seasonality.core.Seasonality;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = Seasonality.MOD_ID, name = "seasonality/weather2", category = "")
@Mod.EventBusSubscriber(modid = Seasonality.MOD_ID)
public class Weather2Config {
    public static Wind wind = new Wind();
    public static Storms storms = new Storms();
    @SubscribeEvent
    public static void onChanged(ConfigChangedEvent.OnConfigChangedEvent e) {
        if(e.getModID().equals(Seasonality.MOD_ID)) {
            ConfigManager.sync(Seasonality.MOD_ID, Config.Type.INSTANCE);
        }
    }

    public static class Wind {
        @Config.Comment("Global wind multiplier in Autumn (1.4 = +40%).")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double autumnMultiplier = 1.4;

        @Config.Comment("Global wind multiplier in Winter (steady cold airflow).")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double winterMultiplier = 1.15;

        @Config.Comment("Global wind multiplier in Spring/Summer.")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double defaultMultiplier = 1.0;
        
        @Config.Comment("Gust intensity multiplier in Autumn (stronger gusts).")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double autumnGustMultiplier = 1.6;

        @Config.Comment("Gust intensity multiplier in Winter.")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double winterGustMultiplier = 1.2;

        @Config.Comment("Gust intensity multiplier in Spring/Summer.")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double defaultGustMultiplier = 1.0;

        @Config.Comment("Master toggle for seasonal gusts.")
        public boolean enableSeasonalGusts = true;
    }

    public static class Storms {
        @Config.Comment("Severe storm / tornado chance multiplier in Summer (heat buildup).")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double summerMultiplier = 1.5;

        @Config.Comment("Storm chance multiplier in Spring (moderate, frequent thunder).")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double springMultiplier = 1.2;

        @Config.Comment("Tornado / severe storm chance multiplier in Winter (drastically reduced).")
        @Config.RangeDouble(min = 0.0, max = 5.0)
        public double winterMultiplier = 0.3;

        @Config.Comment("Master toggle for seasonal storm modification.")
        public boolean enableSeasonalStorms = true;

        @Config.Comment("Master toggle for seasonal wind modification.")
        public boolean enableSeasonalWind = true;
    }

    public static void bake() {
        boolean anyEnabled = storms.enableSeasonalWind || storms.enableSeasonalStorms;
        SyncedConfig.addOption(SeasonalityOption.WEATHER2_ENABLE, String.valueOf(anyEnabled));
        SyncedConfig.addOption(SeasonalityOption.WEATHER2_WIND_MULT, String.valueOf(wind.defaultMultiplier));
        SyncedConfig.addOption(SeasonalityOption.WEATHER2_STORM_FREQ, String.valueOf(storms.summerMultiplier));
    }
}
