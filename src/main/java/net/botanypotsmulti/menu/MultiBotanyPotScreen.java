package net.botanypotsmulti.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the multi pot menu without a texture: seed slots (yellow) above soil slots (orange) on the left and the shared
 * output storage on the right.
 */
public class MultiBotanyPotScreen extends AbstractContainerScreen<MultiBotanyPotMenu> {
    private static final int SEED_TINT = 0xFFB5A93A;
    private static final int SOIL_TINT = 0xFFB87A32;
    private static final int PLAIN = 0xFF8B8B8B;

    private final MultiPotLayout layout;

    public MultiBotanyPotScreen(MultiBotanyPotMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.layout = menu.getLayout();
        this.imageWidth = MultiPotLayout.WIDTH;
        this.imageHeight = this.layout.height();
        this.inventoryLabelY = this.layout.inventoryY() - 11;
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float delta, int mouseX, int mouseY) {
        final int x = this.leftPos;
        final int y = this.topPos;
        panel(graphics, x, y, this.imageWidth, this.imageHeight);

        for (int i = 0; i < this.layout.size().slots(); i++) {
            slotFrame(graphics, x + this.layout.cellX(i), y + this.layout.seedY(i), SEED_TINT);
            slotFrame(graphics, x + this.layout.cellX(i), y + this.layout.soilY(i), SOIL_TINT);
        }
        if (this.layout.hopper()) {
            slotFrame(graphics, x + MultiPotLayout.TOOL_X, y + MultiPotLayout.TOOL_Y, PLAIN);
            for (int i = 0; i < this.layout.size().storageSlots(); i++) {
                slotFrame(graphics, x + this.layout.storageX(i), y + this.layout.storageY(i), PLAIN);
            }
        }
        final int invY = this.layout.inventoryY();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slotFrame(graphics, x + 8 + col * 18, y + invY + row * 18, PLAIN);
            }
        }
        for (int col = 0; col < 9; col++) {
            slotFrame(graphics, x + 8 + col * 18, y + invY + 58, PLAIN);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float tickDelta) {
        super.render(graphics, mouseX, mouseY, tickDelta);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, 0xFF555555);
    }

    /**
     * Draws the frame of one slot, {@code x} and {@code y} being the position of the slot's item.
     */
    private static void slotFrame(GuiGraphics g, int x, int y, int inner) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFFFFFFFF);
        g.fill(x - 1, y - 1, x + 16, y + 16, 0xFF373737);
        g.fill(x, y, x + 16, y + 16, inner);
    }
}
