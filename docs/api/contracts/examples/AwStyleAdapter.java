import com.kuroneko87.bannerhost.api.*;
import com.kuroneko87.bannerhost.api.diplomacy.*;
import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.*;

/** Written against the public contracts only. AwSoldier stands for Ancient Warfare's player-owned combat NPC with its real rules. */
final class AwStyleAdapter implements UnitAdapter<AwStyleAdapter.AwSoldier>, PersistentIdentity<AwStyleAdapter.AwSoldier>, FormationMember<AwStyleAdapter.AwSoldier>, Combatant<AwStyleAdapter.AwSoldier>, AllegianceProvider {
    abstract static class AwSoldier extends PathfinderMob {
        AwSoldier(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }
        @Nullable abstract UUID ownerId(); abstract String npcType(); abstract String subtype();
        abstract int food(); abstract boolean needsFood(); abstract boolean isHostileTowards(Entity e); abstract boolean canTarget(Entity e); abstract boolean friendOfOwner(Entity e);
        /** Saved by the NPC with his other data, which also go into the contract and the town hall's list. */
        @Nullable UnitTicket ticket;
        /** Before his portrait is made for a contract or for the town hall. */
        void beforeItem(boolean dies) { BannerhostApi.get().suspend(this, dies ? Suspension.AWAITING_REVIVAL : Suspension.PACKED); }
        /** One field in the NPC, read by one goal of its own at the priority of its command goal. Not saved. */
        @Nullable MilitaryOrder military; @Nullable Vec3 rank; boolean hold;
        abstract void clearBaton(); abstract void stopWalking();
    }
    static void register(RegisterUnitsEvent e, EntityType<AwSoldier> type) {
        var a = new AwStyleAdapter(); var id = ResourceLocation.fromNamespaceAndPath("ancientwarfare", "combat");
        e.unit(id, type, a).identity(a).formation(a).combat(a); e.allegiance(id, a);
    }
    @Override public boolean eligible(AwSoldier s) { return s.npcType().equals("combat") && !Set.of("medic", "engineer").contains(s.subtype()); }
    @Override public UUID owner(AwSoldier s) { return s.ownerId(); }
    @Override public UnitTicket read(AwSoldier s) { return s.ticket; }
    @Override public void write(AwSoldier s, UnitTicket t) { s.ticket = t; }
    /** A copied contract gives a soldier, but a new one. */
    @Override public void refused(AwSoldier s, Refusal why) { if (why == Refusal.DUPLICATE || why == Refusal.STALE || why == Refusal.PERMANENTLY_DEAD) s.ticket = null; }
    private static OrderStatus state(AwSoldier s) { return s.needsFood() && s.food() == 0 ? OrderStatus.suspended(Component.translatable("ancientwarfare.bannerhost.hungry")) : OrderStatus.ACTIVE; }
    @Override public OrderStatus offer(AwSoldier s, MilitaryOrder o) {
        if (o.kind().equals(MilitaryOrder.ATTACK)) {
            if (!(((ServerLevel) s.level()).getEntity(o.target()) instanceof LivingEntity foe) || !s.canTarget(foe)) return OrderStatus.rejected(Component.translatable("ancientwarfare.bannerhost.protected"));
            s.setTarget(foe);
        } else if (o.urgency() == MilitaryOrder.Urgency.AT_ONCE) s.setTarget(null);
        s.clearBaton(); s.military = o; s.rank = null;
        return state(s);
    }
    @Override public OrderStatus check(AwSoldier s, MilitaryOrder o) {
        if (s.military == null || !s.military.id().equals(o.id())) return OrderStatus.failed(Component.translatable("ancientwarfare.bannerhost.baton"));
        if (o.kind().equals(MilitaryOrder.ATTACK) && s.getTarget() == null) return OrderStatus.DONE;
        return state(s);
    }
    @Override public void release(AwSoldier s, Release why) { s.military = null; s.rank = null; s.stopWalking(); }
    @Override public Fate fate(AwSoldier s, Entity.RemovalReason why) { return why == Entity.RemovalReason.KILLED ? Fate.PERMANENTLY_DEAD : Fate.UNKNOWN; }
    @Override public Shape shape(AwSoldier s) { return new Shape(s.subtype().equals("archer") ? Role.RANGED : Role.MELEE, 1.5); }
    @Override public void place(AwSoldier s, Vec3 at, Vec3 facing, boolean hold) { s.rank = at; s.hold = hold; }
    @Override public void leave(AwSoldier s) { s.rank = null; }
    @Override public LivingEntity target(AwSoldier s) { return s.getTarget(); }
    @Override public boolean speaksFor(EntityType<?> t) { return EntityType.getKey(t).getNamespace().equals("ancientwarfare"); }
    @Override public Relationship relationship(Entity a, Entity b) {
        if (a instanceof AwSoldier s) return s.friendOfOwner(b) ? Relationship.ALLY : s.isHostileTowards(b) ? Relationship.ENEMY : Relationship.NEUTRAL;
        return b instanceof AwSoldier s && s.friendOfOwner(a) ? Relationship.ALLY : null;
    }
}
