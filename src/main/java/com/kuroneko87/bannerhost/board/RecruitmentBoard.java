// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.board;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.military.JsonRegistry;
import com.kuroneko87.bannerhost.military.RecruitmentPool;
import com.kuroneko87.bannerhost.soldier.Names;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The people who are looking for service at one board. Nothing ticks: the list is brought up to date when somebody
 * reads it, also for the time the board was not loaded.
 */
public final class RecruitmentBoard extends BlockEntity {
    /** One notice. The recruitment says what class he has and what he costs. */
    public record Candidate(UUID id, String name, int look, ResourceLocation recruitment) {}

    private final List<Candidate> candidates = new ArrayList<>();
    private static final long NEVER = Long.MIN_VALUE;
    /** Game time of the last arrival, or NEVER while nobody has read the board. */
    private long since = NEVER;
    private ResourceLocation pool = RecruitmentPool.DEFAULT;

    public RecruitmentBoard(BlockPos p, BlockState s) { super(Bannerhost.BOARD_ENTITY.get(), p, s); }

    public ResourceLocation pool() { return pool; }
    private RecruitmentPool people() { return RecruitmentPool.get(pool); }
    private long interval() { return people().minutes() * 1200L; }

    public List<Candidate> candidates() {
        if (!(level instanceof ServerLevel l)) return List.of();
        long now = l.getGameTime(); int places = people().places();
        boolean changed = candidates.removeIf(c -> { var r = JsonRegistry.RECRUITMENTS.values().get(c.recruitment); return r == null || !r.available(); });
        while (candidates.size() > places) { candidates.remove(0); changed = true; }
        if (since == NEVER || since > now) { while (candidates.size() < places && add(l)) {} since = now; changed = true; }
        long arrivals = (now - since) / interval();
        if (arrivals > 0) {
            // Who has waited longest moves on when the board is full.
            for (long i = 0; i < Math.min(arrivals, places); i++) { if (candidates.size() >= places) candidates.remove(0); if (!add(l)) break; }
            since += arrivals * interval(); changed = true;
        }
        if (changed) setChanged();
        return List.copyOf(candidates);
    }

    private boolean add(ServerLevel l) {
        var all = people().open();
        int total = all.stream().mapToInt(RecruitmentPool.Entry::weight).sum();
        if (total <= 0) return false;
        int r = l.random.nextInt(total);
        for (var e : all) if ((r -= e.weight()) < 0) {
            int look = Names.look(l.random);
            for (int i = 0; i < 8 && worn(look); i++) look = Names.look(l.random);
            String name = Names.pick(l.random, look);
            for (int i = 0; i < 8 && taken(name); i++) name = Names.pick(l.random, look);
            candidates.add(new Candidate(UUID.randomUUID(), name, look, e.recruitment()));
            return true;
        }
        return false;
    }
    private boolean worn(int look) { return candidates.stream().anyMatch(c -> c.look == look); }
    private boolean taken(String name) { return candidates.stream().anyMatch(c -> c.name.equals(name)); }

    @Nullable public Candidate find(UUID id) { return candidates.stream().filter(c -> c.id.equals(id)).findFirst().orElse(null); }
    public void hired(Candidate c) {
        if (level != null && candidates.size() >= people().places()) since = Math.max(since, level.getGameTime() - interval() + 1200); // a freed place is not filled at once
        candidates.remove(c); setChanged();
    }
    /** Minutes until the next notice, at least one. */
    public int minutesLeft() { return level == null ? 0 : (int) Math.max(1, (interval() - (level.getGameTime() - since) + 1199) / 1200); }

    // ---- where a recruit comes from ----

    public Direction front() { return getBlockState().getValue(RecruitmentBoardBlock.FACING); }

    /** Where he starts and where he waits for orders. */
    public record Way(BlockPos start, BlockPos post) {}

