package io.github.orangesleepy.buffbanners.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Banner hanging on a wall: the top block holds the bar against the wall, the cloth hangs
 * into the block below. FACING is the side its cloth faces, away from the wall.
 */
public class WallBuffBannerBlock extends AbstractBuffBannerBlock {
    public static final MapCodec<WallBuffBannerBlock> CODEC = simpleCodec(WallBuffBannerBlock::new);

    // Matches models/block/wall_buff_banner.json, split into the two blocks.
    private static final VoxelShape UPPER = Shapes.or(
            box(0.0, 13.5, 12.5, 16.0, 16.0, 15.5),
            box(2.0, 14.5, 15.0, 3.0, 15.5, 16.0),
            box(13.0, 14.5, 15.0, 14.0, 15.5, 16.0),
            box(1.0, 0.0, 13.5, 15.0, 14.0, 14.5));
    private static final VoxelShape LOWER = box(1.0, 4.0, 13.5, 15.0, 16.0, 14.5);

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
    protected DoubleBlockHalf mainHalf() {
        return DoubleBlockHalf.UPPER;
    }

    @Override
    protected VoxelShape northShape(DoubleBlockHalf half) {
        return half == DoubleBlockHalf.UPPER ? UPPER : LOWER;
    }

    @Override
    protected boolean mainCanSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).isSolid();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(HALF, DoubleBlockHalf.UPPER);
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                state = state.setValue(FACING, direction.getOpposite());
                if (mainCanSurvive(state, level, pos)) {
                    return withRoomForOtherHalf(state, context);
                }
            }
        }
        return null;
    }
}
