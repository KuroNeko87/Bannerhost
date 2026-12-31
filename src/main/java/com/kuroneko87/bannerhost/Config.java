// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Server settings, in config/bannerhost-server.toml. A copy in the serverconfig folder of a world overrides them there. */
public final class Config {
    private Config() {}

    /** What happens to the short invulnerability after a hit when a soldier strikes. */
    public enum Immunity { FOLLOW_WEAPON_MOD, VANILLA, IGNORE }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_SOLDIERS, HORN_RANGE, LEASH, HORN_AUDIBLE, MELEE_LIMIT, RANGED_LIMIT, CASTER_LIMIT, BOARD_PLACES, RECRUIT_MINUTES, RALLY_RANGE, TRAVEL_RANGE, COVER, VICTORY, FROM_ONE, PATROL_REST, GARRISON_RADIUS, GARRISON_ROUNDS, MONEY_RATE;
    public static final ModConfigSpec.EnumValue<Immunity> IMMUNITY;
    public static final ModConfigSpec.DoubleValue BOSS_DAMAGE, CROWD_FALLOFF, FROM_BEHIND;
    public static final ModConfigSpec.BooleanValue SELL_EQUIPMENT, PLAYER_LOOT, OWNER_EXPERIENCE, KILL_CREDIT, HEAL_OUT_OF_COMBAT, MONSTERS, CREEPERS, TRAVEL, BOUNTY_CREDIT, UNITS_COUNT, MORALE, ROUT;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> REFUSED_MODIFIERS, MONSTER_ALLOW, MONSTER_DENY, TRAVEL_DENY, ADAPTERS_OFF, UNITS_BY_HAND, UNITS_NEVER;

