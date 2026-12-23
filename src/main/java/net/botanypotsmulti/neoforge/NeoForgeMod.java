package net.botanypotsmulti.neoforge;

import java.util.ArrayList;
import java.util.List;

import net.botanypotsmulti.BotanyPotsMultiMod;
import net.botanypotsmulti.block.entity.MultiBotanyPotBlockEntity;
import net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.botanypotsmulti.compat.MultiPotEvents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

@Mod(BotanyPotsMultiMod.MOD_ID)
public class NeoForgeMod {
    public NeoForgeMod(IEventBus bus) {
        bus.addListener(NeoForgeMod::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(MultiPotEvents::onRightClickBlock);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MultiBotanyPotBlockEntity.TYPE.get(), (be, side) -> {
            if (side == Direction.DOWN && be instanceof MultiBotanyPotBlockEntity multi) {
                // Expose the output storage of every pot in the block as one big inventory.
                final List<IItemHandlerModifiable> handlers = new ArrayList<>();
                // Extract-only view of the shared storage.
                handlers.add(new InvWrapper(multi.getStorage()) {
                    @Override
                    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                        return stack;
                    }
                });
                for (BotanyPotBlockEntity pot : multi.pots()) {
                    handlers.add(new SidedInvWrapper(pot, Direction.DOWN));
                }
                return new CombinedInvWrapper(handlers.toArray(new IItemHandlerModifiable[0]));
            }
            return null;
        });
    }
}
