package de.ellpeck.prettypipes;

import de.ellpeck.prettypipes.entities.PipeFrameEntity;
import de.ellpeck.prettypipes.entities.PipeFrameRenderer;
import de.ellpeck.prettypipes.items.*;
import de.ellpeck.prettypipes.misc.DirectionSelector;
import de.ellpeck.prettypipes.misc.ItemEquality;
import de.ellpeck.prettypipes.misc.ItemFilter;
import de.ellpeck.prettypipes.misc.ModuleClearingRecipe;
import de.ellpeck.prettypipes.packets.*;
import de.ellpeck.prettypipes.pipe.IPipeConnectable;
import de.ellpeck.prettypipes.pipe.PipeBlock;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import de.ellpeck.prettypipes.pipe.PipeRenderer;
import de.ellpeck.prettypipes.pipe.containers.AbstractPipeContainer;
import de.ellpeck.prettypipes.pipe.containers.MainPipeContainer;
import de.ellpeck.prettypipes.pipe.containers.MainPipeGui;
import de.ellpeck.prettypipes.pipe.modules.*;
import de.ellpeck.prettypipes.pipe.modules.craft.CraftingModuleContainer;
import de.ellpeck.prettypipes.pipe.modules.craft.CraftingModuleGui;
import de.ellpeck.prettypipes.pipe.modules.craft.CraftingModuleItem;
import de.ellpeck.prettypipes.pipe.modules.extraction.ExtractionModuleContainer;
import de.ellpeck.prettypipes.pipe.modules.extraction.ExtractionModuleGui;
import de.ellpeck.prettypipes.pipe.modules.extraction.ExtractionModuleItem;
import de.ellpeck.prettypipes.pipe.modules.filter.FilterIncreaseModuleContainer;
import de.ellpeck.prettypipes.pipe.modules.filter.FilterIncreaseModuleGui;
import de.ellpeck.prettypipes.pipe.modules.filter.FilterIncreaseModuleItem;
import de.ellpeck.prettypipes.pipe.modules.insertion.FilterModuleContainer;
import de.ellpeck.prettypipes.pipe.modules.insertion.FilterModuleGui;
import de.ellpeck.prettypipes.pipe.modules.insertion.FilterModuleItem;
import de.ellpeck.prettypipes.pipe.modules.modifier.FilterModifierModuleContainer;
import de.ellpeck.prettypipes.pipe.modules.modifier.FilterModifierModuleGui;
import de.ellpeck.prettypipes.pipe.modules.modifier.FilterModifierModuleItem;
import de.ellpeck.prettypipes.pipe.modules.retrieval.RetrievalModuleContainer;
import de.ellpeck.prettypipes.pipe.modules.retrieval.RetrievalModuleGui;
import de.ellpeck.prettypipes.pipe.modules.retrieval.RetrievalModuleItem;
import de.ellpeck.prettypipes.pipe.modules.stacksize.StackSizeModuleContainer;
import de.ellpeck.prettypipes.pipe.modules.stacksize.StackSizeModuleGui;
import de.ellpeck.prettypipes.pipe.modules.stacksize.StackSizeModuleItem;
import de.ellpeck.prettypipes.pressurizer.PressurizerBlock;
import de.ellpeck.prettypipes.pressurizer.PressurizerBlockEntity;
import de.ellpeck.prettypipes.pressurizer.PressurizerContainer;
import de.ellpeck.prettypipes.pressurizer.PressurizerGui;
import de.ellpeck.prettypipes.terminal.CraftingTerminalBlock;
import de.ellpeck.prettypipes.terminal.CraftingTerminalBlockEntity;
import de.ellpeck.prettypipes.terminal.ItemTerminalBlock;
import de.ellpeck.prettypipes.terminal.ItemTerminalBlockEntity;
import de.ellpeck.prettypipes.terminal.containers.CraftingTerminalContainer;
import de.ellpeck.prettypipes.terminal.containers.CraftingTerminalGui;
import de.ellpeck.prettypipes.terminal.containers.ItemTerminalContainer;
import de.ellpeck.prettypipes.terminal.containers.ItemTerminalGui;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.apache.commons.lang3.function.TriFunction;

import java.util.Comparator;
import java.util.Locale;
import java.util.function.Function;

@EventBusSubscriber
public final class Registry {

