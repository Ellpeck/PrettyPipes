package de.ellpeck.prettypipes.pipe.modules.extraction;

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
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class ExtractionModuleItem extends ModuleItem {

    private final int maxExtraction;
    private final int speed;
    private final boolean preventOversending;
    public final int filterSlots;

    public ExtractionModuleItem(String name, ModuleTier tier, Item.Properties properties) {
        super(name, properties);
        this.maxExtraction = tier.forTier(1, 8, 64);
        this.speed = tier.forTier(20, 15, 10);
        this.filterSlots = tier.forTier(3, 6, 9);
        this.preventOversending = tier.forTier(false, true, true);
    }

    @Override
    public void tick(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        if (!tile.shouldWorkNow(this.speed) || !tile.canWork())
            return;
        var filter = this.getItemFilter(module, moduleSlot, tile);
        var dirSelector = this.getDirectionSelector(module, moduleSlot, tile);
        for (var dir : dirSelector.directions()) {
            var handler = tile.getItemHandler(dir);
            if (handler == null)
                continue;
            var network = PipeNetwork.get(tile.getLevel());
            for (var i = 0; i < handler.size(); i++) {
                var resource = handler.getResource(i);
                if (resource.isEmpty() || !filter.isAllowed(resource, dir))
                    continue;
                int canExtract;
                try (var transaction = Transaction.openRoot()) {
                    canExtract = handler.extract(resource, this.maxExtraction, transaction);
                }
                if (canExtract <= 0)
                    continue;
                var routed = network.routeItem(tile.getBlockPos(), tile.getBlockPos().relative(dir), resource, canExtract, this.preventOversending);
                if (routed > 0) {
                    try (var transaction = Transaction.openRoot()) {
                        handler.extract(resource, routed, transaction);
                        transaction.commit();
                    }
                    return;
                }
            }
        }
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
        return !(other instanceof ExtractionModuleItem);
    }

    @Override
    public boolean hasContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return true;
    }

    @Override
    public AbstractPipeContainer<?> getContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile, int windowId, Inventory inv, Player player) {
        return new ExtractionModuleContainer(Registry.extractionModuleContainer, windowId, player, tile.getBlockPos(), moduleSlot);
    }

    @Override
    public ItemFilter getItemFilter(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return new ItemFilter(this.filterSlots, module, moduleSlot, tile);
    }

    @Override
    public DirectionSelector getDirectionSelector(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return new DirectionSelector(module, moduleSlot, tile);
    }

}
