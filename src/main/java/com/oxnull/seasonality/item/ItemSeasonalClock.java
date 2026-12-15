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
 * Reloj antiguo adaptado: Muestra la progresión absoluta del ciclo de forma fluida y continua
 */
public class ItemSeasonalClock extends Item {
    private final Map<Integer, ClockAnimationState> animationStates = new HashMap<>();

    public ItemSeasonalClock() {
        // Registra la propiedad clásica "time" para su giro continuo
        this.addPropertyOverride(new ResourceLocation("time"), new IItemPropertyGetter() {
            @Override
            @SideOnly(Side.CLIENT)
            public float apply(ItemStack stack, World world, EntityLivingBase entity) {
                Entity holder = entity != null ? entity : stack.getItemFrame();
                if (world == null && holder != null) {
                    world = holder.world;
                }

                if (world == null) return 0.0F;

                double frame;
                int dimension = world.provider.getDimension();

                if (TemporalConfig.isDimensionWhitelisted(dimension)) {
                    // Extrae los datos usando la API moderna
                    ITemporalState state = SeasonalityAPI.getTemporalState(world);
                    if (state == null) return 0.0F;

                    int cycleDuration = state.getCycleDuration();
                    if (cycleDuration <= 0) return 0.0F;

                    // Lógica original: cálculo continuo (porcentaje directo entre 0.0 y 1.0)
                    frame = (double) state.getCycleTicks() / (double) cycleDuration;
                } else {
                    frame = Math.random();
                }

                ClockAnimationState animState = animationStates.computeIfAbsent(dimension, k -> new ClockAnimationState());
                frame = animState.calculateSmoothedFrame(world, frame);
                return MathHelper.positiveModulo((float) frame, 1.0F);
            }
        });
    }

    @SideOnly(Side.CLIENT)
    private static class ClockAnimationState {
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
