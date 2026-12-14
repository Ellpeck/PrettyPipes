package de.ellpeck.prettypipes.network;

import de.ellpeck.prettypipes.misc.EquatableItemResource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.apache.commons.lang3.tuple.Pair;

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

    public void add(NetworkLocation location, int amount) {
        this.amount += amount;
        if (!this.locations.contains(location))
            this.locations.add(location);
    }

    public Collection<NetworkLocation> getLocations() {
        return this.locations;
    }

    public Pair<ItemResource, Integer> asResource() {
        return Pair.of(this.item.resource(), this.amount);
    }

    public ItemStack asStack() {
        return this.item.resource().toStack(this.amount);
    }
}
