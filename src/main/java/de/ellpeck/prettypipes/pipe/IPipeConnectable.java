package de.ellpeck.prettypipes.pipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public interface IPipeConnectable {

    ConnectionType getConnectionType(BlockPos pipePos, Direction direction);

    default int insertItem(BlockPos pipePos, Direction direction, ItemResource resource, int amount, TransactionContext transaction) {
        return 0;
    }

    default boolean allowsModules(BlockPos pipePos, Direction direction) {
        return false;
    }
}
