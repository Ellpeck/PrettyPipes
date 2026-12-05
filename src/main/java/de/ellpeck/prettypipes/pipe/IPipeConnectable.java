package de.ellpeck.prettypipes.pipe;

import de.ellpeck.prettypipes.Registry;
import de.ellpeck.prettypipes.network.PipeNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/**
 * A block that pipes can connect to such as an endpoint (terminal) or another pipe. Provided through
 * {@link Registry#pipeConnectableCapability}.
 * <p>
 * Mods can add their own pipes by returning true from {@link #isConnected} for the sides they carry items
 * through. Such pipes must:
 * <ul>
 * <li>return the capability for every side; the network may look it up from any side, but not a null side</li>
 * <li>answer {@link #getConnectionType} as described there</li>
 * <li>notify the network through {@link PipeNetwork#onPipeConnectableStateChanged} and
 * {@link PipeNetwork#onPipeConnectableRemoved}</li>
 * <li>call {@link PipeNetwork#tickItemsInPipe} every tick on client and server, and draw items with
 * {@link PipeRenderer#renderItems}</li>
 * <li>send {@link PipeNetwork#getItemsInPipe} to clients in their block entity's update tag (chunk load) only; if it's
 * also in regular update packets, every block update resets the client's moving items</li>
 * </ul>
 */
public interface IPipeConnectable {
    /**
     * Called by a Pretty Pipes pipe at {@code pipePos} to decide whether it connects to this block. {@code direction}
     * points from that pipe toward this block, so the side of this block facing it is {@code direction.getOpposite()}.
     * <p>
     * Answer whether this block is willing to connect on that side, not whether it already does.
     * <p>
     * Pipes from other mods should return {@link ConnectionType#DISCONNECTED} for a disabled side, not
     * {@link ConnectionType#BLOCKED}. To block or unblock both ends, set the Pretty Pipes pipe's
     * {@link PipeBlock#DIRECTIONS} property yourself and call {@link PipeBlock#onStateChanged}.
     */
    ConnectionType getConnectionType(BlockPos pipePos, Direction direction);

    default ItemStack insertItem(BlockPos pipePos, Direction direction, ItemStack stack, boolean simulate) {
        return stack;
    }

    /**
     * Checks if this block can carry items through toward the specified side.
     * @param direction face of block being queried
     * @return true if the block can carry items through toward the specified side, false for endpoint.
     */
    default boolean isConnected(Direction direction) {
        return false;
    }

    default boolean allowsModules(BlockPos pipePos, Direction direction) {
        return false;
    }
}
