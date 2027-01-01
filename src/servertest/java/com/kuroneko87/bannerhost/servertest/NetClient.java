// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.client.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;

import java.io.IOException;
import java.nio.file.*;

/** One of the games of {@link NetTests}: does what the file with its player's name says. */
@net.neoforged.fml.common.EventBusSubscriber(modid = "bannerhost_tests", value = Dist.CLIENT)
public final class NetClient {
    private static final String DIR = System.getProperty("bannerhost.net");
    private static int done = -1;
    /** What the eye would notice: how far a soldier moves in one tick, and whether he is thrown back against his own way. */
    private static java.util.Map<Integer, net.minecraft.world.phys.Vec3[]> watch; private static double longest; private static int back, steps;
    private static void look(Minecraft mc) {
        for (var x : mc.level.entitiesForRendering()) if (x instanceof Soldier s) {
            var now = s.position(); var last = watch.put(s.getId(), new net.minecraft.world.phys.Vec3[]{now, null}); if (last == null) continue;
            var step = now.subtract(last[0]).multiply(1, 0, 1); longest = Math.max(longest, step.length()); watch.get(s.getId())[1] = step;
            if (step.length() > 0.02) { steps++; if (last[1] != null && last[1].length() > 0.1 && step.length() > 0.1 && step.normalize().dot(last[1].normalize()) < -0.5) back++; }
        }
    }

    @SubscribeEvent
    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (DIR == null || mc.player == null || mc.level == null) return;
        mc.options.pauseOnLostFocus = false;
        if (watch != null) look(mc);
        try {
            var f = Path.of(DIR, mc.getUser().getName());
            if (done < 0) { done = 0; if (Files.exists(f)) done = Files.readAllLines(f).size(); if (ClientScenes.eyes == null) ClientScenes.eyes = ClientTest.eyes(); }
            if (!Files.exists(f)) return;
            var all = Files.readAllLines(f);
            if (all.size() <= done) return;
            var line = all.get(done++).split(" ", 3); String answer;
            try { answer = act(mc, line[1], line.length > 2 ? line[2] : ""); } catch (RuntimeException x) { answer = x.toString(); }
            Files.writeString(Path.of(DIR, "answers"), line[0] + " " + answer + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            if (line[1].equals("quit")) mc.stop();
        } catch (IOException x) { x.printStackTrace(); }
    }

    private static String act(Minecraft mc, String what, String with) {
        var eyes = ClientScenes.eyes; var n = with.split(" ");
        switch (what) {
            case "use" -> { KeyMapping.click(mc.options.keyUse.getKey()); return String.valueOf(mc.hitResult == null ? null : mc.hitResult.getType()); }
            case "button" -> eyes.press(Integer.parseInt(n[0]));
            case "click" -> eyes.click(Integer.parseInt(n[0]), Integer.parseInt(n[1]));
            case "type" -> eyes.type(with);
            case "say" -> mc.player.connection.sendCommand(with);
            case "close" -> { if (mc.screen != null) mc.player.closeContainer(); }
            case "pic" -> eyes.picture(with + ".png");
            case "watch" -> { watch = new java.util.HashMap<>(); longest = 0; back = steps = 0; }
            case "watched" -> { var seen = watch.size() + " " + String.format(java.util.Locale.ROOT, "%.2f", longest) + " " + back + " " + steps; watch = null; return seen; }
            case "screen" -> { return eyes.screen(); }
            case "see" -> { int k = 0; var names = new StringBuilder(); for (var x : mc.level.entitiesForRendering()) if (x instanceof Soldier s) { k++; names.append(s.getName().getString()).append(' '); } return k + " " + names; }
            case "quit" -> { return "bye"; }
            default -> { return "unknown " + what; }
        }
        return "ok";
    }
}
