package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.capacitor.ICapacitorTier;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.energy.WrenchMode;
import com.julihyro.jke.neoforge.item.CapacitorBlockItem;
import com.julihyro.jke.neoforge.item.JkeWrenchItem;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import com.julihyro.jke.neoforge.util.FaceConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Capacitor block with minimal BlockState (only horizontal FACING).
 * Silently ignores unsupported Wrench modes (such as Item mode).
 */
public final class CapacitorBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private final ICapacitorTier tier;

    public CapacitorBlock(ICapacitorTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public ICapacitorTier getTier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CapacitorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, pos, st, be) -> {
            if (be instanceof CapacitorBlockEntity cap) {
                cap.serverTick();
            }
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CapacitorBlockEntity cap) {
            if (placer instanceof Player player && cap.getOwnerUuid() == null) {
                cap.setOwner(player.getUUID(), player.getGameProfile().getName());
            }
            long itemFe = CapacitorBlockItem.getStoredFe(stack);
            cap.getNodeState().setStoredFe(itemFe);
            var ups = stack.get(JkeRegistries.STORED_UPGRADES.get());
            if (ups != null && !ups.isEmpty()) {
                cap.getNodeState().getMutableInstalledUpgrades().clear();
                cap.getNodeState().getMutableInstalledUpgrades().putAll(ups);
                cap.getNodeState().recomputeStats();
            }
            cap.registerInEngine();
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CapacitorBlockEntity cap) {
            return List.of(cap.createDropStack());
        }
        return super.getDrops(state, params);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof CapacitorBlockEntity cap) {
                Containers.dropContents(level, pos, cap.getEnergyItemSlots());
                cap.unregisterFromEngine();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof JkeWrenchItem && player.isShiftKeyDown()) {
            WrenchMode wrenchMode = JkeWrenchItem.getWrenchMode(stack);
            if (wrenchMode.isEmpty()) {
                return ItemInteractionResult.SUCCESS;
            }
            if (wrenchMode.isRotate()) {
                if (!level.isClientSide) {
                    JkeWrenchItem.tryRotate(level, pos, state, player);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            PortType mode = wrenchMode.getPortType();
            if (!level.isClientSide && mode != null && level.getBlockEntity(pos) instanceof CapacitorBlockEntity cap) {
                if (!cap.supportsPortType(mode)) {
                    return ItemInteractionResult.SUCCESS;
                }
                PortMode next = cap.cyclePortMode(FaceConversion.toJkeFace(hitResult.getDirection()));
                player.displayClientMessage(
                        Component.literal(mode.getDisplayName().toUpperCase() + " "
                                + hitResult.getDirection().getName().toUpperCase() + " -> " + next.name()),
                        true
                );
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof CapacitorBlockEntity cap) {
                if (!cap.canAccess(serverPlayer.getUUID(), serverPlayer.hasPermissions(2))) {
                    serverPlayer.displayClientMessage(Component.literal("Locked by " + cap.getOwnerName() + " (" + cap.getSecurityMode().getDisplayName() + ")"), true);
                    return InteractionResult.CONSUME;
                }
                serverPlayer.openMenu(cap, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
