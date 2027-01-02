// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.economy;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.board.BoardMenu;
import com.kuroneko87.bannerhost.board.RecruitmentBoard;
import com.kuroneko87.bannerhost.deed.Deeds;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.host.Places;
import com.kuroneko87.bannerhost.host.Transaction;
import com.kuroneko87.bannerhost.military.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Everything that costs something. All decisions are made here, on the server, within one tick. */
public final class Market {
    private Market() {}

    public enum Kind { PROMOTE, LOADOUT }

    /** One thing a soldier's screen can offer. The reason is null when it can be bought now. */
    public record Offer(Kind kind, ResourceLocation id, Component title, Component price, @Nullable Component reason) {}

    /** @return null when paid and done, otherwise why not */
    @Nullable
    private static Component buy(ServerPlayer p, List<Cost> costs, Function<UUID, Transaction> act) {
        var before = Purse.of(p);
        if (!p.getAbilities().instabuild) {
            var purse = Purse.of(p);
            for (var c : costs) if (!c.take(purse)) return Component.translatable("bannerhost.refused.price", c.describe());
            purse.commit(p);
        }
        Transaction t = null;
        try { t = act.apply(UUID.randomUUID()); } catch (RuntimeException e) { Bannerhost.LOG.error("A purchase failed and is refunded", e); }
        if (t == null) { before.commit(p); return Component.translatable("bannerhost.refused.failed"); }
        var host = HostStore.get();
        if (host != null) host.record(p, t);
        return null;
    }

    private static String dimension(Soldier s) { return s.level().dimension().location().toString(); }

    /** Why this player cannot hire this person, or null. The price is checked last. */
    @Nullable
    private static Component refusal(ServerPlayer p, @Nullable Recruitment offer) {
        var host = HostStore.get();
        if (offer == null || host == null || !offer.available()) return Component.translatable("bannerhost.refused.unknown");
        if (host.owned(p.getUUID()) >= Config.MAX_SOLDIERS.get()) return Component.translatable("bannerhost.refused.limit", Config.MAX_SOLDIERS.get());
        return null;
    }

    public static List<BoardMenu.Notice> notices(ServerPlayer p, RecruitmentBoard b) {
        var out = new ArrayList<BoardMenu.Notice>();
        for (var c : b.candidates()) {
            var x = JsonRegistry.RECRUITMENTS.values().get(c.recruitment());
            var why = refusal(p, x);
            out.add(new BoardMenu.Notice(c.id(), c.name(), c.look(), Rank.title(x.type(), x.service()), x.stacks(), price(x.costs()), why != null ? why : afford(p, x.costs())));
        }
        return out;
    }

    /** Hires one person from a board. He exists from this moment and comes walking. */
    @Nullable
    public static Component recruit(ServerPlayer p, RecruitmentBoard b, UUID candidate) {
        var c = b.find(candidate);
        if (c == null) return Component.translatable("bannerhost.refused.gone");
        var offer = JsonRegistry.RECRUITMENTS.values().get(c.recruitment());
        var why = refusal(p, offer);
        if (why == null) why = afford(p, offer.costs());
        if (why != null) return why;
        var way = b.way(p);
        if (way == null) return Component.translatable("bannerhost.refused.space");
        var level = p.serverLevel(); var at = way.start();
        // With a rally point nearby he goes there instead of waiting at the board.
        var rally = HostStore.get().rally(p.getUUID()); double r = Config.RALLY_RANGE.get(); var here = level.dimension().location().toString();
        var post = rally != null && here.equals(rally.dimension()) && rally.pos().distSqr(b.getBlockPos()) <= r * r ? Places.around(level, rally.pos(), level.random.nextInt(9)) : way.post();
        return buy(p, offer.costs(), tx -> {
            var s = Bannerhost.SOLDIER.get().create(level);
            s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            s.standing.owner = p.getUUID();
            s.setCustomName(Component.literal(c.name()));
            s.setLook(c.look());
            s.setIntendedClass(offer.type());
            s.service = offer.service();
            s.setHealth(s.getMaxHealth());
            offer.stacks().forEach(s::receive);
            s.equipFromPack();
            s.purchases.add(tx);
            s.command(Order.guard(here, post));
            if (!level.addFreshEntity(s)) return null;
            b.hired(c);
            return new Transaction(tx, p.getUUID(), s.soldierId, Transaction.Kind.RECRUIT, s.saveWithoutId(new CompoundTag()), dimension(s), s.blockPosition());
        });
    }

