package net.botanypotsmulti.compat;

import net.botanypotsmulti.block.MultiBotanyPotBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class MultiPotEvents {
    private MultiPotEvents() {
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().getBlockState(event.getPos()).getBlock() instanceof MultiBotanyPotBlock && TiersCompat.isLoaded()) {
            TiersCompat.handleUpgrade(event);
        }
    }
}
