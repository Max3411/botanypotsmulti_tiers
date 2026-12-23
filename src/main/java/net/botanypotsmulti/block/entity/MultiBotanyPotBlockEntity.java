package net.botanypotsmulti.block.entity;

import java.util.ArrayList;
import java.util.List;

import net.botanypotsmulti.BotanyPotsMultiMod;
import net.botanypotsmulti.block.MultiBotanyPotBlock;
import net.botanypotsmulti.block.MultiPotSize;
import net.botanypotsmulti.menu.MultiBotanyPotMenu;
import net.darkhax.bookshelf.common.api.function.CachedSupplier;
import net.darkhax.bookshelf.common.api.service.Services;
import net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * A botany pot that holds several independent pots. This block entity IS the first pot (so everything in Botany Pots
 * that looks up a {@link BotanyPotBlockEntity} at the block position keeps working) and additionally owns
 * {@code size - 1} extra pots. All of them are ticked, saved and synced together.
 * <p>
 * Hopper variants collect the output of every pot into one {@link SharedStorage} and the cells share the harvest tool
 * of the first pot.
 */
public class MultiBotanyPotBlockEntity extends BotanyPotBlockEntity {
    public static final CachedSupplier<BlockEntityType<BotanyPotBlockEntity>> TYPE = CachedSupplier.of(BuiltInRegistries.BLOCK_ENTITY_TYPE, BotanyPotsMultiMod.id("multi_botany_pot")).cast();

    private final MultiPotSize size;
    private final ExtraPot[] extras;
    private final SharedStorage storage;
    private int storageExportCooldown = 0;

    public MultiBotanyPotBlockEntity(BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
        this.size = state.getBlock() instanceof MultiBotanyPotBlock block ? block.getSize() : MultiPotSize.TWIN;
        this.extras = new ExtraPot[this.size.slots() - 1];
        for (int i = 0; i < this.extras.length; i++) {
            this.extras[i] = new ExtraPot(this, pos, state);
        }
        this.storage = new SharedStorage(this.size.storageSlots(), this::setChanged);
    }

    public static void tickAll(Level level, BlockPos pos, BlockState state, BotanyPotBlockEntity pot) {
        BotanyPotBlockEntity.tickPot(level, pos, state, pot);
        if (pot instanceof MultiBotanyPotBlockEntity multi) {
            for (ExtraPot extra : multi.extras) {
                if (extra.getLevel() == null) {
                    extra.setLevel(level);
                }
                BotanyPotBlockEntity.tickPot(level, pos, state, extra);
            }
            multi.tickStorage(level);
        }
    }

    /**
     * Moves the output of every pot into the shared storage and exports the storage to the inventory below.
     */
    private void tickStorage(Level level) {
        if (!this.isHopper() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (BotanyPotBlockEntity cell : this.pots()) {
            for (int slot : STORAGE_SLOTS) {
                final ItemStack stack = cell.getItem(slot);
                if (!stack.isEmpty()) {
                    final ItemStack remainder = this.storage.insert(stack);
                    if (remainder.getCount() != stack.getCount()) {
                        cell.setItem(slot, remainder);
                    }
                }
            }
        }
        if (this.storageExportCooldown > 0) {
            this.storageExportCooldown--;
            return;
        }
        this.storageExportCooldown = 8;
        final BlockPos below = this.getBlockPos().below();
        if (!serverLevel.getBlockState(below).isAir()) {
            for (int slot = 0; slot < this.storage.getContainerSize(); slot++) {
                final ItemStack stack = this.storage.getItem(slot);
                if (!stack.isEmpty()) {
                    this.storage.setItem(slot, Services.GAMEPLAY.inventoryInsert(serverLevel, below, Direction.UP, stack));
                }
            }
        }
    }

    public MultiPotSize getSize() {
        return this.size;
    }

    public SharedStorage getStorage() {
        return this.storage;
    }

    /**
     * Gets every pot in this block, the first entry being this block entity itself.
     */
    public List<BotanyPotBlockEntity> pots() {
        final List<BotanyPotBlockEntity> pots = new ArrayList<>(this.extras.length + 1);
        pots.add(this);
        pots.addAll(List.of(this.extras));
        return pots;
    }

    public List<BotanyPotBlockEntity> extraPots() {
        return List.of(this.extras);
    }

    public BotanyPotBlockEntity getPot(int index) {
        return index <= 0 || index > this.extras.length ? this : this.extras[index - 1];
    }

    public int getMaxComparatorLevel() {
        int max = this.comparatorLevel;
        for (ExtraPot extra : this.extras) {
            max = Math.max(max, extra.comparatorLevel);
        }
        return max;
    }

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        for (ExtraPot extra : this.extras) {
            extra.setLevel(level);
        }
    }

    @NotNull
    @Override
    protected AbstractContainerMenu createMenu(int containerId, @NotNull Inventory playerInv) {
        return MultiBotanyPotMenu.server(containerId, playerInv, this);
    }

    @NotNull
    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.botanypotsmulti.multi_pot");
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        final ListTag list = tag.getList("extra_pots", Tag.TAG_COMPOUND);
        for (int i = 0; i < this.extras.length && i < list.size(); i++) {
            this.extras[i].loadAdditional(list.getCompound(i), registries);
        }
        ContainerHelper.loadAllItems(tag.getCompound("shared_storage"), this.storage.items(), registries);
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        final ListTag list = new ListTag();
        for (ExtraPot extra : this.extras) {
            list.add(extra.saveCustomOnly(registries));
        }
        tag.put("extra_pots", list);
        final CompoundTag storageTag = new CompoundTag();
        ContainerHelper.saveAllItems(storageTag, this.storage.items(), registries);
        tag.put("shared_storage", storageTag);
    }

    @NotNull
    @Override
    public CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        // The parent already trims the output storage from the first pot, do the same for every extra pot.
        final CompoundTag tag = super.getUpdateTag(registries);
        final ListTag list = new ListTag();
        for (ExtraPot extra : this.extras) {
            list.add(extra.getUpdateTag(registries));
        }
        tag.put("extra_pots", list);
        tag.remove("shared_storage");
        return tag;
    }

    /**
     * One of the additional pots of a multi pot. It is never placed in the world by itself, the owning
     * {@link MultiBotanyPotBlockEntity} ticks, saves and syncs it.
     */
    public static class ExtraPot extends BotanyPotBlockEntity {
        private final MultiBotanyPotBlockEntity owner;

        public ExtraPot(MultiBotanyPotBlockEntity owner, BlockPos pos, BlockState state) {
            super(MultiBotanyPotBlockEntity.TYPE, pos, state);
            this.owner = owner;
        }

        @NotNull
        @Override
        public BlockState getBlockState() {
            // Always use the current state of the block (tier, facing, ...) instead of the one from when it was created.
            return this.owner != null ? this.owner.getBlockState() : super.getBlockState();
        }

        @NotNull
        @Override
        public ItemStack getHarvestItem() {
            // All pots of a multi pot share the harvest tool of the first pot.
            return this.owner.getHarvestItem();
        }

        @Override
        public boolean stillValid(@NotNull Player player) {
            final Level level = this.owner.getLevel();
            final BlockPos ownerPos = this.owner.getBlockPos();
            if (level == null || level.getBlockEntity(ownerPos) != this.owner) {
                return false;
            }
            return player.distanceToSqr(ownerPos.getX() + 0.5, ownerPos.getY() + 0.5, ownerPos.getZ() + 0.5) <= 64.0;
        }
    }
}
