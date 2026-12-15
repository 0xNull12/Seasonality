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

import com.oxnull.seasonality.Tags;
import com.oxnull.seasonality.api.config.SeasonalityOption;
import com.oxnull.seasonality.api.config.SyncedConfig;
import com.oxnull.seasonality.core.Seasonality;
import com.oxnull.seasonality.season.duration.DurationMode;
import com.oxnull.seasonality.season.duration.DurationSettings;
import net.minecraftforge.common.config.Config;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Config(
    modid = Tags.MOD_ID,
    name = "seasonality/temporal",
    category = ""
)
public class TemporalConfig {
    @Config.Name("Time Settings")
    public static TimeSettings time = new TimeSettings();

    @Config.Name("Weather Settings")
    public static WeatherSettings weather = new WeatherSettings();

    @Config.Name("Aesthetic Settings")
    public static AestheticSettings aesthetics = new AestheticSettings();

    @Config.Name("Dimension Settings")
    public static DimensionSettings dimensions = new DimensionSettings();

    @Config.Name("Season Duration Settings")
    public static DurationCategory durations = new DurationCategory();

    public static volatile Set<Integer> whitelistedDimensionsCache = Collections.singleton(0);
    private static volatile DurationSettings defaultDuration = new DurationSettings();

    public static class TimeSettings {
        @Config.Name("Day Duration")
        @Config.Comment("The duration of a Minecraft day in ticks")
        @Config.RangeInt(min = 20, max = Integer.MAX_VALUE)
        @Config.RequiresWorldRestart
        public int dayDuration = 24000;

        @Config.Name("Sub Season Duration")
        @Config.Comment("The duration of a sub-phase in days")
        @Config.RangeInt(min = 1, max = Integer.MAX_VALUE)
        @Config.RequiresWorldRestart
        public int subSeasonDuration = 7;

        @Config.Name("Starting Sub Season")
        @Config.Comment("Starting sub-phase (0=Random, 1-3=Spring, 4-6=Summer, 7-9=Autumn, 10-12=Winter)")
        @Config.RangeInt(min = 0, max = 12)
        @Config.RequiresWorldRestart
        public int startingSubSeason = 5;

        @Config.Name("Progress Season While Offline")
        @Config.Comment("Progress seasons while server is empty")
        public boolean progressSeasonWhileOffline = true;

        @Config.Name("Skip time with Sleeping")
        @Config.Comment("Advance seasons when all players sleep")
        public boolean advanceSeasonWhileSleeping = true;

        @Config.Name("Change Daylight with Seasons")
        @Config.Comment("Modify sunrise/sunset times based on season")
        public boolean changeDaylightWithSeasons = true;
    }

    public static class WeatherSettings {
        @Config.Name("Generate Snow")
        @Config.Comment("Enable snow generation in winter")
        public boolean generateSnow = true;

        @Config.Name("Generate Ice")
        @Config.Comment("Enable water freezing in winter")
        public boolean generateIce = true;

        @Config.Name("Change Weather Frequency")
        @Config.Comment("Modify rain/snow frequency per season")
        public boolean changeWeatherFrequency = true;

        @Config.Name("Disable Seasonal Snow")
        @Config.Comment("Set to true to completely disable seasonal snow generation in all biomes while retaining weather and celestial changes.")
        public boolean disableSeasonalSnow = false;
    }

    public static class AestheticSettings {
        @Config.Name("Change Grass Colour")
        @Config.Comment("Tint grass based on season")
        public boolean changeGrassColour = true;

        @Config.Name("Change Foliage Colour")
        @Config.Comment("Tint leaves based on season")
        public boolean changeFoliageColour = true;

        @Config.Name("Change Birch Colour")
        @Config.Comment("Tint birch leaves based on season")
        public boolean changeBirchColour = true;
    }

    public static class DimensionSettings {
        @Config.Name("Whitelisted Dimensions")
        @Config.Comment("Dimensions where seasons apply")
        public String[] whitelistedDimensions = new String[] {"0"};
    }

