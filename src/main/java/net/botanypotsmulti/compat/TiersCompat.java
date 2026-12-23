package net.botanypotsmulti.compat;

import com.ultramega.botanypotstiers.common.impl.PotTier;
import com.ultramega.botanypotstiers.common.impl.item.UpgradeItem;
import net.botanypotsmulti.block.MultiBotanyPotBlock;
import net.botanypotsmulti.block.MultiTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Integration with Botany Pots Tiers. This is the only class that touches Botany Pots Tiers classes and it is only
 * ever called after {@link #isLoaded()} returned true, so the mod stays optional.
 */
public final class TiersCompat {
    public static final String MOD_ID = "botanypotstiers";

    private TiersCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    @Nullable
    private static PotTier upgradeTier(ItemStack stack) {
        if (!(stack.getItem() instanceof UpgradeItem)) {
            return null;
        }
        final String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for (PotTier tier : PotTier.values()) {
            if (path.equals(tier.getName() + "_upgrade")) {
                return tier;
            }
        }
        return null;
    }

    private static PotTier potTier(MultiTier tier) {
        final PotTier[] tiers = PotTier.values();
        return tiers[Math.min(tier.ordinal() - 1, tiers.length - 1)];
    }

    public static float getSpeedMultiplier(MultiTier tier) {
        return tier == MultiTier.NONE ? 0f : potTier(tier).getSpeedMultiplier();
    }

    public static float getOutputMultiplier(MultiTier tier) {
        return tier == MultiTier.NONE ? 0f : potTier(tier).getOutputMultiplier();
    }

    /**
     * Handles a Botany Pots Tiers upgrade item used on a multi pot. The upgrade item of that mod would otherwise try
     * to replace the pot with a block that does not exist, so the click is always taken over here.
     */
    public static void handleUpgrade(PlayerInteractEvent.RightClickBlock event) {
        final ItemStack stack = event.getItemStack();
        final PotTier itemTier = upgradeTier(stack);
        if (itemTier == null) {
            return;
        }
        final Level level = event.getLevel();
        final BlockPos pos = event.getPos();
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MultiBotanyPotBlock)) {
            return;
        }

        event.setCanceled(true);
        final MultiTier current = state.getValue(MultiBotanyPotBlock.TIER);
        // Same rule as the upgrade items: a pot takes the tier right after its current one.
        if (current.ordinal() != itemTier.ordinal() || itemTier.ordinal() + 1 >= MultiTier.values().length) {
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(MultiBotanyPotBlock.TIER, MultiTier.values()[itemTier.ordinal() + 1]), 3);
            final Player player = event.getEntity();
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
