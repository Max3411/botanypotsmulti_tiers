package net.botanypotsmulti.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.botanypotsmulti.BotanyPotsMultiMod;
import net.botanypotsmulti.block.MultiPotSize;
import net.botanypotsmulti.block.entity.MultiBotanyPotBlockEntity;
import net.darkhax.bookshelf.common.api.function.CachedSupplier;
import net.darkhax.bookshelf.common.api.menu.slot.InputSlot;
import net.darkhax.bookshelf.common.api.menu.slot.OutputSlot;
import net.darkhax.botanypots.common.api.data.recipes.crop.Crop;
import net.darkhax.botanypots.common.api.data.recipes.soil.Soil;
import net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity;
import net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity;
import net.darkhax.botanypots.common.impl.block.menu.BotanyPotMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One menu for the whole multi pot: seed and soil slots of every cell, one shared harvest tool (hoppers) and the shared
 * output storage (hoppers).
 */
public class MultiBotanyPotMenu extends AbstractContainerMenu {
    private static final Map<String, CachedSupplier<MenuType<MultiBotanyPotMenu>>> TYPES = new HashMap<>();

    public static String menuName(MultiPotSize size, boolean hopper) {
        return size.getName() + (hopper ? "_hopper_menu" : "_basic_menu");
    }

    public static CachedSupplier<MenuType<MultiBotanyPotMenu>> type(MultiPotSize size, boolean hopper) {
        return TYPES.computeIfAbsent(menuName(size, hopper), name -> CachedSupplier.cache(() -> BuiltInRegistries.MENU.get(BotanyPotsMultiMod.id(name))).cast());
    }

    public static MultiBotanyPotMenu client(MultiPotSize size, boolean hopper, int containerId, Inventory playerInv) {
        return new MultiBotanyPotMenu(type(size, hopper).get(), containerId, playerInv, size, hopper, null);
    }

    public static MultiBotanyPotMenu server(int containerId, Inventory playerInv, MultiBotanyPotBlockEntity pot) {
        return new MultiBotanyPotMenu(type(pot.getSize(), pot.isHopper()).get(), containerId, playerInv, pot.getSize(), pot.isHopper(), pot);
    }

    private final MultiPotLayout layout;
    @Nullable
    private final MultiBotanyPotBlockEntity owner;
    private final int storageStart;
    private final int inventoryStart;
    private final int toolSlot;

