// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import javax.annotation.Nullable;

import java.util.*;
import java.util.function.Function;

/**
 * Followers go with their leader into another dimension, however he got there. Whoever was close to him when he
 * left comes after him one by one, to a safe place he can be reached from. Everyone else stands guard where he is.
 */
public final class Travel {
    /** How long a follower waits for a safe place on the other side. Minecraft's portal ticket keeps his chunk loaded for 15 seconds. */
    private static final int PATIENCE = 260;

    private static final class Passage {
        final Soldier soldier; final UUID leader; long next, until; final long last;
        Passage(Soldier s, UUID leader, long next, long until) { soldier = s; this.leader = leader; this.next = next; this.until = until; last = until + 2400; }
    }
    /** What a leader is told once all his followers have arrived or stayed. */
    private static final class Party { int came, stayed, open; }

    private final HostStore host;
    private final Map<UUID, Passage> passages = new LinkedHashMap<>();
    private final Map<UUID, Party> parties = new HashMap<>();

    /**
     * Where a follower last was beside his leader. Kept here and not in his body: when the leader leaves, a chunk next to
     * him can be put to sleep in the same moment, and its soldiers wake up as new bodies.
     */
    private static final class Near {
        final UUID leader; final ServerLevel level; final Vec3 he, me; final long at; boolean fetched;
        Near(UUID leader, ServerLevel level, Vec3 he, Vec3 me, long at) { this.leader = leader; this.level = level; this.he = he; this.me = me; this.at = at; }
    }
    private final Map<UUID, Near> near = new HashMap<>();

    Travel(HostStore host) { this.host = host; }

