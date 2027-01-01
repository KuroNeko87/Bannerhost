// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.foreign.Foreign;
import com.kuroneko87.bannerhost.foreign.ForeignUnits;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;
import javax.annotation.Nullable;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Everything the host remembers about a world, in one file: roster, diplomacy, held duplicates and the purchase
 * journal. The file is replaced in one step and the previous one is kept, so a crash never leaves half a file.
 */
public final class HostStore {
    private static final String MARKS = "BannerhostPurchases";
    @Nullable private static HostStore active;

    private final MinecraftServer server;
    private final Path file;
    private final Map<UUID, RosterEntry> roster = new LinkedHashMap<>();
    private final Map<UUID, Transaction> journal = new LinkedHashMap<>();
    /** Soldiers whose price turned out never to have been paid. */
    private final Set<UUID> voided = new HashSet<>();
    /** Second copies of a soldier that is already loaded, kept for an admin. */
    private final List<CompoundTag> held = new ArrayList<>();
    /** Where each player's soldiers gather. */
    private final Map<UUID, Order> rally = new HashMap<>();
    private final Map<UUID, Soldier> live = new HashMap<>();
    private final Map<UUID, Squad[]> squads = new HashMap<>();
    private boolean dirty;
    /** Units of other mods. */
    public final ForeignUnits foreign;

    private HostStore(MinecraftServer server) {
        this.server = server;
        foreign = new ForeignUnits(server, this);
        file = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bannerhost.dat");
    }

    @Nullable public static HostStore get() { return active; }

    // ---- life cycle ----

    static void open(MinecraftServer server) {
        Allegiance.clear();
        active = new HostStore(server);
        active.read();
        active.foreign.start();
        com.kuroneko87.bannerhost.allegiance.Providers.start();
    }
    static void close() {
        if (active != null && active.dirty) active.write();
        active = null;
        Allegiance.clear();
        Command.clear(); Battles.clear(); com.kuroneko87.bannerhost.soldier.Morale.clear();
        com.kuroneko87.bannerhost.combat.Engagement.clear();
        com.kuroneko87.bannerhost.combat.EnemyScan.clear();
        com.kuroneko87.bannerhost.combat.Standby.clear();
        com.kuroneko87.bannerhost.monster.MonsterTargeting.forget();
    }

    private Path previous() { return file.resolveSibling("bannerhost.dat_old"); }

