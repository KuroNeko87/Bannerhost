// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.net;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.client.ClientHooks;
import com.kuroneko87.bannerhost.menu.CommandMenu;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;

/** The only thing a client can send is that it wants the command screen. Its buttons are ordinary menu buttons. */
public final class Net {
    private Net() {}
    private static final String VERSION = "3";

    /** SWING is stretched to a length, CAST lasts while the soldier casts, RELEASE plays once. */
    public enum Kind { SWING, CAST, RELEASE }

    public record Animate(int entity, String animation, Kind kind, boolean mirrored, int length) implements CustomPacketPayload {
        static final Type<Animate> TYPE = new Type<>(Bannerhost.id("animate"));
        static final StreamCodec<FriendlyByteBuf, Animate> CODEC = StreamCodec.ofMember(Animate::write, Animate::read);
        private void write(FriendlyByteBuf b) { b.writeVarInt(entity); b.writeUtf(animation); b.writeEnum(kind); b.writeBoolean(mirrored); b.writeVarInt(length); }
        private static Animate read(FriendlyByteBuf b) { return new Animate(b.readVarInt(), b.readUtf(), b.readEnum(Kind.class), b.readBoolean(), b.readVarInt()); }
        @Override public Type<Animate> type() { return TYPE; }
    }

    /** Soldiers to outline. */
    public record Marked(int[] ids) implements CustomPacketPayload {
        static final Type<Marked> TYPE = new Type<>(Bannerhost.id("marked"));
        static final StreamCodec<FriendlyByteBuf, Marked> CODEC = StreamCodec.of((b, m) -> b.writeVarIntArray(m.ids), b -> new Marked(b.readVarIntArray()));
        @Override public Type<Marked> type() { return TYPE; }
    }

    public record OpenCommand() implements CustomPacketPayload {
        static final Type<OpenCommand> TYPE = new Type<>(Bannerhost.id("open_command"));
        static final StreamCodec<FriendlyByteBuf, OpenCommand> CODEC = StreamCodec.unit(new OpenCommand());
        @Override public Type<OpenCommand> type() { return TYPE; }
    }

    /** Handlers run on the main thread. */
    public static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar(VERSION);
        r.playToClient(Animate.TYPE, Animate.CODEC, (m, c) -> ClientHooks.animate(m));
        r.playToClient(Marked.TYPE, Marked.CODEC, (m, c) -> ClientHooks.marked(m.ids));
        r.playToServer(OpenCommand.TYPE, OpenCommand.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) CommandMenu.open(p); });
    }

    public static void marked(ServerPlayer p, List<Integer> ids) { PacketDistributor.sendToPlayer(p, new Marked(ids.stream().mapToInt(i -> i).toArray())); }
    public static void animate(Soldier s, String animation, Kind kind, boolean mirrored, int length) {
        PacketDistributor.sendToPlayersTrackingEntity(s, new Animate(s.getId(), animation, kind, mirrored, length));
    }
}
