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
package com.oxnull.seasonality.season;

import com.oxnull.seasonality.season.duration.AnnualSchedule;
import com.oxnull.seasonality.season.duration.DurationSettings;
import com.oxnull.seasonality.season.duration.ScheduleBuilder;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.storage.WorldSavedData;

import java.util.Random;

public class TemporalSavedData extends WorldSavedData {
    public static final String DATA_IDENTIFIER = "seasonality_temporal_data";
    public int seasonCycleTicks;
    private final DurationSettings settings = new DurationSettings();
    private AnnualSchedule schedule;
    private TemporalCalendar cachedCalendar;
    private int cachedCalendarTicks = -1;
    public TemporalSavedData() {
        this(DATA_IDENTIFIER);
    }
    public TemporalSavedData(String identifier) {
        super(identifier);
    }
    public DurationSettings getSettings() {
        return settings;
    }
    public AnnualSchedule getSchedule() {
        return schedule;
    }
    public boolean isScheduled() {
        return settings.mode.usesSchedule() && schedule != null;
    }

    public TemporalCalendar getCalendar() {
        if(cachedCalendar == null || cachedCalendarTicks != seasonCycleTicks) {
            cachedCalendar = new TemporalCalendar(seasonCycleTicks);
            cachedCalendarTicks = seasonCycleTicks;
        }
        return cachedCalendar;
    }

    // Create the schedule if the mode requires it and it doesn't exist yet
    public void ensureSchedule(int dayDuration, Random rand) {
        if(settings.mode.usesSchedule() && schedule == null) {
            schedule = ScheduleBuilder.build(settings, dayDuration, rand);
            seasonCycleTicks = Math.min(seasonCycleTicks, (int) schedule.totalTicks() - 1);
            markDirty();
        }
    }

    public boolean tickScheduled(int dayDuration, Random rand) {
        ensureSchedule(dayDuration, rand);
        if(schedule == null) {
            return false;
        }
        seasonCycleTicks++;
        if(seasonCycleTicks >= schedule.totalTicks()) {
            seasonCycleTicks = 0;
            schedule = ScheduleBuilder.build(settings, dayDuration, rand);
            markDirty();
            return true;
        }
        return false;
    }

    // Save the progress of the current subphase
    public void applySettings(DurationSettings newSettings, int dayDuration, Random rand) {
        AnnualSchedule next = newSettings.mode.usesSchedule() ? ScheduleBuilder.build(newSettings, dayDuration, rand) : null;
        if(next != null) {
            if(schedule != null) {
                seasonCycleTicks = (int) schedule.remapProgress(seasonCycleTicks, next);
            } else {
                int legacyCycle = Math.max(1, TemporalCalendar.ZERO.getCycleDuration());
                double frac = (seasonCycleTicks % legacyCycle) / (double) legacyCycle;
                seasonCycleTicks = (int) Math.min(next.totalTicks() - 1, (long) (frac * next.totalTicks()));
            }
        }
        schedule = next;
        settings.copyFrom(newSettings);
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.seasonCycleTicks = nbt.getInteger("CycleTicks");
        if(nbt.hasKey("Duration"))
            settings.readFromNBT(nbt.getCompoundTag("Duration"));
        if(nbt.hasKey("Schedule")) {
            schedule = AnnualSchedule.readFromNBT(nbt.getCompoundTag("Schedule"));
        }
        if(!settings.mode.usesSchedule()) {
            schedule = null;
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setInteger("CycleTicks", this.seasonCycleTicks);
        nbt.setTag("Duration", settings.writeToNBT(new NBTTagCompound()));
        if(schedule != null) {
            nbt.setTag("Schedule", schedule.writeToNBT(new NBTTagCompound()));
        }
        return nbt;
    }
}
