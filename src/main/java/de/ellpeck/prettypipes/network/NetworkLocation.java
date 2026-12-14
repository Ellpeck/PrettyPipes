package de.ellpeck.prettypipes.network;

import de.ellpeck.prettypipes.misc.ItemEquality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.apache.commons.lang3.tuple.Pair;

import java.util.*;
import java.util.stream.Stream;

public class NetworkLocation implements ValueIOSerializable {

    public BlockPos pipePos;
    public Direction direction;
    private List<Pair<ItemResource, Integer>> itemCache;
    private ResourceHandler<ItemResource> handlerCache;

    public NetworkLocation(BlockPos pipePos, Direction direction) {
        this.pipePos = pipePos;
        this.direction = direction;
    }

    public NetworkLocation(ValueInput input) {
        this.deserialize(input);
    }

    public List<Pair<ItemResource, Integer>> getAllItems(Level world) {
        if (this.itemCache == null) {
            this.itemCache = new ArrayList<>();
            var handler = this.getItemHandler(world);
            if (handler != null) {
                for (var i = 0; i < handler.size(); i++) {
                    var resource = handler.getResource(i);
                    // check if the slot is accessible to us
                    if (resource.isEmpty())
                        continue;
                    this.itemCache.add(Pair.of(resource, handler.getAmountAsInt(i)));
                }
            }
        }
        return this.itemCache;
    }

    public Stream<Pair<ItemResource, Integer>> getMatchingItems(Level world, ItemResource resource, ItemEquality... equalityTypes) {
        return this.getAllItems(world).stream().filter(kv -> ItemEquality.compare(world.registryAccess(), resource, kv.getLeft(), equalityTypes));
    }

    public int getExtractableAmount(Level world, ItemResource resource, ItemEquality... equalityTypes) {
        return this.getMatchingItems(world, resource, equalityTypes).mapToInt(kv -> {
            var handler = this.getItemHandler(world);
            if (handler != null) {
                try (var transaction = Transaction.openRoot()) {
                    return handler.extract(kv.getLeft(), kv.getRight(), transaction);
                }
            }
            return 0;
        }).sum();
    }

    public ResourceHandler<ItemResource> getItemHandler(Level world) {
        if (this.handlerCache == null) {
            var network = PipeNetwork.get(world);
            var pipe = network.getPipe(this.pipePos);
            this.handlerCache = pipe.getItemHandler(this.direction);
        }
        return this.handlerCache;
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
