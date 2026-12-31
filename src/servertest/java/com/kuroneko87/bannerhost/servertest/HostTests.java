// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.board.*;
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
    static ItemStack boards(int n) { return new ItemStack(Bannerhost.BOARD_ITEM.get(), n); }
    /** A board as a player places it: he looks north, so its front looks south towards him. */
    static RecruitmentBoard board(ServerPlayer x, BlockPos where, String tag) { return board(x, where, tag, 180); }
    static RecruitmentBoard board(ServerPlayer x, BlockPos where, String tag, float look) {
        var s = boards(1); if (tag != null) try { { var all = net.minecraft.nbt.TagParser.parseTag(tag); var t = all.getCompound("BlockEntityTag");
            if (all.contains("BlockStateTag")) s.set(net.minecraft.core.component.DataComponents.BLOCK_STATE, new net.minecraft.world.item.component.BlockItemStateProperties(Map.of("found", all.getCompound("BlockStateTag").getString("found"))));
            if (all.contains("BlockEntityTag")) { t.putString("id", "bannerhost:recruitment_board"); s.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA, net.minecraft.world.item.component.CustomData.of(t)); } } } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { throw new IllegalStateException(e); }
        x.setYRot(look); useOn(x, s, where.below()); x.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return level.getBlockEntity(where) instanceof RecruitmentBoard b ? b : null;
    }
    static RecruitmentBoard.Candidate first(RecruitmentBoard b, String recruitment) { return b.candidates().stream().filter(c -> c.recruitment().getPath().equals(recruitment)).findFirst().orElse(null); }
    /** Puts a certain kind of person on the board. */
    static UUID want(RecruitmentBoard b, String recruitment) {
        b.candidates(); var t = b.saveWithoutMetadata(level.registryAccess()); var c = t.getList("Candidates", 10).getCompound(0); c.putString("Recruitment", "bannerhost:" + recruitment); b.loadWithComponents(t, level.registryAccess());
        return b.candidates().get(0).id();
    }
    static void rewind(RecruitmentBoard b, long ticks) { var t = b.saveWithoutMetadata(level.registryAccess()); t.putLong("Since", t.getLong("Since") - ticks); b.loadWithComponents(t, level.registryAccess()); }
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
    static RecruitmentBoard board; static UUID who; static RecruitmentBoard.Candidate known; static net.minecraft.network.chat.Component refused; static String names;
    static int parts(BlockPos main) { int n = 0; for (var o : BlockPos.betweenClosed(main.offset(-1, 0, -1), main.offset(1, 1, 1))) if (level.getBlockState(o).is(Bannerhost.BOARD.get())) n++; return n; }
    static void click(ServerPlayer x, BlockPos on) { level.getBlockState(on).useWithoutItem(level, x, new BlockHitResult(Vec3.atCenterOf(on), Direction.SOUTH, on, false)); }
    static List<ItemEntity> dropped() { return level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(10), e -> e.getItem().is(Bannerhost.BOARD_ITEM.get())); }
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
            var coins = new Cost.Coins(12, Map.of(ResourceLocation.parse("gold_nugget"), 1, ResourceLocation.parse("gold_ingot"), 9, ResourceLocation.parse("gold_block"), 81));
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

        t.section("recruitment board").run(() -> { at = nextSite(); leave(p); p = enter("Recruiter", 0); p.getAbilities().invulnerable = true; p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 3.5, 180, 0); board = board(p, at, null); })
         .check("stands with all four parts, front to the player", () -> parts(at) == 4 && board != null && board.front() == Direction.SOUTH, () -> parts(at) + " parts")
         .check("lists four people with different names and faces", () -> { var c = board.candidates(); return c.size() == 4 && c.stream().map(RecruitmentBoard.Candidate::name).distinct().count() == 4 && c.stream().map(RecruitmentBoard.Candidate::look).distinct().count() == 4; }, () -> board.candidates().stream().map(c -> c.name() + "/" + c.look() + "/" + c.recruitment().getPath()).toList())
         .run(() -> { who = want(board, "recruit"); known = board.find(who); click(p, at.above()); })
         .check("a click on any part opens it", () -> p.containerMenu instanceof BoardMenu m && m.notices.size() == 4 && m.notices.get(0).reason() != null, () -> p.containerMenu.getClass().getSimpleName())
         .run(() -> press(p, 0)).check("without gold nobody comes", () -> army(p).isEmpty() && board.find(who) != null, () -> army(p).size())
         .pause(5).run(() -> { p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 1)); click(p, at); for (int i = 0; i < 5; i++) press(p, 0); })
         .check("a recruit costs 2 nuggets, however often the button is pressed", () -> army(p).size() == 1 && money(p) == 7 && board.find(who) == null && board.candidates().size() == 3, () -> army(p).size() + " soldiers, gold " + money(p) + ", notices " + board.candidates().size())
         .check("it is the person from the notice", () -> { a = army(p).get(0); return a.getName().getString().equals(known.name()) && a.look() == known.look() && a.intendedClass().getPath().equals("recruit") && a.getMainHandItem().isEmpty(); }, () -> a.getName().getString() + ", look " + a.look() + ", " + a.intendedClass())
         .check("who starts out of sight, 9 or more blocks away", () -> { double d = Math.sqrt(a.distanceToSqr(Vec3.atCenterOf(at))); return d > 9 && d < 21; }, () -> a.blockPosition().subtract(at).toShortString())
         .until(300, () -> a.distanceToSqr(Vec3.atCenterOf(at)) < 30 && a.getZ() > at.getZ()).check("and walks up to the board", () -> a.distanceToSqr(Vec3.atCenterOf(at)) < 30 && a.getZ() > at.getZ(), () -> a.blockPosition().subtract(at).toShortString())
         .check("is in the roster", () -> { var e = host().entry(a.soldierId); return e != null && e.state == RosterEntry.State.ACTIVE && host().owned(p.getUUID()) == 1; }, () -> host().owned(p.getUUID()))
         .run(() -> { int before = Config.MAX_SOLDIERS.get(); who = want(board, "recruit"); ServerTests.tweak(Config.MAX_SOLDIERS, 1); refused = Market.recruit(p, board, who); ServerTests.tweak(Config.MAX_SOLDIERS, before); })
         .check("the limit holds", () -> refused != null && army(p).size() == 1 && money(p) == 7, () -> army(p).size())
         .run(() -> { q = enter("Rival", 2); q.getInventory().add(new ItemStack(Items.GOLD_INGOT, 5)); click(p, at); click(q, at); q.containerMenu.clickMenuButton(q, 0); press(p, 0); })
         .check("two players cannot hire the same person", () -> army(q).size() == 1 && army(p).size() == 1 && money(p) == 7, () -> army(q).size() + " and " + army(p).size())
         .run(() -> { leave(q); p.closeContainer(); rewind(board, 1200 * 20); }).check("a new one arrives after the waiting time", () -> board.candidates().size() == 3, () -> board.candidates().size())
         .run(() -> { rewind(board, 1200 * 20 * 50); names = board.candidates().toString(); rewind(board, 1200 * 20 * 50); }).check("a full board changes with time, never beyond its places", () -> board.candidates().size() == 4 && !board.candidates().toString().equals(names), () -> board.candidates().size())
         .run(() -> { names = board.candidates().toString(); var saved = board.saveWithFullMetadata(level.registryAccess()); board = (RecruitmentBoard) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(at, level.getBlockState(at), saved, level.registryAccess()); board.setLevel(level); level.setBlockEntity(board); })
         .check("the notices survive saving", () -> board.candidates().toString().equals(names), () -> board.candidates().size());

        t.section("recruits with equipment").run(() -> { p.getInventory().clearContent(); p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 10)); who = want(board, "man_at_arms"); refused = Market.recruit(p, board, who); })
         .check("a man at arms brings sword and shield for 4 ingots", () -> { a = army(p).stream().filter(x -> x.intendedClass().equals(MAA)).findFirst().orElse(null); return refused == null && a != null && a.getMainHandItem().is(Items.IRON_SWORD) && a.getOffhandItem().is(Items.SHIELD) && money(p) == 54; }, () -> refused + ", gold " + money(p))
         .check("every recruitment and pool is readable", () -> JsonRegistry.POOLS.lastErrors.isEmpty() && JsonRegistry.RECRUITMENTS.lastErrors.isEmpty() && JsonRegistry.POOLS.values().keySet().containsAll(List.of(Bannerhost.id("common"), Bannerhost.id("spearmen"), Bannerhost.id("swordsmen"))) && JsonRegistry.POOLS.values().values().stream().allMatch(x -> x.entries().stream().allMatch(e -> JsonRegistry.RECRUITMENTS.values().containsKey(e.recruitment()))), () -> JsonRegistry.POOLS.lastErrors);

        t.section("special boards").run(() -> { at = nextSite(); leave(p); p = enter("Traveller", 0); p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 3.5, 180, 0); board = board(p, at, "{BlockStateTag:{found:\"true\"},BlockEntityTag:{Pool:\"bannerhost_tests:outpost\"}}"); })
         .check("a pool has its own people, places and pace, absent mods are skipped", () -> board.pool().getPath().equals("outpost") && board.candidates().size() == 2 && board.candidates().stream().allMatch(c -> c.recruitment().getPath().equals("spearman")) && board.minutesLeft() == 3, () -> board.pool() + " " + board.candidates() + " " + board.minutesLeft())
         .run(() -> level.destroyBlock(at.above(), true, p)).pause(2).check("a found board breaks as a whole and gives nothing", () -> parts(at) == 0 && total(p, Bannerhost.BOARD_ITEM.get()) == 0, () -> parts(at) + " parts, " + total(p, Bannerhost.BOARD_ITEM.get()) + " items")
         .run(() -> { board = board(p, at, null); names = board.candidates().toString(); p.gameMode.destroyBlock(at.offset(1, 1, 0)); }).pause(2)
         .check("a crafted one comes back once, whichever part is broken", () -> parts(at) == 0 && dropped().size() == 1 && dropped().get(0).getItem().getCount() == 1, () -> parts(at) + " parts, " + dropped().size() + " items")
         .run(() -> { var item = dropped().get(0).getItem().copy(); dropped().forEach(Entity::discard); useOn(p, item, at.below()); board = (RecruitmentBoard) level.getBlockEntity(at); })
         .check("with the same notices, so moving it brings no new people", () -> board != null && board.candidates().toString().equals(names), () -> board == null ? "no board" : board.candidates().size())
         .run(() -> { p.setGameMode(GameType.CREATIVE); p.gameMode.destroyBlock(at.offset(1, 0, 0)); p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent(); }).pause(2).check("in creative mode nothing drops", () -> parts(at) == 0 && dropped().isEmpty(), () -> parts(at) + " parts, " + dropped().size() + " items")
         .run(() -> { level.setBlockAndUpdate(at.offset(1, 1, 0), Blocks.STONE.defaultBlockState()); board = board(p, at, null); }).check("needs room for all of it", () -> board == null && parts(at) == 0, () -> parts(at))
         .check("the recipe takes its materials from tags", () -> { var x = level.getRecipeManager().byKey(Bannerhost.id("recruitment_board")).orElseThrow().value(); return x.getIngredients().stream().anyMatch(i -> i.test(new ItemStack(Items.GOLD_INGOT))) && x.getIngredients().stream().anyMatch(i -> i.test(new ItemStack(Items.BIRCH_PLANKS))); }, () -> "")
         .run(() -> { at = nextSite(); p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 2.5, 180, 0); for (int x = -3; x <= 4; x++) for (int z = -1; z <= 5; z++) for (int y = 0; y <= 3; y++) if (x == -3 || x == 4 || z == -1 || z == 5 || y == 3) level.setBlockAndUpdate(at.offset(x, y, z), Blocks.STONE.defaultBlockState());
              board = board(p, at, null); p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 5)); who = want(board, "recruit"); refused = Market.recruit(p, board, who); })
         .check("in a closed room the recruit starts inside it", () -> refused == null && army(p).size() == 1 && army(p).get(0).distanceToSqr(Vec3.atCenterOf(at)) < 30 && army(p).get(0).getZ() < at.getZ() + 5, () -> refused + " " + army(p).size())
         .run(() -> { for (int x = -2; x <= 3; x++) for (int z = 1; z <= 4; z++) level.setBlockAndUpdate(at.offset(x, 1, z), Blocks.STONE.defaultBlockState()); who = want(board, "recruit"); gen = money(p); refused = Market.recruit(p, board, who); })
         .check("no room, no charge", () -> refused != null && army(p).size() == 1 && money(p) == gen && board.find(who) != null, () -> army(p).size());

        t.section("rally point").run(() -> { at = nextSite(); leave(p); p = enter("Marshal", 0); p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 3.5, 180, 0); board = board(p, at, null);
              a = soldier(at, 6, 6, "x", "bannerhost:militia", null, null); b = soldier(at, 7, 6, "x", "bannerhost:militia", null, null); m = null; for (var s : List.of(a, b)) { s.standing.faction = null; s.standing.owner = p.getUUID(); s.guardHere(); } }).pause(2)
         .run(() -> { var i = new ItemStack(Bannerhost.MUSTER_BANNER.get()); useOn(p, i, at.offset(-20, -1, 10)); gen = i.getCount(); p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 2)); who = want(board, "recruit"); known = board.find(who); refused = Market.recruit(p, board, who); })
         .until(500, () -> army(p).size() == 3 && army(p).stream().allMatch(s -> s.distanceToSqr(Vec3.atCenterOf(at.offset(-20, 0, 10))) < 16))
         .check("soldiers and a new recruit gather at the banner, which is not used up", () -> gen == 1 && refused == null && army(p).size() == 3 && army(p).stream().allMatch(s -> s.distanceToSqr(Vec3.atCenterOf(at.offset(-20, 0, 10))) < 16), () -> army(p).stream().map(s -> s.blockPosition().subtract(at).toShortString()).toList())
         .run(() -> { host().rally(p.getUUID(), null); }).check("and it can be given up", () -> host().rally(p.getUUID()) == null, () -> "");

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
         .check("the roster records the death", () -> host().entry(a.soldierId).state == RosterEntry.State.DEAD, () -> host().entry(a.soldierId).state)
         .check("and forgets him after a day, but nobody who lives", () -> { long n = level.getGameTime(); var h = host(); long living = h.roster().stream().filter(RosterEntry::alive).count(); h.forget(n); h.forget(n + 23999); boolean kept = h.entry(a.soldierId) != null; h.forget(n + 24000); return kept && h.entry(a.soldierId) == null && h.roster().size() == living; }, () -> host().roster().size());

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
            var b = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), level.registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE); SoldierMenu.describe(a, List.of(), b); a.setIntendedClass(MILITIA);
            t.report(new SoldierMenu(1, p.getInventory(), b).className().equals(com.kuroneko87.bannerhost.military.SoldierClass.name(net.minecraft.resources.ResourceLocation.parse("bannerhost:spearman"))) && b.readableBytes() == 0, "the screen is told the class", ""); });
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
              a.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(net.minecraft.resources.ResourceLocation.parse("dungeon_difficulty:dungeon"), 5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
              a.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(net.minecraft.resources.ResourceLocation.parse("othermod:blessing"), 4, AttributeModifier.Operation.ADD_VALUE)); }).pause(110)
         .check("difficulty bonuses are refused, others stay", () -> a.getMaxHealth() == 24, () -> a.getMaxHealth());

        if (net.neoforged.fml.ModList.get().isLoaded("dungeon_difficulty")) t.section("real Dungeon Difficulty").run(() -> {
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
    /** In nuggets, wherever it is kept. */
    static long wealth() { return Money.installed() != null ? Money.installed().of(p) / 50 : money(p); }
    static String part() { return System.getProperty("bannerhost.crash", "none"); }

    static void crashWrite(Script t) {
        t.section("crash, saved: " + part()).run(() -> { at = nextSite(); p = enter("Gambler", 3); if (Money.installed() != null) Money.installed().set(p, 1000); else p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 20)); p.getInventory().add(new ItemStack(Items.IRON_INGOT, 3)); p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 8)); p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 3.5, 180, 0); board = board(p, at, null);
              a = soldier(at, 6, 0, "x", "bannerhost:militia", null, null); a.soldierId = VETERAN; a.standing.faction = null; a.standing.owner = p.getUUID(); a.experience = 100; a.guardHere(); }).pause(5)
         .run(() -> { server.saveEverything(false, true, true); }).pause(40)
         .run(() -> { // everything is on disk. Now two purchases and a promotion...
             t.report(Market.recruit(p, board, want(board, "recruit")) == null, "recruit hired", "");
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
         .check("gold matches what was saved", () -> wealth() == (paid ? 20 - 2 - 1 - 3 : 20), () -> wealth())
         .check(paid ? "the paid recruit exists exactly once" : "the unpaid recruit does not exist", () -> recruits() == (paid ? 1 : 0), () -> recruits())
         .check(paid ? "the paid promotion holds" : "the unpaid promotion is undone", () -> veteran().intendedClass().equals(paid ? MAA : MILITIA) && veteran().experience == (paid ? 0 : 100), () -> veteran().intendedClass() + ", experience " + veteran().experience)
         .check(paid ? "the paid sword is there once" : "the unpaid sword is gone", () -> swords() == (paid ? 1 : 0), () -> swords())
         .check("the journal is empty again", () -> host().openPurchases() == 0, () -> host().openPurchases());
    }
    static Soldier veteran() { return host().live(VETERAN); }
    static long recruits() { int n = 0; for (var e : level.getAllEntities()) if (e instanceof Soldier s && !s.soldierId.equals(VETERAN)) n++; return n; }
    static long swords() { int n = 0; for (var e : level.getAllEntities()) if (e instanceof Soldier s) { if (s.getMainHandItem().is(Items.IRON_SWORD)) n++; n += s.pack.countItem(Items.IRON_SWORD); } return n; }
}
