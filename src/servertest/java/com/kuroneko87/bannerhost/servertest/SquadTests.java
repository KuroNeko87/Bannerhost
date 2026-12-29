// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.menu.CommandMenu;
import com.kuroneko87.bannerhost.military.Formation;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;
import static com.kuroneko87.bannerhost.servertest.PhaseOneTests.*;

/** Squads, selection, formations, holding the line and the order to attack. */
final class SquadTests {
    static final List<Soldier> first = new ArrayList<>(), second = new ArrayList<>(); static double worst; static LivingEntity foe; static Vec3 before; static BlockPos goal;

    static Soldier of(net.minecraft.server.level.ServerPlayer owner, double dx, double dz) { p = owner; return PhaseOneTests.mine(dx, dz, Order.FREE); }
    static Soldier archer(double dx, double dz) { var s = mine(dx, dz, Order.FREE); s.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:bow")); s.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY); return s; }
    static void look(float yaw) { p.setYRot(yaw); p.setYHeadRot(yaw); p.setXRot(0); }
    static double off(Soldier s) { return s.slot() == null ? 99 : Math.hypot(s.getX() - s.slot().x, s.getZ() - s.slot().z); }
    static double off(List<Soldier> all) { return all.stream().filter(LivingEntity::isAlive).mapToDouble(SquadTests::off).max().orElse(0); }
    static String offs(List<Soldier> all) { return all.stream().map(s -> Math.round(off(s) * 10) / 10.0).toList().toString(); }
    static boolean lined(List<Soldier> all) { return off(all) < 0.7; }
    /** How far behind the first row, seen in the direction the player last walked or looked. */
    static double behind(Soldier s, Vec3 front) { return -s.position().subtract(at.getCenter()).dot(front); }
    static Squad squad(int n) { return host().squad(p.getUUID(), n); }
    static void step(double dx, double dz) { p.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, p.getYRot(), 0); level.getChunkSource().move(p); }