    void tick(MinecraftServer server) {
        long now = server.getTickCount();
        for (var s : List.copyOf(host.loaded())) {
            if (s.order.kind() != Order.Kind.FOLLOW || passages.containsKey(s.soldierId) || !s.isAlive()) continue;
            var p = server.getPlayerList().getPlayer(s.order.leader());
            if (p == null || !p.isAlive()) continue;
            if (p.level() == s.level()) { s.leaderPos = p.position(); near.put(s.soldierId, new Near(p.getUUID(), p.serverLevel(), p.position(), s.position(), now)); continue; }
            var party = parties.computeIfAbsent(p.getUUID(), k -> new Party());
            if (!wanted(s, p, now)) { stay(s, party); continue; }
            party.open++;
            // One after the other, as through a door.
            passages.put(s.soldierId, new Passage(s, p.getUUID(), now + 20 + 4L * party.open, now + PATIENCE));
            ((ServerLevel) s.level()).getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(s.blockPosition()), 3, s.blockPosition());
        }
        for (var i = near.entrySet().iterator(); i.hasNext(); ) {
            var x = i.next(); var n = x.getValue();
            if (now - n.at > (n.fetched ? PATIENCE : 40)) { i.remove(); continue; }
            var p = server.getPlayerList().getPlayer(n.leader);
            if (n.fetched || p == null || !p.isAlive() || p.level() == n.level || host.live(x.getKey()) != null || !close(n, p)) continue;
            // Asleep over there. Wake him, then he comes like the others.
            n.fetched = true;
            n.level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(BlockPos.containing(n.me)), 3, BlockPos.containing(n.me));
        }
        for (var i = passages.values().iterator(); i.hasNext(); ) {
            var x = i.next(); var s = x.soldier; var party = parties.computeIfAbsent(x.leader, k -> new Party());
            var p = server.getPlayerList().getPlayer(x.leader);
            // Another order, a death or the leader's return ends the matter.
            if (s.isRemoved() || !s.isAlive() || s.order.kind() != Order.Kind.FOLLOW || !x.leader.equals(s.order.leader()) || p != null && p.level() == s.level()) { i.remove(); party.open--; continue; }
            if (now < x.next) continue;
            // A new dimension may take long to load. The time only counts once the leader's surroundings are alive.
            if (p != null && now < x.last && !p.serverLevel().isPositionEntityTicking(p.blockPosition())) {
                x.next = now + 20; x.until = now + PATIENCE;
                ((ServerLevel) s.level()).getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(s.blockPosition()), 3, s.blockPosition());
                continue;
            }
            if (p == null || now > x.until) { i.remove(); party.open--; stay(s, party); continue; }
            x.next = now + 20;
            if (!p.isAlive()) continue;
            var at = arrival(p.serverLevel(), p);
            if (at == null) continue;
            i.remove(); party.open--;
            if (move(s, p.serverLevel(), at, p.getYRot())) party.came++; else stay(s, party);
        }
        parties.entrySet().removeIf(e -> {
            var y = e.getValue();
            if (y.open > 0) return false;
            var p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null && y.came + y.stayed > 0) p.displayClientMessage(y.stayed == 0 ? Component.translatable("bannerhost.travel.came", y.came) : Component.translatable("bannerhost.travel.some", y.came, y.stayed), true);
            return true;
        });
    }

    private boolean wanted(Soldier s, ServerPlayer p, long now) {
        var n = near.get(s.soldierId);
        return n != null && n.leader.equals(p.getUUID()) && n.level == s.level() && (n.fetched || now - n.at <= 40) && close(n, p);
    }
    private static boolean close(Near n, ServerPlayer p) {
        double r = Config.TRAVEL_RANGE.get();
        return Config.TRAVEL.get() && n.he.distanceToSqr(n.me) <= r * r && !Config.TRAVEL_DENY.get().contains(p.level().dimension().location().toString());
    }

    private void stay(Soldier s, Party party) { near.remove(s.soldierId); party.stayed++; s.guardHere(); }

    /** A leader who died comes back without his followers, wherever he wakes up. */
    void leaderDied(UUID player) {
        near.values().removeIf(n -> n.leader.equals(player));
        for (var s : List.copyOf(host.loaded())) if (s.order.kind() == Order.Kind.FOLLOW && player.equals(s.order.leader())) s.guardHere();
    }

    private boolean move(Soldier s, ServerLevel to, BlockPos at, float yaw) {
        if (s.viewer != null) s.viewer.closeContainer();
        s.setTarget(null);
        s.controller.stop(true);
        var from = s.level().dimension().location().toString();
        // Minecraft builds the soldier anew on the other side from his complete saved data and removes the old one in the same call.
        var e = s.changeDimension(to, new ITeleporter() {
            @Override public PortalInfo getPortalInfo(Entity x, ServerLevel l, Function<ServerLevel, PortalInfo> usual) { return new PortalInfo(Vec3.atBottomCenterOf(at), Vec3.ZERO, yaw, 0); }
            @Override public boolean isVanilla() { return false; }
        });
        if (!(e instanceof Soldier there)) return false; // another mod forbade it
        there.setPortalCooldown(200);
        near.remove(there.soldierId); there.leaderPos = there.position();
        host.travelled(there, from);
        return true;
    }

    /** Dry, solid, free, nothing burning next to it, and with a way to the leader. */
    @Nullable
    private static BlockPos arrival(ServerLevel l, ServerPlayer p) {
        var r = l.random; var walker = Bannerhost.SOLDIER.get().create(l);
        for (int i = 0, tries = 0; i < 60 && tries < 6; i++) {
            int far = 1 + i / 12;
            var at = ground(l, p.blockPosition().offset(r.nextInt(far * 2 + 1) - far, 0, r.nextInt(far * 2 + 1) - far));
            if (at == null || at.equals(p.blockPosition())) continue; // two on one narrow block would push each other off
            tries++;
            walker.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0); walker.setOnGround(true);
            var path = walker.getNavigation().createPath(p.blockPosition(), 1);
            if (path != null && path.canReach()) return at;
        }
        return null;
    }

    /** That place if one can stand there, otherwise the nearest one in the same chunk. */
    @Nullable
    static BlockPos safe(ServerLevel l, BlockPos p) {
        l.getChunkAt(p);
        BlockPos best = null; double least = Double.MAX_VALUE; var c = new ChunkPos(p);
        for (int x = c.getMinBlockX(); x <= c.getMaxBlockX(); x++) for (int z = c.getMinBlockZ(); z <= c.getMaxBlockZ(); z++) for (int y = Math.max(l.getMinBuildHeight() + 1, p.getY() - 64); y <= p.getY() + 32; y++) {
            var q = new BlockPos(x, y, z); double d = q.distSqr(p);
            if (d < least && stands(l, q)) { best = q; least = d; }
        }
        return best;
    }
    private static boolean stands(ServerLevel l, BlockPos p) {
        return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP) && l.noCollision(Bannerhost.SOLDIER.get().getAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5)) && calm(l, p);
    }

    @Nullable
    private static BlockPos ground(ServerLevel l, BlockPos near) {
        for (int up : new int[]{0, 1, -1, 2, -2}) {
            var p = near.above(up);
            if (!l.isPositionEntityTicking(p) || !l.getWorldBorder().isWithinBounds(p) || p.getY() <= l.getMinBuildHeight()) continue;
            if (stands(l, p)) return p;
        }
        return null;
    }
    private static boolean calm(ServerLevel l, BlockPos p) {
        for (var q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
            var s = l.getBlockState(q);
            if (s.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) || s.is(net.minecraft.tags.BlockTags.FIRE)) return false;
            if (q.getX() == p.getX() && q.getZ() == p.getZ() && (!s.getFluidState().isEmpty() || s.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) || q.getY() >= p.getY() && (s.is(net.minecraft.world.level.block.Blocks.NETHER_PORTAL) || s.is(net.minecraft.world.level.block.Blocks.END_PORTAL) || s.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW)))) return false;
        }
        return l.getEntitiesOfClass(Soldier.class, new AABB(p).inflate(0.2)).isEmpty();
    }
}
