package de.ellpeck.prettypipes.network;

import de.ellpeck.prettypipes.misc.EquatableItemResource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class NetworkItem {

    private final List<NetworkLocation> locations = new ArrayList<>();
    private final EquatableItemResource item;
    private int amount;

    public NetworkItem(EquatableItemResource item) {
        this.item = item;
    }

    public void add(NetworkLocation location, ItemStack stack) {
        this.amount += stack.getCount();
        if (!this.locations.contains(location))
            this.locations.add(location);
    }

    public Collection<NetworkLocation> getLocations() {
        return this.locations;
    }

    public ItemStack asStack() {
        var stack = this.item.resource().copy();
        stack.setCount(this.amount);
        return stack;
    }
}
