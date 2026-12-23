package net.botanypotsmulti.menu;

import net.botanypotsmulti.block.MultiPotSize;

/**
 * Shared slot layout of the multi pot menu and screen (coordinates relative to the top left of the menu).
 * Cells are shown four per group: a row of seed slots above a row of soil slots.
 */
public record MultiPotLayout(MultiPotSize size, boolean hopper) {
    public static final int WIDTH = 176;
    public static final int BODY_TOP = 26;
    public static final int CELL_PITCH_X = 20;
    public static final int GROUP_HEIGHT = 40;
    public static final int STORAGE_X = 102;
    public static final int TOOL_X = 156;
    public static final int TOOL_Y = 5;

    public int cellX(int cell) {
        return 8 + (cell % 4) * CELL_PITCH_X;
    }

    public int seedY(int cell) {
        return BODY_TOP + (cell / 4) * GROUP_HEIGHT;
    }

    public int soilY(int cell) {
        return this.seedY(cell) + 19;
    }

    public int storageX(int slot) {
        return STORAGE_X + (slot % 4) * 18;
    }

    public int storageY(int slot) {
        return BODY_TOP + (slot / 4) * 18;
    }

    public int bodyHeight() {
        final int left = this.size.groups() * GROUP_HEIGHT - 2;
        final int right = this.hopper ? this.size.storageRows() * 18 : 0;
        return Math.max(left, right);
    }

    public int inventoryY() {
        return BODY_TOP + this.bodyHeight() + 14;
    }

    public int height() {
        return this.inventoryY() + 82;
    }
}