    public static class DurationCategory {
        @Config.Name("Duration Mode")
        @Config.Comment("DEFAULT (legacy uniform) | YEAR_LENGTH | PER_SEASON | PER_SUBPHASE | RANDOM_RANGE")
        public String durationMode = "DEFAULT";

        @Config.Name("Year Length Days")
        @Config.Comment("YEAR_LENGTH: total number of days in a full year (all 4 seasons).")
        @Config.RangeInt(min = 1, max = DurationSettings.MAX_DAYS)
        public int yearLengthDays = 96;

        @Config.Name("Use Season Weights")
        @Config.Comment("YEAR_LENGTH: Distribute the year using Season Days as relative weights, rather than distributing it evenly.")
        public boolean useSeasonWeights = false;

        @Config.Name("Season Days")
        @Config.Comment("PER_SEASON: days per season (spring, summer, autumn, winter).")
        public int[] seasonDays = new int[] { 24, 24, 24, 24 };

        @Config.Name("Sub Phase Days")
        @Config.Comment("PER_SUBPHASE: days for each of the 12 sub-phases, in order.")
        public int[] subPhaseDays = new int[] { 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8 };

        @Config.Name("Random Min Days")
        @Config.Comment("RANDOM_RANGE: minimum days per season, re-rolled every year.")
        public int[] randomMin = new int[] { 6, 10, 6, 6 };

        @Config.Name("Random Max Days")
        @Config.Comment("RANDOM_RANGE: maximum days per season, re-rolled every year.")
        public int[] randomMax = new int[] { 14, 26, 14, 30 };
    }

    public static void bake() {
        SyncedConfig.addOption(SeasonalityOption.DAY_DURATION, String.valueOf(time.dayDuration));
        SyncedConfig.addOption(SeasonalityOption.SUB_SEASON_DURATION, String.valueOf(time.subSeasonDuration));
        SyncedConfig.addOption(SeasonalityOption.STARTING_SUB_SEASON, String.valueOf(time.startingSubSeason));
        SyncedConfig.addOption(SeasonalityOption.PROGRESS_SEASON_WHILE_OFFLINE, String.valueOf(time.progressSeasonWhileOffline));
        SyncedConfig.addOption(SeasonalityOption.ADVANCE_SEASON_WHILE_SLEEPING, String.valueOf(time.advanceSeasonWhileSleeping));
        SyncedConfig.addOption(SeasonalityOption.CHANGE_DAYLIGHT_WITH_SEASONS, String.valueOf(time.changeDaylightWithSeasons));
        Set<Integer> newCache = new HashSet<>();
        for(String dimStr : dimensions.whitelistedDimensions) {
            try {
                newCache.add(Integer.parseInt(dimStr.trim()));
            } catch (NumberFormatException e) {
                Seasonality.LOGGER.warn("Invalid dimension ID in the configuration: '{}'", dimStr);
            }
        }
        
        whitelistedDimensionsCache = Collections.unmodifiableSet(newCache);
        DurationSettings d = new DurationSettings();
        d.mode = DurationMode.parse(durations.durationMode);
        d.yearLengthDays = durations.yearLengthDays;
        d.useSeasonWeights = durations.useSeasonWeights;
        copyIntArray(durations.seasonDays, d.seasonDays, new int[] { 24, 24, 24, 24 });
        copyIntArray(durations.subPhaseDays, d.subPhaseDays, new int[] { 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8 });
        copyIntArray(durations.randomMin, d.randomMin, new int[] { 6, 10, 6, 6 });
        copyIntArray(durations.randomMax, d.randomMax, new int[] { 14, 26, 14, 30 });
        d.sanitize();
        defaultDuration = d;
    }

    private static void copyIntArray(int[] src, int[] dst, int[] def) {
        for(int i = 0; i < dst.length; i++) {
            dst[i] = (src != null && i < src.length) ? src[i] : def[i];
        }
    }

    public static boolean isDimensionWhitelisted(int dimension) {
        return whitelistedDimensionsCache.contains(dimension);
    }

    public static DurationSettings getDefaultDurationSettings() {
        DurationSettings copy = new DurationSettings();
        copy.copyFrom(defaultDuration);
        return copy;
    }
}
