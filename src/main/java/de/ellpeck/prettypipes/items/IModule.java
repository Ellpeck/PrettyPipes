package de.ellpeck.prettypipes.items;

import de.ellpeck.prettypipes.misc.DirectionSelector;
import de.ellpeck.prettypipes.misc.ItemFilter;
import de.ellpeck.prettypipes.network.ActiveCraft;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import de.ellpeck.prettypipes.pipe.containers.AbstractPipeContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

import java.util.Collection;
import java.util.List;
import java.util.Stack;
import java.util.function.Consumer;

public interface IModule {

    void onContentsChanged(ItemStack module, int moduleSlot, PipeBlockEntity tile, int slot);

    void tick(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    boolean canNetworkSee(ItemStack module, int moduleSlot, PipeBlockEntity tile, Direction direction, ResourceHandler<ItemResource> handler);

    boolean canAcceptItem(ItemStack module, int moduleSlot, PipeBlockEntity tile, ItemResource resource, int amount, Direction direction, ResourceHandler<ItemResource> destination);

    int getMaxInsertionAmount(ItemStack module, int moduleSlot, PipeBlockEntity tile, ItemResource resource, ResourceHandler<ItemResource> destination);

    int getPriority(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    boolean isCompatible(ItemStack module, int moduleSlot, PipeBlockEntity tile, IModule other);

    boolean hasContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    AbstractPipeContainer<?> getContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile, int windowId, Inventory inv, Player player, int moduleIndex);

    float getItemSpeedIncrease(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    boolean canPipeWork(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    List<ItemStack> getAllCraftables(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    int getCraftableAmount(ItemStack module, int moduleSlot, PipeBlockEntity tile, Consumer<ItemStack> unavailableConsumer, ItemResource resource, Stack<ItemStack> dependencyChain);

    Pair<Integer, Collection<ActiveCraft>> craft(ItemStack module, int moduleSlot, PipeBlockEntity tile, BlockPos destPipe, Consumer<ItemStack> unavailableConsumer, ItemResource resource, int amount, Stack<ItemStack> dependencyChain);

    Integer getCustomNextNode(ItemStack module, int moduleSlot, PipeBlockEntity tile, List<BlockPos> nodes, int index);

    ItemFilter getItemFilter(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    DirectionSelector getDirectionSelector(ItemStack module, int moduleSlot, PipeBlockEntity tile);

    int store(ItemStack module, int moduleSlot, PipeBlockEntity tile, ItemResource resource, int amount, Direction direction);

}
