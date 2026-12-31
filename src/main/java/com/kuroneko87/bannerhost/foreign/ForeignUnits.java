// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.foreign;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.event.UnitEvent;
import com.kuroneko87.bannerhost.api.order.OrderStatus;
import com.kuroneko87.bannerhost.api.unit.*;
import com.kuroneko87.bannerhost.foreign.Adapters.Adapter;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Squad;
import com.kuroneko87.bannerhost.military.UnitProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Units of other mods. Their mods own them and know who they are. Here stand their assignments, and here command over them is
 * asked for, watched and given back. The rules are written in docs/api/ARCHITECTURE.md.
 * <p>
 * A mod may call back at any time, also in the middle of a question. So every question notes the {@link Unit#turn} before and looks at it
 * afterwards. If something newer has happened meanwhile, the older answer no longer counts.
 */
public final class ForeignUnits {
    /** What came of an order. */
    public enum Outcome { OBEYS, WAITS, REFUSED, CANNOT, NO_RIGHT, ABSENT }

    private final MinecraftServer server;
    private final HostStore host;
    private final Map<Unit.Key, Unit> units = new LinkedHashMap<>();
    private final Map<LivingEntity, Unit> bodies = new IdentityHashMap<>();
    private final Set<LivingEntity> arriving = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Entries that this version cannot read. Written back as they are. */
    private final List<CompoundTag> unread = new ArrayList<>();
    private Map<EntityType<?>, Adapter<?>> adapters = Map.of();
    /** His mod has said something about him in the middle of a question. Looked at in the next tick. */
    private final Set<Unit.Key> hints = new LinkedHashSet<>();
    private boolean stopped;

    public ForeignUnits(MinecraftServer server, HostStore host) { this.server = server; this.host = host; }

    /** When the settings are known. */
    public void start() { Adapters.all().forEach(Adapter::reset); adapters = Adapters.inUse(); }

    // ---- asking ----

    private long now() { return server.overworld() == null ? 0 : server.overworld().getGameTime(); }
    @SuppressWarnings("unchecked") @Nullable private <T extends LivingEntity> Adapter<T> of(@Nullable LivingEntity e) { var a = e == null ? null : adapters.get(e.getType()); return a == null || a.broken() ? null : (Adapter<T>) a; }
    @SuppressWarnings("unchecked") @Nullable private <T extends LivingEntity> Adapter<T> of(ResourceLocation id) { for (var a : adapters.values()) if (a.id.equals(id)) return a.broken() ? null : (Adapter<T>) a; return null; }

    @Nullable private Unit.Key key(Adapter<LivingEntity> a, LivingEntity e) {
        var p = a.person == null ? e.getUUID() : a.ask(null, now(), () -> a.person.personOf(e));
        return p == null ? null : new Unit.Key(a.id, p);
    }
    @Nullable private UUID owner(Adapter<LivingEntity> a, LivingEntity e) { return a.ask(null, now(), () -> a.unit.owner(e)); }
    private boolean eligible(Adapter<LivingEntity> a, LivingEntity e) { return a.ask(false, now(), () -> a.unit.eligible(e)); }
    private boolean counts(Adapter<LivingEntity> a, Unit.Key k, LivingEntity e) { return a.person == null || a.ask(null, now(), () -> a.person.bodyOf(server, k.person())) == e; }

    // ---- who is here ----

    public Collection<Unit> units() { return Collections.unmodifiableCollection(units.values()); }
    @Nullable public Unit unit(Unit.Key k) { return units.get(k); }
    @Nullable public Unit unit(LivingEntity e) { return bodies.get(e); }
    /** As the player sees it. What is written stays as it is while an adapter is missing. */
    public UnitState state(Unit u) { return u.serves() && of(u.key.adapter()) == null ? UnitState.TEMPORARILY_UNAVAILABLE : u.state; }

    public UnitView view(Unit u) {
        Adapter<LivingEntity> a = of(u.key.adapter()); var abilities = new LinkedHashSet<ResourceLocation>();
        if (a != null) { abilities.addAll(a.parts()); if (u.entity != null) abilities.addAll(orders(a, u.entity)); }
        return new UnitView(u.key.person(), u.body, u.key.adapter(), Objects.requireNonNullElse(ResourceLocation.tryParse(u.type), Bannerhost.id("unknown")), u.owner, u.who(), state(u), u.squad,
                u.place, u.health, u.maxHealth, u.held != null ? u.held : u.standing, u.held != null, u.reason, Set.copyOf(abilities));
    }
    private Set<ResourceLocation> orders(Adapter<LivingEntity> a, LivingEntity e) {
        var all = a.ask(Set.<ResourceLocation>of(), now(), () -> a.unit.orders(e)); var no = Config.UNITS_NEVER.get(); var packs = UnitProfile.of(a.id); if (no.isEmpty() && packs.isEmpty()) return all;
        return all.stream().filter(o -> !no.contains(a.id + " " + o.getPath()) && packs.stream().allMatch(p -> p.orders().isEmpty() || p.orders().get().contains(o.getPath()))).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    // ---- taken in and let go ----

    /** @return null if he is on this player's roster now */
    @Nullable public Component enlist(ServerPlayer p, LivingEntity e) {
        Adapter<LivingEntity> a = of(e);
        if (a == null) return say("unknown");
        if (!e.isAlive() || !present(e)) return say("absent");
        var k = key(a, e);
        if (k == null || !eligible(a, e)) return say("not_military");
        if (!p.getUUID().equals(owner(a, e))) return say("not_yours");
        if (!a.ask(false, now(), () -> a.unit.mayCommand(e, p, false))) return say("no_right");
        if (!counts(a, k, e)) return say("not_the_one");
        var old = units.get(k);
        if (old != null && old.serves() && old.owner.equals(p.getUUID())) { if (old.entity != e) meet(e); return null; }
        if (full(p.getUUID())) return Component.translatable("bannerhost.refused.limit", Config.MAX_SOLDIERS.get());
        begin(a, k, e, p.getUUID());
        return null;
    }
    private static Component say(String key) { return Component.translatable("bannerhost.unit." + key); }
    private boolean present(LivingEntity e) { return e.level() instanceof ServerLevel l && l.getEntity(e.getUUID()) == e; }

    private Unit begin(Adapter<LivingEntity> a, Unit.Key k, LivingEntity e, UUID owner) {
        var before = units.remove(k); if (before != null) end(before, Release.DISCHARGED);
        var u = new Unit(k, owner); u.temporary = a.ask(Enlistment.BY_HAND, now(), a.unit::enlistment) == Enlistment.TEMPORARY;
        units.put(k, u); embody(u, e); host.changed(); tell(new UnitEvent.Joined(view(u)));
        return u;
    }
    private void embody(Unit u, LivingEntity e) { lose(u); u.entity = e; u.here = new Foreign(this, u, e); u.state = UnitState.ACTIVE; bodies.put(e, u); u.see(e); u.turn++; }
    /** The body no longer stands for him. Command must have been given back before. */
    private void lose(Unit u) { if (u.entity != null) bodies.remove(u.entity); u.entity = null; u.here = null; u.held = null; u.paused = false; u.turn++; }

    public void assign(Unit.Key k, int squad) { var u = units.get(k); if (u != null && u.serves() && u.squad != squad && squad >= 0 && squad <= Squad.MOST) { u.squad = squad; host.changed(); } }

    public void dismiss(Unit.Key k) {
        var u = units.get(k); if (u == null || u.state == UnitState.DISMISSED) return;
        Adapter<LivingEntity> a = of(k.adapter());
        // Whoever is taken in by himself must be remembered, or he would be back at once.
        if (a == null || way(a) != Enlistment.AUTOMATIC) units.remove(k, u);
        else { u.state = UnitState.DISMISSED; u.squad = 0; u.standing = null; u.revoked = false; u.reason = null; }
        tell(new UnitEvent.Left(view(u), Release.DISCHARGED)); end(u, Release.DISCHARGED); host.changed();
    }
    /** Somebody else owns him. Nothing of the old owner goes along. */
    private void sold(Unit u) { tell(new UnitEvent.Left(view(u), Release.NEW_OWNER)); units.remove(u.key, u); end(u, Release.NEW_OWNER); host.changed(); }

    // ---- command on loan ----

    /** Gives back exactly this order. The mod ignores it if the unit has a newer one. */
    @SuppressWarnings("unchecked") private void release(Unit u, LivingEntity e, MilitaryOrder o, Release why) {
        var a = (Adapter<LivingEntity>) adapters.get(e.getType()); if (a == null) return;
        u.asking++;
        try { if (a.broken()) a.quietly(() -> a.unit.release(e, o, why)); else a.ask(null, now(), () -> { a.unit.release(e, o, why); return null; }); }
        finally { u.asking--; }
    }
    /** Command goes back to his mod. Once for each time it was given. */
    private void drop(Unit u, Release why) {
        var o = u.held; var e = u.entity; u.held = null; u.turn++;
        if (o != null && e != null) { release(u, e, o, why); if (u.held == null && units.get(u.key) == u) changedOrder(u, o); }
    }

    /** The body no longer stands for him, and only then his mod hears of it. So nothing it does now can give him another order. */
    private void end(Unit u, Release why) { var o = u.held; var e = u.entity; lose(u); if (o != null && e != null) release(u, e, o, why); }

    /** @return what his mod answered, or null if something newer has happened in the meantime */
    @Nullable private OrderStatus offer(Unit u, MilitaryOrder asked, boolean lasting) {
        var e = u.entity; Adapter<LivingEntity> a = of(e); if (a == null) return null;
        var o = asked.again(); int turn = ++u.turn; int errors = a.errors(); u.asking++; OrderStatus s;
        try { s = a.ask(OrderStatus.failed(say("error")), now(), () -> Objects.requireNonNull(a.unit.offer(e, o), "answer")); } finally { u.asking--; }
        boolean taken = s.state() == OrderStatus.State.ACTIVE || s.state() == OrderStatus.State.SUSPENDED, broke = a.errors() != errors || a.broken();
        // Half an order may be left in him after an error. Only this one is taken away again, never a newer one.
        if (broke) { a.quietly(() -> a.unit.release(e, o, Release.NO_ORDER));
            // Nobody knows either whether the order before it still stands. It is given anew within a second.
            var before = u.turn == turn ? u.held : null; if (before != null) { u.held = null; a.quietly(() -> a.unit.release(e, before, Release.NO_ORDER)); }
            if (a.broken()) { off(a); return s; }
        }
        if (u.turn != turn || units.get(u.key) != u) { if (taken) release(u, e, o, Release.NO_ORDER); return null; }
        u.reason = s.reason();
        if (taken) { var before = u.held; u.held = o; u.revoked = false; u.paused = s.state() == OrderStatus.State.SUSPENDED; u.since = now(); u.alone = 0; if (lasting) u.standing = o; if (u.here != null) u.here.ordered(); host.changed(); changedOrder(u, before); }
        return s;
    }

    /**
     * An order for one unit.
     *
     * @param by the player who gives it, or null for a duty. A duty does not ask again for command that the mod took back
     */
    public Outcome order(@Nullable ServerPlayer by, Unit.Key k, MilitaryOrder o) { return order(by, k, o, !o.kind().equals(MilitaryOrder.ATTACK)); }
    /** @param lasting whether he goes back to it after everything else */
    private Outcome order(@Nullable ServerPlayer by, Unit.Key k, MilitaryOrder o, boolean lasting) {
        var u = units.get(k); if (u == null) return Outcome.NO_RIGHT;
        if (by == null && u.revoked) return Outcome.REFUSED;
        var e = u.entity; Adapter<LivingEntity> a = of(k.adapter());
        if (stopped || a == null || e == null || !e.isAlive()) return Outcome.ABSENT;
        int errors = a.errors(); var owner = owner(a, e);
        if (a.errors() != errors) return Outcome.REFUSED; // no answer is not a sale
        if (!u.owner.equals(owner)) { sold(u); return Outcome.NO_RIGHT; }
        if (by != null ? !may(u, a, e, by) : !duty(u, a, e)) return Outcome.NO_RIGHT;
        if (!eligible(a, e)) return Outcome.WAITS;
        if (!orders(a, e).contains(o.kind())) return Outcome.CANNOT;
        if (units.get(k) != u || u.entity != e) return Outcome.ABSENT; // one of these questions changed everything
        var s = offer(u, new MilitaryOrder(o.id(), o.kind(), o.urgency(), by == null ? null : by.getUUID(), o.leader(), o.post(), o.target()), lasting);
        if (s == null) return Outcome.REFUSED;
        return switch (s.state()) { case ACTIVE, DONE -> Outcome.OBEYS; case SUSPENDED -> Outcome.WAITS; default -> Outcome.REFUSED; };
    }
    /** Bannerhost's rights and the mod's. Both, each time. */
    private boolean may(Unit u, Adapter<LivingEntity> a, LivingEntity e, ServerPlayer p) {
        boolean own = p.getUUID().equals(u.owner), lent = lent(u, p.getUUID());
        return (own || lent) && a.ask(false, now(), () -> a.unit.mayCommand(e, p, lent));
    }
    /** A duty stands on the owner's right, if his mod can be asked about him. */
    private boolean duty(Unit u, Adapter<LivingEntity> a, LivingEntity e) { var p = server.getPlayerList().getPlayer(u.owner); return p == null || a.ask(false, now(), () -> a.unit.mayCommand(e, p, false)); }
    boolean lent(Unit u, UUID p) { return u.squad > 0 && host.squad(u.owner, u.squad).grants(p, Squad.ORDERS); }
    /** Whether whoever gave this order could still give it. Somebody who is away cannot be asked about by his mod, but his squad right can. */
    private boolean stands(Unit u, Adapter<LivingEntity> a, LivingEntity e, MilitaryOrder o) {
        if (o.issuer() == null) return duty(u, a, e);
        var p = server.getPlayerList().getPlayer(o.issuer());
        return p != null ? may(u, a, e, p) : o.issuer().equals(u.owner) || lent(u, o.issuer());
    }

    // ---- for the command side ----

    /** Whoever gives orders at this moment. Null for duties. */
    @Nullable private ServerPlayer speaker;
    private record Answer(Outcome what, @Nullable Component why) {}
    private final Map<Unit, Answer> answers = new LinkedHashMap<>();
    @Nullable ServerPlayer speaker() { return speaker; }

    /** Everything ordered in between is ordered by this player. */
    public void speaking(ServerPlayer p, Runnable orders) {
        var before = speaker; if (before == null) answers.clear();
        speaker = p; try { orders.run(); } finally { speaker = before; }
    }
    /** @return how many did not obey the last orders. The player is told why. */
    public int refusals(ServerPlayer p) {
        var why = new LinkedHashMap<Component, Integer>(); int n = 0;
        for (var x : answers.values()) if (x.what != Outcome.OBEYS) { n++; why.merge(x.why == null ? say("no_answer") : x.why, 1, Integer::sum); }
        int lines = 0; for (var x : why.entrySet()) if (lines++ < 4) p.sendSystemMessage(Component.translatable("bannerhost.horn.refused", x.getValue(), x.getKey()));
        answers.clear();
        return n;
    }
    boolean refusedNow(Unit u) { var x = speaker == null ? null : answers.get(u); return x != null && x.what != Outcome.OBEYS && x.what != Outcome.WAITS; }

    Outcome tell(Unit u, MilitaryOrder o, boolean lasting) {
        // What follows from an order by itself, like the strike after going round, is still the order of whoever gave it.
        var by = speaker != null || u.held == null || u.held.issuer() == null || lasting ? speaker : server.getPlayerList().getPlayer(u.held.issuer());
        var said = order(by, u.key, o, lasting);
        if (speaker != null) answers.put(u, new Answer(said, switch (said) { case OBEYS -> null; case CANNOT -> say("cannot"); case NO_RIGHT -> say("no_right"); case ABSENT -> say("absent"); case WAITS -> u.reason != null ? u.reason : say("not_military"); case REFUSED -> u.reason; }));
        return said;
    }
    Outcome cannot(Unit u) { if (speaker != null) answers.put(u, new Answer(Outcome.CANNOT, say("cannot"))); return Outcome.CANNOT; }
    void free(Unit u) { drop(u, Release.NO_ORDER); u.standing = null; u.reason = null; host.changed(); }
    @Nullable net.minecraft.server.level.ServerLevel level(String dimension) { return host.level(dimension); }
    Set<ResourceLocation> abilities(Unit u) { Adapter<LivingEntity> a = of(u.entity); return a == null ? Set.of() : orders(a, u.entity); }

    @Nullable LivingEntity target(Unit u) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; return a == null || a.combat == null ? null : a.ask(null, now(), () -> a.combat.target(e)); }
    @Nullable com.kuroneko87.bannerhost.api.formation.FormationMember.Shape shape(Unit u) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; return a == null || a.formation == null ? null : a.ask(null, now(), () -> Objects.requireNonNull(a.formation.shape(e), "shape")); }
    void place(Unit u, net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 facing, boolean hold) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; if (a != null && a.formation != null) a.ask(null, now(), () -> { a.formation.place(e, at, facing, hold); return null; }); }
    void leave(Unit u) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; if (a != null && a.formation != null) a.ask(null, now(), () -> { a.formation.leave(e); return null; }); }

    /** What his mod wants to be read about him. */
    public List<Component> lines(Unit u) {
        Adapter<LivingEntity> a = of(u.entity); var e = u.entity;
        return a == null || a.screen == null ? List.of() : a.ask(List.<Component>of(), now(), () -> a.screen.lines(e).stream().filter(Objects::nonNull).limit(UnitScreen.LINES).toList());
    }
    public boolean opens(Unit u, ServerPlayer p) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; return a != null && a.screen != null && a.ask(false, now(), () -> a.screen.opensFor(e, p)); }
    public void open(Unit u, ServerPlayer p) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; if (opens(u, p)) a.ask(null, now(), () -> { a.screen.open(e, p); return null; }); }
    /** Those of this player who count towards his limit. */
    public long owned(UUID p) { return Config.UNITS_COUNT.get() ? units.values().stream().filter(u -> u.serves() && p.equals(u.owner)).count() : 0; }
    private boolean full(UUID p) { return Config.UNITS_COUNT.get() && host.owned(p) >= Config.MAX_SOLDIERS.get(); }
    private Enlistment way(Adapter<LivingEntity> a) { var w = a.ask(Enlistment.BY_HAND, now(), a.unit::enlistment); return w == Enlistment.AUTOMATIC && (Config.UNITS_BY_HAND.get().contains(a.id.toString()) || UnitProfile.of(a.id).stream().anyMatch(UnitProfile::onlyByHand)) ? Enlistment.BY_HAND : w; }

    boolean fleeing(Unit u) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; return a != null && a.morale != null && a.ask(false, now(), () -> a.morale.fleeing(e)); }
    void feel(Unit u, MoraleMember.Occasion what, float by) { Adapter<LivingEntity> a = of(u.entity); var e = u.entity; if (a != null && a.morale != null && by != 0) a.ask(null, now(), () -> { a.morale.occasion(e, what, by); return null; }); }
    /** Somebody else's soldier who stands with this army and does not run. */
    public static boolean comrade(net.minecraft.world.entity.Entity e) { var h = HostStore.get(); if (h == null || h.foreign.none() || !(e instanceof LivingEntity l)) return false; var u = h.foreign.unit(l); return u != null && !h.foreign.fleeing(u); }
    com.kuroneko87.bannerhost.api.formation.FormationMember.Role role(Unit u, com.kuroneko87.bannerhost.api.formation.FormationMember.Role own) { for (var p : UnitProfile.of(u.key.adapter())) if (p.role().isPresent()) return p.role().get(); return own; }
    double room(Unit u) { double r = 0; for (var p : UnitProfile.of(u.key.adapter())) r = Math.max(r, p.room().orElse(0.0)); return r; }

    // ---- told afterwards ----

    private final List<UnitEvent> news = new ArrayList<>();
    private void tell(UnitEvent e) { news.add(e); }
    private void changedOrder(Unit u, @Nullable MilitaryOrder before) { if (!same(before, u.held)) tell(new UnitEvent.OrderChanged(view(u), before)); }
    private static boolean same(@Nullable MilitaryOrder a, @Nullable MilitaryOrder b) { return a == b || a != null && b != null && a.kind().equals(b.kind()) && Objects.equals(a.leader(), b.leader()) && Objects.equals(a.post(), b.post()) && Objects.equals(a.target(), b.target()); }

    public boolean none() { return bodies.isEmpty(); }
    public Collection<Foreign> here() { var out = new ArrayList<Foreign>(bodies.size()); for (var u : units.values()) if (u.here != null) out.add(u.here); return out; }
    @Nullable public Unit byMember(UUID id) { for (var u : units.values()) if (u.member.equals(id)) return u; return null; }
    /** Whether this creature has an adapter at all, whoever owns it. */
    public boolean known(LivingEntity e) { return of(e) != null; }
    public boolean owns(ServerPlayer p, LivingEntity e) { Adapter<LivingEntity> a = of(e); return a != null && p.getUUID().equals(owner(a, e)); }

    // ---- the world ----

    public void joined(Entity x) { if (x instanceof LivingEntity e && adapters.containsKey(e.getType())) arriving.add(e); }

    public void left(Entity x) {
        if (!(x instanceof LivingEntity e)) return;
        arriving.remove(e);
        var u = bodies.get(e); if (u == null) return;
        Adapter<LivingEntity> a = of(e); var why = e.getRemovalReason();
        u.see(e); lose(u); host.changed();
        if (why == null || why.shouldSave() || why == Entity.RemovalReason.CHANGED_DIMENSION) u.state = UnitState.UNLOADED;
        else if (a == null) u.state = UnitState.TEMPORARILY_UNAVAILABLE;
        else if (a.person != null) where(u, a);
        else if (why == Entity.RemovalReason.KILLED) dead(u); else { tell(new UnitEvent.Left(view(u), Release.DISCHARGED)); units.remove(u.key, u); }
        if (u.temporary && why != Entity.RemovalReason.CHANGED_DIMENSION) units.remove(u.key, u);
    }
    /** His mod knows. If it does not say, nothing is lost. */
    private void where(Unit u, Adapter<LivingEntity> a) {
        var s = a.ask(UnitState.TEMPORARILY_UNAVAILABLE, now(), () -> Objects.requireNonNull(a.person.whereabouts(server, u.key.person())));
        var before = u.state;
        if (s == UnitState.PERMANENTLY_DEAD) dead(u);
        else { u.state = s == UnitState.ACTIVE || s == UnitState.DISMISSED ? UnitState.TEMPORARILY_UNAVAILABLE : s; if (u.state != UnitState.UNLOADED) u.standing = null; }
        if (before != u.state) host.changed();
    }
    private void dead(Unit u) { if (u.serves()) tell(new UnitEvent.Left(view(u), Release.DISCHARGED)); u.state = UnitState.PERMANENTLY_DEAD; u.squad = 0; u.standing = null; u.reason = null; }

    /** Somebody is here who may be on the roster. His mod says whether he is, and whose. */
    private void meet(LivingEntity e) {
        Adapter<LivingEntity> a = of(e); if (a == null || !e.isAlive() || !present(e)) return;
        int errors = a.errors(); var k = key(a, e); var owner = owner(a, e);
        if (a.errors() != errors) { if (a.broken()) off(a); else arriving.add(e); return; }
        if (k == null) return;
        var u = units.get(k);
        if (u != null && !u.owner.equals(owner)) { sold(u); u = null; }
        if (u == null) {
            if (owner != null && way(a) == Enlistment.AUTOMATIC && !full(owner) && eligible(a, e) && counts(a, k, e)) begin(a, k, e, owner);
            return;
        }
        if (u.entity == e || !u.serves() || !counts(a, k, e)) return;
        if (u.entity != null) end(u, Release.NOT_THE_ONE);
        else if (u.state != UnitState.UNLOADED && u.state != UnitState.ACTIVE) u.standing = null; // who was packed or had fallen comes back without an order
        embody(u, e); host.changed();
        resume(u, a, e);
    }
    /** The order that lasts, if nothing speaks against it. */
    private void resume(Unit u, Adapter<LivingEntity> a, LivingEntity e) {
        var o = u.standing; if (o == null || u.revoked || u.held != null || !eligible(a, e)) return;
        if (!stands(u, a, e, o)) { u.standing = null; u.reason = say("no_right"); host.changed(); return; }
        if (u.standing == o && u.entity == e && orders(a, e).contains(o.kind())) offer(u, calmly(o), true);
    }

    /** The same without the haste, which was for one moment only. */
    private static MilitaryOrder calmly(MilitaryOrder o) { return o.urgency() != MilitaryOrder.Urgency.AT_ONCE ? o : new MilitaryOrder(o.id(), o.kind(), MilitaryOrder.Urgency.COMMAND, o.issuer(), o.leader(), o.post(), o.target()); }

    public void tick() {
        if (stopped) return;
        if (!arriving.isEmpty()) { var all = List.copyOf(arriving); arriving.clear(); all.forEach(this::meet); }
        if (!news.isEmpty()) { var all = List.copyOf(news); news.clear(); for (var x : all) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(x); }
        if (!hints.isEmpty()) { var all = List.copyOf(hints); hints.clear(); all.forEach(this::changed); }
        long t = server.getTickCount();
        if (t % 100 == 0) settings();
        if (units.isEmpty()) return;
        for (var u : List.copyOf(units.values())) if ((t + (u.key.person().hashCode() & 0x7fffffff)) % 20 == 0 && units.get(u.key) == u) look(u);
    }

    /** Once a second, or when his mod says that something has changed. */
    private void look(Unit u) {
        Adapter<LivingEntity> a = of(u.key.adapter()); if (a == null || !u.serves()) return;
        if (a.person != null) { // his mod may have changed its mind about the body
            var b = a.ask(null, now(), () -> a.person.bodyOf(server, u.key.person()));
            if (b != u.entity && b != null && b.isAlive() && b.getType() == a.type) { meet(b); return; }
        }
        var e = u.entity;
        if (a.broken()) { off(a); return; }
        if (e == null || !e.isAlive()) return;
        int errors = a.errors(); var k = key(a, e); var owner = owner(a, e); boolean eligible = eligible(a, e);
        if (a.errors() != errors) { u.reason = say("error"); if (a.broken()) off(a); return; } // nothing is known. If this goes on, the adapter is switched off
        if (a.person != null && !u.key.equals(k)) { end(u, Release.NOT_THE_ONE); where(u, a); return; } // this body belongs to somebody else by now
        if (!u.owner.equals(owner)) { sold(u); return; }
        u.see(e);
        if (!eligible) { drop(u, Release.NO_ORDER); u.reason = say("not_military"); return; }
        var o = u.held;
        if (o == null) { resume(u, a, e); return; }
        if (!stands(u, a, e, o)) { if (u.standing == o || u.standing != null && !stands(u, a, e, u.standing)) u.standing = null; drop(u, Release.NO_ORDER); u.reason = say("no_right"); host.changed(); resume(u, a, e); return; }
        int turn = u.turn; u.asking++; OrderStatus s;
        try { s = a.ask(null, now(), () -> Objects.requireNonNull(a.unit.check(e, o), "answer")); } finally { u.asking--; }
        if (a.broken()) { off(a); return; }
        // No answer: command runs out by itself if this goes on. An answer about an order that is no longer his says nothing.
        if (s == null || u.turn != turn || u.held != o) return;
        u.reason = s.reason();
        switch (s.state()) {
            case ACTIVE, SUSPENDED -> {
                u.paused = s.state() == OrderStatus.State.SUSPENDED;
                if (u.standing != o) return;
                // Back at his place, or long enough on the way: he may fight again.
                if (o.urgency() == MilitaryOrder.Urgency.AT_ONCE && (now() - u.since > 200 || o.post() != null && o.post().pos().distToCenterSqr(e.position()) < 9 || u.here.slot() != null && u.here.slot().distanceToSqr(e.position()) < 4)) { offer(u, calmly(o), true); return; }
                // A leader who has left the world, died or gone elsewhere without him. His mod has a moment to bring him along.
                if (o.leader() != null) {
                    var p = server.getPlayerList().getPlayer(o.leader());
                    if (p != null && p.isAlive() && p.level() == e.level()) u.alone = 0;
                    else if (++u.alone >= 3) offer(u, new MilitaryOrder(o.id(), MilitaryOrder.GUARD, MilitaryOrder.Urgency.ROUTINE, null, null, net.minecraft.core.GlobalPos.of(e.level().dimension(), e.blockPosition()), null), true);
                }
            }
            case REVOKED -> { u.held = null; u.turn++; u.revoked = true; u.standing = null; host.changed(); changedOrder(u, o); }
            default -> { // over: the order before it, or his own life
                if (u.standing == o) { u.standing = null; host.changed(); }
                if (u.standing != null) { u.held = null; var next = u.standing; if (!stands(u, a, e, next) || !accepted(offer(u, calmly(next), true))) { release(u, e, o, Release.NO_ORDER); } }
                else drop(u, Release.NO_ORDER);
            }
        }
    }
    private static boolean accepted(@Nullable OrderStatus s) { return s == null || s.state() == OrderStatus.State.ACTIVE || s.state() == OrderStatus.State.SUSPENDED; }

    /** @see com.kuroneko87.bannerhost.api.BannerhostApi#changed */
    public void changed(Unit.Key k) { var u = units.get(k); if (u == null || stopped) return;
        if (u.asking > 0) { hints.add(k); return; }
        look(u); if (units.get(k) == u && u.entity == null && u.serves()) ask(u); }
    /** For those who are not here, when the owner looks at his army. */
    public void look() { for (var u : List.copyOf(units.values())) if (u.entity == null && u.serves()) ask(u); }
    private void ask(Unit u) { Adapter<LivingEntity> a = of(u.key.adapter()); if (a != null && a.person != null && u.state != UnitState.UNLOADED) where(u, a); }

    // ---- adapters come and go ----

    private void settings() {
        var next = Adapters.inUse();
        for (var a : List.copyOf(adapters.values())) if (next.get(a.type) != a) off(a);
        if (!next.keySet().equals(adapters.keySet())) { var old = adapters; adapters = next; for (var l : server.getAllLevels()) for (var e : l.getAllEntities()) if (e instanceof LivingEntity x && next.containsKey(e.getType()) && !old.containsKey(e.getType())) arriving.add(x); }
        else adapters = next;
    }
    /** Gives back all command over its units. Each by itself, so that one error does not keep the others. Their places stay. */
    @SuppressWarnings("unchecked") private void off(Adapter<?> which) {
        var a = (Adapter<LivingEntity>) which;
        for (var u : List.copyOf(units.values())) {
            if (!u.key.adapter().equals(a.id)) continue;
            var o = u.held; var e = u.entity; if (e != null) u.see(e);
            lose(u); if (u.state == UnitState.ACTIVE) u.state = UnitState.UNLOADED;
            if (o != null && e != null) a.quietly(() -> a.unit.release(e, o, Release.SHUT_DOWN));
        }
        var rest = new HashMap<>(adapters); rest.remove(a.type, a); adapters = rest;
    }
    /** The server stops. Nobody is saved with an order of Bannerhost's. */
    public void stop() { if (stopped) return; stopped = true; for (var u : List.copyOf(units.values())) drop(u, Release.SHUT_DOWN); }

    // ---- saved ----

    public ListTag save() {
        var l = new ListTag();
        for (var u : units.values()) if (!u.temporary) l.add(u.save());
        l.addAll(unread);
        return l;
    }
    public void load(ListTag l) {
        answers.clear();
        units.clear(); unread.clear(); bodies.clear(); arriving.clear(); hints.clear(); news.clear(); stopped = false;
        for (var x : l) { var t = (CompoundTag) x; var u = Unit.load(t); if (u == null || units.putIfAbsent(u.key, u) != null) unread.add(t.copy()); }
        if (!unread.isEmpty()) Bannerhost.LOG.warn("{} units of other mods could not be read and are kept as they are", unread.size());
    }
    public static ListTag list(CompoundTag file) { return file.getList("Units", Tag.TAG_COMPOUND); }
}
