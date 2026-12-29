// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.board.*;
import com.kuroneko87.bannerhost.economy.Market;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Outposts and halls: placed in all directions, and as the world really generates them. */
final class PlaceTests {
    static BlockPos found; static double away;

    static void add(Script t) {
        t.section("places in the world");
        for (var name : List.of("outpost_spearmen", "outpost_swordsmen", "outpost_archers", "muster_hall")) for (var turn : name.equals("muster_hall") ? Rotation.values() : new Rotation[]{Rotation.NONE, Rotation.CLOCKWISE_90}) {
            t.run(() -> { at = nextSite(); leave(p); p = enter("Visitor", 30);
                  var c = server.createCommandSourceStack().withSuppressedOutput();
                  server.getCommands().performPrefixedCommand(c, "place template bannerhost:" + name + " " + at.getX() + " " + (at.getY() - 1) + " " + at.getZ() + " " + turn.getSerializedName());
                  found = null; for (var o : BlockPos.betweenClosed(at.offset(-30, 0, -30), at.offset(30, 3, 30))) if (level.getBlockEntity(o) instanceof RecruitmentBoard b) { found = o.immutable(); board = b; } })
             .check(name + " " + turn.getSerializedName() + " has a whole board with its own pool", () -> found != null && parts(found) == 4 && board.front() == turn.rotate(Direction.SOUTH) && board.getBlockState().getValue(RecruitmentBoardBlock.FOUND) && !board.pool().getPath().equals("common") && board.candidates().size() >= 4, () -> found == null ? "no board" : parts(found) + " parts, " + board.front() + ", " + board.pool())
             .run(() -> { at = found; var v = Vec3.atBottomCenterOf(found.relative(board.front(), 3)); p.teleportTo(level, v.x, v.y, v.z, board.front().getOpposite().toYRot(), 0); p.getInventory().add(new ItemStack(Items.GOLD_BLOCK)); refused = Market.recruit(p, board, board.candidates().get(0).id()); if (refused == null) { a = army(p).get(0); away = Math.sqrt(a.distanceToSqr(Vec3.atCenterOf(found))); gen = level.canSeeSky(a.blockPosition()) ? 0 : 1; } })
             .until(400, () -> refused != null || a.distanceToSqr(Vec3.atCenterOf(found)) < 30)
             .check("a recruit " + (name.equals("muster_hall") ? "comes out of the house" : "arrives") + " and reaches the board", () -> refused == null && a.distanceToSqr(Vec3.atCenterOf(found)) < 30 && (!name.equals("muster_hall") || gen == 1), () -> refused + " board ticks " + level.isPositionEntityTicking(found) + ", started " + Math.round(away) + " away, under a roof " + (gen == 1));
        }
    }

    /** Needs a world with real terrain. Writes what it finds to files, so that it can be looked at. */
    /** One board of each kind that was found. */
    static final Map<String, BlockPos> BOARDS = new HashMap<>();
    static void world(Script t) { world(t, 4); }
    static void world(Script t, int each) {
        t.section("generated world");
        for (var name : List.of("recruitment_outpost", "muster_hall")) for (int k = 0; k < each; k++) {
            int n = k;
            t.run(() -> {
                var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE); var key = ResourceKey.create(Registries.STRUCTURE, Bannerhost.id(name));
                var from = new BlockPos((n % 2 * 2 - 1) * 3000, 70, (n / 2 * 2 - 1) * 3000);
                var hit = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(reg.getHolderOrThrow(key)), from, 100, false);
                if (hit == null) { t.report(false, name + " " + n + " can be located", "none"); return; }
                var pos = hit.getFirst(); int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.getChunk(cx + x, cz + z);
                var start = level.structureManager().getStartForStructure(SectionPos.of(new BlockPos(cx * 16, 0, cz * 16)), reg.get(key), level.getChunk(cx, cz));
                if (start == null || !start.isValid()) { t.report(false, name + " " + n + " is there", "" + pos); return; }
                BoundingBox x = start.getPieces().get(0).getBoundingBox(); RecruitmentBoard b = null; int hanging = 0, cells = 0, buried = 0;
                for (var o : BlockPos.betweenClosed(x.minX(), x.minY(), x.minZ(), x.maxX(), x.maxY(), x.maxZ())) if (level.getBlockEntity(o) instanceof RecruitmentBoard y) b = y;
                for (int i = x.minX(); i <= x.maxX(); i++) for (int j = x.minZ(); j <= x.maxZ(); j++) { cells++; if (level.getBlockState(new BlockPos(i, x.minY() - 1, j)).getCollisionShape(level, new BlockPos(i, x.minY() - 1, j)).isEmpty()) hanging++; }
                for (int i = x.minX() - 1; i <= x.maxX() + 1; i++) for (int j = x.minZ() - 1; j <= x.maxZ() + 1; j++) if ((i < x.minX() || i > x.maxX() || j < x.minZ() || j > x.maxZ()) && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, i, j) > x.minY() + 4) buried++;
                if (b != null) BOARDS.putIfAbsent(name, b.getBlockPos());
                t.report(b != null && parts(b.getBlockPos()) == 4 && hanging <= 2, name + " " + n + " stands with its board", "at " + pos.toShortString() + " " + level.getBiome(pos.atY(x.minY() + 1)).unwrapKey().map(r -> r.location().getPath()).orElse("?") + ", y " + x.minY() + ", " + hanging + " of " + cells + " ground blocks without support, " + buried + " high neighbours, pool " + (b == null ? "-" : b.pool()));
                try (var w = Files.newBufferedWriter(Path.of(name + "_" + n + ".txt"))) {
                    for (int i = x.minX() - 7; i <= x.maxX() + 7; i++) for (int j = x.minZ() - 7; j <= x.maxZ() + 7; j++) for (int y = x.minY() - 6; y <= x.maxY() + 8; y++) {
                        var s = level.getBlockState(new BlockPos(i, y, j)); if (s.isAir()) continue;
                        w.write((i - x.minX() + 7) + " " + (y - x.minY() + 6) + " " + (j - x.minZ() + 7) + " " + s.toString().replace("Block{", "").replace("}", "") + "\n");
                    }
                } catch (IOException e) { throw new UncheckedIOException(e); }
            }).pause(20);
        }
    }
}
