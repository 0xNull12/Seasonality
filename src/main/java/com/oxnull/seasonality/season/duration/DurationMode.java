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

public enum DurationMode {
    DEFAULT, YEAR_LENGTH,
    PER_SEASON, PER_SUBPHASE,
    RANDOM_RANGE;

    public static DurationMode parse(String s) {
        if(s != null) {
            for(DurationMode m : values()) {
                if(m.name().equalsIgnoreCase(s)) {
                    return m;
                }
            }
        }
        return DEFAULT;
    }

    public boolean usesSchedule() {
        return this != DEFAULT;
    }
}
