// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.world;

import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import com.mojang.serialization.MapCodec;
import com.kuroneko87.bannerhost.Bannerhost;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.Optional;

/**
 * One building from a template pool, only where the ground under it is dry and fairly level. Holes under its floor
 * are filled. Everything else about it is ordinary structure data.
 */
public final class LevelGroundStructure extends Structure {
    public static final MapCodec<LevelGroundStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.pool),
            Codec.intRange(0, 64).fieldOf("max_height_difference").forGetter(s -> s.slope)).apply(i, LevelGroundStructure::new));
    private static final int MARGIN = 3, STEP = 4, DEEPEST = 8;

    private final Holder<StructureTemplatePool> pool;
    private final int slope;

    private LevelGroundStructure(StructureSettings settings, Holder<StructureTemplatePool> pool, int slope) { super(settings); this.pool = pool; this.slope = slope; }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var corner = new BlockPos(c.chunkPos().getMinBlockX(), 0, c.chunkPos().getMinBlockZ());
        return JigsawPlacement.addPieces(c, pool, Optional.empty(), 1, corner, false, Optional.of(Heightmap.Types.WORLD_SURFACE_WG), 80, PoolAliasLookup.EMPTY, DimensionPadding.ZERO, LiquidSettings.APPLY_WATERLOGGING).flatMap(stub -> {
            var pieces = stub.getPiecesBuilder();
            return pieces.isEmpty() || !level(c, pieces.getBoundingBox()) ? Optional.empty() : Optional.of(new GenerationStub(stub.position(), Either.right(pieces)));
        });
    }

    private boolean level(GenerationContext c, BoundingBox b) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x = b.minX() - MARGIN; x <= b.maxX() + MARGIN; x += STEP) for (int z = b.minZ() - MARGIN; z <= b.maxZ() + MARGIN; z += STEP) {
            int surface = c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
            int floor = c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
            if (floor < surface) return false; // water
            low = Math.min(low, surface); high = Math.max(high, surface);
            if (high - low > slope) return false;
        }
        return true;
    }

    /** Called once for each chunk the building touches. */
    @Override
    public void afterPlace(WorldGenLevel l, StructureManager m, ChunkGenerator g, RandomSource r, BoundingBox part, ChunkPos chunk, PiecesContainer pieces) {
        var p = new BlockPos.MutableBlockPos();
        for (var piece : pieces.pieces()) {
            var b = piece.getBoundingBox();
            for (int x = Math.max(b.minX(), part.minX()); x <= Math.min(b.maxX(), part.maxX()); x++) for (int z = Math.max(b.minZ(), part.minZ()); z <= Math.min(b.maxZ(), part.maxZ()); z++) {
                if (l.getBlockState(p.set(x, b.minY(), z)).getCollisionShape(l, p).isEmpty()) continue; // no floor here
                for (int y = b.minY() - 1; y >= b.minY() - DEEPEST && y > l.getMinBuildHeight() && l.getBlockState(p.set(x, y, z)).getCollisionShape(l, p).isEmpty(); y--) l.setBlock(p, Blocks.DIRT.defaultBlockState(), 2);
            }
        }
    }

    @Override public StructureType<?> type() { return Bannerhost.LEVEL_GROUND.get(); }
}
