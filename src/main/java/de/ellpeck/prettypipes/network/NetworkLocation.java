package de.ellpeck.prettypipes.network;

import de.ellpeck.prettypipes.misc.ItemEquality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class NetworkLocation implements ValueIOSerializable {

    public BlockPos pipePos;
    public Direction direction;
    private Map<Integer, ItemStack> itemCache;
    private ResourceHandler<ItemResource> handlerCache;

    public NetworkLocation(BlockPos pipePos, Direction direction) {
        this.pipePos = pipePos;
        this.direction = direction;
    }

    public NetworkLocation(ValueInput input) {
        this.deserialize(input);
    }

    public int getItemAmount(Level world, ItemResource resource, ItemEquality... equalityTypes) {
        if (this.isEmpty(world))
            return 0;
        return this.getItems(world).entrySet().stream()
            .filter(kv -> ItemEquality.compareItems(world.registryAccess(), resource, ItemResource.of(kv.getValue()), equalityTypes) && this.canExtract(world, kv.getKey()))
            .mapToInt(kv -> kv.getValue().getCount()).sum();
    }

    public Map<Integer, ItemStack> getItems(Level world) {
        if (this.itemCache == null) {
            var handler = this.getItemHandler(world);
            if (handler != null) {
                for (var i = 0; i < handler.size(); i++) {
                    var stack = ItemUtil.getStack(handler, i);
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

    public boolean canExtract(Level world, int slot) {
        var handler = this.getItemHandler(world);
        return handler != null && !handler.extractItem(slot, 1, true).isEmpty();
    }

    public ResourceHandler<ItemResource> getItemHandler(Level world) {
        if (this.handlerCache == null) {
            var network = PipeNetwork.get(world);
            var pipe = network.getPipe(this.pipePos);
            this.handlerCache = pipe.getItemHandler(this.direction);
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
