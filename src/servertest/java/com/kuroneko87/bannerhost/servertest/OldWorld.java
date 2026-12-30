// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.google.gson.*;
import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.military.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;

import java.nio.file.*;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.PhaseOneTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/**
 * A world with an army, written by one version and read by a later one. The same file is compiled into each version from
 * 0.4.0 on, so it only uses what all of them have. What came later is looked up by name and left out where it is missing.
 */
final class OldWorld {
    static final Path FILE = Path.of("old-world.json");
    static final BlockPos PLACE = new BlockPos(2000, -60, 2000);
    static final List<Soldier> all = new ArrayList<>(); static JsonObject then, now; static RosterEntry x;

    static Object field(Object o, String name) { try { var f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (ReflectiveOperationException e) { return null; } }
    static void set(Object o, String name, Object v) { try { var f = o.getClass().getDeclaredField(name); f.setAccessible(true); f.set(o, v); } catch (ReflectiveOperationException e) { } }
    static String item(ItemStack s) { return s.isEmpty() ? "" : s.getCount() + " " + BuiltInRegistries.ITEM.getKey(s.getItem()) + " " + new TreeMap<>(Map.of("damage", s.getDamageValue(), "enchantments", s.getEnchantments().size(), "name", s.getHoverName().getString())); }

    static JsonObject facts(Soldier s) {
        var o = new JsonObject(); var e = host().entry(s.soldierId);
        o.addProperty("name", s.getName().getString()); o.addProperty("class", s.intendedClass().toString()); o.addProperty("acts as", s.activeClass().toString()); o.addProperty("experience", s.experience); o.addProperty("health", Math.round(s.getHealth() * 10) / 10.0);
        o.addProperty("look", s.look()); o.addProperty("owner", String.valueOf(s.standing.owner)); o.addProperty("commanders", s.standing.commanders.toString()); o.addProperty("order", s.order.kind() + " " + s.order.pos()); o.addProperty("squad", e == null ? -1 : e.squad); o.addProperty("in the roster", e != null && e.alive());
        if (field(s, "service") != null) o.addProperty("service", (Integer) field(s, "service"));
        for (var slot : EquipmentSlot.values()) o.addProperty(slot.getName(), item(s.getItemBySlot(slot)));
        var p = new ArrayList<String>(); for (int i = 0; i < s.pack.getContainerSize(); i++) p.add(item(s.pack.getItem(i))); o.addProperty("pack", p.toString());
        return o;
    }
    static JsonObject world(UUID owner) {
        var o = new JsonObject(); var list = new JsonObject();
        host().loaded().stream().filter(s -> owner.equals(s.standing.owner)).sorted(Comparator.comparing(s -> s.getName().getString())).forEach(s -> list.add(s.soldierId.toString(), facts(s)));
        o.addProperty("owner", owner.toString()); o.add("soldiers", list); o.addProperty("rally", String.valueOf(host().rally(owner) == null ? null : host().rally(owner).pos()));
        for (int n = 1; n <= 2; n++) { var q = host().squad(owner, n); var a = new JsonObject(); a.addProperty("formation", q.formation.name()); a.addProperty("hold", q.hold); a.addProperty("order", q.order.kind() + " " + q.order.pos()); for (var f : List.of("name", "duty", "route")) if (field(q, f) != null) a.addProperty(f, field(q, f).toString()); o.add("squad " + n, a); }
        if (level.getBlockEntity(PLACE.offset(0, 0, -6)) instanceof com.kuroneko87.bannerhost.board.RecruitmentBoard b) o.addProperty("board", b.candidates().stream().map(c -> c.name() + " " + c.recruitment()).toList().toString());
        return o;
    }

    static void write(Script t) {
        t.section("old world, written").run(() -> { at = PLACE; for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true); }).pause(60)
         .run(() -> { p = enter("Founder", 0); q = enter("Deputy", 3); p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0); all.clear(); board(p, at.offset(0, 0, -6), null); host().rally(p.getUUID(), Order.guard("minecraft:overworld", at.offset(5, 0, 5)));
             var classes = BuiltInRegistries.ITEM.size() > 0 ? List.of("militia", "man_at_arms", "knight", "sellsword", "spearman", "pikeman", "halberdier", "recruit", "hunter", "archer", "longbowman", "crossbowman", "arbalestier") : List.<String>of(); int i = 0;
             for (var c : classes) {
                 var id = Bannerhost.id(c); if (!ClassRegistry.exists(id)) continue;
                 var s = mine(i % 6 - 3, 3 + i / 6 * 2, Order.FREE); s.setIntendedClass(id); s.setCustomName(Component.literal("Old " + c)); s.experience = 10 + i * 37; s.setLook(i); s.pack.addItem(new ItemStack(Items.DIAMOND, i + 1));
                 var sword = new ItemStack(Items.IRON_SWORD); sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3); sword.setDamageValue(20 + i); s.setItemSlot(EquipmentSlot.MAINHAND, i % 2 == 0 ? sword : new ItemStack(Items.IRON_SWORD));
                 s.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE)); set(s, "service", 100 + i * 100); s.guardHere(); s.setHealth(15 + i % 4); if (i % 3 == 0) s.standing.commanders.add(q.getUUID()); all.add(s); i++;
             } }).pause(45)
         .run(() -> { int i = 0; for (var s : all) host().entry(s.soldierId).squad = i++ % 3; var a = host().squad(p.getUUID(), 1); a.formation = com.kuroneko87.bannerhost.military.Formation.values()[0]; a.hold = true; a.order = Order.guard("minecraft:overworld", at); set(a, "name", "Old Guard"); host().changed(); })
         .check("an army stands there", () -> all.size() >= 5 && all.stream().allMatch(s -> s.isAlive()), () -> all.size() + " soldiers").run(() -> { leave(p); leave(q); }).pause(45)
         .run(() -> { try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(world(p.getUUID()))); } catch (java.io.IOException e) { throw new RuntimeException(e); } });
    }

    /** Everything the old version knew must be the same. */
    static List<String> differences(JsonObject a, JsonObject b, String path) {
        var out = new ArrayList<String>();
        for (var k : a.keySet()) {
            var x = a.get(k); var y = b == null ? null : b.get(k);
            if (y == null) out.add(path + k + " is gone"); else if (x.isJsonObject()) out.addAll(differences(x.getAsJsonObject(), y.getAsJsonObject(), path + (x.getAsJsonObject().has("name") ? x.getAsJsonObject().get("name").getAsString() : k) + "/")); else if (!x.equals(y)) out.add(path + k + ": " + x + " became " + y);
        }
        return out;
    }
    static UUID owner() { return UUID.fromString(then.get("owner").getAsString()); }
    static void read(Script t) {
        t.section("old world, read").run(() -> { try { then = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(); } catch (java.io.IOException e) { throw new RuntimeException(e); } at = PLACE; })
         .until(400, () -> host().loaded().size() >= then.getAsJsonObject("soldiers").size()).pause(20).run(() -> now = world(owner()))
         .check("everybody is there, once", () -> now.getAsJsonObject("soldiers").keySet().equals(then.getAsJsonObject("soldiers").keySet()) && host().loaded().size() == then.getAsJsonObject("soldiers").size(), () -> now.getAsJsonObject("soldiers").size() + " of " + then.getAsJsonObject("soldiers").size())
         .check("and exactly as he was", () -> differences(then, now, "").isEmpty(), () -> differences(then, now, ""));
    }
}
