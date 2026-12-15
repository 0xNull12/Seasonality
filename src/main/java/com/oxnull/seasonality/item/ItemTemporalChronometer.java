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
import com.oxnull.seasonality.season.TemporalCalendar;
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

import java.util.HashMap;
import java.util.Map;

/**
 * A clock or calendar that shows what season it is
 */
public class ItemTemporalChronometer extends Item {
    private final Map<Integer, ChronometerAnimationState> animationStates = new HashMap<>();
    public ItemTemporalChronometer() {
		this.addPropertyOverride(new ResourceLocation("seasonality", "phase"), new IItemPropertyGetter() {
            @Override
            @SideOnly(Side.CLIENT)
            public float apply(ItemStack stack, World world, EntityLivingBase entity) {
                Entity holder = entity != null ? entity : stack.getItemFrame();
                if(world == null && holder != null) {
                    world = holder.world;
                }

                if(world == null) return 1.0F; 

                double targetFrame;
                int dimension = world.provider.getDimension();

                if (TemporalConfig.isDimensionWhitelisted(dimension)) {
                    ITemporalState state = SeasonalityAPI.getTemporalState(world);
                    if(state == null) return 0.0F;
                    if(state instanceof ScheduledCalendar) {
                        ScheduledCalendar sc = (ScheduledCalendar) state;
                        int idx = sc.phaseIndex();
                        int len = Math.max(1, sc.getSubPhaseDuration());
                        int remaining = sc.remainingTicksInPhase();
                        double within = 1.0D - ((double) remaining / (double) len);
                        targetFrame = (idx + MathHelper.clamp((float) within, 0.0F, 1.0F)) / 12.0D;
                    } else {
                        int cycleDuration = state.getCycleDuration();
                        if(cycleDuration <= 0) return 0.0F;
                        targetFrame = (double) state.getCycleTicks() / (double) cycleDuration;
                    }
                } else {
                    targetFrame = Math.random();
                }

                ChronometerAnimationState state = animationStates.computeIfAbsent(dimension, k -> new ChronometerAnimationState());
                double smoothedFrame = state.calculateSmoothedFrame(world, targetFrame);
                float normalizedProgress = MathHelper.positiveModulo((float) smoothedFrame, 1.0F);
                int phaseIndex = MathHelper.floor(normalizedProgress * 12.0F);
                phaseIndex = MathHelper.clamp(phaseIndex, 0, 11);

                return (float) phaseIndex / 12.0F;
            }
        });
    }

    @SideOnly(Side.CLIENT)
    private static class ChronometerAnimationState {
        private double currentFrame;
        private double velocity;
        private long lastWorldTime;

        private double calculateSmoothedFrame(World world, double targetFrame) {
            long currentTime = world.getTotalWorldTime();
            if (currentTime != this.lastWorldTime) {
                this.lastWorldTime = currentTime;
                double delta = targetFrame - this.currentFrame;

                if (delta < -0.5D) delta += 1.0D;
                if (delta > 0.5D) delta -= 1.0D;

                this.velocity = (this.velocity + delta * 0.1D) * 0.9D;
                this.currentFrame += this.velocity;
            }
            return this.currentFrame;
        }
    }
}

