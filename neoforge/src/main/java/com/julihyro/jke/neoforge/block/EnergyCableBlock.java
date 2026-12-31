package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.cable.CableSideMode;
import com.julihyro.jke.api.cable.ICableTier;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.energy.WrenchMode;
import com.julihyro.jke.neoforge.item.JkeWrenchItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Non-full, {@code noOcclusion} Universal Energy Cable block with 6 lightweight boolean
 * arm properties (64 total states), exact per-part Wrench raycasting, and persistent per-side modes.
 */
public final class EnergyCableBlock extends Block implements EntityBlock {
    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");

    private final ICableTier tier;

    public EnergyCableBlock(ICableTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(SOUTH, false)
                .setValue(EAST, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false));
    }

    public ICableTier getTier() {
        return tier;
    }

    public static BooleanProperty propertyFor(Direction dir) {
        return switch (dir) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    public static boolean hasArm(BlockState state, Direction dir) {
        return state.getValue(propertyFor(dir));
    }

    public static BlockState applyArms(BlockState state, boolean[] visible) {
        BlockState out = state;
        for (Direction d : Direction.values()) {
            out = out.setValue(propertyFor(d), visible[d.ordinal()]);
        }
        return out;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean[] arms = new boolean[6];
        for (Direction d : Direction.values()) {
            arms[d.ordinal()] = hasArm(state, d);
        }
        return CableShapes.buildShape(arms);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergyCableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, pos, st, be) -> {
            if (be instanceof EnergyCableBlockEntity cable) {
                cable.serverTick();
            }
        };
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable) {
            cable.refreshConnectionsAndState();
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable) {
            cable.refreshConnectionsAndState();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof JkeWrenchItem) || !player.isShiftKeyDown()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        WrenchMode wrenchMode = JkeWrenchItem.getWrenchMode(stack);
        if (wrenchMode.isEmpty()) {
            return ItemInteractionResult.SUCCESS;
        }
        if (wrenchMode.isRotate()) {
            // Cables do not have a block facing to rotate
            return ItemInteractionResult.SUCCESS;
        }
        if (wrenchMode.getPortType() != PortType.ENERGY) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable) {
            Vec3 eye = player.getEyePosition().subtract(pos.getX(), pos.getY(), pos.getZ());
            Vec3 hit = hitResult.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
            Vec3 dirVec = hit.subtract(eye).normalize().scale(6.0);
            CableShapes.HitPart part = CableShapes.raycastPart(eye, eye.add(dirVec), cable.getVisibleArmsArray(), hitResult.getDirection());
            Direction targetSide = part.face();
            CableSideMode next = cable.cycleSideMode(targetSide);
            ChatFormatting color = switch (next) {
                case INPUT -> ChatFormatting.AQUA;
                case OUTPUT -> ChatFormatting.GOLD;
                case DISABLED -> ChatFormatting.RED;
                case NORMAL -> ChatFormatting.GREEN;
            };
            player.displayClientMessage(
                    Component.literal("ENERGY " + targetSide.getName().toUpperCase() + " -> " + next.getDisplayName()).withStyle(color),
                    true
            );
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
