// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.board;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import javax.annotation.Nullable;

/** Two blocks wide and two high. The lower left part, seen from the front, knows the recruits. */
public final class RecruitmentBoardBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    /** Found in the world, not crafted. Such a board cannot be taken home: its loot table gives nothing. */
    public static final BooleanProperty FOUND = BooleanProperty.create("found");
    private static final VoxelShape NORTH_SOUTH = box(0, 0, 6, 16, 16, 10), EAST_WEST = box(6, 0, 0, 10, 16, 16);

    private static final MapCodec<RecruitmentBoardBlock> CODEC = simpleCodec(RecruitmentBoardBlock::new);
    @Override protected MapCodec<RecruitmentBoardBlock> codec() { return CODEC; }

    public RecruitmentBoardBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(RIGHT, false).setValue(FOUND, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HALF, RIGHT, FOUND); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
    // Its front is part of what it is, so a structure may turn it but not mirror it.
    @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }

    private static boolean main(BlockState s) { return !s.getValue(RIGHT) && s.getValue(HALF) == DoubleBlockHalf.LOWER; }
    private static Direction side(BlockState s) { var f = s.getValue(FACING); return s.getValue(RIGHT) ? f.getClockWise() : f.getCounterClockWise(); }
    private static Direction updown(BlockState s) { return s.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN; }
    public static BlockPos mainPos(BlockPos p, BlockState s) {
        if (s.getValue(HALF) == DoubleBlockHalf.UPPER) p = p.below();
        return s.getValue(RIGHT) ? p.relative(side(s)) : p;
    }

    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return main(s) ? new RecruitmentBoard(p, s) : null; }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        var s = defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        BlockPos a = c.getClickedPos(), b = a.relative(side(s));
        for (var p : new BlockPos[]{a, b, a.above(), b.above()})
            if (p.getY() >= c.getLevel().getMaxBuildHeight() || !c.getLevel().getWorldBorder().isWithinBounds(p) || !c.getLevel().getBlockState(p).canBeReplaced(c)) return null;
        return s;
    }

    @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity who, ItemStack item) { if (!l.isClientSide) complete(l, p, s); }

    /** Adds the other three parts to the main one. */
    public static void complete(LevelAccessor l, BlockPos p, BlockState s) {
        var b = p.relative(side(s)); var up = s.setValue(HALF, DoubleBlockHalf.UPPER);
        // Flag 16 leaves the neighbours alone until everything stands.
        l.setBlock(b, s.setValue(RIGHT, true), 18);
        l.setBlock(p.above(), up, 18);
        l.setBlock(b.above(), up.setValue(RIGHT, true), 3);
    }

    /** A part whose neighbour is gone goes too. Only the main part drops the item. */
    @Override
    public BlockState updateShape(BlockState s, Direction d, BlockState other, LevelAccessor l, BlockPos p, BlockPos q) {
        if (d == side(s)) return partner(s, other, RIGHT) ? s : Blocks.AIR.defaultBlockState();
        if (d == updown(s)) return partner(s, other, HALF) ? s : Blocks.AIR.defaultBlockState();
        return s;
    }
    private boolean partner(BlockState s, BlockState other, Property<?> differs) {
        if (!other.is(this)) return false;
        for (var x : getStateDefinition().getProperties()) if (x != FOUND && s.getValue(x).equals(other.getValue(x)) == (x == differs)) return false;
        return true;
    }

    /** In creative mode nothing drops, whichever part is broken. */
    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player who) {
        var m = mainPos(p, s);
        if (!l.isClientSide && who.isCreative() && !m.equals(p) && l.getBlockState(m).is(this)) l.setBlock(m, Blocks.AIR.defaultBlockState(), 35);
        return super.playerWillDestroy(l, p, s, who);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (who instanceof ServerPlayer x && l.getBlockEntity(mainPos(p, s)) instanceof RecruitmentBoard b) BoardMenu.open(x, b);
        return InteractionResult.CONSUME;
    }
}
