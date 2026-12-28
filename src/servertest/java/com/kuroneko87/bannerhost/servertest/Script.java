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
    Script note(Supplier<String> t) { return run(() -> print("NOTE " + (parent != null ? parent.section : section) + " | " + t.get())); }

    /** Adds steps that run directly after the current one. */
    void next(java.util.function.Consumer<Script> more) {
        var all = new ArrayList<>(steps); var extra = new Script(); extra.parent = this; more.accept(extra);
        // Several calls in one step keep their order: later ones go behind the earlier ones.
        if (all.isEmpty() || all.get(0) != asking) { asking = all.isEmpty() ? null : all.get(0); behind = 1; }
        all.addAll(Math.min(behind, all.size()), extra.steps); behind += extra.steps.size();
        steps.clear(); steps.addAll(all);
    }
    private Object asking; private int behind;
    private Script parent;

    void report(boolean ok, String name, String detail) {
        if (ok) passes++; else failures++;
        print((ok ? "PASS " : "FAIL ") + section + " | " + name + (detail.isEmpty() ? "" : " [" + detail + "]"));
    }
    void print(String l) { if (parent != null) { parent.print(l); return; } results.add(l); System.out.println("[BHTEST] " + l); }

    boolean tick() {
        while (!steps.isEmpty()) {
            try { if (!steps.peek().run()) return false; }
            catch (Throwable t) { report(false, "step threw", t.toString()); t.printStackTrace(); }
            steps.poll();
            if (ServerTests.waiting != null) return false; // a new place first has to come alive
        }
        return true;
    }
}