    static {
        var b = new ModConfigSpec.Builder();
        b.push("army");
        MAX_SOLDIERS = b.comment("Living soldiers one player may own.").defineInRange("max_soldiers_per_player", 100, 0, 10000);
        HORN_RANGE = b.comment("How close a soldier must be to obey the command horn, in blocks.").defineInRange("horn_range", 15, 1, 128);
        HORN_AUDIBLE = b.comment("How far players hear a horn call, in blocks. Only the sound: horn_range decides which soldiers obey.").defineInRange("horn_audible_distance", 64, 8, 256);
        SELL_EQUIPMENT = b.comment("Whether equipment can be bought on the screen of a soldier. When false nothing is sold, and whoever is hired brings stone weapons and leather at best, so that players have to make the equipment of their army. For packs that are balanced around crafting it.").define("sell_equipment", true);
        MONEY_RATE = b.comment("With Numismatic Overhaul: how many bronze coins one gold nugget of a price is worth. Such prices can then be paid either way. 0 means only in gold.").defineInRange("numismatic_bronze_per_nugget", 50, 0, 10000);
        PATROL_REST = b.comment("How long a patrol rests at each point of its route, in seconds.").defineInRange("patrol_rest_seconds", 5, 0, 3600);
        GARRISON_RADIUS = b.comment("How far from its middle the posts of a garrison are, in blocks.").defineInRange("garrison_radius", 10, 3, 32);
        GARRISON_ROUNDS = b.comment("About how often two soldiers of a garrison change places, in seconds. 0 means never.").defineInRange("garrison_rounds_seconds", 45, 0, 36000);
        RALLY_RANGE = b.comment("How far away soldiers answer the muster banner, and how far from its rally point a board may be for new recruits to go there.").defineInRange("rally_range", 48, 8, 128);
        LEASH = b.comment("How far a soldier under orders chases an enemy, measured from its post or leader.").defineInRange("chase_distance", 24, 4, 128);
        HEAL_OUT_OF_COMBAT = b.comment("Soldiers recover 1 health every 3 seconds after 20 seconds without combat.").define("heal_out_of_combat", true);
        TRAVEL = b.comment("Soldiers who follow a player go with him into other dimensions. Those who cannot come stand guard where they are.").define("followers_change_dimension", true);
        TRAVEL_RANGE = b.comment("How close to the player a follower must have been when he left.").defineInRange("follower_travel_range", 24, 4, 64);
        TRAVEL_DENY = b.comment("Dimensions that followers do not enter, for example \"minecraft:the_end\".").defineListAllowEmpty(List.of("forbidden_dimensions"), List::of, o -> o instanceof String);
        b.pop().push("recruitment");
        BOARD_PLACES = b.comment("How many people look for service at one recruitment board. A recruitment pool in a data pack can say otherwise. Prices, classes and equipment are data too.").defineInRange("places_per_board", 4, 1, 6);
        RECRUIT_MINUTES = b.comment("Minutes until the next one arrives at a board. When it is full, the one who has waited longest leaves. A pool can say otherwise.").defineInRange("minutes_per_recruit", 20, 1, 10000);
        b.pop().push("combat");
        MELEE_LIMIT = b.comment("Soldiers fighting one target hand to hand. Wide targets allow more, cramped ones fewer. Long weapons count half.").defineInRange("melee_attackers_per_target", 4, 1, 100);
        RANGED_LIMIT = b.comment("Archers shooting at one target.").defineInRange("ranged_attackers_per_target", 8, 1, 100);
        CASTER_LIMIT = b.comment("Casters attacking one target.").defineInRange("casters_per_target", 3, 1, 100);
        IMMUNITY = b.comment("Invulnerability after a hit, only for hits by soldiers. FOLLOW_WEAPON_MOD does what Better Combat is set to, and vanilla behaviour without it.").defineEnum("damage_immunity", Immunity.FOLLOW_WEAPON_MOD);
        BOSS_DAMAGE = b.comment("Damage of soldiers against entities in the tag bannerhost:bosses.").defineInRange("boss_damage_multiplier", 1.0, 0, 100);
        CROWD_FALLOFF = b.comment("Damage lost for each further soldier on the same target. 0.05 means 5% less each, never below 25%.").defineInRange("crowd_damage_falloff", 0.0, 0, 1);
        FROM_BEHIND = b.comment("Extra damage when a soldier strikes from behind at an enemy who is busy with somebody else. 0.25 means 25% more. 0 switches it off.").defineInRange("extra_damage_from_behind", 0.25, 0, 10);
        COVER = b.comment("On a retreat archers and casters stand and shoot until the others have passed them, at most this many seconds. 0 means everybody falls back at once.").defineInRange("cover_seconds", 8, 0, 60);
        REFUSED_MODIFIERS = b.comment("Attribute modifiers whose name starts with one of these are removed from soldiers. Without this, Dungeon Difficulty would strengthen them for good.")
                .defineListAllowEmpty(List.of("refused_modifiers"), () -> List.of("dungeon_difficulty:"), o -> o instanceof String);
        b.pop().comment("How brave soldiers are. The weights are data: data/bannerhost/morale/default.json. Ranks are in data/bannerhost/military_rank.").push("morale");
        MORALE = b.comment("Soldiers have morale. Without it they fight to the end, neither better nor worse for what happens around them.").define("enabled", true);
        ROUT = b.comment("Soldiers whose morale breaks run from the fight until they are rallied or safe.").define("soldiers_flee", true);
        FROM_ONE = b.comment("The most experience one soldier can gain from one enemy of ordinary health. Enemies with more health give up to four times that. 0 means no limit.").defineInRange("experience_from_one_enemy", 20, 0, 1000000);
        VICTORY = b.comment("The horn announces a victory when a player's soldiers have killed at least this many enemies in one fight and lost fewer than half as many. 0 switches it off.").defineInRange("victory_kills", 8, 0, 10000);
        b.pop().comment("Whether monsters attack soldiers that did nothing to them.").push("monsters");
        MONSTERS = b.comment("Monsters that hunt players also hunt soldiers, after everything else they hunt.").define("attack_soldiers", true);
        CREEPERS = b.comment("Creepers too. Off by default, because they would blow up guarded buildings.").define("creepers_attack_soldiers", false);
        MONSTER_ALLOW = b.comment("Entity types or #tags that hunt soldiers although they would not by themselves, for example monsters with their own targeting code. Applies to monsters loaded afterwards. Creatures with a brain instead of goals cannot be added. The tag bannerhost:attacks_soldiers does the same.")
                .defineListAllowEmpty(List.of("also_attack"), List::of, o -> o instanceof String);
        MONSTER_DENY = b.comment("Entity types or #tags that never hunt soldiers. Stronger than also_attack. The tag bannerhost:ignores_soldiers does the same.")
                .defineListAllowEmpty(List.of("never_attack"), List::of, o -> o instanceof String);
        b.pop().comment("What an owner gets for a kill made by a soldier. The owner must be online.").push("kill_rewards");
        PLAYER_LOOT = b.comment("Loot that normally needs a player kill.").define("player_only_loot", false);
        OWNER_EXPERIENCE = b.comment("Experience orbs.").define("experience", false);
        KILL_CREDIT = b.comment("Advancements and statistics.").define("kill_credit", false);
        BOUNTY_CREDIT = b.comment("Bountiful only: a kill by soldiers alone counts for the bounties of every player nearby, as Bountiful does it by itself. A kill that a player took part in always counts.").define("bountiful_nearby_players", false);
        b.pop().comment("Soldiers of other mods that can serve in squads.").push("other_mods");
        ADAPTERS_OFF = b.comment("Unit adapters that are not used, by the id that the log names at the start, for example \"some_mod:guard\". Their units keep their places in their squads for later. Works at once.")
                .defineListAllowEmpty(List.of("disabled_adapters"), List::of, o -> o instanceof String);
        UNITS_BY_HAND = b.comment("Unit adapters whose units would join the army of their owner by themselves, and shall wait for the horn instead.")
                .defineListAllowEmpty(List.of("only_by_hand"), List::of, o -> o instanceof String);
        UNITS_NEVER = b.comment("Orders that a kind of unit never gets, for example \"some_mod:guard attack\". The orders are follow, guard and attack.")
                .defineListAllowEmpty(List.of("refused_orders"), List::of, o -> o instanceof String);
        UNITS_COUNT = b.comment("Whether they count towards max_soldiers_per_player.").define("count_towards_limit", false);
        b.pop();
        SPEC = b.build();
    }
}
