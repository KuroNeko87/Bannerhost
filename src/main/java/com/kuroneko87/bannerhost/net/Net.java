// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.net;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.client.ClientHooks;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/** Server to client only. There is no packet a client could send yet. */
public final class Net {
    private Net() {}
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Bannerhost.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Swing(int entity, String animation, boolean offhand, int length, float windup) {
        void write(FriendlyByteBuf b) { b.writeVarInt(entity); b.writeUtf(animation); b.writeBoolean(offhand); b.writeVarInt(length); b.writeFloat(windup); }
        static Swing read(FriendlyByteBuf b) { return new Swing(b.readVarInt(), b.readUtf(), b.readBoolean(), b.readVarInt(), b.readFloat()); }
    }

    public static void register() {
        CHANNEL.registerMessage(0, Swing.class, Swing::write, Swing::read, (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.swing(m)));
            c.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void swing(Soldier s, String animation, boolean offhand, int length, float windup) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> s), new Swing(s.getId(), animation, offhand, length, windup));
    }
}
