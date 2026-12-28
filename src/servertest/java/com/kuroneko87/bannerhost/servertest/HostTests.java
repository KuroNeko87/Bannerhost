// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.economy.*;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.menu.SoldierMenu;
import com.kuroneko87.bannerhost.military.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Recruiting, paying, promoting, equipping, commanding, and what survives a crash. */
final class HostTests {
    static ServerPlayer p, q;
    static final ResourceLocation MILITIA = Bannerhost.id("militia"), MAA = Bannerhost.id("man_at_arms");

    static HostStore host() { return HostStore.get(); }
    static ItemStack banner(int n) { return new ItemStack(Bannerhost.MUSTER_BANNER.get(), n); }
    static int money(ServerPlayer x) { var i = x.getInventory(); return i.countItem(Items.GOLD_NUGGET) + 9 * i.countItem(Items.GOLD_INGOT) + 81 * i.countItem(Items.GOLD_BLOCK); }
    static ServerPlayer enter(String name, double dx) {
        var x = join(name, at.offset((int) dx, 0, 0));
        x.setGameMode(GameType.SURVIVAL); x.getInventory().clearContent(); x.experienceLevel = 0;
        x.getAbilities().invulnerable = true;
        return x;
    }
    static void leave(ServerPlayer x) { if (x != null && server.getPlayerList().getPlayer(x.getUUID()) != null) server.getPlayerList().remove(x); }
    /** Exactly what happens when a player right-clicks the ground with the item in hand. */
    static void useOn(ServerPlayer x, ItemStack s, BlockPos ground) {
        var was = x.getMainHandItem();
        x.setItemInHand(InteractionHand.MAIN_HAND, s);
        if (was != s && !was.isEmpty()) x.getInventory().add(was);
        s.useOn(new UseOnContext(x, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
    }
    static List<Soldier> army(ServerPlayer x) { return level.getEntitiesOfClass(Soldier.class, new AABB(at).inflate(40), s -> x.getUUID().equals(s.standing.owner)); }
    static long total(ServerPlayer x, Item i) {
        long n = x.getInventory().countItem(i) + (x.containerMenu.getCarried().is(i) ? x.containerMenu.getCarried().getCount() : 0);
        for (var s : level.getEntitiesOfClass(Soldier.class, new AABB(at).inflate(40))) { n += s.pack.countItem(i); for (var e : EquipmentSlot.values()) if (s.getItemBySlot(e).is(i)) n += s.getItemBySlot(e).getCount(); }
        for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(40))) if (e.getItem().is(i)) n += e.getItem().getCount();
        return n;
    }
    static int slotOf(SoldierMenu m, Item i) { for (int k = 15; k < m.slots.size(); k++) if (m.slots.get(k).getItem().is(i)) return k; return -1; }
    static void press(ServerPlayer x, int button) { x.containerMenu.clickMenuButton(x, button); }
    static int offer(SoldierMenu m, String id) { for (int i = 0; i < m.offers.size(); i++) if (m.offers.get(i).id().getPath().equals(id)) return SoldierMenu.OFFERS + i; return -1; }

