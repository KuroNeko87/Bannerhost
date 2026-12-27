// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** A list of steps, run one after another across server ticks. */
final class Script {
    interface Step { boolean run() throws Exception; }
    interface Act { void run() throws Exception; }
    private final Deque<Step> steps = new ArrayDeque<>();
    final List<String> results = new ArrayList<>();
    int failures, passes;
    private String section = "";

    Script section(String s) { steps.add(() -> { section = s; return true; }); return this; }
    Script run(Act a) { steps.add(() -> { a.run(); return true; }); return this; }
    Script pause(int ticks) { int[] n = {ticks}; steps.add(() -> n[0]-- <= 0); return this; }
    /** Waits without judging. */
    Script until(int ticks, BooleanSupplier c) { int[] n = {ticks}; steps.add(() -> c.getAsBoolean() || n[0]-- <= 0); return this; }
    Script check(String name, BooleanSupplier c, Supplier<Object> detail) { return run(() -> report(c.getAsBoolean(), name, String.valueOf(detail.get()))); }
    Script note(Supplier<String> t) { return run(() -> print("NOTE " + section + " | " + t.get())); }

    void report(boolean ok, String name, String detail) {
        if (ok) passes++; else failures++;
        print((ok ? "PASS " : "FAIL ") + section + " | " + name + (detail.isEmpty() ? "" : " [" + detail + "]"));
    }
    void print(String l) { results.add(l); System.out.println("[BHTEST] " + l); }

    boolean tick() {
        while (!steps.isEmpty()) {
            try { if (!steps.peek().run()) return false; }
            catch (Throwable t) { report(false, "step threw", t.toString()); t.printStackTrace(); }
            steps.poll();
        }
        return true;
    }
}
