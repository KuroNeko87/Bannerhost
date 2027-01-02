# Decisions

Newest first. "Approved" means approved by the project owner.

## 2026-12-30, beta

- What this game cannot read is kept as raw data instead of being dropped, also in the pack and for trinkets. Minecraft itself drops it, but an army is harder to replace than a chest.
- A soldier who changes hands stops following. The new owner may be far away, so he does not run off to him either.
- Worlds made by the released versions themselves are part of the tests. Worlds imitated from memory would only contain what somebody thought of.

## 2026-12-30, equipment for sale is optional

- Approved: one setting takes equipment off sale and lets everybody arrive with stone and leather. In a pack built around forging, an army must not be a shortcut to iron.
- It covers both ways at once. Without the second, hiring and dismissing a veteran would still be a way to buy a breastplate.
- On by default, because the mod alone must offer a complete progression.
- A stone spear was added. Spearmen would otherwise have had nothing simple to hold without another mod.

## 2026-12-30, integrations

- Seven classes, not one for each school. A mage casts what his staff is good at, so changing the staff changes the mage, as with any other weapon.
- Branches for a mod that is not installed are not shown. A promotion that can never be taken only confuses.
- A paladin casts in passing. Otherwise a single attack spell would keep him as far from the enemy as a mage.
- Prices in gold can be paid either way when Numismatic Overhaul is there. Replacing gold would have made the prices of a running world wrong.
- One gold nugget is 50 bronze. At that rate a veteran archer costs about as much as a villager pays for a diamond.
- Curios keeps and applies trinkets itself. Bannerhost only shows them, so nothing can be in two places.
- Epic Knights and Spartan Weaponry bring equipment and recruits, no classes. The classes for their weapons exist.
- Swords and axes of Dark Ages and Slavic Armory belong to no vanilla tag on 1.21.1, so men at arms refused them. They are named in `bannerhost:one_handed` now. Spears of the RPG Series count as polearms.

## 2026-12-29, army management

- A soldier who fled does not return by himself while the enemies he fled from are still there. In play one ran back to his post three times and fled each time.
- Patrols and garrisons keep no chunks awake. An army must not slow a server down while nobody is near.
- A garrison gives every soldier an ordinary guard post instead of a new kind of behaviour, so fighting, morale and saving work as for any guard.
- Rights are given for a squad, not for a soldier. Whoever moves a soldier into a lent squad lends him too, and the screen shows it in one place.
- A player who was given command sees and orders one army at a time, his own or the other. Otherwise one horn call could move both.
- Rights for players only, not for teams or factions. Those belong to diplomacy after 1.0.

## 2026-12-29, after the first play of 0.6

- In a pack where one datapack entry named an item of a disabled mod, Minecraft dropped the tag `minecraft:swords`, and men at arms could hold no sword. Rules for swords and axes now fall back to the kind of item.
- A soldier with empty hands takes a weapon from his pack when he has an enemy. This also replaces a weapon that broke.
- Rank no longer reduces the fear of numbers and wounds, only of events. Before, an elite soldier could not break whatever happened.
- Small creatures count for their health. A slime falls into some twenty pieces, each of which used to be a full enemy.
- Experience from a single enemy is limited, and a promotion takes only its price.

## 2026-12-29, class tree, ranks and morale

- Approved: a branching tree from the Recruit, ranks apart from classes, both before morale in 0.6. Inspired by troop trees of *Mount & Blade: Warband*, not copied from one.
- A rank belongs to the soldier, not to the class. Otherwise every class, also those of other mods, would need three versions.
- Ranks are earned by service, without payment, and give steadiness instead of health or damage.
- The class for soldiers without a known class stays Militia. Older worlds must not turn anybody into a recruit.
- Longbowman keeps his ID and is called Marksman. Militia can no longer become an archer directly, that way leads through the Hunter. Archers of older worlds stay archers.
- Pikemen punish whoever comes at them, halberdiers break lines and shields. Polearms with a blade for blows are in the tag `bannerhost:halberds`.
- Morale drifts back to rest instead of falling for ever, as in the original. Otherwise players would have to feed their armies, which is what 1.0 is meant to avoid.
- The first horn call always stops a fleeing soldier. A rally that fails when it is needed most would be no help.

## 2026-12-29, roadmap and tactics

