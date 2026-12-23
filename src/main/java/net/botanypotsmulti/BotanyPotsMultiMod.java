package net.botanypotsmulti;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BotanyPotsMultiMod {
    public static final String MOD_ID = "botanypotsmulti";
    public static final String MOD_NAME = "BotanyPotsMulti";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    public static ResourceLocation id(String path) {
        return ResourceLocation.tryBuild(MOD_ID, path);
    }
}
