// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.foreign;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.unit.UnitState;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Somebody else's soldier on a player's roster. An assignment on paper, and while he is here, command on loan.
 * What his own mod knows better is not kept here as the truth, only as what was seen last.
 */
public final class Unit {
    public record Key(ResourceLocation adapter, UUID person) {}

    public final Key key;
    /** When he was taken in. If his mod names another owner, the assignment is over. */
    public final UUID owner;
    /** His number among all who can be given orders. Never the same for two adapters, and the same after every restart. */
    public final UUID member;
    final com.kuroneko87.bannerhost.allegiance.Standing side = new com.kuroneko87.bannerhost.allegiance.Standing();
    /** Number of the owner's squad, 0 for none. */
    public int squad;
    public UnitState state = UnitState.UNLOADED;
    /** The order that lasts: follow or guard. An attack only lies over it. */
    @Nullable MilitaryOrder standing;
    /** His mod took command back. Only a player's order asks for it again. */
    boolean revoked;
    /** Never saved, gone when he leaves the world. */
    boolean temporary;

    // ---- seen last, for the screen ----
    String name = "", type = ""; @Nullable GlobalPos place; float health, maxHealth; @Nullable UUID body;

    // ---- not saved ----
    /** The body that counts, while it is loaded. */
    @Nullable LivingEntity entity;
    @Nullable Foreign here;
    /** His standing order as Bannerhost writes it, and from what it was made. */
    com.kuroneko87.bannerhost.host.Order plain = com.kuroneko87.bannerhost.host.Order.FREE; @Nullable MilitaryOrder plainOf;
    /** He has the order, but needs of his own come first. */
    boolean paused;
    /** When the order was given, and for how many looks his leader has been missing. */
    long since; int alone;
    /** The order for which Bannerhost holds command now. */
    @Nullable MilitaryOrder held;
    /** Rises with everything that decides about command. Whoever asked the mod something looks whether it is still the same. */
    int turn;
    @Nullable Component reason;
    /** His mod is being asked about him at this moment. */
    int asking;

    Unit(Key key, UUID owner) { this.key = key; this.owner = owner; side.owner = owner; member = UUID.nameUUIDFromBytes((key.adapter + "|" + key.person).getBytes(java.nio.charset.StandardCharsets.UTF_8)); }

    public boolean serves() { return state != UnitState.DISMISSED && state != UnitState.PERMANENTLY_DEAD; }
    @Nullable public LivingEntity entity() { return entity; }
    @Nullable public Foreign here() { return here; }
    public com.kuroneko87.bannerhost.host.Order order() { return Foreign.plain(standing); }
    /** Empty if he has none of his own. */
    public String name() { return name; }
    public Component who() { return name.isEmpty() ? title() : Component.literal(name); }
    /** His kind, as the game names it, and the mod he belongs to. */
    public Component title() { var t = ResourceLocation.tryParse(type); var e = t == null ? null : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(t).orElse(null); return e == null ? Component.literal(type) : e.getDescription(); }
    public String mod() { return net.neoforged.fml.ModList.get().getModContainerById(key.adapter.getNamespace()).map(m -> m.getModInfo().getDisplayName()).orElse(key.adapter.getNamespace()); }
    @Nullable public GlobalPos place() { return place; }
    public float health() { return health; }
    public float maxHealth() { return maxHealth; }
    @Nullable public MilitaryOrder held() { return held; }
    @Nullable public MilitaryOrder standing() { return standing; }
    public boolean revoked() { return revoked; }
    @Nullable public Component reason() { return reason; }

    void see(LivingEntity e) {
        body = e.getUUID(); place = GlobalPos.of(e.level().dimension(), e.blockPosition()); name = e.hasCustomName() || !e.getName().getString().equals(e.getType().getDescription().getString()) ? e.getName().getString() : "";
        type = net.minecraft.world.entity.EntityType.getKey(e.getType()).toString(); health = e.getHealth(); maxHealth = e.getMaxHealth();
    }

    CompoundTag save() {
        var t = new CompoundTag();
        t.putString("Adapter", key.adapter.toString()); t.putUUID("Person", key.person); t.putUUID("Owner", owner); t.putInt("Squad", squad); t.putString("State", state.name()); t.putBoolean("Revoked", revoked);
        t.putString("Name", name); t.putString("Type", type); t.putFloat("Health", health); t.putFloat("MaxHealth", maxHealth);
        if (body != null) t.putUUID("Body", body);
        if (place != null) GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, place).result().ifPresent(x -> t.put("Place", x));
        if (standing != null) {
            var o = new CompoundTag(); o.putString("Kind", standing.kind().toString()); o.putString("Urgency", standing.urgency().name());
            if (standing.issuer() != null) o.putUUID("Issuer", standing.issuer()); if (standing.leader() != null) o.putUUID("Leader", standing.leader());
            if (standing.post() != null) GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, standing.post()).result().ifPresent(x -> o.put("Post", x));
            t.put("Order", o);
        }
        return t;
    }
    /** @return null if it makes no sense at all */
    @Nullable static Unit load(CompoundTag t) {
        var id = ResourceLocation.tryParse(t.getString("Adapter"));
        if (id == null || !t.hasUUID("Person") || !t.hasUUID("Owner")) return null;
        var u = new Unit(new Key(id, t.getUUID("Person")), t.getUUID("Owner"));
        u.squad = Math.max(0, Math.min(com.kuroneko87.bannerhost.host.Squad.MOST, t.getInt("Squad"))); u.revoked = t.getBoolean("Revoked");
        try { u.state = UnitState.valueOf(t.getString("State")); } catch (IllegalArgumentException e) { u.state = UnitState.TEMPORARILY_UNAVAILABLE; } // from a newer version
        if (u.state == UnitState.ACTIVE) u.state = UnitState.UNLOADED; // nobody is loaded when the file is read
        u.name = t.getString("Name"); u.type = t.getString("Type"); u.health = t.getFloat("Health"); u.maxHealth = t.getFloat("MaxHealth");
        if (t.hasUUID("Body")) u.body = t.getUUID("Body");
        if (t.contains("Place")) u.place = GlobalPos.CODEC.parse(NbtOps.INSTANCE, t.get("Place")).result().orElse(null);
        if (t.contains("Order")) {
            var o = t.getCompound("Order"); var kind = ResourceLocation.tryParse(o.getString("Kind")); var urgency = MilitaryOrder.Urgency.COMMAND;
            try { urgency = MilitaryOrder.Urgency.valueOf(o.getString("Urgency")); } catch (IllegalArgumentException ignored) {}
            var post = o.contains("Post") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, o.get("Post")).result().orElse(null) : null; var leader = o.hasUUID("Leader") ? o.getUUID("Leader") : null;
            if (MilitaryOrder.GUARD.equals(kind) && post != null || MilitaryOrder.FOLLOW.equals(kind) && leader != null) u.standing = new MilitaryOrder(UUID.randomUUID(), kind, urgency, o.hasUUID("Issuer") ? o.getUUID("Issuer") : null, leader, post, null);
        }
        return u;
    }
}
