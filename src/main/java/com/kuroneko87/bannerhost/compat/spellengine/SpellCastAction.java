// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.spellengine;

import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.combat.BowAction;
import com.kuroneko87.bannerhost.combat.CombatAction;
import com.kuroneko87.bannerhost.combat.MeleeAction;
import com.kuroneko87.bannerhost.military.SoldierClass;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.api.spell.registry.SpellRegistry;
import net.spell_engine.api.spell.fx.PlayerAnimation;
import net.spell_engine.fx.ReleaseFx;
import net.spell_engine.utils.SoundHelper;
import com.kuroneko87.bannerhost.net.Net;
import net.spell_engine.internals.SpellExecution;
import net.spell_engine.internals.SpellModifiers;
import net.spell_engine.internals.SpellParameters;
import net.spell_engine.internals.casting.SpellCast;
import net.spell_engine.internals.cost.SpellCooldownManager;
import net.spell_engine.internals.delivery.SpellDelivery;
import net.spell_engine.internals.target.SpellIntents;
import net.spell_engine.internals.target.SpellTarget;
import net.spell_power.api.SpellPower;
import javax.annotation.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Casts one real Spell Engine spell. Timing and choice are ours; targeting, delivery and impact are Spell Engine's. */
public final class SpellCastAction implements CombatAction {
    /** Heals already on their way, so two healers do not spend a spell on the same wound. */
    private static final Map<LivingEntity, Long> RESERVED = new WeakHashMap<>();

    public final SoldierClass.SpellUse use;
    private final SpellCooldownManager cooldowns;
    private final String costPolicy;
    private final boolean ticksCooldowns;
    private final Schools schools;

    public int released, ticksFired, interrupted, refusedForCost, lastCastTicks, lastCooldown;

    @Nullable private Holder<Spell> spell;
    private boolean looked, done;
    @Nullable private LivingEntity subject;
    @Nullable private SpellCast.Process channel;
    private int progress, duration, firstTick;
    /** What the last payment took, and from where. */
    private final List<Map.Entry<Container, net.minecraft.world.item.ItemStack>> taken = new java.util.ArrayList<>();

    SpellCastAction(SoldierClass.SpellUse use, SpellCooldownManager cooldowns, String costPolicy, boolean ticksCooldowns, Schools schools) {
        this.use = use; this.cooldowns = cooldowns; this.costPolicy = costPolicy; this.ticksCooldowns = ticksCooldowns; this.schools = schools;
    }

    @Override public String id() { return use.id().toString(); }
    @Override public void passiveTick(Soldier s) { if (ticksCooldowns) cooldowns.tickUpdate(); }

    @Nullable
    private Holder<Spell> spell(Soldier s) {
        if (!looked) {
            looked = true;
            spell = SpellRegistry.from(s.level()).getHolder(ResourceKey.create(SpellRegistry.KEY, use.id())).orElse(null);
        }
        return spell;
    }

    @Override
    public float score(Soldier s, @Nullable LivingEntity enemy) {
        var h = spell(s);
        if (h == null || h.value().active == null || cooldowns.isCoolingDown(h)) return 0;
        if (use.strongestSchool() && !schools.strongest(s, h.value().school)) return 0;
        var target = pick(s, enemy, h);
        if (target == null) return 0;
        // Everybody has a little power with empty hands. Whose class prescribes a weapon needs it for his spells too.
        if (s.getMainHandItem().isEmpty() && com.kuroneko87.bannerhost.military.ClassRegistry.get(s.activeClass()).equipment().containsKey("mainhand")) return 0;
        if (Schools.power(s, h.value().school).baseValue() <= 0) return 0;
        if (!canPay(s, h.value())) { refusedForCost++; return 0; }
        return 10 + use.priority();
    }

