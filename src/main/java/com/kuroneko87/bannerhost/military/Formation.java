// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import java.util.ArrayList;
import java.util.List;

/**
 * Places in a formation, measured from the middle of its first row. Fighters come first, those with long weapons
 * behind them, archers and casters last. Pure arithmetic without any knowledge of the world.
 */
public enum Formation {
    /** Everybody by himself, as without a squad. */
    NONE,
    LINE, COLUMN, WEDGE, SQUARE, LOOSE;

    /** Blocks to the right and to the back. Spots with the same row number stand side by side. */
    public record Spot(double right, double back, int row) {}

    private static final double GAP = 1.5;

    /** @return one spot for each fighter from the front to the back, then one for each archer and caster */
    public List<Spot> spots(int fighters, int shooters) {
        var out = new ArrayList<Spot>();
        switch (this) {
            case NONE -> {}
            case LINE -> { rows(out, fighters, wide(fighters), GAP, 0); rows(out, shooters, Math.max(wide(shooters), Math.min(shooters, wide(fighters))), GAP, 0); }
            case COLUMN -> { rows(out, fighters, 2, GAP, 0); rows(out, shooters, 2, GAP, 0); }
            case LOOSE -> { rows(out, fighters, wide(fighters), GAP * 2, 0.5); rows(out, shooters, Math.max(wide(shooters), Math.min(shooters, wide(fighters))), GAP * 2, 0.5); }
            case WEDGE -> {
                int left = fighters;
                for (int r = 0; left > 0; r++) { int n = Math.min(left, r * 2 + 1); row(out, n, GAP, r * GAP, r, 0); left -= n; }
                rows(out, shooters, Math.max(3, wide(shooters)), GAP, 0);
            }
            case SQUARE -> square(out, fighters, shooters);
        }
        return out;
    }

    /** One row up to 5, two up to 20, then as many as needed. */
    private static int wide(int n) { return n <= 5 ? Math.max(1, n) : Math.min(10, (n + 1) / 2); }

    private static void rows(List<Spot> out, int n, int wide, double gap, double shift) {
        double back = out.isEmpty() ? 0 : out.get(out.size() - 1).back + gap;
        int number = out.isEmpty() ? 0 : out.get(out.size() - 1).row + 1;
        for (; n > 0; n -= wide, back += gap, number++) row(out, Math.min(n, wide), gap, back, number, number % 2 * shift * gap);
    }
    private static void row(List<Spot> out, int n, double gap, double back, int number, double shift) {
        for (int i = 0; i < n; i++) out.add(new Spot((i - (n - 1) / 2.0) * gap + shift, back, number));
    }

    /** Fighters on the four sides, everybody else inside. */
    private static void square(List<Spot> out, int fighters, int shooters) {
        int side = 2;
        while (4 * (side - 1) < fighters || (side - 2) * (side - 2) < shooters) side++;
        int around = 4 * (side - 1);
        for (int i = 0; i < fighters; i++) {
            // spread evenly when there are fewer fighters than places
            int k = (int) ((long) i * around / fighters), leg = k / (side - 1), step = k % (side - 1), last = side - 1;
            int x = switch (leg) { case 0 -> step; case 1 -> last; case 2 -> last - step; default -> 0; }, y = switch (leg) { case 0 -> 0; case 1 -> step; case 2 -> last; default -> last - step; };
            out.add(new Spot((x - last / 2.0) * GAP, y * GAP, leg));
        }
        int wide = side - 2;
        for (int i = 0; i < shooters; i++) out.add(new Spot((i % wide - (wide - 1) / 2.0) * GAP, (1 + i / wide) * GAP, 4 + i / wide));
    }
}
