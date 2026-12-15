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
package com.oxnull.seasonality.item;

import com.oxnull.seasonality.api.season.SeasonalityAPI;
import com.oxnull.seasonality.api.season.ITemporalState;
import com.oxnull.seasonality.config.TemporalConfig;
import com.oxnull.seasonality.season.ScheduledCalendar;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A calendar that shows what season it is
 */
public class ItemCalendar extends Item {
    public ItemCalendar() {
		this.addPropertyOverride(new ResourceLocation("seasonality", "phase"), new IItemPropertyGetter() {
            @Override
            @SideOnly(Side.CLIENT)
            public float apply(ItemStack stack, World world, EntityLivingBase entity) {
                Entity holder = entity != null ? entity : stack.getItemFrame();
                if(world == null && holder != null) {
                    world = holder.world;
                }

                if(world == null) return 0.0F; 

                int dimension = world.provider.getDimension();
                if (TemporalConfig.isDimensionWhitelisted(dimension)) {
                    int randomPhase = (int) ((world.getTotalWorldTime() / 10) % 12L);
                    return (float) randomPhase / 12.0F;
                } 

                ITemporalState state = SeasonalityAPI.getTemporalState(world);
                if(state == null) {
                    return 0.0F;
                }
                int phaseIndex;
                if(state instanceof ScheduledCalendar) {
                    phaseIndex = ((ScheduledCalendar) state).phaseIndex();
                } else {
                    int cycleDuration = state.getCycleDuration();
                    if(cycleDuration <= 0) {
                        return 0.0F;
                    }
                    double progreso = (double) state.getCycleTicks() / (double) cycleDuration;
                    phaseIndex = MathHelper.floor(MathHelper.positiveModulo((float) progreso, 1.0F));
                }
                phaseIndex = MathHelper.clamp(phaseIndex, 0, 11);
                return (float) phaseIndex / 12.0F;
            }
        });
    }
}

