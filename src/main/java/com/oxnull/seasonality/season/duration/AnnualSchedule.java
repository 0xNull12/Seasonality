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

public final class AnnualSchedule {
    public static final int PHASES = DurationSettings.SUBPHASES;
    private final int[] phaseTicks = new int[PHASES];
    private final long[] startTicks = new long[PHASES];
    private long totalTicks;
    public AnnualSchedule() {
        Arrays.fill(phaseTicks, 1);
        rebuild();
    }

    public static AnnualSchedule of(int[] ticks) {
        AnnualSchedule s = new AnnualSchedule();
        for(int i = 0; i < PHASES; i++) {
            s.phaseTicks[i] = Math.max(1, ticks[i]);
        }
        s.rebuild();
        return s;
    }

    private void rebuild() {
        long acc = 0;
        for(int i = 0; i < PHASES; i++) {
            startTicks[i] = acc;
            acc += phaseTicks[i];
        }
        totalTicks = acc;
    }

    public long totalTicks() {
        return totalTicks;
    }

    public int phaseTicks(int idx) {
        return phaseTicks[idx];
    }

    public long startTick(int idx) {
        return startTicks[idx];
    }

    public int[] toArray() {
        return phaseTicks.clone();
    }

    public int phaseIndexAt(long tickInYear) {
        long t = normalize(tickInYear);
        for(int i = PHASES - 1; i >= 0; i--) {
            if(t >= startTicks[i]) {
                return i;
            }
        }
        return 0;
    }

    public long offsetInPhase(long tickInYear) {
        long t = normalize(tickInYear);
        return t - startTicks[phaseIndexAt(t)];
    }

    public long remainingInPhase(long tickInYear) {
        int idx = phaseIndexAt(tickInYear);
        return phaseTicks[idx] - offsetInPhase(tickInYear);
    }

    private long normalize(long t) {
        if(totalTicks <= 0) {
            return 0;
        }
        long v = t % totalTicks;
        return v < 0 ? v + totalTicks : v;
    }

    /**
     * Reorganizes the progress into a new schedule while maintaining the progress of the
     * current subphase, so that last-minute changes never cause the progress to fall short of or exceed the new duration
     */
    public long remapProgress(long oldTickInYear, AnnualSchedule next) {
        int idx = phaseIndexAt(oldTickInYear);
        long len = phaseTicks[idx];
        double frac = len > 0 ? (double) offsetInPhase(oldTickInYear) / (double) len : 0.0D;
        long newOffset = (long) (frac * next.phaseTicks[idx]);
        newOffset = Math.min(newOffset, next.phaseTicks[idx] - 1L);
        return next.startTick(idx) + Math.max(0, newOffset);
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag.setIntArray("phaseTicks", toArray());
        return tag;
    }

    public static AnnualSchedule readFromNBT(NBTTagCompound tag) {
        int[] arr = tag.getIntArray("phaseTicks");
        if(arr.length != PHASES) {
            return new AnnualSchedule();
        }
        return of(arr);
    }
}