    static void add(Script t) {
        t.section("formations").check("every shape has one place for each, and none too close", () -> bad() == null, SquadTests::bad);

        t.section("squads").run(() -> { at = nextSite(); leave(p); p = enter("Captain", 0); go(level, at); look(0); first.clear(); second.clear();
              p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn"));
              for (int i = 0; i < 8; i++) first.add(mine(i % 4 - 2, -3 - i / 4, Order.FREE)); first.add(archer(3, -3)); first.add(archer(-3, -3)); }).pause(5)
         .check("everyone in earshot joins squad 1", () -> Command.assign(p, 1) == 10 && Command.strength(p, 1)[0] == 10, () -> Command.strength(p, 1)[0])
         .until(300, () -> lined(first)).check("they line up behind their captain", () -> lined(first) && first.stream().allMatch(s -> s.order.kind() == Order.Kind.FOLLOW), () -> offs(first))
         .check("archers stand behind the fighters", () -> min(first.subList(8, 10)) > max(first.subList(0, 8)), () -> min(first.subList(8, 10)) + " behind " + max(first.subList(0, 8)))
         .pause(30).check("they look ahead", () -> first.stream().allMatch(s -> Math.abs(net.minecraft.util.Mth.wrapDegrees(s.getYHeadRot())) < 20), () -> first.stream().map(s -> Math.round(net.minecraft.util.Mth.wrapDegrees(s.getYHeadRot()))).toList())
         .run(() -> worst = 0);
        for (int i = 0; i < 160; i++) { int k = i; t.run(() -> { step(k < 80 ? 0 : 0.2, k < 80 ? 0.2 : 0); if (k > 60 && k < 80 || k > 140) worst = Math.max(worst, off(first)); }).pause(1); }
        t.check("they keep their places on the march", () -> worst < 4, () -> "at most " + Math.round(worst * 10) / 10.0 + " blocks from the place")
         .until(200, () -> lined(first)).check("and are in line again after a turn", () -> lined(first) && first.stream().allMatch(s -> s.getX() < p.getX() - 1.5), () -> offs(first))

         .run(() -> { for (int i = 0; i < 4; i++) second.add(mine(12 + i, 8, Order.FREE)); }).pause(5).check("the next ones join squad 2, nobody changes over", () -> Command.assign(p, 2) == 4 && Command.strength(p, 1)[0] == 10, () -> Command.strength(p, 2)[0])
         .until(300, () -> lined(first) && lined(second)).check("two squads march one after the other", () -> lined(first) && lined(second) && second.stream().allMatch(s -> first.stream().allMatch(o -> o.distanceTo(s) > 1.2 && o.getX() > s.getX())), () -> offs(first) + " " + offs(second))

         .run(() -> { Command.select(p, 2); look(90); before = first.get(0).position(); goal = BlockPos.containing(p.position()).offset(0, 0, 12); }).check("only the selected squad obeys", () -> Command.go(p, goal) == 4 && first.stream().allMatch(s -> s.order.kind() == Order.Kind.FOLLOW) && second.stream().allMatch(s -> s.order.kind() == Order.Kind.GUARD), () -> second.get(0).order)
         .until(300, () -> lined(second)).check("it lines up there, facing where the captain looked", () -> lined(second) && second.stream().allMatch(s -> Math.abs(s.getX() - goal.getX() - 0.5) < 0.8 && Math.abs(s.getZ() - goal.getZ() - 0.5) < 4), () -> offs(second))
         .run(() -> { Command.selectNone(p); Command.pick(p, first.get(0)); }).check("a soldier picked by hand obeys alone", () -> Command.guard(p) == 1 && first.get(0).order.kind() == Order.Kind.GUARD && first.get(1).order.kind() == Order.Kind.FOLLOW, () -> first.get(0).order)
         .pause(20).check("the others close the gap", () -> first.get(0).slot() == null && first.stream().skip(1).allMatch(s -> s.slot() != null), () -> offs(first))
         .run(() -> { Command.selectNone(p); Command.follow(p); }).until(300, () -> lined(first)).check("and he comes back with the next order", () -> lined(first), () -> offs(first))
         .run(() -> { first.get(9).kill(); Command.select(p, 1); });
        for (var f : List.of(Formation.WEDGE, Formation.SQUARE, Formation.COLUMN, Formation.LOOSE, Formation.LINE))
            t.run(() -> Command.formation(p, f)).pause(6).until(300, () -> lined(first.subList(0, 9))).check("they form a " + f.name().toLowerCase(Locale.ROOT), () -> squad(1).formation == f && lined(first.subList(0, 9)), () -> offs(first.subList(0, 9)));
        t.run(() -> { Command.formation(p, Formation.NONE); }).pause(10).check("or none at all", () -> first.stream().limit(9).allMatch(s -> s.slot() == null), () -> offs(first)).run(() -> { Command.formation(p, Formation.LINE); Command.selectNone(p); });

        t.section("squad screen").run(() -> { Command.selectNone(p); CommandMenu.open(p); })
         .check("opens with the horn in hand", () -> p.containerMenu instanceof CommandMenu, () -> p.containerMenu)
         .check("shows both squads", () -> { var m = (CommandMenu) p.containerMenu; return m.of(1, CommandMenu.COUNT) == 9 && m.of(2, CommandMenu.COUNT) == 4 && m.of(3, CommandMenu.COUNT) == 0 && m.of(1, CommandMenu.HEALTH) == 100 && m.of(1, CommandMenu.FORM) == Formation.LINE.ordinal(); }, () -> ((CommandMenu) p.containerMenu).of(1, CommandMenu.COUNT))
         .check("its buttons select, form and give orders", () -> { var m = p.containerMenu; return m.clickMenuButton(p, 2) && Command.selected(p, 2) && m.clickMenuButton(p, CommandMenu.FORMATION + Formation.WEDGE.ordinal()) && squad(2).formation == Formation.WEDGE && squad(1).formation == Formation.LINE && m.clickMenuButton(p, CommandMenu.HOLD) && squad(2).hold && !squad(1).hold; }, () -> squad(2).formation)
         .check("numbers it does not know do nothing", () -> !p.containerMenu.clickMenuButton(p, 9) && !p.containerMenu.clickMenuButton(p, 26) && !p.containerMenu.clickMenuButton(p, -1) && !p.containerMenu.clickMenuButton(p, 1000), () -> "")
         .run(() -> { p.closeContainer(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); CommandMenu.open(p); }).check("not without the horn", () -> !(p.containerMenu instanceof CommandMenu), () -> p.containerMenu)
         .check("a squad survives saving", () -> { try { var s = Squad.class.getDeclaredMethod("save"); var l = Squad.class.getDeclaredMethod("load", net.minecraft.nbt.CompoundTag.class); s.setAccessible(true); l.setAccessible(true); var q = (Squad) l.invoke(null, s.invoke(squad(2))); return q.number == 2 && q.hold && q.formation == Formation.WEDGE && q.order.equals(squad(2).order) && q.owner.equals(p.getUUID()); } catch (ReflectiveOperationException e) { return false; } }, () -> squad(2).order)
         .run(() -> { leave(p); }).pause(10).check("when the captain leaves the squad stands guard in formation", () -> first.stream().limit(9).allMatch(s -> s.order.kind() == Order.Kind.GUARD && s.order.equals(squad(1).order) && s.slot() != null), () -> first.get(0).order)
         .until(200, () -> lined(first.subList(0, 9))).check("all of it", () -> lined(first.subList(0, 9)), () -> offs(first.subList(0, 9)));

        t.section("horn calls").run(() -> { at = nextSite(); p = enter("Herald", 0); go(level, at); look(0); mine(0, -3, Order.FREE); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn")); });
        for (var c : com.kuroneko87.bannerhost.item.HornCall.values()) t.pause(12).run(() -> { p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn")); p.getCooldowns().removeCooldown(item("bannerhost:command_horn").getItem()); sent(); switch (c) {
                case FOLLOW -> com.kuroneko87.bannerhost.item.CommandHornItem.sound(p, "follow", x -> 1); case HOLD -> com.kuroneko87.bannerhost.item.CommandHornItem.sound(p, "guard", x -> 1); case CHARGE -> com.kuroneko87.bannerhost.item.CommandHornItem.sound(p, "attack", x -> 1);
                case GO -> com.kuroneko87.bannerhost.item.CommandHornItem.goTo(p, at); case RETREAT -> com.kuroneko87.bannerhost.item.CommandHornItem.sound(p, "retreat", x -> 1); case REGROUP -> com.kuroneko87.bannerhost.item.CommandHornItem.sound(p, "regroup", x -> 1);
                case VICTORY -> com.kuroneko87.bannerhost.item.HornCall.VICTORY.sound(p); case RALLY -> useOn(p, item("bannerhost:muster_banner"), at.below()); } heard = sent(); })
            .check(c.name().toLowerCase(Locale.ROOT) + " has its own call", () -> calls().equals(List.of(c.sound.getId().toString())), SquadTests::calls);
        t.run(() -> { for (int i = 0; i < 11; i++) mine(i % 4 - 2, -4 - i / 4, Order.FREE); }).pause(12).run(() -> { p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn")); p.getCooldowns().removeCooldown(item("bannerhost:command_horn").getItem()); sent(); com.kuroneko87.bannerhost.item.CommandHornItem.sound(p, "follow", Command::follow); heard = sent(); })
         .check("twelve soldiers obey one call", () -> horns().size() == 1 && army(p).stream().filter(s -> s.order.kind() == Order.Kind.FOLLOW).count() == 12, () -> horns().size() + " calls")
         .run(() -> { army(p).forEach(Entity::discard); }).pause(12).run(() -> { p.getCooldowns().removeCooldown(item("bannerhost:command_horn").getItem()); sent(); com.kuroneko87.bannerhost.item.CommandHornItem.sound(p, "follow", Command::follow); heard = sent(); }).check("no call when nobody obeys", () -> horns().isEmpty(), () -> horns().size())
         .run(() -> { ServerTests.tweak(com.kuroneko87.bannerhost.Config.HORN_AUDIBLE, 20); q = join("Listener", at.offset(30, 0, 0)); var far = channel; sent(); com.kuroneko87.bannerhost.item.HornCall.RALLY.sound(p); heard = sent(); }).check("out of hearing distance there is no call", () -> horns().isEmpty(), () -> horns().size())
         .run(() -> { ServerTests.tweak(com.kuroneko87.bannerhost.Config.HORN_AUDIBLE, 40); sent(); com.kuroneko87.bannerhost.item.HornCall.RALLY.sound(p); heard = sent(); }).check("within it there is one, with the distance that is set", () -> horns().size() == 1 && horns().get(0).distance() == 40, () -> horns())
         .run(() -> { ServerTests.tweak(com.kuroneko87.bannerhost.Config.HORN_AUDIBLE, 64); leave(q); });
        t.run(() -> leave(p));

        t.section("holding the line").run(() -> { at = nextSite(); p = enter("Marshal", 0); go(level, at); look(0); first.clear(); for (int i = 0; i < 5; i++) first.add(mine(i - 2, -3, Order.FREE)); first.add(archer(0, -5)); }).pause(5)
         .run(() -> { Command.assign(p, 1); Command.hold(p, true); Command.go(p, at); }).until(200, () -> lined(first)).run(() -> { step(20, -10); foe = big(0, 10); }).pause(100)
         .check("swords stay in line while an enemy stands at a distance", () -> lined(first.subList(0, 5)) && first.subList(0, 5).stream().allMatch(s -> s.getTarget() == null), () -> offs(first))
         .check("the archer shoots from his place", () -> first.get(5).getTarget() == foe && off(first.get(5)) < 1.5, () -> first.get(5).getTarget() + " " + off(first.get(5)))
         .run(() -> { foe.discard(); foe = big(0, 3); foe.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 3.5); }).pause(100)
         .check("they fight what comes close, and take no more than a step or two", () -> first.subList(0, 5).stream().anyMatch(s -> s.getTarget() == foe && !hits(s, foe).isEmpty()) && first.subList(0, 5).stream().allMatch(s -> off(s) < 3), () -> offs(first) + " " + first.stream().filter(s -> s.getTarget() == foe).count())
         .run(() -> { foe.discard(); foe = big(0, 10); Command.hold(p, false); Command.select(p, 1); step(-20, 10); Command.hold(p, false); }).pause(120)
         .check("told to engage they go for it", () -> first.subList(0, 5).stream().anyMatch(s -> !hits(s, foe).isEmpty()), () -> offs(first))
         .run(() -> foe.discard()).until(300, () -> lined(first)).check("and return to their places", () -> lined(first), () -> offs(first));

        t.section("order to attack").run(() -> { Command.hold(p, true); foe = EntityType.ENDERMAN.create(level); foe.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 14.5, 0, 0); foe.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0); foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30); foe.setHealth(30); level.addFreshEntity(foe); }).pause(60)
         .check("a calm enderman is left alone", () -> first.stream().allMatch(s -> s.getTarget() == null), () -> first.stream().map(Soldier::getTarget).toList())
         .check("until the order comes", () -> Command.attack(p, foe) == 6, () -> "").pause(100)
         .check("then even a squad that holds the line attacks it", () -> !foe.isAlive() || first.stream().anyMatch(s -> !hits(s, foe).isEmpty()), () -> foe.getHealth())
         .run(() -> foe.discard()).until(300, () -> lined(first)).check("and returns when it is over", () -> lined(first) && first.stream().allMatch(s -> s.focus() == null), () -> offs(first))
         .run(() -> { foe = EntityType.VILLAGER.create(level); foe.moveTo(at.getX() + 5.5, at.getY(), at.getZ() + 5.5, 0, 0); level.addFreshEntity(foe); }).check("nobody attacks a villager", () -> Command.attack(p, foe) == 0 && first.stream().allMatch(s -> s.focus() == null), () -> "").run(() -> foe.discard());