    private void read() {
        for (var p : List.of(file, previous())) {
            if (!Files.exists(p)) continue;
            try {
                load(NbtIo.readCompressed(p, net.minecraft.nbt.NbtAccounter.unlimitedHeap()));
                if (p != file) Bannerhost.LOG.error("The host file was unreadable. The previous one is in use.");
                return;
            } catch (IOException | RuntimeException e) {
                Bannerhost.LOG.error("Cannot read {}", p, e);
                roster.clear(); journal.clear(); voided.clear(); held.clear(); rally.clear(); squads.clear(); foreign.load(new ListTag()); unknown.getAllKeys().clear();
                try { Files.copy(p, p.resolveSibling(p.getFileName() + ".damaged"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}
            }
        }
    }

    /** Rises only when an older version would misread the file. What is merely new stands beside the rest, and is kept by versions that do not know it. */
    private static final int VERSION = 1;
    private static final Set<String> KNOWN = Set.of("DataVersion", "Roster", "Journal", "Voided", "Held", "Rally", "Squads", "Allegiance", "Units");
    /** What a newer version has written. Written back as it is. */
    private final CompoundTag unknown = new CompoundTag();

    private void load(CompoundTag t) {
        for (var k : t.getAllKeys()) if (!KNOWN.contains(k)) unknown.put(k, t.get(k).copy());
        if (t.getInt("DataVersion") > VERSION) {
            Bannerhost.LOG.error("{} was written by a newer version of Bannerhost ({}, this one knows {}). A copy is kept beside it.", file.getFileName(), t.getInt("DataVersion"), VERSION);
            try { Files.copy(file, file.resolveSibling("bannerhost.dat_newer"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { Bannerhost.LOG.error("The copy failed", e); }
        }
        for (var x : t.getList("Roster", Tag.TAG_COMPOUND)) { var e = RosterEntry.load((CompoundTag) x); roster.put(e.id, e); }
        for (var x : t.getList("Journal", Tag.TAG_COMPOUND)) { var e = Transaction.load((CompoundTag) x); journal.put(e.id, e); }
        for (var x : t.getList("Voided", Tag.TAG_INT_ARRAY)) voided.add(NbtUtils.loadUUID(x));
        for (var x : t.getList("Held", Tag.TAG_COMPOUND)) held.add((CompoundTag) x);
        for (var x : t.getList("Rally", Tag.TAG_COMPOUND)) { var r = (CompoundTag) x; var o = Order.load(r.getCompound("Order")); if (o.kind() == Order.Kind.GUARD) rally.put(r.getUUID("Player"), o); }
        for (var x : t.getList("Squads", Tag.TAG_COMPOUND)) { var q = Squad.load((CompoundTag) x); if (q.number > 0 && q.number <= Squad.MOST) squads.computeIfAbsent(q.owner, k -> new Squad[Squad.MOST + 1])[q.number] = q; }
        Allegiance.load(t.getCompound("Allegiance"));
        foreign.load(ForeignUnits.list(t));
    }

    private void write() {
        var t = unknown.copy();
        t.putInt("DataVersion", VERSION);
        var a = new ListTag(); roster.values().forEach(e -> a.add(e.save())); t.put("Roster", a);
        var b = new ListTag(); journal.values().forEach(e -> b.add(e.save())); t.put("Journal", b);
        var c = new ListTag(); voided.forEach(u -> c.add(NbtUtils.createUUID(u))); t.put("Voided", c);
        var d = new ListTag(); d.addAll(held); t.put("Held", d);
        var g = new ListTag(); rally.forEach((u, o) -> { var r = new CompoundTag(); r.putUUID("Player", u); r.put("Order", o.save()); g.add(r); }); t.put("Rally", g);
        var h = new ListTag(); squads().forEach(q -> h.add(q.save())); t.put("Squads", h);
        t.put("Allegiance", Allegiance.save());
        var units = foreign.save(); if (!units.isEmpty()) t.put("Units", units);
        try {
            Files.createDirectories(file.getParent());
            var next = file.resolveSibling("bannerhost.dat_new");
            NbtIo.writeCompressed(t, next);
            if (Files.exists(file)) Files.copy(file, previous(), StandardCopyOption.REPLACE_EXISTING);
            try { Files.move(next, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(next, file, StandardCopyOption.REPLACE_EXISTING); }
            dirty = false;
        } catch (IOException e) { Bannerhost.LOG.error("Cannot save the host file", e); }
    }

    private final Travel travel = new Travel(this);
    private final Ranks ranks = new Ranks(this);

    // ---- squads ----

    public List<Squad> squads() { var out = new ArrayList<Squad>(); for (var a : squads.values()) for (var q : a) if (q != null) out.add(q); return out; }
    /** The squad with that number. It exists from the first time somebody asks for it. */
    public Squad squad(UUID owner, int number) { var a = squads.computeIfAbsent(owner, k -> new Squad[Squad.MOST + 1]); if (a[number] == null) { a[number] = new Squad(owner, number); dirty = true; } return a[number]; }
    @Nullable public Squad squadOf(Member s) {
        if (s instanceof Foreign f) { var u = f.unit(); return u.squad <= 0 || foreign.unit(u.key) != u ? null : squad(u.owner, u.squad); }
        var e = roster.get(s.memberId());
        return e == null || e.squad <= 0 || e.squad > Squad.MOST || e.standing.owner == null ? null : squad(e.standing.owner, e.squad);
    }

    /** Written at once. After a crash one dimension may be older than the other, and the soldier must be in exactly one. */
    void travelled(Soldier s, String from) {
        var to = s.level().dimension().location().toString();
        journal.values().removeIf(t -> t.kind == Transaction.Kind.TRAVEL && t.soldier.equals(s.soldierId));
        var t = new Transaction(UUID.randomUUID(), s.soldierId, s.soldierId, Transaction.Kind.TRAVEL, s.saveWithoutId(new CompoundTag()), to, s.blockPosition());
        t.paid = true; t.playerSaved = true; t.left = from;
        journal.put(t.id, t);
        var e = roster.get(s.soldierId);
        if (e != null) e.refresh(s);
        write();
    }
    void leaderDied(UUID player) { ranks.halt(player); travel.leaderDied(player); }

    public void changed() { dirty = true; }
    public static void touch() { if (active != null) active.dirty = true; }

    // ---- roster ----

    public Collection<RosterEntry> roster() { return Collections.unmodifiableCollection(roster.values()); }
    @Nullable public RosterEntry entry(UUID soldier) { return roster.get(soldier); }
    @Nullable public Soldier live(UUID soldier) { return live.get(soldier); }
    /** Soldiers in loaded chunks of all dimensions. */
    public Collection<Soldier> loaded() { return live.values(); }
    /** Everybody in loaded chunks who can be given orders. */
    public Collection<Member> members() { if (foreign.none()) return Collections.unmodifiableCollection(live.values()); var all = new ArrayList<Member>(live.values()); all.addAll(foreign.here()); return all; }
    @Nullable public Member member(UUID id) { var s = live.get(id); if (s != null || foreign.none()) return s; var u = foreign.byMember(id); return u == null ? null : u.here(); }
    public List<CompoundTag> held() { return Collections.unmodifiableList(held); }
    public long owned(UUID player) { return roster.values().stream().filter(e -> e.alive() && player.equals(e.standing.owner)).count() + foreign.owned(player); }

    @Nullable public Order rally(UUID player) { return rally.get(player); }
    public void rally(UUID player, @Nullable Order o) { if (o == null) rally.remove(player); else rally.put(player, o); dirty = true; }

    /** The first tick of a soldier. False means it must not exist here. */
    public boolean admit(Soldier s) {
        var id = s.soldierId;
        if (voided.contains(id)) { Bannerhost.LOG.info("{} was never paid for before the last crash and leaves", s.getName().getString()); return false; }
        // He has gone to another dimension, and this is what the old one remembered before a crash.
        for (var t : journal.values()) if (t.kind == Transaction.Kind.TRAVEL && t.soldier.equals(id) && !t.dimension.equals(s.level().dimension().location().toString())) { Bannerhost.LOG.info("{} is in {} by now", s.getName().getString(), t.dimension); return false; }
        var other = live.get(id);
        if (other != null && other != s && !other.isRemoved()) {
            held.add(s.saveWithoutId(new CompoundTag()));
            dirty = true;
            Bannerhost.LOG.warn("A second copy of soldier {} appeared at {} and was set aside", id, s.blockPosition());
            return false;
        }
        live.put(id, s);
        var e = roster.get(id);
        if (e == null) { // summoned by command, or the host file was lost: the soldier's own copy rebuilds the entry
            e = new RosterEntry(id);
            e.standing = s.standing; e.order = s.order;
            roster.put(id, e);
        } else { s.standing = e.standing; s.order = e.order; }
        e.state = RosterEntry.State.ACTIVE; e.gone = 0;
        for (var t : List.copyOf(journal.values())) if (t.kind != Transaction.Kind.TRAVEL && t.soldier.equals(id) && t.paid != null) { settle(t, s); journal.remove(t.id); }
        e.refresh(s);
        dirty = true;
        return true;
    }

    /** Brings a soldier into line with what was really paid. */
    private void settle(Transaction t, Soldier s) {
        boolean has = s.purchases.contains(t.id);
        if (t.kind == Transaction.Kind.RECRUIT || has == t.paid) return;
        Bannerhost.LOG.info("Repairing {} of {} after a crash, paid: {}", t.kind, s.getName().getString(), t.paid);
        if (t.kind == Transaction.Kind.PROMOTE) {
            s.setIntendedClass(ResourceLocation.parse(t.detail.getString(t.paid ? "To" : "From")));
            s.experience = t.paid ? t.detail.getInt("Left") : t.detail.getInt("Experience");
        } else for (var x : t.detail.getList("Items", Tag.TAG_COMPOUND)) {
            var item = net.minecraft.world.item.ItemStack.parseOptional(server.registryAccess(), (CompoundTag) x);
            if (t.paid) s.receive(item); else s.surrender(item);
        }
        if (t.paid) s.purchases.add(t.id); else s.purchases.remove(t.id);
    }

    public void left(Soldier s, Entity.RemovalReason why) {
        if (live.get(s.soldierId) != s) return;
        live.remove(s.soldierId);
        var e = roster.get(s.soldierId);
        if (e == null) return;
        e.refresh(s);
        switch (why) {
            case KILLED -> e.state = RosterEntry.State.DEAD;
            case DISCARDED -> { if (e.state != RosterEntry.State.DISMISSED) roster.remove(s.soldierId); }
            case CHANGED_DIMENSION -> {}
            default -> e.state = RosterEntry.State.UNLOADED;
        }
        dirty = true;
    }

    /**
     * Whoever is dead or dismissed for a day of the game leaves the roster, which would otherwise grow for as long as the world is played. Not at once: if the
     * server crashes and an older copy of him comes back, he still finds his squad and orders.
     */
    public void forget(long time) {
        for (var i = roster.values().iterator(); i.hasNext(); ) {
            var e = i.next(); if (e.alive()) continue;
            if (e.gone <= 0 || e.gone > time) { e.gone = Math.max(1, time); dirty = true; } else if (time - e.gone >= 24000) { i.remove(); dirty = true; }
        }
    }

    /** Works for unloaded soldiers too: they find the newest order when they load. */
    public void order(RosterEntry e, Order o) {
        e.order = o;
        var s = live.get(e.id);
        if (s != null) s.order = o;
        dirty = true;
    }

    /** Followers of a player who leaves stand guard where they are. */
    void leaderLeft(UUID player) {
        ranks.halt(player);
        Command.forget(player);
        for (var e : roster.values()) if (e.alive() && e.order.kind() == Order.Kind.FOLLOW && player.equals(e.order.leader())) {
            var s = live.get(e.id);
            order(e, s == null ? Order.guard(e.dimension, e.pos) : Order.guard(s.level().dimension().location().toString(), s.blockPosition()));
        }
    }

    // ---- purchases ----

    /** Call in the same tick as the purchase, after everything has happened. */
    public void record(ServerPlayer payer, Transaction t) {
        journal.put(t.id, t);
        var root = payer.getPersistentData();
        var keep = root.getCompound(Player.PERSISTED_NBT_TAG);
        var marks = new ListTag();
        for (var x : keep.getList(MARKS, Tag.TAG_INT_ARRAY)) if (journal.containsKey(NbtUtils.loadUUID(x))) marks.add(x);
        marks.add(NbtUtils.createUUID(t.id));
        keep.put(MARKS, marks);
        root.put(Player.PERSISTED_NBT_TAG, keep);
        write();
    }
    public int openPurchases() { return journal.size(); }

    void playerSaved(UUID player) { for (var t : journal.values()) if (t.payer.equals(player)) t.playerSaved = true; }
    void worldSaved(ServerLevel level) {
        var d = level.dimension().location().toString();
        for (var t : journal.values()) { if (d.equals(t.left)) t.left = null; if (t.dimension.equals(d)) t.worldSaved = true; }
        if (level == server.overworld() && dirty) write();
    }

    /** A purchase is forgotten only some time after both files were written, because chunks are written in the background. */
    void tick() {
        long now = server.getTickCount();
        if (now % 100 == 0) com.kuroneko87.bannerhost.monster.MonsterTargeting.forget();
        if (now % 1200 == 0) forget(server.overworld().getGameTime());
        for (var s : List.copyOf(live.values())) if ((now + s.getId()) % 40 == 0) { var e = roster.get(s.soldierId); if (e != null && e.refresh(s)) dirty = true; }
        for (var i = journal.values().iterator(); i.hasNext(); ) {
            var t = i.next();
            if (!t.playerSaved || !t.worldSaved || t.left != null) continue;
            if (t.settledAt == 0) t.settledAt = now;
            else if (now - t.settledAt > 200) { i.remove(); dirty = true; }
        }
        foreign.tick();
        travel.tick(server);
        ranks.tick(server);
        Command.tick(server, this);
        Battles.tick(server, this);
        Duties.tick(server, this);
        for (var i = missing.iterator(); i.hasNext(); ) if (i.next().tick()) i.remove();
    }

    // ---- after a restart ----

    private final List<Recovery> missing = new ArrayList<>();

    void recover() {
        for (var t : List.copyOf(journal.values())) {
            if (t.paid == null) t.paid = marked(t.payer, t.id);
            if (t.kind != Transaction.Kind.RECRUIT && t.kind != Transaction.Kind.TRAVEL) continue; // settled when the soldier loads
            if (t.paid) missing.add(new Recovery(t));
            else { voided.add(t.soldier); roster.remove(t.soldier); journal.remove(t.id); }
            dirty = true;
        }
        if (dirty) write();
    }

    /** Reads the payer's own saved data. In singleplayer the host's data comes from the world file, as the game itself does it. */
    private boolean marked(UUID player, UUID purchase) {
        CompoundTag tag = null;
        var host = server.getSingleplayerProfile();
        if (host != null && player.equals(host.getId())) tag = server.getWorldData().getLoadedPlayerTag();
        var f = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player + ".dat");
        if (tag == null && Files.exists(f)) try { tag = NbtIo.readCompressed(f, net.minecraft.nbt.NbtAccounter.unlimitedHeap()); } catch (IOException e) { Bannerhost.LOG.error("Cannot read {}", f, e); }
        if (tag == null) return false;
        for (var x : tag.getCompound("NeoForgeData").getCompound(Player.PERSISTED_NBT_TAG).getList(MARKS, Tag.TAG_INT_ARRAY)) if (NbtUtils.loadUUID(x).equals(purchase)) return true;
        return false;
    }

    /** A paid recruit: load the places where it can be, and only if it is in neither, bring it back from the journal. */
    private final class Recovery {
        private final Transaction t;
        private final Map<ServerLevel, Set<ChunkPos>> chunks = new HashMap<>();
        private final List<Map.Entry<ServerLevel, BlockPos>> places = new ArrayList<>();
        private int age; private boolean placed;

        Recovery(Transaction t) {
            this.t = t;
            add(t.dimension, t.pos);
            var e = roster.get(t.soldier);
            if (e != null) add(e.dimension, e.pos);
            chunks.forEach((l, set) -> set.forEach(c -> l.setChunkForced(c.x, c.z, true)));
        }
        private void add(String dimension, BlockPos p) {
            var l = level(dimension);
            if (l != null) places.add(Map.entry(l, p));
            if (l != null && !l.getForcedChunks().contains(ChunkPos.asLong(p))) chunks.computeIfAbsent(l, k -> new HashSet<>()).add(new ChunkPos(p));
        }
        boolean tick() {
            if (!live.containsKey(t.soldier)) {
                // Only when both places are fully loaded is it certain that he is missing, and only then can he stay there.
                if (placed) return false;
                for (var x : places) if (!x.getKey().areEntitiesLoaded(ChunkPos.asLong(x.getValue())) || !x.getKey().isPositionEntityTicking(x.getValue())) return false;
                if (++age < 40) return false;
                place(level(t.dimension));
                placed = true;
                return false; // the places stay loaded until he has really arrived
            }
            chunks.forEach((level, set) -> set.forEach(c -> level.setChunkForced(c.x, c.z, false)));
            journal.remove(t.id);
            dirty = true;
            return true;
        }
        /** Where he was, unless the ground there was lost in the same crash. Then close by, or at the world's spawn. */
        private void place(@Nullable ServerLevel l) {
            var at = l == null ? null : Travel.safe(l, t.pos);
            var s = Bannerhost.SOLDIER.get().create(at == null ? server.overworld() : l);
            s.load(t.detail);
            s.setUUID(UUID.randomUUID());
            if (at == null) {
                l = server.overworld(); at = Travel.safe(l, l.getSharedSpawnPos()); if (at == null) at = l.getSharedSpawnPos();
                s.order = Order.guard(l.dimension().location().toString(), at);
                l.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
                chunks.computeIfAbsent(l, k -> new HashSet<>()).add(new ChunkPos(at));
            }
            if (!at.equals(s.blockPosition())) s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, s.getYRot(), 0);
            l.addFreshEntity(s);
            Bannerhost.LOG.info("Restored {} after a crash", s.getName().getString());
        }
    }

    @Nullable public ServerLevel level(String dimension) {
        var id = ResourceLocation.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }
}
