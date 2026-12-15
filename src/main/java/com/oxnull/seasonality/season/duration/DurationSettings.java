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
package com.oxnull.seasonality.season.duration;

import net.minecraft.nbt.NBTTagCompound;
import java.util.Arrays;

/**
 * World-specific duration settings. All values are expressed in days, the engine converts them to ticks
*/
public final class DurationSettings {
    public static final int SEASONS = 4;
    public static final int SUBPHASES = 12;
    public static final int MAX_DAYS = 3650;
    public DurationMode mode = DurationMode.DEFAULT;
    public int yearLengthDays = 96;
    // spring, summer, autumn, winter
    public final int[] seasonDays = {24, 24, 24, 24};
    // early/mid/late for each season
    public final int[] subPhaseDays = new int[SUBPHASES];
    public final int[] randomMin = {6, 10, 6, 6};
    public final int[] randomMax = {14, 26, 14, 30};
    public boolean useSeasonWeights = false;
    public DurationSettings() {
        Arrays.fill(subPhaseDays, 8);
    }

    public void copyFrom(DurationSettings o) {
        this.mode = o.mode;
        this.yearLengthDays = o.yearLengthDays;
        System.arraycopy(o.seasonDays, 0, this.seasonDays, 0, SEASONS);
        System.arraycopy(o.subPhaseDays, 0, this.subPhaseDays, 0, SUBPHASES);
        System.arraycopy(o.randomMin, 0, this.randomMin, 0, SEASONS);
        System.arraycopy(o.randomMax, 0, this.randomMax, 0, SEASONS);
        this.useSeasonWeights = o.useSeasonWeights;
        sanitize();
    }

    // Limit everything to reasonable ranges
    public void sanitize() {
        yearLengthDays = clamp(yearLengthDays);
        for(int i = 0; i < SEASONS; i++) {
            seasonDays[i] = clamp(seasonDays[i]);
            randomMin[i] = clamp(randomMin[i]);
            randomMax[i] = clamp(randomMax[i]);
            if(randomMin[i] > randomMax[i]) {
                int t = randomMin[i]; randomMin[i] = randomMax[i]; randomMax[i] = t;
            }
        }
        for(int i = 0; i < SUBPHASES; i++) {
            subPhaseDays[i] = clamp(subPhaseDays[i]);
        }
    }

    private static int clamp(int v) {
        return v < 1 ? 1 : Math.min(v, MAX_DAYS);
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag.setString("mode", mode.name());
        tag.setInteger("yearDays", yearLengthDays);
        tag.setIntArray("seasonDays", seasonDays.clone());
        tag.setIntArray("subPhaseDays", subPhaseDays.clone());
        tag.setIntArray("randMin", randomMin.clone());
        tag.setIntArray("randMax", randomMax.clone());
        tag.setBoolean("useWeights", useSeasonWeights);
        return tag;
    }

    public void readFromNBT(NBTTagCompound tag) {
        mode = DurationMode.parse(tag.getString("mode"));
        if(tag.hasKey("yearDays")) {
            yearLengthDays = tag.getInteger("yearDays");
        }
        readInto(tag, "seasonDays", seasonDays, SEASONS);
        readInto(tag, "subPhaseDays", subPhaseDays, SUBPHASES);
        readInto(tag, "randMin", randomMin, SEASONS);
        readInto(tag, "randMax", randomMax, SEASONS);
        useSeasonWeights = tag.getBoolean("useWeights");
        sanitize();
    }

    private static void readInto(NBTTagCompound tag, String key, int[] dst, int len) {
        if(!tag.hasKey(key)) {
            return;
        }
        int[] src = tag.getIntArray(key);
        System.arraycopy(src, 0, dst, 0, Math.min(src.length, len));
    }
}
