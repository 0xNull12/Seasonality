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

import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.api.season.ITemporalState;
import com.oxnull.seasonality.season.duration.AnnualSchedule;

public final class ScheduledCalendar implements ITemporalState {
    private final int tickInYear;
    private final AnnualSchedule schedule;
    private final int dayDuration;
    public ScheduledCalendar(int tickInYear, AnnualSchedule schedule, int dayDuration) {
        this.tickInYear = Math.max(0, tickInYear);
        this.schedule = schedule;
        this.dayDuration = dayDuration > 0 ? dayDuration : 24000;
    }

    public AnnualSchedule getSchedule() {
        return schedule;
    }

    public int phaseIndex() {
        return schedule.phaseIndexAt(tickInYear);
    }

    public int remainingTicksInPhase() {
        return (int) schedule.remainingInPhase(tickInYear);
    }

    // The starting point of a season (0 = spring... 3 = winter) within the year
    public int seasonStartTick(int season) {
        return (int) schedule.startTick(season * 3);
    }

    // The duration, in ticks, of a season within the current year
    public int seasonTicks(int season) {
        int b = season * 3;
        return schedule.phaseTicks(b) + schedule.phaseTicks(b + 1) + schedule.phaseTicks(b + 2);
    }

    @Override
    public int getDayDuration() {
        return dayDuration;
    }

    @Override
    public int getSubPhaseDuration() {
        return schedule.phaseTicks(phaseIndex());
    }

    @Override
    public int getSeasonDuration() {
        return seasonTicks(phaseIndex() / 3);
    }

    @Override
    public int getCycleDuration() {
        return (int) Math.min(Integer.MAX_VALUE, schedule.totalTicks());
    }

    @Override
    public int getCycleTicks() {
        return tickInYear;
    }

    @Override
    public int getDay() {
        return tickInYear / dayDuration;
    }

    @Override
    public AnnualSeason.SubPhase getSubPhase() {
        return AnnualSeason.SubPhase.VALUES[phaseIndex()];
    }

    @Override
    public AnnualSeason getAnnualSeason() {
        return getSubPhase().getParentSeason();
    }

    @Override
    public AnnualSeason.TropicalCycle getTropicalCycle() {
        int index = (((phaseIndex() + 11) / 2) + 5) % AnnualSeason.TropicalCycle.VALUES.length;
        return AnnualSeason.TropicalCycle.VALUES[index];
    }
}
