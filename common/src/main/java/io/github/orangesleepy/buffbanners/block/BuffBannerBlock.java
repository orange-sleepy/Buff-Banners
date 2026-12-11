package io.github.orangesleepy.buffbanners.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Banner standing on the ground, two blocks tall. FACING is the side its cloth faces. */
public class BuffBannerBlock extends AbstractBuffBannerBlock {
    public static final MapCodec<BuffBannerBlock> CODEC = simpleCodec(BuffBannerBlock::new);

    // Matches models/block/buff_banner.json (pole, cloth, crossbar), split into the two blocks.
    private static final VoxelShape LOWER = Shapes.or(
            box(7.0, 0.0, 7.75, 9.0, 16.0, 9.75),
            box(1.0, 2.0, 7.0, 15.0, 16.0, 8.0));
    private static final VoxelShape UPPER = Shapes.or(
            box(7.0, 0.0, 7.75, 9.0, 15.0, 9.75),
            box(1.0, 0.0, 7.0, 15.0, 12.0, 8.0),
            box(0.0, 11.5, 6.5, 16.0, 14.5, 9.0));

    public BuffBannerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BuffBannerBlock> codec() {
        return CODEC;
    }

    @Override
    protected DoubleBlockHalf mainHalf() {
        return DoubleBlockHalf.LOWER;
    }

    @Override
    protected VoxelShape northShape(DoubleBlockHalf half) {
        return half == DoubleBlockHalf.LOWER ? LOWER : UPPER;
    }

    @Override
    protected boolean mainCanSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HALF, DoubleBlockHalf.LOWER);
        return withRoomForOtherHalf(state, context);
    }
}
