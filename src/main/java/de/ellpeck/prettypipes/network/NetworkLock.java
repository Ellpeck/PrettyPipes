package de.ellpeck.prettypipes.network;

import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.Objects;
import java.util.UUID;

public class NetworkLock implements ValueIOSerializable {

    // identify locks by UUID since network locks can't be identified by location and locked item alone
    // (two locks could be set for the same item and the same amount if it exists twice in the chest)
    private UUID lockId = UUID.randomUUID();
    public NetworkLocation location;
    public ItemResource resource;
    public int amount;

    public NetworkLock(NetworkLocation location, ItemResource resource, int amount) {
        this.location = location;
        this.resource = resource;
        this.amount = amount;
    }

    public NetworkLock(ValueInput input) {
        this.deserialize(input);
    }

    @Override
    public void serialize(ValueOutput output) {
        output.store("id", UUIDUtil.CODEC, this.lockId);
        this.location.serialize(output.child("location"));
        output.store("resource", ItemResource.CODEC, this.resource);
        output.putInt("amount", this.amount);
    }

    @Override
    public void deserialize(ValueInput input) {
        this.lockId = input.read("id", UUIDUtil.CODEC).orElse(null);
        this.location = new NetworkLocation(input.childOrEmpty("location"));
        this.resource = input.read("resource", ItemResource.CODEC).orElse(ItemResource.EMPTY);
        this.amount = input.getIntOr("amount", 0);
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof NetworkLock that)
            return this.lockId.equals(that.lockId);
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.lockId);
    }

    @Override
    public String toString() {
        return "NetworkLock{" + "location=" + this.location.pipePos + ", resource=" + this.resource + ", amount=" + this.amount + '}';
    }
}
