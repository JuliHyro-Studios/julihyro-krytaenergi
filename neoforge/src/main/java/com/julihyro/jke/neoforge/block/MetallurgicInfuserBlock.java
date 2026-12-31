package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.block.IWrenchRotatable;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.energy.WrenchMode;
import com.julihyro.jke.api.machine.IMachineTier;
import com.julihyro.jke.core.machine.CoreMachineTier;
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
 * Tiered Metallurgic Infuser block supporting Energy and Item (with nested Extra child sub-ports)
 * via JKE Wrench modes and Side Config.
 */
public final class MetallurgicInfuserBlock extends Block implements EntityBlock, IWrenchRotatable {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private final IMachineTier tier;

    public MetallurgicInfuserBlock(Properties properties) {
        this(CoreMachineTier.BASIC, properties);
    }

    public MetallurgicInfuserBlock(IMachineTier tier, Properties properties) {
        super(properties);
        this.tier = tier == null ? CoreMachineTier.BASIC : tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public IMachineTier getTier() {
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
        return new MetallurgicInfuserBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, pos, st, be) -> {
            if (be instanceof MetallurgicInfuserBlockEntity machine) {
                machine.serverTick();
            }
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player && level.getBlockEntity(pos) instanceof MetallurgicInfuserBlockEntity machine) {
            if (machine.getOwnerUuid() == null) {
                machine.setOwner(player.getUUID(), player.getGameProfile().getName());
            }
            var ups = stack.get(JkeRegistries.STORED_UPGRADES.get());
            if (ups != null && !ups.isEmpty()) {
                machine.getProcessor().getMutableInstalledUpgrades().clear();
                machine.getProcessor().getMutableInstalledUpgrades().putAll(ups);
                machine.getProcessor().recomputeStats();
            }
            Long storedFe = stack.get(JkeRegistries.STORED_FE.get());
            if (storedFe != null && storedFe > 0L) {
                machine.getProcessor().setStoredFe(storedFe);
            }
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MetallurgicInfuserBlockEntity machine) {
            return List.of(machine.createDropStack());
        }
        return super.getDrops(state, params);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof MetallurgicInfuserBlockEntity machine) {
                Containers.dropContents(level, pos, machine.getInventory());
                Containers.dropContents(level, pos, machine.getEnergyItemSlots());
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
            if (!level.isClientSide && mode != null && level.getBlockEntity(pos) instanceof MetallurgicInfuserBlockEntity machine) {
                if (!machine.supportsPortType(mode)) {
                    return ItemInteractionResult.SUCCESS;
                }
                String label = machine.cycleFaceChannel(mode, FaceConversion.toJkeFace(hitResult.getDirection()), false);
                player.displayClientMessage(
                        Component.literal(mode.getDisplayName().toUpperCase() + " "
                                + hitResult.getDirection().getName().toUpperCase() + " -> " + label),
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
            if (level.getBlockEntity(pos) instanceof MetallurgicInfuserBlockEntity machine) {
                if (!machine.canAccess(serverPlayer.getUUID(), serverPlayer.hasPermissions(2))) {
                    serverPlayer.displayClientMessage(Component.literal("Locked by " + machine.getOwnerName() + " (" + machine.getSecurityMode().getDisplayName() + ")"), true);
                    return InteractionResult.CONSUME;
                }
                serverPlayer.openMenu(machine, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