    @Nullable
    private LivingEntity pick(Soldier s, @Nullable LivingEntity enemy, Holder<Spell> h) {
        float range = SpellParameters.getRange(s, h);
        if (use.use().equals("heal")) {
            long now = s.level().getGameTime();
            var wounded = s.level().getEntitiesOfClass(LivingEntity.class, s.getBoundingBox().inflate(range),
                    e -> e.isAlive() && e.getHealth() < e.getMaxHealth() * use.allyHealthBelow() && Allegiance.mayHelp(s, e)
                            && RESERVED.getOrDefault(e, 0L) <= now && e.distanceToSqr(s) <= range * range && s.hasLineOfSight(e));
            if (wounded.size() < use.minWounded()) return null;
            return wounded.stream().min(Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth())).orElse(null);
        }
        if (enemy == null || !enemy.isAlive() || !Allegiance.mayHarm(s, enemy) || !s.hasLineOfSight(enemy)) return null;
        if (MeleeAction.gap(s, enemy) > range * 0.9) return null;
        return h.value().target.type == Spell.Target.Type.AREA || BowAction.laneClear(s, enemy) ? enemy : null;
    }

    @Override
    public void begin(Soldier s, @Nullable LivingEntity enemy) {
        subject = pick(s, enemy, spell);
        done = false;
        progress = 0;
        firstTick = ticksFired;
        var time = SpellParameters.getCastTimeDetails(s, spell.value());
        duration = SpellParameters.isInstant(spell.value()) ? 1 : Math.max(1, time.length());
        lastCastTicks = duration;
        var process = new SpellCast.Process(s, spell, null, time.speed(), time.length(), s.level().getGameTime());
        channel = SpellParameters.isChanneled(spell.value()) ? process : null;
        s.setCastInfo(process.fastSyncJSON());
        var cast = spell.value().active.cast;
        if (cast.start_sound != null) SoundHelper.playSound(s.level(), s, cast.start_sound);
        if (duration > 1) animate(s, cast.animation, Net.Kind.CAST);
        if (subject != null && use.use().equals("heal")) RESERVED.put(subject, s.level().getGameTime() + duration + 5);
        s.getNavigation().stop();
    }

    @Override
    public boolean tick(Soldier s) {
        if (subject == null || !subject.isAlive()) return false;
        if (subject != s) MeleeAction.face(s, subject);
        if (channel != null) {
            long now = s.level().getGameTime();
            if (channel.isDue(now)) {
                channel.markDue();
                float share = SpellParameters.channelValueMultiplier(spell.value());
                float gap = channel.channelInterval(s);
                if (gap < 1) share /= gap;
                if (ticksFired == firstTick && !pay(s, spell.value())) return false;
                deliver(s, context(s).channeled(share));
                ticksFired++;
            }
            if (channel.progress(now).ratio() < 1) return true;
            done = true;
            return false;
        }
        if (subject == s || s.hasLineOfSight(subject)) progress++;
        if (progress < duration) return true;
        var ctx = context(s);
        var cast = spell.value().active.cast;
        if (cast.type == Spell.Active.Cast.Type.CHARGE && cast.charge != null)
            ctx = ctx.charge(1).chargeModifier(SpellModifiers.scaledBy(cast.charge.bonus, 1)); // always a full charge
        // Paid and delivered in the same tick. Another caster may have used the last of the squad's supply meanwhile.
        if (!pay(s, spell.value())) return false;
        done = deliver(s, ctx);
        if (!done) refund(s);
        return false;
    }

    @Override
    public void end(Soldier s, boolean wasInterrupted) {
        if (wasInterrupted) interrupted++;
        boolean spent = done || channel != null && ticksFired > firstTick;
        if (done) released++;
        if (spent) {
            lastCooldown = Math.round(SpellParameters.getCooldownDuration(s, spell) * 20);
            cooldowns.set(spell, Math.max(10, lastCooldown));
        } else cooldowns.set(spell, 20);
        if (subject != null) RESERVED.remove(subject);
        s.setCastInfo("");
        subject = null;
        channel = null;
    }

    private static void animate(Soldier s, @Nullable PlayerAnimation a, Net.Kind kind) {
        var id = a == null ? "" : a.resolve(s);
        if (id != null && !id.isEmpty()) Net.animate(s, id, kind, false, 0);
    }

    private SpellExecution.ImpactContext context(Soldier s) {
        return new SpellExecution.ImpactContext().power(Schools.power(s, spell.value().school)).target(SpellIntents.focusMode(spell.value()));
    }

    private boolean deliver(Soldier s, SpellExecution.ImpactContext ctx) {
        var found = SpellTarget.findTargets(s, spell, SpellTarget.SearchResult.empty(), true);
        int cap = spell.value().target.cap;
        if (cap > 0) found = new SpellTarget.SearchResult(found.entities().stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(s))).limit(cap).toList(), found.location());
        boolean[] ok = {false};
        SpellDelivery.resolveAndDeliver(s.level(), s, spell, found, ctx, r -> {
            ok[0] = r.success();
            if (!r.success()) return;
            if (channel == null) { ReleaseFx.send(s.level(), s, spell, 1); animate(s, spell.value().release.animation, Net.Kind.RELEASE); }
            else if (spell.value().active.cast.channelReleaseFx()) ReleaseFx.send(s.level(), s, spell, 1);
        });
        return ok[0];
    }

    // ---- cost: "free", "soldier" (own pack) or "squad" (squad supply, then own pack) ----

    private List<Container> stores(Soldier s) {
        return switch (costPolicy) {
            case "soldier" -> List.of(s.pack);
            case "squad" -> s.squadSupply == null ? List.of(s.pack) : List.of(s.squadSupply, s.pack);
            default -> List.of();
        };
    }

    private boolean matches(net.minecraft.world.item.ItemStack stack, String id) {
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.startsWith("#")) return stack.is(net.minecraft.tags.ItemTags.create(ResourceLocation.parse(id.substring(1))));
        return !stack.isEmpty() && key != null && key.equals(ResourceLocation.parse(id));
    }

    private boolean canPay(Soldier s, Spell sp) {
        var item = sp.cost.item;
        if (costPolicy.equals("free") || item == null || item.id == null) return true;
        int have = 0;
        for (var c : stores(s)) for (int i = 0; i < c.getContainerSize(); i++) if (matches(c.getItem(i), item.id)) have += c.getItem(i).getCount();
        return have >= item.amount;
    }

    /** Takes everything or nothing. */
    private boolean pay(Soldier s, Spell sp) {
        taken.clear();
        var item = sp.cost.item;
        if (costPolicy.equals("free") || item == null || item.id == null) return true;
        if (!canPay(s, sp)) { refusedForCost++; return false; }
        if (!item.consume) return true;
        int left = item.amount;
        for (var c : stores(s)) for (int i = 0; i < c.getContainerSize() && left > 0; i++)
            if (matches(c.getItem(i), item.id)) {
                var part = c.removeItem(i, left);
                left -= part.getCount();
                taken.add(Map.entry(c, part));
            }
        return true;
    }

    /** Same tick as the payment, so the space it came from is still free. */
    private void refund(Soldier s) {
        for (var t : taken) for (int i = 0; i < t.getKey().getContainerSize() && !t.getValue().isEmpty(); i++) {
            var in = t.getKey().getItem(i);
            if (in.isEmpty()) { t.getKey().setItem(i, t.getValue().copy()); t.getValue().setCount(0); }
            else if (net.minecraft.world.item.ItemStack.isSameItemSameComponents(in, t.getValue()) && in.getCount() + t.getValue().getCount() <= in.getMaxStackSize()) { in.grow(t.getValue().getCount()); t.getValue().setCount(0); }
        }
        taken.clear();
    }

    @Override public boolean interruptedBy(Interruption cause) { return true; }
    @Override public double preferredDistance(Soldier s) { return spell(s) == null || use.use().equals("heal") || !use.keepDistance() ? 0 : Math.min(SpellParameters.getRange(s, spell), s.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE)) * 0.7; }
    @Override public boolean rooted() { return true; }
}
