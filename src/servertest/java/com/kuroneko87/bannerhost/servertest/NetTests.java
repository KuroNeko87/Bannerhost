// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.menu.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/**
 * A dedicated server and two real games that have joined it over the network. The server tells each game through a file
 * what its player does, the way a hand would: look, use, click, type a command. Keys are pressed from outside, by the
 * script that starts all three. Folder: -Dbannerhost.net
 */
final class NetTests {
    static final Path DIR = Path.of(System.getProperty("bannerhost.net", "net"));
    static final String A = "Alice", B = "Bob";
    static int sent; static String answer = ""; static Soldier s; static List<Soldier> men = new ArrayList<>(); static UUID alice;

    static ServerPlayer who(String name) { return server.getPlayerList().getPlayerByName(name); }
    static void put(String file, String line) { try { Files.writeString(DIR.resolve(file), line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND); } catch (IOException e) { throw new RuntimeException(e); } }
    static boolean answered() { try { var f = DIR.resolve("answers"); if (!Files.exists(f)) return false; for (var l : Files.readAllLines(f)) if (l.startsWith(sent + " ")) { answer = l.substring((sent + " ").length()); return true; } } catch (IOException e) { } return false; }
    /** One thing a player does, and his game's answer. */
    static Script tell(Script t, String name, String what) { return t.run(() -> { answer = "no answer"; put(name, ++sent + " " + what); }).until(300, NetTests::answered).pause(6); }
    static Script tell(Script t, String name, java.util.function.Supplier<String> what) { return t.run(() -> { answer = "no answer"; put(name, ++sent + " " + what.get()); }).until(300, NetTests::answered).pause(6); }
    static Script key(Script t, String name, String keys) { return t.run(() -> put("keys", name + " " + keys)).pause(25); }
    static List<Soldier> of(UUID owner) { return host().loaded().stream().filter(x -> owner.equals(x.standing.owner)).toList(); }

