package de.ellpeck.prettypipes.network;

import de.ellpeck.prettypipes.misc.ItemEquality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import org.apache.commons.lang3.tuple.Pair;

import java.util.HashMap;
import java.util.Map;

public class NetworkLocation<R extends Resource> implements ValueIOSerializable {

    public BlockPos pipePos;
    public Direction direction;
    private Map<Integer, Pair<R, Integer>> itemCache;
    private ResourceHandler<R> handlerCache;

    public NetworkLocation(BlockPos pipePos, Direction direction) {
        this.pipePos = pipePos;
        this.direction = direction;
    }

    public NetworkLocation(ValueInput input) {
        this.deserialize(input);
    }

    public int getContainedAmount(Level world, R resource, BlockCapability<ResourceHandler<R>, Direction> cap, ItemEquality... equalityTypes) {
        if (this.isEmpty(world))
            return 0;
        return this.getItems(world).entrySet().stream()
            .filter(kv -> ItemEquality.compareItems(world.registryAccess(), kv.getValue(), resource, equalityTypes) && this.canExtract(world, kv.getKey()))
            .mapToInt(kv -> kv.getValue().getCount()).sum();
    }

    public Map<Integer, ItemStack> getItems(Level world, BlockCapability<ResourceHandler<R>, Direction> cap) {
        if (this.itemCache == null) {
            var handler = this.getResourceHandler(world);
            if (handler != null) {
                for (var i = 0; i < handler.getSlots(); i++) {
                    var stack = handler.getStackInSlot(i);
                    // check if the slot is accessible to us
                    if (stack.isEmpty())
                        continue;
                    if (this.itemCache == null)
                        this.itemCache = new HashMap<>();
                    // use getStackInSlot since there might be more than 64 items in there
                    this.itemCache.put(i, stack);
                }
            }
        }
        return this.itemCache;
    }

    public boolean canExtract(Level world, int slot, BlockCapability<ResourceHandler<R>, Direction> cap) {
        var handler = this.getResourceHandler(world, cap);
        return handler != null && handler.extract(slot, 1, true).isEmpty();
    }

    public ResourceHandler<R> getResourceHandler(Level world, BlockCapability<ResourceHandler<R>, Direction> cap) {
        if (this.handlerCache == null) {
            var network = PipeNetwork.get(world);
            var pipe = network.getPipe(this.pipePos);
            this.handlerCache = pipe.getNeighborCap(this.direction, cap);
        }
        return this.handlerCache;
    }

    public boolean isEmpty(Level world) {
        var items = this.getItems(world);
        return items == null || items.isEmpty();
    }

    public BlockPos getPos() {
        return this.pipePos.relative(this.direction);
    }

    @Override
    public void serialize(ValueOutput output) {
        output.store("pipe_pos", BlockPos.CODEC, this.pipePos);
        output.store("direction", Direction.CODEC, this.direction);
    }

    @Override
    public void deserialize(ValueInput input) {
        this.pipePos = input.read("pipe_pos", BlockPos.CODEC).orElse(null);
        this.direction = input.read("direction", Direction.CODEC).orElse(null);
    }
}
