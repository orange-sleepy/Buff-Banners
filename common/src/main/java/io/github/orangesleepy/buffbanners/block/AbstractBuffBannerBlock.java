package io.github.orangesleepy.buffbanners.block;

import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Shared logic for the standing and wall banners. Like a door, a banner fills two blocks:
 * the "main" half holds the block entity and draws the whole model, the other half only
 * gives the upper (or lower) part of the banner its hitbox.
 */
public abstract class AbstractBuffBannerBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    protected AbstractBuffBannerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, mainHalf()));
    }

    /** Which half holds the block entity: the bottom for standing banners, the top for wall banners. */
    protected abstract DoubleBlockHalf mainHalf();

    /** Hitbox of one half, for a banner facing north. */
    protected abstract VoxelShape northShape(DoubleBlockHalf half);

    /** Whether the main half can stay where it is (ground below, or wall behind). */
    protected abstract boolean mainCanSurvive(BlockState state, LevelReader level, BlockPos pos);

    public boolean isMain(BlockState state) {
        return state.getValue(HALF) == mainHalf();
    }

    public static Direction towardOtherHalf(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN;
    }

    public BlockPos mainPos(BlockPos pos, BlockState state) {
        return isMain(state) ? pos : pos.relative(towardOtherHalf(state));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    // ---- Placing and breaking both halves ----

    /** Returns the main-half state if the other half has room, else null. */
    protected @Nullable BlockState withRoomForOtherHalf(BlockState state, BlockPlaceContext context) {
        BlockPos other = context.getClickedPos().relative(towardOtherHalf(state));
        Level level = context.getLevel();
        if (level.isOutsideBuildHeight(other) || !level.getBlockState(other).canBeReplaced(context)) {
            return null;
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        DoubleBlockHalf otherHalf = state.getValue(HALF) == DoubleBlockHalf.LOWER ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER;
        level.setBlock(pos.relative(towardOtherHalf(state)), state.setValue(HALF, otherHalf), Block.UPDATE_ALL);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !isMain(state) || mainCanSurvive(state, level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (direction == towardOtherHalf(state)
                && !(neighborState.is(this) && neighborState.getValue(HALF) != state.getValue(HALF))) {
            return Blocks.AIR.defaultBlockState();
        }
        if (isMain(state) && !mainCanSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // In creative, breaking the empty half must not make the main half drop its banner.
        if (!level.isClientSide && player.isCreative() && !isMain(state)) {
            BlockPos main = pos.relative(towardOtherHalf(state));
            BlockState mainState = level.getBlockState(main);
            if (mainState.is(this) && isMain(mainState)) {
                level.setBlock(main, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, main, Block.getId(mainState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // ---- Block entity and rendering ----

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isMain(state) ? new BuffBannerBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !isMain(state)) {
            return null;
        }
        return createTickerHelper(type, ModContent.BUFF_BANNER_BLOCK_ENTITY, BuffBannerBlockEntity::serverTick);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return isMain(state) ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes().get(state.getValue(HALF)).get(state.getValue(FACING));
    }

    private Map<DoubleBlockHalf, Map<Direction, VoxelShape>> shapeCache;

    private Map<DoubleBlockHalf, Map<Direction, VoxelShape>> shapes() {
        if (shapeCache == null) {
            Map<DoubleBlockHalf, Map<Direction, VoxelShape>> map = new EnumMap<>(DoubleBlockHalf.class);
            for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
                Map<Direction, VoxelShape> byFacing = new EnumMap<>(Direction.class);
                VoxelShape north = northShape(half);
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    byFacing.put(facing, rotate(north, facing));
                }
                map.put(half, byFacing);
            }
            shapeCache = map;
        }
        return shapeCache;
    }

    /** Turns a shape drawn for a north-facing banner to face {@code facing} (same turn as the blockstate). */
    private static VoxelShape rotate(VoxelShape north, Direction facing) {
        VoxelShape[] out = {Shapes.empty()};
        north.forAllBoxes((x0, y0, z0, x1, y1, z1) -> {
            VoxelShape box = switch (facing) {
                case EAST -> Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1);
                case SOUTH -> Shapes.box(1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0);
                case WEST -> Shapes.box(z0, y0, 1 - x1, z1, y1, 1 - x0);
                default -> Shapes.box(x0, y0, z0, x1, y1, z1);
            };
            out[0] = Shapes.or(out[0], box);
        });
        return out[0].optimize();
    }

    // ---- Misc ----

    @Override
    public boolean isPossibleToRespawnInThis(BlockState state) {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        if (level.getBlockEntity(mainPos(pos, state)) instanceof BuffBannerBlockEntity banner && banner.getData() != null) {
            ItemStack stack = new ItemStack(ModContent.BUFF_BANNER_ITEM);
            stack.set(ModContent.BANNER_DATA, banner.getData());
            return stack;
        }
        return new ItemStack(ModContent.BUFF_BANNER_ITEM);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
