package de.ellpeck.prettypipes.pipe.modules.retrieval;

import de.ellpeck.prettypipes.Registry;
import de.ellpeck.prettypipes.items.IModule;
import de.ellpeck.prettypipes.items.ModuleItem;
import de.ellpeck.prettypipes.items.ModuleTier;
import de.ellpeck.prettypipes.misc.DirectionSelector;
import de.ellpeck.prettypipes.misc.ItemFilter;
import de.ellpeck.prettypipes.network.PipeNetwork;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import de.ellpeck.prettypipes.pipe.containers.AbstractPipeContainer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.Arrays;

public class RetrievalModuleItem extends ModuleItem {

    private final int maxExtraction;
    private final int speed;
    private final boolean preventOversending;
    public final int filterSlots;

    public RetrievalModuleItem(String name, ModuleTier tier, Item.Properties properties) {
        super(name, properties);
        this.maxExtraction = tier.forTier(1, 8, 16);
        this.speed = tier.forTier(40, 20, 10);
        this.filterSlots = tier.forTier(3, 6, 9);
        this.preventOversending = tier.forTier(false, true, true);
    }

    @Override
    public void tick(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        if (!tile.shouldWorkNow(this.speed) || !tile.canWork())
            return;
        var directions = this.getDirectionSelector(module, tile).directions();
        var network = PipeNetwork.get(tile.getLevel());
        var equalityTypes = ItemFilter.getEqualityTypes(tile);
        // loop through filters to see which items to pull
        Arrays.stream(directions).flatMap(d -> tile.getFilters(d).stream()).distinct().forEach(f -> {
            for (var i = 0; i < f.content.size(); i++) {
                var filtered = f.content.getResource(i);
                if (filtered.isEmpty())
                    continue;
                var dest = tile.getAvailableDestination(directions, filtered, this.maxExtraction, true, this.preventOversending);
                if (dest == null)
                    continue;
                // TODO this seems like a bug, maybe where #235 is coming from: we create a variable called "remain" even though getAvailableDestination returns the amount *inserted*, not *remaining*
                var remain = dest.getRight();
                // are we already waiting for crafting results? If so, don't request those again
                remain -= network.getCurrentlyCraftingAmount(tile.getBlockPos(), copy, true, equalityTypes);
                if (network.requestItem(tile.getBlockPos(), dest.getLeft(), remain, equalityTypes).isEmpty())
                    break;
            }
        });
    }

    @Override
    public boolean canNetworkSee(ItemStack module, int moduleSlot, PipeBlockEntity tile, Direction direction, ResourceHandler<ItemResource> handler) {
        return !this.getDirectionSelector(module, moduleSlot, tile).has(direction);
    }

    @Override
    public boolean canAcceptItem(ItemStack module, int moduleSlot, PipeBlockEntity tile, ItemResource resource, int amount, Direction direction, ResourceHandler<ItemResource> destination) {
        return !this.getDirectionSelector(module, moduleSlot, tile).has(direction);
    }

    @Override
    public boolean isCompatible(ItemStack module, int moduleSlot, PipeBlockEntity tile, IModule other) {
        return !(other instanceof RetrievalModuleItem);
    }

    @Override
    public boolean hasContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return true;
    }

    @Override
    public AbstractPipeContainer<?> getContainer(ItemStack modul, int moduleSlote, PipeBlockEntity tile, int windowId, Inventory inv, Player player, int moduleIndex) {
        return new RetrievalModuleContainer(Registry.retrievalModuleContainer, windowId, player, tile.getBlockPos(), moduleIndex);
    }

    @Override
    public ItemFilter getItemFilter(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        var filter = new ItemFilter(this.filterSlots, module, tile);
        filter.canModifyWhitelist = false;
        filter.isWhitelist = true;
        return filter;
    }

    @Override
    public DirectionSelector getDirectionSelector(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return new DirectionSelector(module, tile);
    }

}
