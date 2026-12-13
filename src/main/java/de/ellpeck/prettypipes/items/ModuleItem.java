package de.ellpeck.prettypipes.items;

import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.misc.DirectionSelector;
import de.ellpeck.prettypipes.misc.ItemFilter;
import de.ellpeck.prettypipes.network.ActiveCraft;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import de.ellpeck.prettypipes.pipe.containers.AbstractPipeContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Stack;
import java.util.function.Consumer;

public abstract class ModuleItem extends Item implements IModule {

    private final String name;

    public ModuleItem(String name, Item.Properties properties) {
        super(properties.stacksTo(16));
        this.name = name;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        super.appendHoverText(itemStack, context, display, builder, tooltipFlag);
        Utility.addTooltip(this.name, builder);
    }

    @Override
    public void onContentsChanged(ItemStack module, int moduleSlot, PipeBlockEntity tile, int slot) {
        var selector = this.getDirectionSelector(module, moduleSlot, tile);
        if (selector != null)
            selector.onPipeModulesChanged();
    }

    @Override
    public void tick(ItemStack module, int moduleSlot, PipeBlockEntity tile) {

    }

    @Override
    public boolean canNetworkSee(ItemStack module, int moduleSlot, PipeBlockEntity tile, Direction direction, ResourceHandler<ItemResource> handler) {
        return true;
    }

    @Override
    public boolean canAcceptItem(ItemStack module, int moduleSlot, PipeBlockEntity tile, ItemResource resource, int amount, Direction direction, ResourceHandler<ItemResource> destination) {
        return true;
    }

    @Override
    public int getMaxInsertionAmount(ItemStack module, int moduleSlot, PipeBlockEntity tile, ItemResource resource, ResourceHandler<ItemResource> destination) {
        return Integer.MAX_VALUE;
    }

    @Override
    public int getPriority(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return 0;
    }

    @Override
    public AbstractPipeContainer<?> getContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile, int windowId, Inventory inv, Player player, int moduleIndex) {
        return null;
    }

    @Override
    public float getItemSpeedIncrease(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return 0;
    }

    @Override
    public boolean canPipeWork(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return true;
    }

    @Override
    public List<ItemStack> getAllCraftables(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return Collections.emptyList();
    }

    @Override
    public int getCraftableAmount(ItemStack module, int moduleSlot, PipeBlockEntity tile, Consumer<ItemStack> unavailableConsumer, ItemResource resource, Stack<ItemStack> dependencyChain) {
        return 0;
    }

    @Override
    public Pair<Integer, Collection<ActiveCraft>> craft(ItemStack module, int moduleSlot, PipeBlockEntity tile, BlockPos destPipe, Consumer<ItemStack> unavailableConsumer, ItemResource resource, int amount, Stack<ItemStack> dependencyChain) {
        return Pair.of(0, List.of());
    }

    @Override
    public Integer getCustomNextNode(ItemStack module, int moduleSlot, PipeBlockEntity tile, List<BlockPos> nodes, int index) {
        return null;
    }

    @Override
    public ItemFilter getItemFilter(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return null;
    }

    @Override
    public DirectionSelector getDirectionSelector(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return null;
    }

    @Override
    public int store(ItemStack module, int moduleSlot, PipeBlockEntity tile, ItemResource resource, int amount, Direction direction) {
        return 0;
    }
}
