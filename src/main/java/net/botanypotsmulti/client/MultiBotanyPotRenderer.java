package net.botanypotsmulti.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.botanypotsmulti.block.MultiPotSize;
import net.botanypotsmulti.block.entity.MultiBotanyPotBlockEntity;
import net.darkhax.botanypots.common.impl.block.BotanyPotRenderer;
import net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.jetbrains.annotations.NotNull;

/**
 * Renders every pot of a multi pot by drawing the normal Botany Pots renderer once per cell, scaled down to fit.
 */
public class MultiBotanyPotRenderer implements BlockEntityRenderer<BotanyPotBlockEntity> {
    private final BotanyPotRenderer delegate;

    public MultiBotanyPotRenderer(BlockEntityRendererProvider.Context context) {
        this.delegate = new BotanyPotRenderer(context);
    }

    @Override
    public void render(@NotNull BotanyPotBlockEntity be, float partialTick, @NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light, int overlay) {
        if (!(be instanceof MultiBotanyPotBlockEntity multi)) {
            return;
        }
        final MultiPotSize size = multi.getSize();
        // The cells share the soil area of the pot model (the grid drawn by the block model).
        final float cellWidth = MultiPotSize.INNER_SIZE / size.cols();
        final float cellDepth = MultiPotSize.INNER_SIZE / size.rows();
        final float scale = Math.min(cellWidth, cellDepth);
        // Botany Pots draws the soil about 10.2 pixels tall; lower it so the soil surface sits just under the rim.
        final float yOffset = (7f - 10.2f * scale * 16f) / 16f;
        int index = 0;
        for (BotanyPotBlockEntity pot : multi.pots()) {
            final int col = index % size.cols();
            final int row = index / size.cols();
            pose.pushPose();
            pose.translate(MultiPotSize.INNER_ORIGIN + col * cellWidth + (cellWidth - scale) / 2f, yOffset, MultiPotSize.INNER_ORIGIN + row * cellDepth + (cellDepth - scale) / 2f);
            pose.scale(scale, scale, scale);
            this.delegate.render(pot, partialTick, pose, buffer, light, overlay);
            pose.popPose();
            index++;
        }
    }

    @Override
    public int getViewDistance() {
        return 40;
    }
}