        t.section("retreat and regroup").run(() -> { host().rally(p.getUUID(), null); Command.selectNone(p); Command.hold(p, false); go(level, at.offset(0, 0, -4)); look(0); Command.go(p, at); }).until(200, () -> lined(first))
         .run(() -> foe = big(0, 14)).until(300, () -> first.subList(0, 5).stream().filter(s -> !hits(s, foe).isEmpty()).count() >= 3)
         .check("they are away fighting", () -> first.subList(0, 5).stream().filter(s -> s.getTarget() == foe).count() >= 3 && off(first.subList(0, 5)) > 5, () -> offs(first))
         .run(() -> { first.get(1).command(Order.guard(level.dimension().location().toString(), at.offset(6, 0, 0))); }).check("all of them hear the call to regroup", () -> Command.regroup(p) == 6 && first.stream().allMatch(s -> s.breakingOff() && s.getTarget() == null && s.order.equals(squad(1).order)), () -> first.stream().map(s -> s.breakingOff() + " " + s.getTarget()).toList())
         .run(() -> foe.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 40)).until(200, () -> lined(first)).check("each returns to his place, also one who had been sent away", () -> lined(first), () -> offs(first))
         .check("and the squad has the order it had", () -> squad(1).order.kind() == Order.Kind.GUARD && squad(1).order.pos().equals(at) && first.stream().noneMatch(Soldier::breakingOff), () -> squad(1).order)

         .run(() -> foe.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 14)).until(300, () -> first.subList(0, 5).stream().filter(s -> s.getTarget() == foe && s.distanceTo(foe) < 5).count() >= 3)
         .run(() -> { go(level, at.offset(0, 0, 2)); goal = at.offset(-20, 0, -14); host().rally(p.getUUID(), Order.guard(level.dimension().location().toString(), goal)); worst = 0; look(0); }).check("a retreat goes to the rally point", () -> Command.toRally(p) && Command.retreat(p) == 6 && squad(1).order.pos().equals(goal), () -> squad(1).order);
        for (int i = 0; i < 40; i++) t.run(() -> { if (first.stream().limit(5).anyMatch(s -> s.getTarget() != null)) worst++; first.get(0).hurt(level.damageSources().mobAttack(foe), 0.01F); }).pause(1);
        t.check("nobody turns round on the way, not even when hit", () -> worst == 0 && first.get(0).distanceTo(foe) > 8, () -> worst + " times, " + first.get(0).distanceTo(foe))
         .until(400, () -> lined(first)).check("they line up there", () -> lined(first) && first.stream().allMatch(s -> s.distanceToSqr(goal.getCenter()) < 64), () -> offs(first))
         .check("with their faces to the enemy", () -> { double x = foe.getX() - goal.getX(), z = foe.getZ() - goal.getZ(); var f = Vec3.directionFromRotation(0, squad(1).facing); return (f.x * x + f.z * z) / Math.hypot(x, z) > 0.9; }, () -> squad(1).facing)
         .run(() -> foe.setPos(goal.getX() + 0.5, goal.getY(), goal.getZ() + 6)).pause(80).check("and fight again whoever follows them", () -> first.stream().anyMatch(s -> s.getTarget() == foe), () -> first.stream().map(Soldier::getTarget).toList())
         .run(() -> { foe.discard(); go(level, at.offset(30, 0, 30)); go(level, at.offset(30, 0, 36)); }).check("a rally point out of reach does not count", () -> !Command.toRally(p), () -> "")
         .run(() -> { go(level, goal.offset(0, 0, -10)); host().rally(p.getUUID(), null); }).check("without one they fall back to the player", () -> !Command.toRally(p) && Command.retreat(p) == 6 && squad(1).order.pos().equals(p.blockPosition()), () -> squad(1).order)
         .until(300, () -> lined(first)).check("and get there", () -> lined(first), () -> offs(first));

        t.section("cornered").run(() -> { var s = first.get(2); s.command(Order.FREE); s.moveTo(at.getX() + 10.5, at.getY(), at.getZ() + 0.5, 0, 0); for (var o : BlockPos.betweenClosed(at.offset(8, 0, -2), at.offset(12, 2, 2))) if (Math.abs(o.getX() - at.getX() - 10) == 2 || Math.abs(o.getZ() - at.getZ()) == 2) level.setBlock(o, Blocks.STONE.defaultBlockState(), 2);
              foe = big(10, 1); foe.setPos(at.getX() + 11.5, at.getY(), at.getZ() + 1.5); s.command(Order.guard(level.dimension().location().toString(), at.offset(-10, 0, 0))); s.breakOff(); });
        for (int i = 0; i < 100; i++) t.run(() -> { if (first.get(2).breakingOff()) first.get(2).hurt(level.damageSources().mobAttack(foe), 0.01F); }).pause(1);
        t.check("whoever cannot get away defends himself", () -> !first.get(2).breakingOff() && first.get(2).getTarget() == foe, () -> first.get(2).breakingOff() + " " + first.get(2).getTarget() + " " + first.get(2).blockPosition().subtract(at).toShortString())
         .run(() -> { foe.discard(); for (var o : BlockPos.betweenClosed(at.offset(8, 0, -2), at.offset(12, 2, 2))) level.setBlock(o, Blocks.AIR.defaultBlockState(), 2); go(level, at); look(0); Command.regroup(p); first.get(2).command(squad(1).order); });

        t.section("narrow ways").run(() -> { Command.hold(p, false); go(level, at.offset(0, 0, 4)); look(0); Command.follow(p);
              for (int z = 12; z <= 34; z++) for (int y = 0; y < 3; y++) { level.setBlock(at.offset(-2, y, z), Blocks.STONE.defaultBlockState(), 2); level.setBlock(at.offset(2, y, z), Blocks.STONE.defaultBlockState(), 2); } }).until(200, () -> lined(first));
        for (int i = 0; i < 125; i++) t.run(() -> step(0, 0.2)).pause(1);
        t.until(200, () -> lined(first)).check("in a passage the line becomes a column", () -> lined(first) && first.stream().allMatch(s -> Math.abs(s.getX() - at.getX() - 0.5) < 1.6 && s.getZ() > at.getZ() + 12), () -> offs(first) + " " + first.stream().map(s -> s.blockPosition().subtract(at).toShortString()).toList());
        for (int i = 0; i < 90; i++) t.run(() -> step(0, 0.2)).pause(1);
        t.pause(100).until(200, () -> lined(first)).check("and a line again behind it", () -> lined(first) && first.stream().limit(5).mapToDouble(Entity::getX).max().orElse(0) - first.stream().limit(5).mapToDouble(Entity::getX).min().orElse(0) > 5, () -> offs(first) + " " + first.stream().map(s -> s.blockPosition().subtract(at).toShortString()).toList());

        t.section("squad and dimensions").run(() -> { floor(6, false); go(nether, there); }).until(300, () -> in(nether).size() == 6 && in(nether).stream().allMatch(s -> off(s) < 0.7)).check("a squad comes along and lines up on the other side", () -> in(nether).size() == 6 && in(nether).stream().allMatch(s -> off(s) < 0.7), () -> offs(in(nether)))
         .run(() -> { in(nether).forEach(Entity::discard); go(level, at); leave(p); });
    }

    static double min(List<Soldier> all) { return all.stream().mapToDouble(s -> p.getZ() - s.getZ()).min().orElse(0); }
    static double max(List<Soldier> all) { return all.stream().mapToDouble(s -> p.getZ() - s.getZ()).max().orElse(0); }

    static net.minecraft.server.level.ServerPlayer q;
    static List<Object> heard = List.of();
static List<com.kuroneko87.bannerhost.net.Net.Horn> horns() { return heard.stream().filter(x -> x instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket c && c.payload() instanceof com.kuroneko87.bannerhost.net.Net.Horn).map(x -> (com.kuroneko87.bannerhost.net.Net.Horn) ((net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket) x).payload()).toList(); }
    static List<String> calls() { return horns().stream().map(h -> h.call().sound.getId().toString()).toList(); }

    static String bad() {
        for (var f : Formation.values()) if (f != Formation.NONE) for (int a = 0; a <= 40; a++) for (int b = 0; b <= 20; b++) {
            var s = f.spots(a, b);
            if (s.size() != a + b) return f + " " + a + "+" + b + " gives " + s.size();
            for (int i = 0; i < s.size(); i++) for (int j = 0; j < i; j++) if (Math.hypot(s.get(i).right() - s.get(j).right(), s.get(i).back() - s.get(j).back()) < 1.4) return f + " " + a + "+" + b + ": " + s.get(i) + " and " + s.get(j);
        }
        return null;
    }
}
