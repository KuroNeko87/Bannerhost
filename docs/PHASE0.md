# Phase 0: technical proofs

Result: **the foundation works on a dedicated server.** The client works without optional mods. With them it is still to be tested.

## Summary

| Question | Answer |
|---|---|
| Can ordinary soldiers cast real Spell Engine spells? | Yes: direct, projectile, area, channelled, charged and healing |
| Can they fight with Better Combat's own weapon definitions? | Yes, decided entirely on the server |
| Does Bannerhost start without any optional mod? | Yes, on server and client |
| Do allies stay safe from every kind of attack? | Yes, also when all owners are offline |
| Is one soldier affordable? | About the cost of a vanilla mob |

## Test environment

Forge 47.4.28 dedicated server, Minecraft 1.20.1, flat world, easy difficulty, two processor cores. Mod versions and checksums are in [THIRD_PARTY.md](THIRD_PARTY.md).

### Differences from the target pack

| | Tests so far | Target pack | Plan |
|---|---|---|---|
| Forge | 47.4.28, and 47.4.32 without optional mods | 47.4.32 | The remaining client test uses 47.4.32 |
| Java | 21, and 17 without optional mods | 17 | The remaining client test uses Java 17 |
| Cloth Config | Both 11.1.136 and 11.1.165 | 11.1.165 | Settled |
| Wizards and Paladins | First spell files from matching source, then the real mods | 3.1.3 | Settled: same results |
| Side | Dedicated server, and a client without optional mods | Client with built-in server | Client test with mods |

The other eight jars, and all Epic Knights jars, are byte-identical to the pack's.

## Results by installation

| Installed | Checks passed | Notes |
|---|---|---|
| Nothing optional | 31 of 31 | No class of an optional module is loaded |
| Better Combat only | 40 of 40 | |
| Spell Engine only | 57 of 57 | Before the cast display was added |
| All nine mods and Epic Knights | 83 of 83 | |
| The client test's mod set, with the real Wizards, Paladins, Runes and Spartan Shields | 83 of 83 | |
| Nothing optional, on a real client | 35 of 35 | Forge 47.4.32, Java 17, pictures checked |
| All nine, Better Combat reporting an untested version | 57 of 57 | Before the cast display was added. Native combat takes over |
| All nine, Spell Engine reporting an untested version | 44 of 44 | Before the cast display was added. Casters act as their fallback class |

After the cast display was added, a short check confirmed for four cases (no mods, tested version, untested version, untested version allowed) that the soldier carries Spell Engine's interface only when its module is on.

The number of checks differs because each module adds its own.

## Proven

**Equipment and melee**

- An iron sword gives 6 attack and 1.6 attack speed, and full iron gives 15 armour, the same as a player. Classes only add small bonuses.
- Hits are 13 ticks apart (player: 12.5). Durability, Sharpness and shields work.
- The swing test gave the same answer as Better Combat's own hit test in 40,000 of 40,000 random cases.
- Combo order, damage multipliers, wind-up, sweeping, two-handed rules and off-hand attacks follow Better Combat's data.
- Reach is counted once. A Better Combat range replaces the reach attribute, for example 2.75 rather than 4.0 on a Spartan greatsword.
- Spartan's rapier trait works (triple damage to unarmoured targets).
- Bannerhost's own pike reaches 5 blocks without Spartan Weaponry.

**Spells**

| Spell | Kind | Cast | Result at 10 spell power |
|---|---|---|---|
| Fire Scorch | direct | 24 ticks | 6 damage |
| Fireball | projectile | 30 ticks | 8 damage |
| Arcane Explosion | area | 30 ticks | 9 damage |
| Arcane Beam | channelled beam | 100 ticks | 25 hits, 50 damage |
| Fire Breath | channelled cone | 100 ticks | 25 hits, 37 damage |
| Fire Slash | fully charged | 20 ticks | 7.5 damage |
| Heal, Circle of Healing | healing | | Restores the most wounded ally, or a group |

- Twice the power gives twice the damage. 50% haste turns 24 ticks into 16. Cooldowns hold.
- A heavy hit (20% of maximum health) or a stun breaks a cast. A scratch does not.
- Two healers choose different patients. Soldiers will not cast through an ally.
- Costs can be free, paid from the soldier's pack, or paid from a shared squad supply.
- A simulated client receives the projectile and Spell Engine's own effect packets.

**Allegiance**

- Enemy soldiers fight and neutral ones ignore each other, with every owner offline.
- Allies are safe from melee, sweeps, arrows and area spells. Arrows fly past them.
- A struck soldier retaliates. Its neutral neighbour does not join in.

**Data and saving**

- `/reload` updates living soldiers. A broken file keeps its last good version. Fallback loops are refused.
- A soldier whose class needs a missing mod acts as its fallback and remembers the class it earned.
- An item from a removed mod is kept as raw data and written back.
- After a save, a hard kill and a restart there is exactly one complete copy. The same holds after removing all optional mods and adding them back.

**Animation**