    public static List<Offer> offers(ServerPlayer p, Soldier s) {
        var out = new ArrayList<Offer>();
        boolean owner = s.mayPromote(p.getUUID());
        JsonRegistry.PROMOTIONS.values().forEach((id, x) -> {
            if (!x.from().equals(s.intendedClass()) || !ClassRegistry.exists(x.to()) || !ClassRegistry.installed(x.to())) return;
            Component why = !owner ? Component.translatable("bannerhost.refused.owner")
                    : !ClassRegistry.available(x.to()) ? Component.translatable("bannerhost.refused.missing_mod")
                    : s.experience < x.experience() ? Component.translatable("bannerhost.refused.experience", s.experience, x.experience()) : afford(p, x.costs());
            out.add(new Offer(Kind.PROMOTE, id, SoldierClass.name(x.to()), price(x.costs()), why));
        });
        if (Config.SELL_EQUIPMENT.get()) JsonRegistry.LOADOUTS.values().forEach((id, x) -> {
            if (!x.classes().contains(s.intendedClass()) || !x.available()) return;
            out.add(new Offer(Kind.LOADOUT, id, Component.translatableWithFallback("loadout." + id.getNamespace() + "." + id.getPath(), id.getPath().replace('_', ' ')), price(x.costs()), afford(p, x.costs())));
        });
        return out;
    }

    private static Component price(List<Cost> costs) {
        if (costs.isEmpty()) return Component.translatable("bannerhost.cost.free");
        var out = Component.empty();
        for (var c : costs) { if (!out.getSiblings().isEmpty()) out.append(", "); out.append(c.describe()); }
        return out;
    }
    @Nullable private static Component afford(ServerPlayer p, List<Cost> costs) {
        if (p.getAbilities().instabuild) return null;
        var purse = Purse.of(p);
        for (var c : costs) if (!c.take(purse)) return Component.translatable("bannerhost.refused.price", c.describe());
        return null;
    }

    /** Checks everything again. What the screen showed does not count. */
    @Nullable
    public static Component accept(ServerPlayer p, Soldier s, Kind kind, ResourceLocation id) {
        var offer = offers(p, s).stream().filter(o -> o.kind == kind && o.id.equals(id)).findFirst().orElse(null);
        if (offer == null) return Component.translatable("bannerhost.refused.unknown");
        if (offer.reason != null) return offer.reason;
        if (kind == Kind.PROMOTE) {
            var x = JsonRegistry.PROMOTIONS.values().get(id);
            return buy(p, x.costs(), tx -> {
                var d = new CompoundTag();
                d.putString("From", s.intendedClass().toString()); d.putString("To", x.to().toString()); d.putInt("Experience", s.experience); d.putInt("Left", Math.max(0, s.experience - x.experience()));
                s.setIntendedClass(x.to());
                s.experience = d.getInt("Left");
                s.stowForbiddenGear();
                s.purchases.add(tx);
                Deeds.done(p, Deeds.Deed.PROMOTE, s);
                return new Transaction(tx, p.getUUID(), s.soldierId, Transaction.Kind.PROMOTE, d, dimension(s), s.blockPosition());
            });
        }
        var x = JsonRegistry.LOADOUTS.values().get(id);
        return buy(p, x.costs(), tx -> {
            var d = new CompoundTag(); var list = new ListTag();
            for (var i : x.stacks()) { list.add(i.save(s.registryAccess())); s.receive(i); }
            s.equipFromPack();
            d.put("Items", list);
            s.purchases.add(tx);
            return new Transaction(tx, p.getUUID(), s.soldierId, Transaction.Kind.LOADOUT, d, dimension(s), s.blockPosition());
        });
    }
}
