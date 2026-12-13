package de.ellpeck.prettypipes.pipe.modules;

import de.ellpeck.prettypipes.items.IModule;
import de.ellpeck.prettypipes.items.ModuleItem;
import de.ellpeck.prettypipes.items.ModuleTier;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class LowPriorityModuleItem extends ModuleItem {

    private final int priority;

    public LowPriorityModuleItem(String name, ModuleTier tier, Item.Properties properties) {
        super(name, properties);
        this.priority = tier.forTier(-50, -100, -200);
    }

    @Override
    public int getPriority(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return this.priority;
    }

    @Override
    public boolean isCompatible(ItemStack module, int moduleSlot, PipeBlockEntity tile, IModule other) {
        return !(other instanceof LowPriorityModuleItem) && !(other instanceof HighPriorityModuleItem);
    }

    @Override
    public boolean hasContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return false;
    }
}
