package net.botanypotsmulti.block;

import net.botanypotsmulti.block.entity.MultiBotanyPotBlockEntity;
import net.botanypotsmulti.compat.TiersCompat;
import net.darkhax.botanypots.common.api.context.BlockEntityContext;
import net.darkhax.botanypots.common.api.context.BotanyPotContext;
import net.darkhax.botanypots.common.api.data.recipes.crop.Crop;
import net.darkhax.botanypots.common.api.data.recipes.soil.Soil;
import net.darkhax.botanypots.common.api.data.recipes.fertilizer.Fertilizer;
import net.darkhax.botanypots.common.api.data.recipes.interaction.PotInteraction;
import net.darkhax.botanypots.common.impl.block.BotanyPotBlock;
import net.darkhax.botanypots.common.impl.block.PotType;
import net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MultiBotanyPotBlock extends BotanyPotBlock {
    public static final EnumProperty<MultiTier> TIER = EnumProperty.create("tier", MultiTier.class);

    private final MultiPotSize size;

    public MultiBotanyPotBlock(MapColor color, PotType type, MultiPotSize size) {
        super(color, type);
        this.size = size;
    }

    public MultiPotSize getSize() {
        return this.size;
    }

    @Override
    protected void createBlockStateDefinition(@NotNull StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TIER);
    }

    /**
     * Gets the tier of the pot, which is always NONE when Botany Pots Tiers is not installed.
     */
    private static MultiTier tierOf(BotanyPotContext context) {
        if (context instanceof BlockEntityContext ctx && TiersCompat.isLoaded()) {
            return ctx.pot().getBlockState().getValue(TIER);
        }
        return MultiTier.NONE;
    }

    @Override
    public float getGrowthModifier(BotanyPotContext context, Level level, Crop crop, @Nullable Soil soil) {
        final MultiTier tier = tierOf(context);
        return tier == MultiTier.NONE ? 0f : TiersCompat.getSpeedMultiplier(tier);
    }

    @Override
    public float getYieldModifier(BotanyPotContext context, Level level, Crop crop, @Nullable Soil soil) {
        final MultiTier tier = tierOf(context);
        return tier == MultiTier.NONE ? 0f : TiersCompat.getOutputMultiplier(tier);
    }

    @NotNull
    @Override
    protected ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof MultiBotanyPotBlockEntity multi)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        // Work out which of the pots was clicked.
        final Vec3 local = hitResult.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        final BotanyPotBlockEntity pot = multi.getPot(this.size.indexAt(local.x, local.z));

        if (this.type != PotType.WAXED) {
            final BlockEntityContext context = new BlockEntityContext(pot, player, hand);

            // Harvest basic pots
            if (this.type == PotType.BASIC && pot.canHarvest()) {
                pot.growthTime.reset();
                if (level instanceof ServerLevel) {
                    pot.getOrInvalidateCrop().onHarvest(pot.getRecipeContext(), level, dropOutput -> Block.popResource(level, pos, dropOutput));
                    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(pot.getBlockState()));
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }

            // Fertilizer
            final RecipeHolder<Fertilizer> fertilizer = Fertilizer.getFertilizer(level, context, player.getItemInHand(hand));
            if (fertilizer != null && fertilizer.value().matches(context, level)) {
                fertilizer.value().apply(context, level);
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }

            // Pot Interaction
            final RecipeHolder<PotInteraction> interaction = PotInteraction.getInteraction(level, context, player.getItemInHand(hand));
            if (interaction != null && interaction.value().matches(context, level)) {
                interaction.value().apply(context);
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        // One menu for the whole block
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        player.openMenu(multi);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return createTickerHelper(type, MultiBotanyPotBlockEntity.TYPE.get(), MultiBotanyPotBlockEntity::tickAll);
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new MultiBotanyPotBlockEntity(pos, state);
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MultiBotanyPotBlockEntity multi) {
            // The parent drops the first pot, drop the contents of all the other pots and the shared storage here.
            for (BotanyPotBlockEntity extra : multi.extraPots()) {
                Containers.dropContents(level, pos, extra);
            }
            Containers.dropContents(level, pos, multi.getStorage());
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public int getAnalogOutputSignal(@NotNull BlockState state, Level level, @NotNull BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MultiBotanyPotBlockEntity multi ? multi.getMaxComparatorLevel() : 0;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull List<Component> components, @NotNull TooltipFlag flag) {
        components.add(Component.translatable("tooltip.botanypotsmulti.slots", this.size.slots()).withStyle(ChatFormatting.AQUA));
        components.add(Component.translatable("tooltip.botanypotsmulti.click").withStyle(ChatFormatting.GRAY));
        components.add(Component.translatable("tooltip.botanypotsmulti.harvest").withStyle(ChatFormatting.GRAY));
    }
}