    /**
     * At a found board people come out of the buildings, if there are any. Otherwise a recruit comes walking from a short way off, if possible from where the player does not see him appear.
     * If no such place can be reached, as in a closed room, he starts in front of the board.
     */
    @Nullable
    public Way way(ServerPlayer p) {
        var l = (ServerLevel) level; var r = l.random; var f = front();
        BlockPos post = null;
        for (int i = 0; i < 40 && post == null; i++) post = ground(l, worldPosition.relative(f, 1 + r.nextInt(i < 20 ? 3 : 4)).relative(f.getCounterClockWise(), r.nextInt(5) - 2), 2);
        if (post == null) return null;
        var walker = Bannerhost.SOLDIER.get().create(l);
        BlockPos seen = null, outside = null;
        boolean found = getBlockState().getValue(RecruitmentBoardBlock.FOUND);
        for (int i = 0, tries = 0; i < (found ? 150 : 60) && tries < (found ? 24 : 12); i++) {
            double angle = r.nextDouble() * Math.PI * 2, far = found ? 6 + r.nextInt(12) : 10 + r.nextInt(8);
            var at = ground(l, worldPosition.offset((int) Math.round(Math.cos(angle) * far), 0, (int) Math.round(Math.sin(angle) * far)), 5);
            if (at == null) continue;
            boolean visible = visible(l, p, at);
            boolean indoors = found && !l.canSeeSky(at);
            if (visible && seen != null || found && !visible && !indoors && outside != null) continue;
            tries++;
            walker.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0); walker.setOnGround(true);
            var path = walker.getNavigation().createPath(post, 1);
            if (path == null || !path.canReach()) continue;
            if (!visible && (indoors || !found)) return new Way(at, post);
            if (visible) seen = at; else outside = at;
        }
        if (outside != null) return new Way(outside, post);
        return new Way(seen != null ? seen : post, post);
    }

    /** Behind the player's back or behind something solid. */
    private static boolean visible(ServerLevel l, ServerPlayer p, BlockPos at) {
        var eye = p.getEyePosition(); var to = Vec3.atBottomCenterOf(at).add(0, 1.6, 0);
        if (to.subtract(eye).normalize().dot(p.getLookAngle()) < 0.2) return false;
        return l.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    @Nullable
    private static BlockPos ground(ServerLevel l, BlockPos near, int reach) {
        if (!l.isPositionEntityTicking(near) || !l.getWorldBorder().isWithinBounds(near)) return null;
        for (int i = 0; i <= reach * 2; i++) {
            var p = near.above(i % 2 == 0 ? -i / 2 : (i + 1) / 2);
            if (l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP) && l.getFluidState(p).isEmpty() && l.getFluidState(p.above()).isEmpty()
                    && l.noCollision(Bannerhost.SOLDIER.get().getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5))) return p;
        }
        return null;
    }

    // ---- saving ----

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (!pool.equals(RecruitmentPool.DEFAULT)) t.putString("Pool", pool.toString());
        if (since == NEVER) return; // never read: an untouched board leaves no trace in its item
        t.putLong("Since", since);
        var list = new ListTag();
        for (var c : candidates) { var x = new CompoundTag(); x.putUUID("Id", c.id); x.putString("Name", c.name); x.putInt("Look", c.look); x.putString("Recruitment", c.recruitment.toString()); list.add(x); }
        t.put("Candidates", list);
    }

    /** A board that is taken home keeps its people. An untouched one stays an ordinary item. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder b) {
        super.collectImplicitComponents(b);
        var t = new CompoundTag();
        saveAdditional(t, level == null ? HolderLookup.Provider.create(java.util.stream.Stream.of()) : level.registryAccess());
        if (t.isEmpty()) return;
        addEntityType(t, getType());
        b.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(t));
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        since = t.contains("Since") ? t.getLong("Since") : NEVER;
        var wanted = t.contains("Pool") ? ResourceLocation.tryParse(t.getString("Pool")) : null;
        pool = wanted == null || wanted.getPath().isEmpty() ? RecruitmentPool.DEFAULT : wanted;
        candidates.clear();
        for (var y : t.getList("Candidates", Tag.TAG_COMPOUND)) {
            var x = (CompoundTag) y; var id = ResourceLocation.tryParse(x.getString("Recruitment"));
            if (id != null && x.hasUUID("Id")) candidates.add(new Candidate(x.getUUID("Id"), x.getString("Name"), x.getInt("Look"), id));
        }
    }
}