    static void add(Script t) {
        t.section("payment").run(() -> {
            at = nextSite(); p = enter("Payer", 3);
            var coins = new Cost.Coins(12, Map.of(new ResourceLocation("gold_nugget"), 1, new ResourceLocation("gold_ingot"), 9, new ResourceLocation("gold_block"), 81));
            p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 2)); p.getInventory().add(new ItemStack(Items.GOLD_BLOCK, 1));
            var purse = Purse.of(p); boolean ok = coins.take(purse); purse.commit(p);
            t.report(ok && money(p) == 83 - 12, "pays 12 from a block and 2 nuggets and gets change", money(p) + " left of 83");
            var r = new Random(5); int wrong = 0;
            for (int i = 0; i < 4000; i++) {
                p.getInventory().clearContent();
                p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, r.nextInt(20))); p.getInventory().add(new ItemStack(Items.GOLD_INGOT, r.nextInt(6))); p.getInventory().add(new ItemStack(Items.GOLD_BLOCK, r.nextInt(3)));
                int have = money(p), price = 1 + r.nextInt(150);
                var c = new Cost.Coins(price, coins.values()); var w = Purse.of(p); boolean paid = c.take(w); if (paid) w.commit(p);
                if (paid != have >= price || money(p) != (paid ? have - price : have)) wrong++;
            }
            t.report(wrong == 0, "4,000 random payments are exact", wrong + " wrong");
            p.getInventory().clearContent(); p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 5));
            var two = Purse.of(p); boolean a1 = new Cost.Items("#minecraft:planks", 3).take(two), a2 = new Cost.Items("minecraft:oak_planks", 3).take(two);
            t.report(a1 && !a2, "two prices cannot share the same planks", a1 + ", " + a2);
        });

        t.section("recruiting").run(() -> { at = nextSite(); leave(p); p = enter("Recruiter", 3); p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 1)); useOn(p, banner(3), at.below()); })
         .check("too little gold, no soldier, nothing taken", () -> army(p).isEmpty() && money(p) == 1 && p.getMainHandItem().getCount() == 3, () -> army(p).size() + " soldiers, gold " + money(p))
         .run(() -> { p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 1)); useOn(p, p.getMainHandItem(), at.below()); }).pause(3)
         .check("a recruit costs 2 nuggets and one banner", () -> army(p).size() == 1 && money(p) == 8 && p.getMainHandItem().getCount() == 2, () -> army(p).size() + " soldiers, gold " + money(p) + ", banners " + p.getMainHandItem().getCount())
         .check("belongs to the player, has a name and no free equipment", () -> { var s = army(p).get(0); return s.hasCustomName() && s.getMainHandItem().isEmpty() && s.intendedClass().equals(MILITIA) && s.order.kind() == Order.Kind.GUARD; }, () -> army(p).get(0).getName().getString() + ", " + army(p).get(0).intendedClass())
         .check("is in the roster", () -> { var e = host().entry(army(p).get(0).soldierId); return e != null && e.state == RosterEntry.State.ACTIVE && host().owned(p.getUUID()) == 1; }, () -> host().owned(p.getUUID()))
         .run(() -> { int before = Config.MAX_SOLDIERS.get(); ServerTests.tweak(Config.MAX_SOLDIERS, 1); useOn(p, p.getMainHandItem(), at.offset(2, -1, 2)); ServerTests.tweak(Config.MAX_SOLDIERS, before); })
         .check("the limit holds", () -> army(p).size() == 1 && money(p) == 8, () -> army(p).size())
         .run(() -> { level.setBlockAndUpdate(at.offset(4, 1, 4), Blocks.STONE.defaultBlockState()); useOn(p, p.getMainHandItem(), at.offset(4, -1, 4)); })
         .check("no room, no charge", () -> army(p).size() == 1 && money(p) == 8, () -> army(p).size());

        t.section("equipment screen").run(() -> { at = nextSite(); leave(p); p = enter("Quartermaster", 2); q = enter("Stranger", -2);
              a = soldier(at, 0, 0, "x", "bannerhost:man_at_arms", null, null); a.standing.faction = null; a.standing.owner = p.getUUID(); a.guardHere();
              for (var i : List.of(Items.IRON_SWORD, Items.IRON_CHESTPLATE, Bannerhost.IRON_PIKE.get(), Items.SHIELD)) p.getInventory().add(new ItemStack(i)); p.getInventory().add(new ItemStack(Items.BREAD, 10)); }).pause(2)
         .run(() -> { a.interact(q, InteractionHand.MAIN_HAND); }).check("a stranger cannot open it", () -> !(q.containerMenu instanceof SoldierMenu), () -> "")
         .run(() -> { a.interact(p, InteractionHand.MAIN_HAND); var m = (SoldierMenu) p.containerMenu; for (var i : List.of(Items.IRON_SWORD, Items.IRON_CHESTPLATE, Items.SHIELD, Items.BREAD)) m.clicked(slotOf(m, i), 0, ClickType.QUICK_MOVE, p); })
         .check("shift-click puts everything where it belongs", () -> a.getMainHandItem().is(Items.IRON_SWORD) && a.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE) && a.getOffhandItem().is(Items.SHIELD) && a.pack.countItem(Items.BREAD) == 10, () -> a.getMainHandItem() + ", " + a.getOffhandItem())
         .run(() -> { var m = (SoldierMenu) p.containerMenu; m.clicked(4, 0, ClickType.PICKUP, p); m.clicked(slotOf(m, Bannerhost.IRON_PIKE.get()), 0, ClickType.PICKUP, p); m.clicked(4, 0, ClickType.PICKUP, p); })
         .check("a man at arms refuses a pike", () -> !a.getMainHandItem().is(Bannerhost.IRON_PIKE.get()) && total(p, Bannerhost.IRON_PIKE.get()) == 1 && total(p, Items.IRON_SWORD) == 1, () -> "hand " + a.getMainHandItem() + ", carried " + p.containerMenu.getCarried())
         .run(() -> { var r = new Random(3); var m = p.containerMenu; for (int i = 0; i < 5000; i++) m.clicked(r.nextInt(m.slots.size()), r.nextInt(2), ClickType.values()[List.of(0, 1, 2, 5, 6).get(r.nextInt(5))], p); })
         .check("5,000 random clicks lose and double nothing", () -> total(p, Items.IRON_SWORD) == 1 && total(p, Items.IRON_CHESTPLATE) == 1 && total(p, Items.SHIELD) == 1 && total(p, Bannerhost.IRON_PIKE.get()) == 1 && total(p, Items.BREAD) == 10,
                 () -> "sword " + total(p, Items.IRON_SWORD) + ", chest " + total(p, Items.IRON_CHESTPLATE) + ", bread " + total(p, Items.BREAD))
         .run(() -> a.standing.commanders.add(q.getUUID())).pause(2).run(() -> a.interact(q, InteractionHand.MAIN_HAND)).check("only one player at a time", () -> !(q.containerMenu instanceof SoldierMenu), () -> "")
         .run(() -> { a.setInvulnerable(false); a.kill(); }).pause(2)
         .check("the soldier's death closes the screen", () -> !(p.containerMenu instanceof SoldierMenu) && !p.containerMenu.getClass().getName().contains("Soldier"), () -> p.containerMenu.getClass().getSimpleName())
         .pause(25).check("and still nothing is lost", () -> total(p, Items.IRON_SWORD) == 1 && total(p, Items.BREAD) == 10 && total(p, Items.SHIELD) == 1, () -> "sword " + total(p, Items.IRON_SWORD) + ", bread " + total(p, Items.BREAD) + ", shield " + total(p, Items.SHIELD))
         .check("the roster records the death", () -> host().entry(a.soldierId).state == RosterEntry.State.DEAD, () -> host().entry(a.soldierId).state);

        t.section("promotion").run(() -> { at = nextSite(); leave(p); leave(q); p = enter("Captain", 2); q = enter("Lieutenant", -2);
              a = soldier(at, 0, 0, "x", "bannerhost:militia", "bannerhost:iron_pike", null); a.standing.faction = null; a.standing.owner = p.getUUID(); a.standing.commanders.add(q.getUUID()); a.guardHere(); }).pause(2)
         .run(() -> { p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 5)); a.interact(p, InteractionHand.MAIN_HAND); press(p, offer((SoldierMenu) p.containerMenu, "militia_to_man_at_arms")); })
         .check("not without experience", () -> a.intendedClass().equals(MILITIA) && money(p) == 5, () -> a.intendedClass())
         .run(() -> { p.closeContainer(); a.experience = 100; q.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 5)); a.interact(q, InteractionHand.MAIN_HAND); press(q, offer((SoldierMenu) q.containerMenu, "militia_to_man_at_arms")); })
         .check("a commander who is not the owner cannot promote", () -> a.intendedClass().equals(MILITIA) && money(q) == 5, () -> a.intendedClass())
         .run(() -> { q.closeContainer(); gen = a.getId(); a.interact(p, InteractionHand.MAIN_HAND); var m = (SoldierMenu) p.containerMenu; int b = offer(m, "militia_to_man_at_arms"); press(p, b); m.clickMenuButton(p, b); m.clickMenuButton(p, b); })
         .check("the owner can, and pays once however often the button is pressed", () -> a.intendedClass().equals(MAA) && money(p) == 2, () -> a.intendedClass() + ", gold " + money(p))
         .check("same soldier, experience spent, forbidden pike in the pack", () -> a.getId() == gen && a.experience == 0 && a.getMainHandItem().isEmpty() && a.pack.countItem(Bannerhost.IRON_PIKE.get()) == 1, () -> a.experience + ", " + a.getMainHandItem())
         .run(() -> { p.getInventory().clearContent(); p.getInventory().add(new ItemStack(Items.IRON_INGOT, 5)); p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 4)); p.getInventory().add(new ItemStack(Items.BIRCH_PLANKS, 4)); p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 1)); })
         .pause(6).run(() -> { p.closeContainer(); a.interact(p, InteractionHand.MAIN_HAND); press(p, offer((SoldierMenu) p.containerMenu, "sword_and_shield")); })
         .check("a loadout is paid for and put on", () -> a.getMainHandItem().is(Items.IRON_SWORD) && a.getOffhandItem().is(Items.SHIELD) && p.getInventory().countItem(Items.IRON_INGOT) == 2 && money(p) == 0, () -> a.getMainHandItem() + ", iron left " + p.getInventory().countItem(Items.IRON_INGOT))
         .check("all six classes and their branches load", () -> List.of("militia", "man_at_arms", "spearman", "knight", "sellsword", "pikeman").stream().allMatch(c -> ClassRegistry.available(Bannerhost.id(c))) && JsonRegistry.PROMOTIONS.values().size() >= 5 && JsonRegistry.PROMOTIONS.lastErrors.isEmpty() && JsonRegistry.LOADOUTS.lastErrors.isEmpty() && JsonRegistry.RECRUITMENTS.lastErrors.isEmpty(),
                 () -> JsonRegistry.PROMOTIONS.values().size() + " promotions, " + JsonRegistry.LOADOUTS.values().size() + " loadouts, errors " + ClassRegistry.lastErrors + JsonRegistry.PROMOTIONS.lastErrors + JsonRegistry.LOADOUTS.lastErrors)
         .pause(6).run(() -> press(p, SoldierMenu.DISMISS)).check("dismissing asks first", () -> !a.isRemoved(), () -> "")
         .pause(6).run(() -> press(p, SoldierMenu.DISMISS)).pause(2).check("then the soldier leaves and drops its gear", () -> a.isRemoved() && total(p, Items.IRON_SWORD) == 1 && host().entry(a.soldierId).state == RosterEntry.State.DISMISSED, () -> total(p, Items.IRON_SWORD) + ", " + host().entry(a.soldierId).state);

        // The client has no class of its own to look at, so the name must travel with the screen.
        t.section("screen data").run(() -> { at = nextSite(); leave(p); p = enter("Reader", 2); a = soldier(at, 0, 0, "t:red", "bannerhost:spearman", null, null);
            var b = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); SoldierMenu.describe(a, List.of(), b); a.setIntendedClass(MILITIA);
            t.report(new SoldierMenu(1, p.getInventory(), b).className().equals(com.kuroneko87.bannerhost.military.SoldierClass.name(new net.minecraft.resources.ResourceLocation("bannerhost:spearman"))) && b.readableBytes() == 0, "the screen is told the class", ""); });
        t.section("data command").run(() -> { at = nextSite(); leave(p); p = enter("Tester", 2); a = soldier(at, 0, 0, "x", "bannerhost:militia", "minecraft:iron_sword", null); a.standing.faction = null; a.standing.owner = p.getUUID(); a.receive(item("minecraft:bread")); a.guardHere(); }).pause(3)
         .run(() -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), "data merge entity @e[type=bannerhost:soldier,limit=1,sort=nearest] {Experience:100}")).pause(3)
         .check("experience can be set for testing, nothing else changes", () -> a.isAlive() && a.experience == 100 && p.getUUID().equals(a.standing.owner) && a.getMainHandItem().is(Items.IRON_SWORD) && a.pack.countItem(Items.BREAD) == 1 && a.order.kind() == Order.Kind.GUARD, () -> a.experience + ", " + a.standing.owner + ", " + a.getMainHandItem() + ", " + a.order);
        t.section("experience").run(() -> { at = nextSite(); leave(p); leave(q); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); hold(a); m = dummy(at, 0, 2); }).pause(60)
         .check("5 for each hit of a militiaman", () -> a.experience > 0 && a.experience == 5 * hits(a, m).size(), () -> a.experience + " for " + hits(a, m).size() + " hits");

        t.section("orders").run(() -> { at = nextSite(); p = enter("Leader", 3); q = enter("Passer-by", -3); a = soldier(at, 0, 0, "x", "bannerhost:militia", null, null); a.standing.faction = null; a.standing.owner = p.getUUID(); }).pause(2)
         .run(() -> { var h = new ItemStack(Bannerhost.COMMAND_HORN.get()); q.setItemInHand(InteractionHand.MAIN_HAND, h); h.use(level, q, InteractionHand.MAIN_HAND); }).check("nobody obeys a stranger's horn", () -> a.order.kind() == Order.Kind.FREE, () -> a.order)
         .run(() -> { var h = new ItemStack(Bannerhost.COMMAND_HORN.get()); p.setItemInHand(InteractionHand.MAIN_HAND, h); h.use(level, p, InteractionHand.MAIN_HAND); p.teleportTo(at.getX() + 14, at.getY(), at.getZ()); }).pause(120)
         .check("follow", () -> a.distanceTo(p) < 6, () -> "distance " + BetterCombatTests.round(a.distanceTo(p)))
         .run(() -> { p.getCooldowns().tick(); for (int i = 0; i < 20; i++) p.getCooldowns().tick(); useOn(p, new ItemStack(Bannerhost.COMMAND_HORN.get()), at.offset(6, -1, 8)); }).pause(120)
         .check("go there and stay", () -> a.order.kind() == Order.Kind.GUARD && a.blockPosition().distManhattan(at.offset(6, 0, 8)) <= 2, () -> a.blockPosition().subtract(at))
         .run(() -> { host().order(host().entry(a.soldierId), Order.follow(p.getUUID())); leave(p); }).pause(3).check("when the leader leaves the game, followers stand guard", () -> a.order.kind() == Order.Kind.GUARD, () -> a.order)
         .run(() -> { m = dummy(at, 6, 45); a.setTarget(m); }).pause(5).check("a guard does not chase far from its post", () -> a.getTarget() == null, () -> a.getTarget());

        limits(t);
        rules(t);
    }

    static final List<Soldier> group = new ArrayList<>();
    static void circle(int n, double r, String main) { for (int i = 0; i < n; i++) { double w = i * Math.PI * 2 / n; group.add(soldier(at, Math.cos(w) * r, Math.sin(w) * r, "t:red", "bannerhost:militia", main, null)); } }

    static void limits(Script t) {
        t.section("target limits").run(() -> { at = nextSite(); group.clear(); m = dummy(at, 0, 0); circle(10, 5, "minecraft:iron_sword"); }).pause(60)
         .check("four of ten swordsmen fight one enemy", () -> Engagement.count(m, Engagement.Kind.MELEE) == 4, () -> Engagement.count(m, Engagement.Kind.MELEE) + " fighting")
         .run(() -> { var second = dummy(at, 8, 0); d = null; row2 = second; }).pause(40)
         .check("the others take the next one", () -> Engagement.count(row2, Engagement.Kind.MELEE) == 4 && Engagement.count(m, Engagement.Kind.MELEE) == 4, () -> Engagement.count(m, Engagement.Kind.MELEE) + " and " + Engagement.count(row2, Engagement.Kind.MELEE))
         .run(() -> { at = nextSite(); group.clear(); m = dummy(at, 0, 0); circle(12, 6, "bannerhost:iron_pike"); }).pause(80)
         .check("pikes reach past each other, so eight fit", () -> Engagement.count(m, Engagement.Kind.MELEE) == 8, () -> Engagement.count(m, Engagement.Kind.MELEE) + " fighting")
         .run(() -> { at = nextSite(); group.clear(); for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) for (int z : new int[]{-2, -1, 0, 1, 2}) if (x != 0) level.setBlockAndUpdate(at.offset(x, y, z), Blocks.STONE.defaultBlockState()); m = dummy(at, 0, 0); })
         .check("a corridor has room for fewer", () -> Engagement.capacity(m, Engagement.Kind.MELEE) < 2.01, () -> "capacity " + Engagement.capacity(m, Engagement.Kind.MELEE))
         .run(() -> { at = nextSite(); group.clear(); m = dummy(at, 0, 0); circle(12, 9, "minecraft:bow"); }).pause(60)
         .check("archers are counted on their own", () -> Engagement.count(m, Engagement.Kind.RANGED) == 8 && Engagement.count(m, Engagement.Kind.MELEE) == 0, () -> Engagement.count(m, Engagement.Kind.RANGED) + " archers")
         .run(() -> { var g = EntityType.RAVAGER.create(level); g.moveTo(at.getX() + 60, at.getY(), at.getZ()); g.setNoAi(true); level.addFreshEntity(g); row2 = g; })
         .check("a big enemy offers more places", () -> Engagement.capacity(row2, Engagement.Kind.MELEE) > 4, () -> "ravager " + Engagement.capacity(row2, Engagement.Kind.MELEE));
    }
    static Monster row2;
    static double base;
    static LivingEntity witness;

    static void rules(Script t) {
        t.section("combat settings").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null); a.setNoAi(true); m = dummy(at, 0, 2); ServerTests.tweak(Config.BOSS_DAMAGE, 0.5); m.hurt(level.damageSources().mobAttack(a), 10); base = sum(hits(a, m));
              var w = EntityType.WARDEN.create(level); w.moveTo(at.getX() + 5, at.getY(), at.getZ()); w.setNoAi(true); level.addFreshEntity(w); w.hurt(level.damageSources().mobAttack(a), 10); row2 = w; ServerTests.tweak(Config.BOSS_DAMAGE, 1.0); })
         .check("boss damage is a setting and touches only bosses", () -> near(base, 10, 0.1) && near(sum(hits(a, row2)), 5, 0.1), () -> base + " and " + sum(hits(a, row2)))
         .run(() -> { HITS.clear(); var z = EntityType.IRON_GOLEM.create(level); z.moveTo(at.getX() - 5, at.getY(), at.getZ()); level.addFreshEntity(z); ServerTests.tweak(Config.BOSS_DAMAGE, 0.5); row2.invulnerableTime = 0; row2.hurt(level.damageSources().mobAttack(z), 10); ServerTests.tweak(Config.BOSS_DAMAGE, 1.0); })
         .check("others hit bosses as always", () -> near(sum(hits(null, row2)), 10, 0.1), () -> sum(hits(null, row2)));

        t.section("kill rewards").run(() -> { at = nextSite(); leave(p); p = enter("Heir", 3); a = soldier(at, 0, 0, "x", "bannerhost:militia", null, null); a.standing.faction = null; a.standing.owner = p.getUUID(); a.setNoAi(true); kill(); }).pause(3)
         .check("by default the owner gets no experience and no orbs drop", () -> p.totalExperience == 0 && level.getEntitiesOfClass(ExperienceOrb.class, new AABB(at).inflate(20)).isEmpty(), () -> p.totalExperience)
         .pause(40).run(() -> ServerTests.tweak(Config.OWNER_EXPERIENCE, true)).pause(60).run(() -> { base = Config.OWNER_EXPERIENCE.get() ? 1 : 0; kill(); ServerTests.tweak(Config.OWNER_EXPERIENCE, false); }).check("unless the pack allows it", () -> p.totalExperience > 0, () -> p.totalExperience + " experience, setting was " + base);

        t.section("foreign bonuses").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null);
              a.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(UUID.randomUUID(), "dungeon_difficulty:dungeon", 5, AttributeModifier.Operation.MULTIPLY_BASE));
              a.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(UUID.randomUUID(), "othermod:blessing", 4, AttributeModifier.Operation.ADDITION)); }).pause(110)
         .check("difficulty bonuses are refused, others stay", () -> a.getMaxHealth() == 24, () -> a.getMaxHealth());

        if (net.minecraftforge.fml.ModList.get().isLoaded("dungeon_difficulty")) t.section("real Dungeon Difficulty").run(() -> {
                var nether = server.getLevel(net.minecraft.world.level.Level.NETHER); nether.setChunkForced(0, 0, true); nether.getChunk(0, 0);
                for (int x = 5; x < 12; x++) for (int z = 5; z < 12; z++) { nether.setBlockAndUpdate(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState()); for (int y = 100; y < 104; y++) nether.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState()); }
                a = Bannerhost.SOLDIER.get().create(nether); a.moveTo(8.5, 100, 8.5); a.setIntendedClass(MILITIA); a.standing.faction = "t:red"; nether.addFreshEntity(a);
                witness = EntityType.IRON_GOLEM.create(nether); witness.moveTo(6.5, 100, 6.5); nether.addFreshEntity(witness); }).pause(120)
         .check("other creatures are scaled in the nether, the soldier is not", () -> witness.getMaxHealth() > 100 && a.getMaxHealth() == 20, () -> "golem " + witness.getMaxHealth() + ", soldier " + a.getMaxHealth())
         .run(() -> { a.discard(); witness.discard(); });

        t.section("roster").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:diamond_sword", null); }).pause(3)
         .run(() -> { var tag = a.saveWithoutId(new CompoundTag()); b = Bannerhost.SOLDIER.get().create(level); b.load(tag); b.setUUID(UUID.randomUUID()); gen = host().held().size(); level.addFreshEntity(b); }).pause(3)
         .check("a second copy of a soldier is set aside, not active and not lost", () -> b.isRemoved() && !a.isRemoved() && host().held().size() == gen + 1, () -> host().held().size() - gen + " held")
         .run(() -> { Allegiance.setDiplomacy("a:x", "b:y", Stance.ENEMY); var saved = Allegiance.save(); Allegiance.clear(); Allegiance.load(saved); })
         .check("diplomacy can be saved and read", () -> Allegiance.save().getList("Diplomacy", 10).size() == 1, () -> Allegiance.save())
         .run(() -> { leave(p); p = null; });
    }
    static void kill() { var z = EntityType.ZOMBIE.create(level); z.moveTo(at.getX(), at.getY(), at.getZ() + 2); level.addFreshEntity(z); z.hurt(level.damageSources().mobAttack(a), 500); }

    // ---- crash matrix: the process dies with only some of the files written ----

    static final UUID VETERAN = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static String part() { return System.getProperty("bannerhost.crash", "none"); }

    static void crashWrite(Script t) {
        t.section("crash, saved: " + part()).run(() -> { at = nextSite(); p = enter("Gambler", 3); p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 20)); p.getInventory().add(new ItemStack(Items.IRON_INGOT, 3)); p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 8)); p.getInventory().add(banner(2));
              a = soldier(at, 6, 0, "x", "bannerhost:militia", null, null); a.soldierId = VETERAN; a.standing.faction = null; a.standing.owner = p.getUUID(); a.experience = 100; a.guardHere(); }).pause(5)
         .run(() -> { server.saveEverything(false, true, true); }).pause(40)
         .run(() -> { // everything is on disk. Now two purchases and a promotion...
             int slot = p.getInventory().findSlotMatchingItem(banner(1)); var b = p.getInventory().getItem(slot); p.getInventory().setItem(slot, ItemStack.EMPTY); useOn(p, b, at.below());
             t.report(Market.accept(p, a, Market.Kind.LOADOUT, Bannerhost.id("sword_and_shield")) == null, "loadout bought", "");
             t.report(Market.accept(p, a, Market.Kind.PROMOTE, Bannerhost.id("militia_to_man_at_arms")) == null, "promoted", "gold " + money(p));
         }).pause(3).run(() -> { // ...and only a part of it is written before the crash
             if (part().equals("player") || part().equals("all")) server.getPlayerList().saveAll();
             if (part().equals("world") || part().equals("all")) for (var l : server.getAllLevels()) l.save(null, true, false);
         }).pause(20);
    }

    static void crashRead(Script t) {
        boolean paid = part().equals("player") || part().equals("all");
        t.section("after the crash, saved: " + part()).run(() -> { at = new BlockPos(200, -60, 0); p = join("Gambler", at.offset(3, 0, 0)); }).pause(160)
         .check("gold matches what was saved", () -> money(p) == (paid ? 20 - 2 - 1 - 3 : 20), () -> money(p))
         .check(paid ? "the paid recruit exists exactly once" : "the unpaid recruit does not exist", () -> recruits() == (paid ? 1 : 0), () -> recruits())
         .check(paid ? "the paid promotion holds" : "the unpaid promotion is undone", () -> veteran().intendedClass().equals(paid ? MAA : MILITIA) && veteran().experience == (paid ? 0 : 100), () -> veteran().intendedClass() + ", experience " + veteran().experience)
         .check(paid ? "the paid sword is there once" : "the unpaid sword is gone", () -> swords() == (paid ? 1 : 0), () -> swords())
         .check("the journal is empty again", () -> host().openPurchases() == 0, () -> host().openPurchases());
    }
    static Soldier veteran() { return host().live(VETERAN); }
    static long recruits() { int n = 0; for (var e : level.getAllEntities()) if (e instanceof Soldier s && !s.soldierId.equals(VETERAN)) n++; return n; }
    static long swords() { int n = 0; for (var e : level.getAllEntities()) if (e instanceof Soldier s) { if (s.getMainHandItem().is(Items.IRON_SWORD)) n++; n += s.pack.countItem(Items.IRON_SWORD); } return n; }
}
