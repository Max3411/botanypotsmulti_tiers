package net.botanypotsmulti.block;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * The tier of a multi pot, added by upgrading it with the upgrade items of Botany Pots Tiers. The entries after
 * {@link #NONE} line up with the tiers of that mod (elite = its first tier, omega = its last one).
 */
public enum MultiTier implements StringRepresentable {
    NONE("none"),
    ELITE("elite"),
    ULTRA("ultra"),
    MEGA("mega"),
    GIGA("giga"),
    TERA("tera"),
    PETA("peta"),
    EXA("exa"),
    OMEGA("omega");

    private final String name;

    MultiTier(String name) {
        this.name = name;
    }

    @NotNull
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
