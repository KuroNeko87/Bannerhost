// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.kuroneko87.bannerhost.Bannerhost;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Every weight of morale, from data/bannerhost/morale/default.json. The scale runs from -100 to 100. What is around a
 * soldier counts only while it is there, events change what he carries with him.
 */
public record MoraleRules(int schema, Around around, Events events, Limits limits, Effects effects) {
    private static Codec<Float> any() { return Codec.floatRange(-200, 200); }
    public static final Codec<MoraleRules> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(MoraleRules::schema),
            StrictField.of(Around.CODEC, "around", Around.PLAIN).forGetter(MoraleRules::around),
            StrictField.of(Events.CODEC, "events", Events.PLAIN).forGetter(MoraleRules::events),
            StrictField.of(Limits.CODEC, "limits", Limits.PLAIN).forGetter(MoraleRules::limits),
            StrictField.of(Effects.CODEC, "effects", Effects.PLAIN).forGetter(MoraleRules::effects)).apply(i, MoraleRules::new));
    private static final MoraleRules PLAIN = new MoraleRules(1, Around.PLAIN, Events.PLAIN, Limits.PLAIN, Effects.PLAIN);
    public static MoraleRules get() { return JsonRegistry.MORALE.values().getOrDefault(Bannerhost.id("default"), PLAIN); }

    /** @param enemy for one of ordinary health. Bigger ones count up to four times. */
    public record Around(float range, float ally, float allyMost, float enemy, float enemyMost, float leader, float formation, float wounded, float badlyWounded) {
        static final Around PLAIN = new Around(16, 3, 30, -5, -80, 10, 5, -10, -40);
        static final Codec<Around> CODEC = RecordCodecBuilder.create(i -> i.group(
                StrictField.of(Codec.floatRange(1, 32), "range", PLAIN.range).forGetter(Around::range),
                StrictField.of(any(), "ally", PLAIN.ally).forGetter(Around::ally), StrictField.of(any(), "ally_most", PLAIN.allyMost).forGetter(Around::allyMost),
                StrictField.of(any(), "enemy", PLAIN.enemy).forGetter(Around::enemy), StrictField.of(any(), "enemy_most", PLAIN.enemyMost).forGetter(Around::enemyMost),
                StrictField.of(any(), "leader", PLAIN.leader).forGetter(Around::leader), StrictField.of(any(), "formation", PLAIN.formation).forGetter(Around::formation),
                StrictField.of(any(), "below_half_health", PLAIN.wounded).forGetter(Around::wounded), StrictField.of(any(), "below_quarter_health", PLAIN.badlyWounded).forGetter(Around::badlyWounded)).apply(i, Around::new));
    }
    /** @param food for each point of hunger that the food would fill */
    public record Events(float kill, float killNearby, float deathNearby, float leaderDeath, float rally, float victory, float food, float badFood) {
        static final Events PLAIN = new Events(10, 3, -8, -30, 40, 15, 3, -30);
        static final Codec<Events> CODEC = RecordCodecBuilder.create(i -> i.group(
                StrictField.of(any(), "kill", PLAIN.kill).forGetter(Events::kill), StrictField.of(any(), "kill_nearby", PLAIN.killNearby).forGetter(Events::killNearby),
                StrictField.of(any(), "death_nearby", PLAIN.deathNearby).forGetter(Events::deathNearby), StrictField.of(any(), "leader_death", PLAIN.leaderDeath).forGetter(Events::leaderDeath),
                StrictField.of(any(), "rally", PLAIN.rally).forGetter(Events::rally), StrictField.of(any(), "victory", PLAIN.victory).forGetter(Events::victory),
                StrictField.of(any(), "food", PLAIN.food).forGetter(Events::food), StrictField.of(any(), "bad_food", PLAIN.badFood).forGetter(Events::badFood)).apply(i, Events::new));
    }
    /** @param drift seconds in which what he carries moves one point back to rest. 0 means never
     * @param lift how far kills, meals, rallies and victories can raise him above rest */
    public record Limits(float eager, float shaken, float breaks, float recovers, float drift, float lift) {
        static final Limits PLAIN = new Limits(50, -30, -60, -25, 5, 25);
        static final Codec<Limits> CODEC = RecordCodecBuilder.create(i -> i.group(
                StrictField.of(any(), "eager", PLAIN.eager).forGetter(Limits::eager), StrictField.of(any(), "shaken", PLAIN.shaken).forGetter(Limits::shaken),
                StrictField.of(any(), "breaks", PLAIN.breaks).forGetter(Limits::breaks), StrictField.of(any(), "recovers", PLAIN.recovers).forGetter(Limits::recovers),
                StrictField.of(Codec.floatRange(0, 100000), "seconds_per_point", PLAIN.drift).forGetter(Limits::drift),
                StrictField.of(Codec.floatRange(0, 200), "most_above_rest", PLAIN.lift).forGetter(Limits::lift)).apply(i, Limits::new));
    }
    /** Gained when eager and lost when shaken. Speed is a share. */
    public record Effects(float damage, float armor, float speed, int experience) {
        static final Effects PLAIN = new Effects(1, 1, 0.05F, 1);
        static final Codec<Effects> CODEC = RecordCodecBuilder.create(i -> i.group(
                StrictField.of(Codec.floatRange(0, 100), "damage", PLAIN.damage).forGetter(Effects::damage), StrictField.of(Codec.floatRange(0, 30), "armor", PLAIN.armor).forGetter(Effects::armor),
                StrictField.of(Codec.floatRange(0, 1), "speed", PLAIN.speed).forGetter(Effects::speed), StrictField.of(Codec.intRange(0, 1000), "experience", PLAIN.experience).forGetter(Effects::experience)).apply(i, Effects::new));
    }
}