    public static BlockCapability<IPipeConnectable, Direction> pipeConnectableCapability = BlockCapability.createSided(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "pipe_connectable"), IPipeConnectable.class);

    public static Item wrenchItem;
    public static Item pipeFrameItem;

    public static Block pipeBlock;
    public static BlockEntityType<PipeBlockEntity> pipeBlockEntity;
    public static MenuType<MainPipeContainer> pipeContainer;

    public static Block itemTerminalBlock;
    public static BlockEntityType<ItemTerminalBlockEntity> itemTerminalBlockEntity;
    public static MenuType<ItemTerminalContainer> itemTerminalContainer;

    public static Block craftingTerminalBlock;
    public static BlockEntityType<CraftingTerminalBlockEntity> craftingTerminalBlockEntity;
    public static MenuType<CraftingTerminalContainer> craftingTerminalContainer;

    public static EntityType<PipeFrameEntity> pipeFrameEntity;

    public static Block pressurizerBlock;
    public static BlockEntityType<PressurizerBlockEntity> pressurizerBlockEntity;
    public static MenuType<PressurizerContainer> pressurizerContainer;

    public static MenuType<ExtractionModuleContainer> extractionModuleContainer;
    public static MenuType<FilterModuleContainer> filterModuleContainer;
    public static MenuType<RetrievalModuleContainer> retrievalModuleContainer;
    public static MenuType<StackSizeModuleContainer> stackSizeModuleContainer;
    public static MenuType<FilterIncreaseModuleContainer> filterIncreaseModuleContainer;
    public static MenuType<CraftingModuleContainer> craftingModuleContainer;
    public static MenuType<FilterModifierModuleContainer> filterModifierModuleContainer;

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, h -> {
            Registry.pipeBlock = Registry.registerBlock(h, "pipe", p -> new PipeBlock(p.strength(2).sound(SoundType.STONE).noOcclusion()));
            Registry.itemTerminalBlock = Registry.registerBlock(h, "item_terminal", p -> new ItemTerminalBlock(p.strength(3).sound(SoundType.STONE)));
            Registry.craftingTerminalBlock = Registry.registerBlock(h, "crafting_terminal", p -> new CraftingTerminalBlock(p.strength(3).sound(SoundType.STONE)));
            Registry.pressurizerBlock = Registry.registerBlock(h, "pressurizer", p -> new PressurizerBlock(p.strength(3).sound(SoundType.STONE)));
        });

        event.register(Registries.ITEM, h -> {
            Registry.wrenchItem = Registry.registerItem(h, "wrench", WrenchItem::new);
            Registry.registerItem(h, "blank_module", Item::new);
            Registry.pipeFrameItem = Registry.registerItem(h, "pipe_frame", PipeFrameItem::new);
            Registry.registerItem(h, "stack_size_module", StackSizeModuleItem::new);
            Registry.registerItem(h, "redstone_module", RedstoneModuleItem::new);
            Registry.registerItem(h, "filter_increase_modifier", FilterIncreaseModuleItem::new);

            Registry.registerTieredModule(h, "extraction_module", ExtractionModuleItem::new);
            Registry.registerTieredModule(h, "filter_module", FilterModuleItem::new);
            Registry.registerTieredModule(h, "speed_module", SpeedModuleItem::new);
            Registry.registerTieredModule(h, "low_priority_module", LowPriorityModuleItem::new);
            Registry.registerTieredModule(h, "high_priority_module", HighPriorityModuleItem::new);
            Registry.registerTieredModule(h, "retrieval_module", RetrievalModuleItem::new);
            Registry.registerTieredModule(h, "crafting_module", CraftingModuleItem::new);

            for (var type : ItemEquality.Type.values()) {
                var name = type.name().toLowerCase(Locale.ROOT) + "_filter_modifier";
                Registry.registerItem(h, name, p -> new FilterModifierModuleItem(name, type, p));
            }
            for (var type : SortingModuleItem.Type.values()) {
                var name = type.name().toLowerCase(Locale.ROOT) + "_sorting_modifier";
                Registry.registerItem(h, name, p -> new SortingModuleItem(name, type, p));
            }

            BuiltInRegistries.BLOCK.entrySet().stream().filter(b -> b.getKey().identifier().getNamespace().equals(PrettyPipes.ID)).forEach(b -> {
                var block = b.getValue();
                var properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, b.getKey().identifier())).useBlockDescriptionPrefix();
                h.register(b.getKey().identifier(), block instanceof ICustomBlockItem custom ? custom.createItem(block, properties) : new BlockItem(block, properties));
            });
        });

        event.register(Registries.BLOCK_ENTITY_TYPE, h -> {
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "pipe"), Registry.pipeBlockEntity = new BlockEntityType<>(PipeBlockEntity::new, Registry.pipeBlock));
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "item_terminal"), Registry.itemTerminalBlockEntity = new BlockEntityType<>(ItemTerminalBlockEntity::new, Registry.itemTerminalBlock));
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "crafting_terminal"), Registry.craftingTerminalBlockEntity = new BlockEntityType<>(CraftingTerminalBlockEntity::new, Registry.craftingTerminalBlock));
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "pressurizer"), Registry.pressurizerBlockEntity = new BlockEntityType<>(PressurizerBlockEntity::new, Registry.pressurizerBlock));
        });

        event.register(Registries.ENTITY_TYPE, h -> {
            var pipeFrame = Identifier.fromNamespaceAndPath(PrettyPipes.ID, "pipe_frame");
            h.register(pipeFrame, Registry.pipeFrameEntity = EntityType.Builder.<PipeFrameEntity>of(PipeFrameEntity::new, MobCategory.MISC).build(ResourceKey.create(Registries.ENTITY_TYPE, pipeFrame)));
        });

        event.register(Registries.MENU, h -> {
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "pipe"), Registry.pipeContainer = IMenuTypeExtension.create((windowId, inv, data) -> new MainPipeContainer(Registry.pipeContainer, windowId, inv.player, data.readBlockPos())));
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "item_terminal"), Registry.itemTerminalContainer = IMenuTypeExtension.create((windowId, inv, data) -> new ItemTerminalContainer(Registry.itemTerminalContainer, windowId, inv.player, data.readBlockPos())));
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "crafting_terminal"), Registry.craftingTerminalContainer = IMenuTypeExtension.create((windowId, inv, data) -> new CraftingTerminalContainer(Registry.craftingTerminalContainer, windowId, inv.player, data.readBlockPos())));
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "pressurizer"), Registry.pressurizerContainer = IMenuTypeExtension.create((windowId, inv, data) -> new PressurizerContainer(Registry.pressurizerContainer, windowId, inv.player, data.readBlockPos())));

            Registry.extractionModuleContainer = Registry.registerPipeContainer(h, "extraction_module");
            Registry.filterModuleContainer = Registry.registerPipeContainer(h, "filter_module");
            Registry.retrievalModuleContainer = Registry.registerPipeContainer(h, "retrieval_module");
            Registry.stackSizeModuleContainer = Registry.registerPipeContainer(h, "stack_size_module");
            Registry.filterIncreaseModuleContainer = Registry.registerPipeContainer(h, "filter_increase_module");
            Registry.craftingModuleContainer = Registry.registerPipeContainer(h, "crafting_module");
            Registry.filterModifierModuleContainer = Registry.registerPipeContainer(h, "filter_modifier_module");
        });

        event.register(Registries.CREATIVE_MODE_TAB, h -> {
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "tab"), CreativeModeTab.builder()
                .title(Component.translatable("item_group." + PrettyPipes.ID + ".tab"))
                .icon(() -> new ItemStack(Registry.wrenchItem))
                .displayItems((_, output) -> BuiltInRegistries.ITEM.entrySet().stream()
                    .filter(b -> b.getKey().identifier().getNamespace().equals(PrettyPipes.ID))
                    .sorted(Comparator.comparing(b -> b.getValue().getClass().getSimpleName()))
                    .forEach(b -> output.accept(b.getValue()))).build()
            );
        });

        event.register(Registries.RECIPE_SERIALIZER, h -> {
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "module_clearing"), ModuleClearingRecipe.SERIALIZER);
        });

        event.register(Registries.DATA_COMPONENT_TYPE, h -> {
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "crafting_module_contents"), CraftingModuleItem.Contents.TYPE);
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "item_filter_data"), ItemFilter.Data.TYPE);
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "stack_size_module_data"), StackSizeModuleItem.Data.TYPE);
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "direction_selector_data"), DirectionSelector.Data.TYPE);
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "filter_modifier_data"), FilterModifierModuleItem.Data.TYPE);
            h.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "sorting_module_data"), SortingModuleItem.Data.TYPE);
        });
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Registry.pipeConnectableCapability, Registry.pipeBlockEntity, (e, d) -> e);
        event.registerBlockEntity(Registry.pipeConnectableCapability, Registry.pressurizerBlockEntity, (e, d) -> e);
        event.registerBlockEntity(Registry.pipeConnectableCapability, Registry.itemTerminalBlockEntity, (e, d) -> e);
        event.registerBlockEntity(Registry.pipeConnectableCapability, Registry.craftingTerminalBlockEntity, (e, d) -> e);

        event.registerBlockEntity(Capabilities.Energy.BLOCK, Registry.pressurizerBlockEntity, (e, d) -> e.limitedEnergy);
    }

    @SubscribeEvent
    public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(PrettyPipes.ID);
        registrar.playToClient(PacketItemEnterPipe.TYPE, PacketItemEnterPipe.CODEC, PacketItemEnterPipe::onMessage);
        registrar.playToClient(PacketNetworkItems.TYPE, PacketNetworkItems.CODEC, PacketNetworkItems::onMessage);
        registrar.playToServer(PacketButton.TYPE, PacketButton.CODEC, PacketButton::onMessage);
        registrar.playToServer(PacketCraftingModuleTransfer.TYPE, PacketCraftingModuleTransfer.CODEC, PacketCraftingModuleTransfer::onMessage);
        registrar.playToServer(PacketFilterSlot.TYPE, PacketFilterSlot.CODEC, PacketFilterSlot::onMessage);
        registrar.playToServer(PacketRequest.TYPE, PacketRequest.CODEC, PacketRequest::onMessage);
        registrar.playBidirectional(PacketGhostSlot.TYPE, PacketGhostSlot.CODEC, PacketGhostSlot::onMessage, PacketGhostSlot::onMessage);
    }

    private static <T extends AbstractPipeContainer<?>> MenuType<T> registerPipeContainer(RegisterEvent.RegisterHelper<MenuType<?>> helper, String name) {
        var type = (MenuType<T>) IMenuTypeExtension.create((windowId, inv, data) -> {
            var tile = Utility.getBlockEntity(PipeBlockEntity.class, inv.player.level(), data.readBlockPos());
            var moduleIndex = data.readInt();
            var moduleStack = ItemUtil.getStack(tile.modules, moduleIndex);
            return ((IModule) moduleStack.getItem()).getContainer(moduleStack, moduleIndex, tile, windowId, inv, inv.player);
        });
        helper.register(Identifier.fromNamespaceAndPath(PrettyPipes.ID, name), type);
        return type;
    }

    private static void registerTieredModule(RegisterEvent.RegisterHelper<Item> helper, String name, TriFunction<String, ModuleTier, Item.Properties, ModuleItem> item) {
        for (var tier : ModuleTier.values())
            Registry.registerItem(helper, tier.name().toLowerCase(Locale.ROOT) + "_" + name, p -> item.apply(name, tier, p));
    }

    private static Block registerBlock(RegisterEvent.RegisterHelper<Block> helper, String name, Function<BlockBehaviour.Properties, Block> construct) {
        var identifier = Identifier.fromNamespaceAndPath(PrettyPipes.ID, name);
        var block = construct.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, identifier)));
        helper.register(identifier, block);
        return block;
    }

    private static Item registerItem(RegisterEvent.RegisterHelper<Item> helper, String name, Function<Item.Properties, Item> construct) {
        var identifier = Identifier.fromNamespaceAndPath(PrettyPipes.ID, name);
        var item = construct.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, identifier)));
        helper.register(identifier, item);
        return item;
    }

    @EventBusSubscriber(value = Dist.CLIENT)
    public static final class Client {

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            BlockEntityRenderers.register(Registry.pipeBlockEntity, PipeRenderer::new);
            EntityRenderers.register(Registry.pipeFrameEntity, PipeFrameRenderer::new);
        }

        @SubscribeEvent
        public static void registerMenuScreens(RegisterMenuScreensEvent event) {
            event.register(Registry.pipeContainer, MainPipeGui::new);
            //noinspection RedundantTypeArguments -- for some reason this is necessary?
            event.<ItemTerminalContainer, ItemTerminalGui>register(Registry.itemTerminalContainer, ItemTerminalGui::new);
            event.register(Registry.pressurizerContainer, PressurizerGui::new);
            event.register(Registry.craftingTerminalContainer, CraftingTerminalGui::new);
            event.register(Registry.extractionModuleContainer, ExtractionModuleGui::new);
            event.register(Registry.filterModuleContainer, FilterModuleGui::new);
            event.register(Registry.retrievalModuleContainer, RetrievalModuleGui::new);
            event.register(Registry.stackSizeModuleContainer, StackSizeModuleGui::new);
            event.register(Registry.filterIncreaseModuleContainer, FilterIncreaseModuleGui::new);
            event.register(Registry.craftingModuleContainer, CraftingModuleGui::new);
            event.register(Registry.filterModifierModuleContainer, FilterModifierModuleGui::new);
        }

    }

    public interface ICustomBlockItem {
        BlockItem createItem(Block block, Item.Properties properties);
    }
}
