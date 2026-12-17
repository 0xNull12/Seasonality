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
package com.oxnull.seasonality.network.message;

import com.oxnull.seasonality.handler.season.TemporalManager;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import io.netty.buffer.ByteBuf;

public class CycleSyncPacket implements IMessage, IMessageHandler<CycleSyncPacket, IMessage> {
    public int dimension;
    public int seasonCycleTicks;
    public int[] phaseTicks = new int[0];
    private static final Queue<Runnable> PENDING = new ConcurrentLinkedQueue<>();
    public CycleSyncPacket() {}
    public CycleSyncPacket(int dimension, int seasonCycleTicks, int[] phaseTicks) {
        this.dimension = dimension;
        this.seasonCycleTicks = seasonCycleTicks;
        this.phaseTicks = phaseTicks != null ? phaseTicks : new int[0];
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.dimension = buf.readInt();
        this.seasonCycleTicks = buf.readInt();
        int len = buf.readInt();
        this.phaseTicks = new int[len];
        for(int i = 0; i < len; i++) {
            this.phaseTicks[i] = buf.readInt();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.dimension);
        buf.writeInt(this.seasonCycleTicks);
        buf.writeInt(this.phaseTicks.length);
        for(int v : this.phaseTicks) {
             buf.writeInt(v);
        }
    }

    @Override
    public IMessage onMessage(CycleSyncPacket message, MessageContext ctx) {
        if(ctx.side == Side.CLIENT) {
            Minecraft.getMinecraft().addScheduledTask(() -> {
                if(Minecraft.getMinecraft().player != null) {
                    apply(message);
                } else {
                    PENDING.add(() -> apply(message));
                }
            });
        }
        return null;
    }

    private static void apply(CycleSyncPacket message) {
        TemporalManager.clientCycleTicks.put(message.dimension, message.seasonCycleTicks);
        TemporalManager.applyClientSchedule(message.dimension, message.phaseTicks);
    }

    public static void flushPendingSyncs() {
        if(Minecraft.getMinecraft().player != null) {
            Runnable r;
            while((r = PENDING.poll()) != null) {
                r.run();
            }
        }
    }
}
