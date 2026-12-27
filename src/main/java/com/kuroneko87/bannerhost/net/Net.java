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

    /** SWING is stretched to a length, CAST lasts while the soldier casts, RELEASE plays once. */
    public enum Kind { SWING, CAST, RELEASE }

    public record Animate(int entity, String animation, Kind kind, boolean mirrored, int length) {
        void write(FriendlyByteBuf b) { b.writeVarInt(entity); b.writeUtf(animation); b.writeEnum(kind); b.writeBoolean(mirrored); b.writeVarInt(length); }
        static Animate read(FriendlyByteBuf b) { return new Animate(b.readVarInt(), b.readUtf(), b.readEnum(Kind.class), b.readBoolean(), b.readVarInt()); }
    }

    public static void register() {
        CHANNEL.registerMessage(0, Animate.class, Animate::write, Animate::read, (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.animate(m)));
            c.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void animate(Soldier s, String animation, Kind kind, boolean mirrored, int length) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> s), new Animate(s.getId(), animation, kind, mirrored, length));
    }
}
