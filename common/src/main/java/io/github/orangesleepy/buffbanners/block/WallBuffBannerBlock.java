package io.github.orangesleepy.buffbanners.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Banner hanging on a wall. FACING is the side its cloth faces, away from the wall. */
public class WallBuffBannerBlock extends AbstractBuffBannerBlock {
    public static final MapCodec<WallBuffBannerBlock> CODEC = simpleCodec(WallBuffBannerBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, box(0.0, 0.0, 13.0, 16.0, 16.0, 16.0),
            Direction.SOUTH, box(0.0, 0.0, 0.0, 16.0, 16.0, 3.0),
            Direction.WEST, box(13.0, 0.0, 0.0, 16.0, 16.0, 16.0),
            Direction.EAST, box(0.0, 0.0, 0.0, 3.0, 16.0, 16.0));

    public WallBuffBannerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<WallBuffBannerBlock> codec() {
        return CODEC;
    }

    @Override
    public String getDescriptionId() {
        return asItem().getDescriptionId();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).isSolid();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                state = state.setValue(FACING, direction.getOpposite());
                if (state.canSurvive(level, pos)) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }
}
