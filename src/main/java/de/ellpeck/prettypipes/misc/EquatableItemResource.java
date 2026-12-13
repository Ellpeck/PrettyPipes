package de.ellpeck.prettypipes.misc;

import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.Arrays;
import java.util.Objects;

public record EquatableItemResource(HolderLookup.Provider provider, ItemResource resource, ItemEquality... equalityTypes) {

    public boolean equals(Object o) {
        if (o instanceof EquatableItemResource other)
            return Arrays.equals(this.equalityTypes, other.equalityTypes) && ItemEquality.compareItems(this.provider, this.resource, other.resource, this.equalityTypes);
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.resource.getItem(), this.resource.getComponents());
    }

}
