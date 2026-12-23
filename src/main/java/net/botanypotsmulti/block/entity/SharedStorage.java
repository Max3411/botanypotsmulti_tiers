package net.botanypotsmulti.block.entity;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The output storage that is shared by every pot of a hopper multi pot.
 */
public class SharedStorage implements Container {
    private final NonNullList<ItemStack> items;
    private final Runnable onChanged;

    public SharedStorage(int size, Runnable onChanged) {
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
        this.onChanged = onChanged;
    }

    public NonNullList<ItemStack> items() {
        return this.items;
    }

    /**
     * Inserts as much of the stack as possible.
     *
     * @return The part of the stack that did not fit.
     */
    public ItemStack insert(ItemStack stack) {
        ItemStack remaining = stack.copy();
        // Merge with existing stacks first.
        for (int i = 0; i < this.items.size() && !remaining.isEmpty(); i++) {
            final ItemStack existing = this.items.get(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                final int limit = Math.min(existing.getMaxStackSize(), this.getMaxStackSize());
                final int moved = Math.min(remaining.getCount(), limit - existing.getCount());
                if (moved > 0) {
                    existing.grow(moved);
                    remaining.shrink(moved);
                    this.setChanged();
                }
            }
        }
        // Then use empty slots.
        for (int i = 0; i < this.items.size() && !remaining.isEmpty(); i++) {
            if (this.items.get(i).isEmpty()) {
                final int moved = Math.min(remaining.getCount(), Math.min(remaining.getMaxStackSize(), this.getMaxStackSize()));
                this.items.set(i, remaining.split(moved));
                this.setChanged();
            }
        }
        return remaining;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @NotNull
    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @NotNull
    @Override
    public ItemStack removeItem(int slot, int amount) {
        final ItemStack removed = ContainerHelper.removeItem(this.items, slot, amount);
        if (!removed.isEmpty()) {
            this.setChanged();
        }
        return removed;
    }

    @NotNull
    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public void setChanged() {
        this.onChanged.run();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }
}
