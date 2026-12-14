package de.ellpeck.prettypipes.pipe;

import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Registry;
import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.items.IModule;
import de.ellpeck.prettypipes.misc.ItemFilter;
import de.ellpeck.prettypipes.network.ActiveCraft;
import de.ellpeck.prettypipes.network.PipeNetwork;
import de.ellpeck.prettypipes.pipe.containers.MainPipeContainer;
import de.ellpeck.prettypipes.pressurizer.PressurizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class PipeBlockEntity extends BlockEntity implements MenuProvider, IPipeConnectable, ItemOwner {

    public final ItemStacksResourceHandler modules = new ItemStacksResourceHandler(3) {
        @Override
        public boolean isValid(int index, ItemResource resource) {
            return resource.test(s -> {
                var item = s.getItem();
                if (!(item instanceof IModule module))
                    return false;
                return PipeBlockEntity.this.streamModules().allMatch(m -> module.isCompatible(s, index, PipeBlockEntity.this, m.getRight()) && m.getRight().isCompatible(m.getLeft(), m.getMiddle(), PipeBlockEntity.this, module));
            });
        }

        @Override
        protected int getCapacity(int index, ItemResource resource) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            var modules = PipeBlockEntity.this.streamModules().iterator();
            while (modules.hasNext()) {
                var module = modules.next();
                module.getRight().onContentsChanged(module.getLeft(), module.getMiddle(), PipeBlockEntity.this, index);
            }
            PipeBlockEntity.this.setChanged();
        }

    };

    public PressurizerBlockEntity pressurizer;
    public BlockState cover;
    public int moduleDropCheck;
    public int redstoneTicks;

    private final Lazy<Integer> workRandomizer = Lazy.of(() -> this.level.getRandom().nextInt(200));

    private List<IPipeItem> itemCache;
    private List<ActiveCraft> activeCraftCache;
    private int lastItemAmount;
    private int priority;

    public PipeBlockEntity(BlockPos pos, BlockState state) {
        super(Registry.pipeBlockEntity, pos, state);
    }

    public PipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onChunkUnloaded() {
        PipeNetwork.get(this.level).uncachePipe(this.worldPosition);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.modules.serialize(output.child("modules"));
        output.putInt("module_drop_check", this.moduleDropCheck);
        if (this.cover != null)
            output.store("cover", BlockState.CODEC, this.cover);
        output.putInt("priority", this.priority);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        this.modules.deserialize(input.childOrEmpty("modules"));
        this.moduleDropCheck = input.getIntOr("module_drop_check", 0);
        this.cover = input.read("cover", BlockState.CODEC).orElse(null);
        this.priority = input.getIntOr("priority", 0);
        super.loadAdditional(input);
    }

    @Override
    public @org.jspecify.annotations.Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        // sync pipe items on load
        try (var reporter = new ProblemReporter.ScopedCollector(this.problemPath(), PrettyPipes.LOGGER)) {
            var output = TagValueOutput.createWithContext(reporter, provider);
            this.saveWithoutMetadata(output);
            var list = output.childrenList("items");
            for (var item : this.getItems())
                item.serialize(list.addChild());
            return output.buildResult();
        }
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        super.handleUpdateTag(input);
        var items = this.getItems();
        items.clear();
        for (var item : input.childrenListOrEmpty("items"))
            items.add(IPipeItem.load(item));
    }

    public List<IPipeItem> getItems() {
        if (this.itemCache == null)
            this.itemCache = PipeNetwork.get(this.level).getItemsInPipe(this.worldPosition);
        return this.itemCache;
    }

    public List<ActiveCraft> getActiveCrafts() {
        if (this.activeCraftCache == null)
            this.activeCraftCache = PipeNetwork.get(this.level).getActiveCrafts(this.worldPosition);
        return this.activeCraftCache;
    }

    public void addNewItem(IPipeItem item) {
        // an item might be re-routed from a previous location, but it should still count as a new item then
        if (!this.getItems().contains(item))
            this.getItems().add(item);
        if (this.pressurizer != null) {
            try (var transaction = Transaction.openRoot()) {
                this.pressurizer.pressurizeItem(item.getContent().count(), transaction);
                transaction.commit();
            }
        }
    }

    public boolean isConnected(Direction dir) {
        return this.getBlockState().getValue(PipeBlock.DIRECTIONS.get(dir)).isConnected();
    }

    public Pair<BlockPos, Integer> getAvailableDestinationOrConnectable(ItemResource resource, int amount, boolean force, boolean preventOversending) {
        var dest = this.getAvailableDestination(Direction.values(), resource, amount, force, preventOversending);
        if (dest != null)
            return dest;
        // if there's no available destination, try inserting into terminals etc.
        for (var dir : Direction.values()) {
            var connectable = this.getPipeConnectable(dir);
            if (connectable == null)
                continue;
            int inserted;
            try (var transaction = Transaction.openRoot()) {
                inserted = connectable.insertItem(this.worldPosition, dir, resource, amount, transaction);
            }
            if (inserted > 0)
                return Pair.of(this.worldPosition.relative(dir), inserted);
        }
        return null;
    }

    public Pair<BlockPos, Integer> getAvailableDestination(Direction[] directions, ItemResource resource, int amount, boolean force, boolean preventOversending) {
        if (!this.canWork())
            return null;
        for (var dir : directions) {
            var handler = this.getItemHandler(dir);
            if (handler == null)
                continue;
            if (!force && this.streamModules().anyMatch(m -> !m.getRight().canAcceptItem(m.getLeft(), m.getMiddle(), this, resource, amount, dir, handler)))
                continue;

            // check how many items we can insert into the destination
            int toInsert;
            try (var transaction = Transaction.openRoot()) {
                toInsert = handler.insert(resource, amount, transaction);
            }
            // are we able to insert anything?
            if (toInsert <= 0)
                continue;

            // limit to the max amount that modules allow us to insert
            var maxAmount = this.streamModules().mapToInt(m -> m.getRight().getMaxInsertionAmount(m.getLeft(), m.getMiddle(), this, resource, handler)).min().orElse(Integer.MAX_VALUE);
            if (maxAmount < toInsert)
                toInsert = maxAmount;

            var offset = this.worldPosition.relative(dir);
            if (preventOversending || maxAmount < Integer.MAX_VALUE) {
                var network = PipeNetwork.get(this.level);
                // these are the items that are currently in the pipes, going to this inventory
                var onTheWay = network.getPipeItemsOnTheWay(offset).map(IPipeItem::getContent).toList();
                if (!onTheWay.isEmpty()) {
                    // if there are items on the way, try inserting all of them into the container and then check again how many more items of our type can fit
                    int spaceRemaining;
                    try (var transaction = Transaction.openRoot()) {
                        for (var item : onTheWay)
                            handler.insert(ItemResource.of(item), item.count(), transaction);
                        spaceRemaining = handler.insert(resource, toInsert, transaction);
                    }
                    if (spaceRemaining < toInsert)
                        toInsert = spaceRemaining;
                }
            }

            // we return the item that can actually be inserted, NOT the remainder!
            if (toInsert > 0)
                return Pair.of(offset, toInsert);
        }
        return null;
    }

    public int getPriority() {
        return this.priority;
    }

    public float getItemSpeed(int stackSize) {
        var speed = 0.05F + (float) this.streamModules().mapToDouble(m -> m.getRight().getItemSpeedIncrease(m.getLeft(), m.getMiddle(), this)).sum();
        if (this.pressurizer != null) {
            try (var transaction = Transaction.openRoot()) {
                speed += this.pressurizer.pressurizeItem(stackSize, transaction) ? 0.45F : 0;
            }
        }
        return speed;
    }

    public boolean canWork() {
        return this.streamModules().allMatch(m -> m.getRight().canPipeWork(m.getLeft(), m.getMiddle(), this));
    }

    public List<ItemResource> getAllCraftables() {
        return this.streamModules()
            .flatMap(m -> m.getRight().getAllCraftables(m.getLeft(), m.getMiddle(), this).stream())
            .collect(Collectors.toList());
    }

    public int getCraftableAmount(Consumer<ItemResource> unavailableConsumer, ItemResource resource, Stack<ItemStack> dependencyChain) {
        var total = 0;
        var modules = this.streamModules().iterator();
        while (modules.hasNext()) {
            var module = modules.next();
            // make sure we don't factor in recursive dependencies like ingot -> block -> ingot etc.
            if (!dependencyChain.contains(module.getLeft())) {
                var amount = module.getRight().getCraftableAmount(module.getLeft(), module.getMiddle(), this, unavailableConsumer, resource, dependencyChain);
                if (amount > 0)
                    total += amount;
            }
        }
        return total;
    }

    public Pair<Integer, Collection<ActiveCraft>> craft(BlockPos destPipe, Consumer<ItemResource> unavailableConsumer, ItemResource resource, int amount, Stack<ItemStack> dependencyChain) {
        var crafts = new ArrayList<ActiveCraft>();
        var modules = this.streamModules().iterator();
        var crafted = 0;
        while (modules.hasNext()) {
            var module = modules.next();
            var started = module.getRight().craft(module.getLeft(), module.getMiddle(), this, destPipe, unavailableConsumer, resource, amount - crafted, dependencyChain);
            crafted += started.getLeft();
            crafts.addAll(started.getRight());
            if (crafted >= amount)
                break;
        }
        return Pair.of(crafted, crafts);
    }

    public ResourceHandler<ItemResource> getItemHandler(Direction dir) {
        return this.getNeighborCap(dir, Capabilities.Item.BLOCK);
    }

    public <T> T getNeighborCap(Direction dir, BlockCapability<T, Direction> cap) {
        if (!this.isConnected(dir))
            return null;
        return this.level.getCapability(cap, this.worldPosition.relative(dir), null, null, dir.getOpposite());
    }

    public IPipeConnectable getPipeConnectable(Direction dir) {
        return this.level.getCapability(Registry.pipeConnectableCapability, this.worldPosition.relative(dir), null, null, dir.getOpposite());
    }

    public boolean canHaveModules() {
        for (var dir : Direction.values()) {
            if (this.getItemHandler(dir) != null)
                return true;
            var connectable = this.getPipeConnectable(dir);
            if (connectable != null && connectable.allowsModules(this.worldPosition, dir))
                return true;
        }
        return false;
    }

    public boolean canNetworkSee(Direction direction, ResourceHandler<ItemResource> handler) {
        return this.streamModules().allMatch(m -> m.getRight().canNetworkSee(m.getLeft(), m.getMiddle(), this, direction, handler));
    }

    public Stream<Triple<ItemStack, Integer, IModule>> streamModules() {
        Stream.Builder<Triple<ItemStack, Integer, IModule>> builder = Stream.builder();
        for (var i = 0; i < this.modules.size(); i++) {
            var stack = ItemUtil.getStack(this.modules, i);
            if (!stack.isEmpty() && stack.getItem() instanceof IModule module)
                builder.accept(Triple.of(stack, i, module));
        }
        return builder.build();
    }

    public void removeCover(ItemStack tool) {
        if (this.level.isClientSide())
            return;
        var drops = Block.getDrops(this.cover, (ServerLevel) this.level, this.worldPosition, null, null, tool);
        for (var drop : drops)
            Containers.dropItemStack(this.level, this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(), drop);
        this.cover = null;
    }

    public boolean shouldWorkNow(int speed) {
        return (this.level.getGameTime() + this.workRandomizer.get()) % speed == 0;
    }

    public int getNextNode(List<BlockPos> nodes, int index) {
        return this.streamModules()
            .map(m -> m.getRight().getCustomNextNode(m.getLeft(), m.getMiddle(), this, nodes, index))
            .filter(m -> m != null && m >= 0).findFirst().orElse(index);
    }

    public List<ItemFilter> getFilters(Direction direction) {
        return this.streamModules().map(p -> {
            if (direction != null) {
                var dir = p.getRight().getDirectionSelector(p.getLeft(), p.getMiddle(), this);
                if (dir != null && !dir.has(direction))
                    return null;
            }
            return p.getRight().getItemFilter(p.getLeft(), p.getMiddle(), this);
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    public int store(ItemResource resource, int amount, Direction direction) {
        var stored = 0;
        var modules = this.streamModules().iterator();
        while (modules.hasNext()) {
            var module = modules.next();
            stored += module.getRight().store(module.getLeft(), module.getMiddle(), this, resource, amount - stored, direction);
        }
        var connectable = this.getPipeConnectable(direction);
        if (connectable != null) {
            try (var transaction = Transaction.openRoot()) {
                stored += connectable.insertItem(this.getBlockPos(), direction, resource, amount - stored, transaction);
                transaction.commit();
            }
            if (stored >= amount)
                return stored;
        }
        var handler = this.getItemHandler(direction);
        if (handler != null) {
            try (var transaction = Transaction.openRoot()) {
                stored += ResourceHandlerUtil.insertStacking(handler, resource, amount - stored, transaction);
                transaction.commit();
            }
        }
        return stored;
    }

    public void setRedstoneTicks(int ticks) {
        this.redstoneTicks = ticks;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + PrettyPipes.ID + ".pipe");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inv, Player player) {
        return new MainPipeContainer(Registry.pipeContainer, window, player, PipeBlockEntity.this.worldPosition);
    }

    @Override
    public boolean shouldTriggerClientSideContainerClosingOnOpen() {
        return false;
    }

    @Override
    public ConnectionType getConnectionType(BlockPos pipePos, Direction direction) {
        var state = this.level.getBlockState(pipePos.relative(direction));
        if (state.getValue(PipeBlock.DIRECTIONS.get(direction.getOpposite())) == ConnectionType.BLOCKED)
            return ConnectionType.BLOCKED;
        return ConnectionType.CONNECTED;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, PipeBlockEntity pipe) {
        // invalidate our pressurizer reference if it was removed
        if (pipe.pressurizer != null && pipe.pressurizer.isRemoved())
            pipe.pressurizer = null;

        if (pipe.redstoneTicks > 0) {
            pipe.redstoneTicks--;
            if (pipe.redstoneTicks <= 0)
                level.updateNeighborsAt(pos, state.getBlock());
        }

        if (!pipe.level.isAreaLoaded(pipe.worldPosition, 1))
            return;
        var profiler = Profiler.get();

        if (!pipe.level.isClientSide()) {
            // drop modules here to give a bit of time for blocks to update (iron -> gold chest etc.)
            if (pipe.moduleDropCheck > 0) {
                pipe.moduleDropCheck--;
                if (pipe.moduleDropCheck <= 0 && !pipe.canHaveModules())
                    Utility.dropInventory(pipe, pipe.modules);
            }

            profiler.push("ticking_modules");
            var prio = 0;
            var modules = pipe.streamModules().iterator();
            while (modules.hasNext()) {
                var module = modules.next();
                module.getRight().tick(module.getLeft(), module.getMiddle(), pipe);
                prio += module.getRight().getPriority(module.getLeft(), module.getMiddle(), pipe);
            }
            if (prio != pipe.priority) {
                pipe.priority = prio;
                // clear the cache so that it's reevaluated based on priority
                PipeNetwork.get(pipe.level).clearDestinationCache(Collections.singletonList(pipe.worldPosition));
            }
            profiler.pop();
        }

        profiler.push("ticking_items");
        var items = pipe.getItems();
        for (var i = items.size() - 1; i >= 0; i--)
            items.get(i).updateInPipe(pipe);
        if (items.size() != pipe.lastItemAmount) {
            pipe.lastItemAmount = items.size();
            pipe.level.updateNeighbourForOutputSignal(pipe.worldPosition, pipe.getBlockState().getBlock());
        }
        profiler.pop();
    }

    @Override
    public Level level() {
        return this.level;
    }

    @Override
    public Vec3 position() {
        return this.worldPosition.getCenter();
    }

    @Override
    public float getVisualRotationYInDegrees() {
        return 0;
    }
}
