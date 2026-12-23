package net.botanypotsmulti;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.botanypotsmulti.block.MultiBotanyPotBlock;
import net.botanypotsmulti.block.MultiPotSize;
import net.botanypotsmulti.block.entity.MultiBotanyPotBlockEntity;
import net.botanypotsmulti.client.MultiBotanyPotRenderer;
import net.botanypotsmulti.menu.MultiBotanyPotMenu;
import net.botanypotsmulti.menu.MultiBotanyPotScreen;
import net.darkhax.bookshelf.common.api.function.CachedSupplier;
import net.darkhax.bookshelf.common.api.registry.ContentProvider;
import net.darkhax.bookshelf.common.api.registry.adapters.GameRegistryAdapter;
import net.darkhax.bookshelf.common.api.service.Services;
import net.darkhax.bookshelf.common.impl.registry.adapter.BlockEntityRendererAdapter;
import net.darkhax.bookshelf.common.impl.registry.adapter.BlockRegistryAdapter;
import net.darkhax.bookshelf.common.impl.registry.adapter.BlockRenderTypeAdapter;
import net.darkhax.bookshelf.common.impl.registry.adapter.CreativeModeTabAdapter;
import net.darkhax.bookshelf.common.impl.registry.adapter.MenuScreenAdapter;
import net.darkhax.bookshelf.common.impl.registry.adapter.MenuTypeAdapter;
import net.darkhax.botanypots.common.impl.block.PotType;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;

public class BotanyPotsMultiContent implements ContentProvider {
    public static final Supplier<ItemStack> TAB_ICON = CachedSupplier.cache(() -> BuiltInRegistries.ITEM.get(BotanyPotsMultiMod.id("octo_botany_pot")).getDefaultInstance());

    private final Map<ResourceLocation, MultiBotanyPotBlock> allPotBlocks = new LinkedHashMap<>();

    @Override
    public void defineBlocks(BlockRegistryAdapter registry) {
        for (MultiPotSize size : MultiPotSize.values()) {
            final MapColor color = switch (size) {
                case TWIN -> MapColor.METAL;
                case QUAD -> MapColor.GOLD;
                case OCTO -> MapColor.EMERALD;
                case HEXA -> MapColor.COLOR_BLACK;
            };
            definePot(registry, size.getName() + "_botany_pot", new MultiBotanyPotBlock(color, PotType.BASIC, size));
            definePot(registry, size.getName() + "_hopper_botany_pot", new MultiBotanyPotBlock(color, PotType.HOPPER, size));
            definePot(registry, size.getName() + "_waxed_botany_pot", new MultiBotanyPotBlock(color, PotType.WAXED, size));
        }
    }

    private void definePot(BlockRegistryAdapter registry, String id, MultiBotanyPotBlock block) {
        registry.addPlaceable(id, () -> block);
        this.allPotBlocks.put(ResourceLocation.fromNamespaceAndPath(this.namespace(), id), block);
    }

    @Override
    public void defineBlockEntities(GameRegistryAdapter<BlockEntityType<?>> registry) {
        registry.add("multi_botany_pot", Services.GAMEPLAY.blockEntityBuilder(
            (pos, state) -> new MultiBotanyPotBlockEntity(pos, state),
            this.allPotBlocks.values().toArray(Block[]::new)).build(null));
    }

    @Override
    public void defineCreativeTabs(CreativeModeTabAdapter registry) {
        registry.add("tab", TAB_ICON, (params, builder) -> {
            for (Block block : this.allPotBlocks.values()) {
                builder.accept(block.asItem());
            }
        });
    }

    @Override
    public void defineMenuType(MenuTypeAdapter registry) {
        for (MultiPotSize size : MultiPotSize.values()) {
            registry.add(MultiBotanyPotMenu.menuName(size, false), (id, inv) -> MultiBotanyPotMenu.client(size, false, id, inv));
            registry.add(MultiBotanyPotMenu.menuName(size, true), (id, inv) -> MultiBotanyPotMenu.client(size, true, id, inv));
        }
    }

    @Override
    public void defineMenuScreens(MenuScreenAdapter registry) {
        for (MultiPotSize size : MultiPotSize.values()) {
            registry.bind(MultiBotanyPotMenu.type(size, false).get(), MultiBotanyPotScreen::new);
            registry.bind(MultiBotanyPotMenu.type(size, true).get(), MultiBotanyPotScreen::new);
        }
    }

    @Override
    public void defineBlockRenderers(BlockEntityRendererAdapter registry) {
        registry.bind(MultiBotanyPotBlockEntity.TYPE.get(), MultiBotanyPotRenderer::new);
    }

    @Override
    public void defineBlockRenderTypes(BlockRenderTypeAdapter registry) {
        for (Block block : this.allPotBlocks.values()) {
            registry.add(block, RenderType.cutout());
        }
    }

    @Override
    public String namespace() {
        return BotanyPotsMultiMod.MOD_ID;
    }
}
