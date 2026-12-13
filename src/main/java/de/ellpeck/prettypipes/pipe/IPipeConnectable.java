package de.ellpeck.prettypipes.pipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public interface IPipeConnectable {

    ConnectionType getConnectionType(BlockPos pipePos, Direction direction);

    default <R extends Resource> int insertItem(BlockPos pipePos, Direction direction, R resource, int amount, TransactionContext transaction, BlockCapability<ResourceHandler<R>, Direction> capability) {
        return 0;
    }

    default boolean allowsModules(BlockPos pipePos, Direction direction) {
        return false;
    }
}