- Approved: the milestones 0.5 to 1.0 in [ROADMAP.md](ROADMAP.md) with a frozen scope. Wages, food, supply, cavalry, sieges, NPC kingdoms and further magic mods come after 1.0.
- Performance figures are goals to measure against, not conditions for a release.
- Archers, longbowmen and crossbowmen are ordinary class files. Skill with ranged weapons is part of the class, not of the weapon, so any bow of any mod can be used.
- Arrows stay free. Ammunition belongs to the supply systems after 1.0.
- Range is reached by faster arrows, whose damage is corrected for the speed. A class with more range is not stronger because of it.
- Flanking has an effect of its own, more damage from behind, because monsters have no weak side by themselves. It applies to soldiers only and can be set to 0.
- Flank uses the horn call for Attack. The approved list of calls has none for it.

## 2026-12-29, retreat and regroup

- The port is validated beside the complete 1.21.1 modpack. The test program is no longer run for every change, only at milestones.
- Retreat uses the rally point that the Muster Banner already sets, so it needs no item or marker of its own.
- Soldiers who break off do not fight on the way, because a retreat that stops at every enemy is none. The exception for the cornered keeps them from dying without resistance.

## 2026-12-28, 1.21.1 becomes the main version

- Minecraft 1.21.1 with NeoForge is the primary platform. 1.20.1 with Forge gets corrections only.
- The short and long pattern for "go there" is approved. Every call stays replaceable alone.
- A horn call sounds once for each accepted order, however many soldiers obey. Volume and distance are settings, see [SOUNDS.md](SOUNDS.md).
- Calls for retreat, regroup, reinforcements and victory wait for the orders and events they belong to.
- Better Combat's license on 1.21.1 was checked. Decided on 2026-12-31: the optional interoperability stays, nothing of Better Combat is copied or passed on, no licensing exception. See [LICENSING.md](LICENSING.md).
- Next milestone after the test with the full modpack: squads, group selection, formations and tactical coordination.

## 2026-12-28, Minecraft 1.21.1

| Decision | Reason |
|---|---|
| New features only on 1.21.1, bug fixes on both | One place for new work, and the 1.20.1 pack stays usable |
| 1.21.1 on NeoForge | The mods Bannerhost works with are there |
| One sound event for each order | Players recognise an order by ear, and each call can be replaced alone |
| The recovery waits for the area, not for a time | A slow computer must not cost anybody a soldier |

## 2026-12-28, squads and formations

| Decision | Reason |
|---|---|
| A soldier is in the ranks while his order equals the squad's order | No second state that could disagree with the first, and every older way of giving orders keeps working |
| Formations are arithmetic without knowledge of the world, one other class puts them on the ground | Shapes can be tested completely, terrain is handled in one place |
| The formation turns with the leader's path, not with his view | A line would otherwise swing round whenever he looks about |
| Holding is a property of the squad, not an order | It applies equally to following, guarding and marching |
| The client may send one request, to open the squad screen. Everything else are numbered menu buttons | Little to validate, the server decides everything |
| Nobody can be ordered to attack villagers, animals or neutral players' people | One wrong look with the horn must not start a massacre |

## 2026-12-28, closing Phase 1

| Decision | Reason |
|---|---|
| Followers are taken along by the leader's change of dimension, not by portals | Works for every kind of portal, teleport and mod, and a guard cannot stray |
| A journey is written to the purchase journal at once | Two dimensions are saved at different moments. The journal says which one is right |
| Waiting places are chosen by one replaceable function per soldier | Squads and formations can put their own positions there |
| Kills by soldiers alone do not count for bounties. Approved | A bounty is the player's work |
| Test creatures have types of their own | Mods such as Villagers Reborn replace Minecraft's illagers and villagers |

## 2026-12-27, recruiting people instead of summoning them

| Decision | Reason |
|---|---|
| A recruitment board replaces the muster banner. Approved | A soldier should be hired from the world and not appear from an item |
| The recruit exists from the moment of payment and starts out of sight | The purchase journal, ownership and soldier limit work unchanged. A delayed arrival would need a second kind of crash repair |
| Who comes, how often and for what price is data | Outposts, halls and packs can offer different people without code |
| The crafted board keeps its notices when it is moved | Breaking and placing it again would otherwise bring new people at once |
| A found board gives no item | It belongs to its place |
| Outposts and halls use a structure type of our own | Minecraft's own type also builds on steep slopes, where a gate can end up under ground |
| The recipe names tags, not materials | Packs decide how late the board comes |
| The muster banner names a rally point | Fits a banner, and recruits have somewhere to go |

## 2026-12-27, monsters against soldiers, and soldiers without their leader

| Decision | Reason |
|---|---|
| Hostile monsters attack soldiers unprovoked. Approved | Guards, armour, shields, healing and morale only matter under real danger |
| One added goal of lowest rank. Nothing replaced | Players and villagers keep their place, and other mods' targeting stays intact |
| Creepers have their own setting, off by default | They would blow up guarded buildings |
| Followers stand guard where they are when their leader logs out, and wait for a new order when he returns. Confirmed in play | On a server an army must not wander or stay without orders while its leader is away |
| Neutral creatures keep their rules, and soldiers respect them too | A guard who attacks a calm enderman starts fights nobody ordered |
| Subclassed target goals and brains are left alone. Tags and settings can add the former | Their conditions cannot be copied safely |