    public MultiBotanyPotMenu(MenuType<?> type, int containerId, Inventory playerInv, MultiPotSize size, boolean hopper, @Nullable MultiBotanyPotBlockEntity owner) {
        super(type, containerId);
        this.layout = new MultiPotLayout(size, hopper);
        this.owner = owner;

        final List<Container> cells = new ArrayList<>();
        for (int i = 0; i < size.slots(); i++) {
            cells.add(owner != null ? owner.pots().get(i) : new SimpleContainer(AbstractBotanyPotBlockEntity.SLOT_COUNT));
        }
        final Container storage = owner != null ? owner.getStorage() : new SimpleContainer(size.storageSlots());

        // Slots 2n and 2n + 1: the seed and soil slot of cell n.
        for (int i = 0; i < size.slots(); i++) {
            this.addSlot(new InputSlot(cells.get(i), BotanyPotBlockEntity.SEED_SLOT, this.layout.cellX(i), this.layout.seedY(i), BotanyPotMenu.EMPTY_SLOT_SEED));
            this.addSlot(new InputSlot(cells.get(i), BotanyPotBlockEntity.SOIL_SLOT, this.layout.cellX(i), this.layout.soilY(i), BotanyPotMenu.EMPTY_SLOT_SOIL));
        }

        // The harvest tool of the first pot is shared by all pots.
        if (hopper) {
            this.toolSlot = this.slots.size();
            this.addSlot(new InputSlot(cells.get(0), BotanyPotBlockEntity.TOOL_SLOT, MultiPotLayout.TOOL_X, MultiPotLayout.TOOL_Y, BotanyPotMenu.EMPTY_SLOT_HOE, stack -> stack.is(BotanyPotMenu.HARVEST_ITEM)));
        }
        else {
            this.toolSlot = -1;
        }

        this.storageStart = this.slots.size();
        if (hopper) {
            for (int i = 0; i < size.storageSlots(); i++) {
                this.addSlot(new OutputSlot(storage, i, this.layout.storageX(i), this.layout.storageY(i)));
            }
        }

        this.inventoryStart = this.slots.size();
        final int invY = this.layout.inventoryY();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(playerInv, x + y * 9 + 9, 8 + x * 18, invY + y * 18));
            }
        }
        for (int x = 0; x < 9; x++) {
            this.addSlot(new Slot(playerInv, x, 8 + x * 18, invY + 58));
        }
    }

    public MultiPotLayout getLayout() {
        return this.layout;
    }

    @NotNull
    @Override
    public ItemStack quickMoveStack(@NotNull Player player, int index) {
        final Slot clicked = this.slots.get(index);
        if (!clicked.hasItem()) {
            return ItemStack.EMPTY;
        }
        final ItemStack stack = clicked.getItem();
        final ItemStack original = stack.copy();
        final int end = this.slots.size();

        if (index < this.inventoryStart) {
            // From the pot to the player.
            if (!this.moveItemStackTo(stack, this.inventoryStart, end, true)) {
                return ItemStack.EMPTY;
            }
        }
        else if (this.tryInsertIntoPot(stack, player.level())) {
            if (stack.isEmpty()) {
                clicked.set(ItemStack.EMPTY);
            }
            else {
                clicked.setChanged();
            }
            return ItemStack.EMPTY;
        }
        else if (index < end - 9) {
            if (!this.moveItemStackTo(stack, end - 9, end, false)) {
                return ItemStack.EMPTY;
            }
        }
        else if (!this.moveItemStackTo(stack, this.inventoryStart, end - 9, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            clicked.set(ItemStack.EMPTY);
        }
        else {
            clicked.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        clicked.onTake(player, stack);
        return original;
    }

    /**
     * Tries to place one item of the stack into a free tool, soil or seed slot.
     */
    private boolean tryInsertIntoPot(ItemStack stack, Level level) {
        if (this.owner == null) {
            return false;
        }
        if (this.toolSlot >= 0 && stack.is(BotanyPotMenu.HARVEST_ITEM) && !this.slots.get(this.toolSlot).hasItem()) {
            this.slots.get(this.toolSlot).set(stack.split(1));
            return true;
        }
        final List<BotanyPotBlockEntity> pots = this.owner.pots();
        for (int i = 0; i < pots.size(); i++) {
            final Slot soilSlot = this.slots.get(i * 2 + 1);
            if (!soilSlot.hasItem() && Objects.requireNonNull(Soil.CACHE.apply(level)).lookup(stack, pots.get(i).getRecipeContext(), level) != null) {
                soilSlot.set(stack.split(1));
                return true;
            }
        }
        for (int i = 0; i < pots.size(); i++) {
            final Slot seedSlot = this.slots.get(i * 2);
            if (!seedSlot.hasItem() && Objects.requireNonNull(Crop.CACHE.apply(level)).lookup(stack, pots.get(i).getRecipeContext(), level) != null) {
                seedSlot.set(stack.split(1));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (this.owner == null) {
            return true;
        }
        final Level level = this.owner.getLevel();
        if (level == null || this.owner.isRemoved() || level.getBlockEntity(this.owner.getBlockPos()) != this.owner) {
            return false;
        }
        return player.distanceToSqr(this.owner.getBlockPos().getX() + 0.5, this.owner.getBlockPos().getY() + 0.5, this.owner.getBlockPos().getZ() + 0.5) <= 64.0;
    }
}
