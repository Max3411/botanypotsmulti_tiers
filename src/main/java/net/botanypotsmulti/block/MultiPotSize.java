package net.botanypotsmulti.block;

/**
 * The available multi pot sizes. The soil area of a pot is split into a grid of {@code cols} x {@code rows} cells and
 * every cell is a fully independent botany pot (own soil and seed). All cells of a block share one harvest tool and one
 * output storage.
 */
public enum MultiPotSize {
    TWIN("twin", 2, 2, 1),
    QUAD("quad", 4, 2, 2),
    OCTO("octo", 8, 4, 2),
    HEXA("hexa", 16, 4, 4);

    /** The soil area of the pot model, in block units (3 to 13 pixels out of 16). */
    public static final float INNER_ORIGIN = 3f / 16f;
    public static final float INNER_SIZE = 10f / 16f;

    private final String name;
    private final int slots;
    private final int cols;
    private final int rows;

    MultiPotSize(String name, int slots, int cols, int rows) {
        this.name = name;
        this.slots = slots;
        this.cols = cols;
        this.rows = rows;
    }

    public String getName() {
        return this.name;
    }

    public int slots() {
        return this.slots;
    }

    public int cols() {
        return this.cols;
    }

    public int rows() {
        return this.rows;
    }

    /**
     * The number of rows of four cells in the menu. Each one is shown as a row of seed slots above a row of soil slots.
     */
    public int groups() {
        return (this.slots + 3) / 4;
    }

    public int storageRows() {
        return this.groups() * 2;
    }

    public int storageSlots() {
        return this.storageRows() * 4;
    }

    /**
     * Gets the cell at a position relative to the block. Both values are in the range 0 to 1.
     */
    public int indexAt(double localX, double localZ) {
        final double u = (localX - INNER_ORIGIN) / INNER_SIZE;
        final double v = (localZ - INNER_ORIGIN) / INNER_SIZE;
        final int col = Math.max(0, Math.min(this.cols - 1, (int) Math.floor(u * this.cols)));
        final int row = Math.max(0, Math.min(this.rows - 1, (int) Math.floor(v * this.rows)));
        return row * this.cols + col;
    }
}