## 2026-12-27, decisions made while building Phase 1

| Decision | Reason |
|---|---|
| No network packet of our own from client to server | The screen uses Minecraft's menu clicks and numbered buttons. The server decides what they mean, so there is less to forge |
| Equipment slots are the soldier's real slots | Nothing has to be copied back, so nothing is lost when a screen closes early |
| Standing and orders belong to the roster, body and gear to the soldier | Orders reach unloaded soldiers, and no value has two owners |
| All costs of a purchase draw from one working copy of the inventory | Two prices can never count the same coin |
| Loadouts cost at least their crafting materials | Buying equipment never becomes a source of cheap items |
| Neighbouring soldiers share one search for enemies | Less work for large armies |
| Players may still strike neutral soldiers | As with villagers. Allies are protected |

## 2026-12-27, approval of the foundation

The Phase 0 foundation is approved. Phase 1 starts when the client test passes.

### Combat balance

- Every successful attack counts, and numbers are a real advantage.
- The number of soldiers engaging one target is limited. Melee, ranged and magic have separate limits. Melee starts at 4.
- Assignment considers weapon reach, free space around the target and target size. A pike in the second rank may use a place a sword cannot.
- Damage immunity, concentrated army damage and boss modifiers are settings.
- These rules apply only when a Bannerhost soldier is the attacker. No global combat change.

| Setting | Default |
|---|---|
| `melee_attackers_per_target` | 4, plus 2 for each block of target width above 1, fewer where the target is hemmed in |
| `ranged_attackers_per_target` | 8 |
| `casters_per_target` | 3 |
| `crowd_damage_falloff` | 0, so every hit counts in full |
| `damage_immunity` | `follow_weapon_mod`: as Better Combat does with it, vanilla without it. Also `vanilla` and `ignore` |
| `boss_damage_multiplier` | 1.0, for entities in the tag `#bannerhost:bosses` |

Only the melee limit was chosen by the owner. The other numbers are starting values to be tuned in play.

### Kill attribution

- Soldiers earn military experience. Owners get no player experience automatically.
- Ordinary loot drops normally.
- Player-only loot, advancements, quest progress and kill credit each have their own setting, all off.
- See [COMPATIBILITY.md](COMPATIBILITY.md) for two pack mods that need attention.

### Equipment

- Equipment from installed mods comes first. Bannerhost adds only what the standalone progression lacks. So far that is the spear and the pike.
- Epic Knights and its add-ons are priority targets beside Spartan, Better Combat and the RPG Series.
- Classes name equipment by tag, so one class can use whatever is installed.

## 2026-12-27, technical decisions from the transition

| Decision | Reason |
|---|---|
| The soldier shows Spell Engine its cast through one optional mixin on our own class | Spell Engine draws beams only for entities with its interface. Without a tested Spell Engine the mixin is not even listed |
| The held weapon has its own render layer | playerAnimator turns the weapon only for players |
| One animator serves Better Combat and Spell Engine animations | Same format, and neither mod is required |
| Tested versions are listed in one class without game references | The mixin guard and the module loader must give the same answer |
| Soldiers will refuse foreign difficulty modifiers unless a pack allows them | Dungeon Difficulty would otherwise make a soldier permanently stronger depending on where it has been |

## 2026-12-27, before Phase 0

- Name Bannerhost, mod ID `bannerhost`, license GPL-3.0-only.
- One configurable soldier entity, not an owned pet and not a Spell Engine summon.
- Ownership, command, faction and diplomacy are separate, and one service answers friend or foe.
- Classes are JSON read by our own loader with strict fields.
- Spell Engine is called through its internal code on tested versions only.
- Free casting by default. Costs from the soldier's pack or the squad supply are options.
- Death is permanent by default and gear drops.

Set by the maintainer on 2026-12-30: Bannerhost is the mod for military command and armies. Settlements, civilians, work and economy are the affair of others, such as Ancient Warfare 2. Neither ever needs the other. Units of other mods stay theirs.

## 2027-01-02, advancements

Added to 1.0 after the second candidate, by decision of the maintainer. They are data, and their conditions are three triggers of our own (`army`, `battle`, `deed`), because vanilla triggers cannot see soldiers in unloaded places. The army is looked at every two seconds instead of at every event: so it does not matter how somebody came into it, and older worlds count. No rewards but experience, so that no item has to be balanced.
