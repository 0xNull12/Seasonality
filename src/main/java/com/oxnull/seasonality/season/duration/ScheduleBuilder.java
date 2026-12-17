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

import java.util.Random;
import java.util.Arrays;

// Creates an AnnualSchedule based on DurationSettings. Deterministic, except in the case of RANDOM_RANGE
public final class ScheduleBuilder {
    private ScheduleBuilder() {}
    public static AnnualSchedule build(DurationSettings s, int ticksPerDay, Random rand) {
        s.sanitize();
        long day = Math.max(1, ticksPerDay);
        int[] out = new int[AnnualSchedule.PHASES];
        switch (s.mode) {
            case PER_SUBPHASE: {
                for(int i = 0; i < AnnualSchedule.PHASES; i++) {
                    out[i] = (int) Math.min(Integer.MAX_VALUE, s.subPhaseDays[i] * day);
                }
                break;
            }
            case PER_SEASON: {
                for(int season = 0; season < 4; season++) {
                    splitSeason(s.seasonDays[season] * day, season, out);
                }
                break;
            }
            case RANDOM_RANGE: {
                for(int season = 0; season < 4; season++) {
                    int min = s.randomMin[season], max = s.randomMax[season];
                    int days = min + (max > min ? rand.nextInt(max - min + 1) : 0);
                    splitSeason(days * day, season, out);
                }
                break;
            }
            case YEAR_LENGTH: {
                long total = s.yearLengthDays * day;
                long[] weights = new long[4];
                for(int i = 0; i < 4; i++) {
                    weights[i] = s.useSeasonWeights ? s.seasonDays[i] : 1L;
                }
                int[] seasonTicks = distribute(total, weights);
                for(int season = 0; season < 4; season++) {
                    splitSeason(seasonTicks[season], season, out);
                }
                break;
            }
            default: {
                // The DEFAULT option bypasses the engine, it is an alternative for migrating from older versions (of the mod, obviously)
                int uniform = (int) Math.min(Integer.MAX_VALUE, 8L * day);
                Arrays.fill(out, uniform);
                break;
            }
        }

        for(int i = 0; i < out.length; i++) {
            if(out[i] <= 0) {
                out[0] = 1;
            }
        }
        if(Arrays.stream(out).allMatch(v -> v == 1)) {
            int uniform = (int) Math.min(Integer.MAX_VALUE, 8L * day);
            Arrays.fill(out, Math.max(1, uniform));
        }
        
        return AnnualSchedule.of(out);
    }

    // Divide the ticks of a season into equal parts among its 3 subphases
    private static void splitSeason(long seasonTicks, int season, int[] out) {
        int[] parts = distribute(seasonTicks, new long[]{1, 1, 1});
        int base = season * 3;
        out[base] = parts[0];
        out[base + 1] = parts[1];
        out[base + 2] = parts[2];
    }

    // Distribution of the principal remainder
    private static int[] distribute(long total, long[] weights) {
        int n = weights.length;
        long sum = 0;
        for(int i = 0; i < n; i++) {
            if(weights[i] < 0) { 
                weights[i] = 0;
            }
            sum += weights[i];
        }
        if(sum <= 0) {
            for(int i = 0; i < n; i++) {
                weights[i] = 1;
            }
            sum = n;
        }

        long[] base = new long[n];
        long[] rem = new long[n];
        long assigned = 0;
        for(int i = 0; i < n; i++) {
            long exact = total * weights[i];
            base[i] = exact / sum;
            rem[i]  = exact % sum;
            assigned += base[i];
        }

        int leftover = (int) Math.max(0, total - assigned);
        int[] order = new int[n];
        int[] out = new int[n];
        for(int i = 0; i < n; i++) {
            order[i] = i;
        }
        for(int i = 1; i < n; i++) {
            int cur = order[i], j = i - 1;
            while (j >= 0 && rem[order[j]] < rem[cur]) { order[j + 1] = order[j]; j--; }
            order[j + 1] = cur;
        }
        for(int k = 0; k < leftover && k < n; k++) {
            base[order[k]]++;
        }
        for(int i = 0; i < n; i++) {
            out[i] = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, base[i]));
        }
        return out;
    }
}