    static void add(Script t) {
        t.section("two real players").until(6000, () -> who(A) != null && who(B) != null).pause(100).check("two games have joined a dedicated server", () -> who(A) != null && who(B) != null && server.isDedicatedServer(), () -> server.getPlayerList().getPlayers().stream().map(x -> x.getGameProfile().getName()).toList())
         .run(() -> { at = nextSite(); p = who(A); q = who(B); alice = p.getUUID(); for (var x : List.of(p, q)) { x.getInventory().clearContent(); x.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); x.setInvulnerable(true); }
               p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 3.2, 180, 8); q.teleportTo(level, at.getX() + 4.5, at.getY(), at.getZ() + 4.5, 150, 5); board = board(p, at, null); want(board, "recruit"); p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 9)); p.getInventory().selected = 5; }).pause(60);

        t.section("hiring"); tell(t, A, "use"); tell(t, A, "screen"); t.check("a click on the board opens it", () -> answer.contains("BoardScreen"), () -> answer);
        tell(t, A, "button 0"); t.pause(20).check("a recruit is hers, paid", () -> of(alice).size() == 1 && money(p) < 81, () -> of(alice).size() + " soldiers, " + money(p) + " nuggets");
        tell(t, A, "close"); t.pause(60); tell(t, B, "see"); t.check("the other player sees him too", () -> answer.startsWith("1 "), () -> answer); tell(t, B, "pic hired");

        t.section("one screen, two players").run(() -> { s = of(alice).get(0); s.standing.commanders.add(q.getUUID()); host().changed(); s.guardHere(); SoldierMenu.open(p, s); SoldierMenu.open(q, s); }).pause(10); tell(t, B, "screen");
        t.check("only one of them can have his equipment open", () -> p.containerMenu instanceof SoldierMenu && !(q.containerMenu instanceof SoldierMenu) && answer.equals("none"), () -> answer).run(() -> { s.standing.commanders.clear(); host().changed(); }); tell(t, A, "close");

        t.section("keys").run(() -> { for (int i = 0; i < 5; i++) men.add(PhaseOneTests.mine(i * 1.2 - 2, 6, Order.FREE)); p.getInventory().setItem(5, item("bannerhost:command_horn")); p.getInventory().selected = 5; p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(5)); }).pause(20).run(() -> { Command.assign(p, host(), men.stream().map(x -> host().entry(x.soldierId)).toList(), 1); Command.assign(p, host(), List.of(host().entry(s.soldierId)), 2); Command.selectNone(p); Command.select(p, 1); Command.select(p, 2); Command.guard(p); Command.selectNone(p); });
        tell(t, A, "pic horn"); key(t, A, "Alt_L+1"); t.check("Alt and 1 selects the first squad", () -> Command.selected(p, 1) && !Command.selected(p, 2), () -> Command.selected(p, 1) + " " + Command.selected(p, 2)).check("and the hand still holds the horn", () -> p.getInventory().selected == 5, () -> p.getInventory().selected);
        key(t, A, "Alt_L+2"); t.check("Alt and 2 the second as well", () -> Command.selected(p, 1) && Command.selected(p, 2), () -> ""); key(t, A, "Alt_L+2"); t.check("pressed again it lets go", () -> Command.selected(p, 1) && !Command.selected(p, 2), () -> Command.selected(p, 1) + " " + Command.selected(p, 2));
        key(t, A, "g"); tell(t, A, "screen"); t.check("G opens the squads", () -> answer.contains("CommandScreen"), () -> answer); tell(t, A, "pic squads"); tell(t, A, "button " + CommandMenu.FOLLOW); t.pause(10).check("Follow is heard by the first squad", () -> men.stream().allMatch(x -> x.order.equals(Order.follow(alice))) && s.order.kind() != Order.Kind.FOLLOW, () -> men.stream().map(x -> x.order.kind()).toList() + " second squad " + s.order.kind() + ", selected " + Command.selected(p, 1) + " " + Command.selected(p, 2) + ", picked " + Command.picked(p) + ", distances " + men.stream().map(x -> Math.round(x.distanceTo(p))).toList());

        t.section("shared command"); tell(t, A, "button " + CommandMenu.ARMY); t.pause(20); tell(t, A, "click " + (14 + 18 + 6) + " 24"); tell(t, A, "click 210 114"); t.pause(10).check("she lends the first squad with two clicks", () -> host().squad(alice, 1).grants(q.getUUID(), Squad.ORDERS) && !host().squad(alice, 1).grants(q.getUUID(), Squad.GEAR), () -> host().squad(alice, 1).rights);
        tell(t, A, "pic lend"); tell(t, A, "close");
        t.run(() -> { q.getInventory().setItem(3, item("bannerhost:command_horn")); q.getInventory().selected = 3; q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(3)); }).pause(10); key(t, B, "g"); tell(t, B, "button " + CommandMenu.ARMY); t.pause(20); tell(t, B, "click 255 208"); t.pause(20); tell(t, B, "pic borrowed");
        t.check("he switches to her army", () -> Command.army(q).equals(alice), () -> Command.army(q)); tell(t, B, "close"); key(t, B, "g"); tell(t, B, "button " + CommandMenu.FOLLOW);
        t.pause(10).check("and her squad follows him", () -> men.stream().allMatch(x -> x.order.equals(Order.follow(q.getUUID()))), () -> men.get(0).order); tell(t, B, "close");
        t.run(() -> q.teleportTo(level, at.getX() + 30, at.getY(), at.getZ() + 4, 90, 0)).until(400, () -> men.stream().allMatch(x -> x.distanceTo(q) < 8)).check("over 25 blocks", () -> men.stream().allMatch(x -> x.distanceTo(q) < 8), () -> men.stream().map(x -> Math.round(x.distanceTo(q))).toList());

        t.section("another dimension").run(() -> { var nether = server.getLevel(Level.NETHER); var to = new BlockPos(900, 100, 900); for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) { nether.setBlock(to.offset(x, -1, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2); for (int y = 0; y < 5; y++) nether.setBlock(to.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); } q.teleportTo(nether, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 0); }).pause(200).until(600, () -> of(alice).stream().filter(x -> x.level().dimension() == Level.NETHER).count() == 5)
         .check("the borrowed squad comes along", () -> of(alice).stream().filter(x -> x.level().dimension() == Level.NETHER).count() == 5, () -> of(alice).stream().map(x -> x.level().dimension().location().getPath()).toList()); tell(t, B, "see"); t.check("and his game shows them", () -> answer.startsWith("5 "), () -> answer); tell(t, B, "pic nether");
        t.run(() -> q.teleportTo(level, at.getX() + 5, at.getY(), at.getZ() + 8, 0, 0)).pause(200).until(600, () -> of(alice).stream().allMatch(x -> x.level() == level)).check("and back", () -> of(alice).size() == 6 && of(alice).stream().allMatch(x -> x.level() == level), () -> of(alice).size());

        t.section("the owner leaves").run(() -> { men.clear(); men.addAll(of(alice).stream().filter(x -> host().entry(x.soldierId).squad == 1).toList()); s = of(alice).stream().filter(x -> host().entry(x.soldierId).squad == 2).findFirst().orElseThrow(); }); tell(t, A, "quit"); t.until(200, () -> who(A) == null).pause(40).check("who follows the other player keeps following", () -> men.stream().allMatch(x -> x.order.equals(Order.follow(q.getUUID()))), () -> men.get(0).order);
        key(t, B, "g"); tell(t, B, "button " + CommandMenu.GUARD); t.pause(10).check("he still commands what he was lent", () -> men.stream().allMatch(x -> x.order.kind() == Order.Kind.GUARD), () -> men.get(0).order); tell(t, B, "close");
        t.run(() -> put("keys", "start " + A)).until(6000, () -> who(A) != null).pause(100).run(() -> p = who(A)).check("she comes back to all six", () -> p.getUUID().equals(alice) && of(alice).size() == 6, () -> of(alice).size());

        t.section("giving a soldier away").run(() -> { p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 5, 0, 0); p.setInvulnerable(true); s.command(Order.follow(alice)); }).pause(40);
        tell(t, B, () -> "say bannerhost give " + s.getUUID() + " " + B); t.pause(10).check("nobody can give away what is not his", () -> alice.equals(s.standing.owner), () -> s.standing.owner); tell(t, B, "say bannerhost accept"); t.check("or accept what nobody offered", () -> alice.equals(s.standing.owner), () -> "");
        tell(t, A, () -> "say bannerhost give " + s.getUUID() + " " + B); t.pause(10); tell(t, B, "say bannerhost accept"); t.pause(20).check("offered and accepted, without operator rights, he changes hands", () -> q.getUUID().equals(s.standing.owner) && !server.getPlayerList().isOp(p.getGameProfile()) && host().entry(s.soldierId).squad == 0, () -> s.standing.owner)
         .check("he no longer follows her", () -> s.order.kind() == Order.Kind.GUARD, () -> s.order).check("she has no say any more", () -> !s.mayOrder(alice) && !s.mayEquip(alice) && !s.mayPromote(alice) && s.mayOrder(q.getUUID()), () -> "");

        t.section("rights taken back").run(() -> { Command.grant(p, 1, q.getUUID(), B, 0); }).pause(10); key(t, B, "g"); tell(t, B, "button " + CommandMenu.FOLLOW); t.pause(10).check("then he commands only his own", () -> men.stream().noneMatch(x -> x.order.equals(Order.follow(q.getUUID()))), () -> men.get(0).order); tell(t, B, "close");
        t.section("both fight").run(() -> { for (int i = 0; i < 4; i++) dummy(at, i * 1.5 - 2, 14).setHealth(20); }).pause(200); tell(t, A, "pic fight"); tell(t, B, "see"); t.check("both games are still well", () -> who(A) != null && who(B) != null, () -> answer);
        tell(t, A, "quit"); tell(t, B, "quit"); t.pause(20);
    }

    /** The same two games with a soldier of another mod: taken in with a real click, lent, refused by his mod, let go on the screen. */
    static void units(Script t) {
        var m = new com.kuroneko87.bannerhost_example.Mercenary[1]; var ex = com.kuroneko87.bannerhost_example.ForBannerhost.MERCENARY; java.util.function.Supplier<com.kuroneko87.bannerhost.foreign.Unit> u = () -> host().foreign.unit(m[0]);
        t.section("two real players, somebody else's soldier").until(6000, () -> who(A) != null && who(B) != null).pause(100).run(() -> { at = nextSite(); p = who(A); q = who(B); alice = p.getUUID(); for (var x : List.of(p, q)) { x.getInventory().clearContent(); x.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); x.setInvulnerable(true); }
            m[0] = com.kuroneko87.bannerhost_example.Mercenary.TYPE.get().create(level); m[0].owner = alice; m[0].moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5); level.addFreshEntity(m[0]);
            p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 2.7, 180, 8); q.teleportTo(level, at.getX() + 4.5, at.getY(), at.getZ() + 4.5, 150, 5);
            for (var x : List.of(p, q)) { x.getInventory().setItem(5, item("bannerhost:command_horn")); x.getInventory().selected = 5; x.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(5)); } }).pause(60);
        tell(t, A, "use"); t.pause(10).check("her click with the horn takes him in, and is no order", () -> u.get() != null && u.get().owner.equals(alice) && u.get().held() == null, () -> u.get()); tell(t, A, "pic taken_in");
        t.pause(15); tell(t, A, "use"); t.pause(10).check("the next one picks him", () -> Command.picked(p) == 1, () -> Command.picked(p)); key(t, A, "g"); tell(t, A, "button " + (CommandMenu.JOIN + 1)); t.pause(10).check("into the first squad, and he follows", () -> u.get().squad == 1 && u.get().order().equals(Order.follow(alice)), () -> u.get().squad); tell(t, A, "close");
        t.run(() -> { Command.grant(p, 1, q.getUUID(), B, Squad.ORDERS); Command.army(q, alice); }); key(t, B, "g"); tell(t, B, "button 1"); tell(t, B, "button " + CommandMenu.GUARD); t.pause(10).check("lent, but his mod does not know Bob: he goes on following her", () -> u.get().order().equals(Order.follow(alice)), () -> u.get().order());
        t.run(() -> com.kuroneko87.bannerhost_example.ForBannerhost.TEAMS.add(List.of(alice, q.getUUID()))).pause(15); tell(t, B, "button " + CommandMenu.GUARD); t.pause(10).check("with his mod's consent he obeys Bob", () -> u.get().order().kind() == Order.Kind.GUARD && q.getUUID().equals(u.get().standing().issuer()), () -> u.get().order()); tell(t, B, "close");
        t.run(() -> com.kuroneko87.bannerhost_example.ForBannerhost.TEAMS.clear()).pause(25).check("the consent gone, Bob's order ends", () -> u.get().held() == null, () -> u.get().order());
        key(t, A, "g"); tell(t, A, "button " + CommandMenu.ARMY); t.pause(25); tell(t, A, "click 60 41"); t.pause(5); tell(t, A, "pic army"); tell(t, B, "see"); tell(t, A, "click 250 163"); t.pause(5).check("one click on Let go only asks", () -> u.get() != null, () -> ""); tell(t, A, "click 250 163"); t.pause(10).check("two let him go, and he lives", () -> u.get() == null && m[0].isAlive(), () -> u.get()); tell(t, A, "close");
        t.check("both games are still well", () -> who(A) != null && who(B) != null, () -> ""); tell(t, A, "quit"); tell(t, B, "quit"); t.pause(20);
    }
}
