package de.ellpeck.prettypipes.pipe.modules;

import de.ellpeck.prettypipes.items.IModule;
import de.ellpeck.prettypipes.items.ModuleItem;
import de.ellpeck.prettypipes.items.ModuleTier;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class SpeedModuleItem extends ModuleItem {

    private final float speedIncrease;

    public SpeedModuleItem(String name, ModuleTier tier, Item.Properties properties) {
        super(name, properties);
        this.speedIncrease = tier.forTier(0.05F, 0.1F, 0.2F);
    }

    @Override
    public boolean isCompatible(ItemStack module, int moduleSlot, PipeBlockEntity tile, IModule other) {
        return !(other instanceof SpeedModuleItem);
    }

    @Override
    public boolean hasContainer(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return false;
    }

    @Override
    public float getItemSpeedIncrease(ItemStack module, int moduleSlot, PipeBlockEntity tile) {
        return this.speedIncrease;
    }

}