29 of Better Combat's 30 attack and pose animations move the soldier's model. The remaining one is an almost still pose. This was calculated without a game window:

![Eight frames each of a sword slash, a two-handed slam and a two-handed stab](img/animation-check.png)

## Assumptions that failed

| Assumption | What happened | Decision |
|---|---|---|
| Minecraft's codecs reject bad optional fields | In 1.20.1 a malformed value silently becomes the default, so a broken class looks valid | Use `StrictField` for all our data |
| Checking the cost when a cast starts is enough | Two casters each spent the squad's last item | Check, take and deliver in one tick, and refund a failed delivery. The economy will use the same rule |
| Posing the limbs is enough for weapons | Better Combat also turns the held item, and playerAnimator only does that for players | Fixed with our own held-item layer, shown in the picture above |
| Spell Engine shows any caster's beam | The beam and casting sound need its `SpellCaster.Entity` interface on the entity | Fixed with an optional mixin. A server recognises the casting soldier; the picture on a client is still to be checked |

## Open balance question

Better Combat switches off the short damage immunity after a hit, and soldiers follow that setting. Five iron swordsmen dealt 450 damage to one target in 10 seconds. With vanilla immunity it could be at most about 120. Focused armies would melt bosses in the first case and gain almost nothing from numbers in the second, so this needs a rule of its own.

## Performance

Whole server tick in milliseconds, melee only, 400 ticks per scene, all nine mods. An empty world took 1.1.

| Soldiers | Idle, average | Marching, average | Marching, p95 |
|---|---|---|---|
| 25 | 2.6 | 3.1 | 4.5 |
| 50 | 3.6 | 4.1 | 6.4 |
| 100 | 6.1 | 7.0 | 10.8 |
| 200 | 7.9 | 10.4 | 17.5 |

| Battle | Soldiers, average | Soldiers, p95 | Zombies against iron golems, average |
|---|---|---|---|
| 25 against 25 | 5.0 | 7.0 | 5.5 |
| 50 against 50 | 6.8 | 9.9 | 7.6 |
| 100 against 100 | 12.6 | 21.9 | 12.1 |
| 200 against 200 | 18.9 | 27.8 | 19.9 |

One hundred soldiers in total stay under the 8 ms target on open ground. This is a baseline, not a promise. Single spikes reached 84 ms, and their cause has not been investigated. Obstacles, formations, spells, network traffic, memory and client rendering were not measured.

## Not proven

- On a real client: optional mods, weapon and spell animations, beams.
- The jars of Archers, Rogues, the expansion mods, Ranged Weapon API, Critical Strike and Shield API. Of the 47 candidate spells for soldiers, 7 have been cast, plus 1 of the 5 charged ones.
- Spartan Weaponry without Better Combat. Two-handedness would currently be ignored.
- Curios on soldiers, recruitment, the roster, currency, formations and NPC factions. None of these is built.
- A crash between two saves. Minecraft saves players and chunks separately, so recruitment and promotion need a recovery record.

## Recommended foundation

1. **Entity:** one `PathfinderMob`, not an owned pet and not a Spell Engine summon. Every spell path tested works without being a summon.
2. **Combat:** one action controller per soldier owns the hands. Weapon data comes from one source at a time.
3. **Animation:** Better Combat's and Spell Engine's animations on the soldier's model, plus our own held-item layer. Vanilla arm swings remain the fallback.
4. **Allegiance:** one service using stored ids, with owner, commanders, faction and diplomacy separate. Diplomacy still needs saving.
5. **Compatibility:** modules start only on tested versions, and classes depend on working capabilities rather than installed mods.
6. **Data:** JSON files with strict codecs and our own reload listener. Forge's data registries cannot be reloaded with `/reload`.

## Repeating the tests

From the project: `gradlew runServer -PserverTest`, with `-PwithMods` for the optional mods. Accept Mojang's EULA in `run-servertest/eula.txt` first.

On a real server:

1. Put the mod jar and a jar of the `servertest` source set in the `mods` folder, with the optional mods you want to test.
2. Use a flat world with `generate-structures=false`. Village houses block lines of fire.
3. For the spell tests, add a data pack with `wizards:` fire_scorch, fireball, arcane_explosion, arcane_beam, fire_breath and fire_slash, and `paladins:` heal and circle_of_healing. Installing the two mods should also work but is untested.
4. Start the server. It runs the checks, prints lines starting with `[BHTEST]` and stops by itself.

| JVM option | Effect |
|---|---|
| `-Dbannerhost.test=core` | All checks (default) |
| `-Dbannerhost.test=client` | In a game window: opens the world `bhtest`, runs all checks, plays the scenes, takes pictures and closes |
| `-Dbannerhost.test=scenes` | The same scenes on a server, without pictures |
| `-Dbannerhost.test=bench` | Performance scenes |
| `-Dbannerhost.test=persist_write`, then `persist_read` | Save, hard kill, then check after a restart |
| `-Dbannerhost.pretend.bettercombat=1.9.9` | Pretend another version is installed (also `spell_engine`) |

The animation picture was made with a separate local script that is not part of this repository.
