package de.ellpeck.prettypipes.terminal;

import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Registry;
import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.misc.EquatableItemResource;
import de.ellpeck.prettypipes.misc.ItemEquality;
import de.ellpeck.prettypipes.network.*;
import de.ellpeck.prettypipes.packets.PacketNetworkItems;
import de.ellpeck.prettypipes.pipe.ConnectionType;
import de.ellpeck.prettypipes.pipe.IPipeConnectable;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import de.ellpeck.prettypipes.terminal.containers.ItemTerminalContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ItemTerminalBlockEntity extends BlockEntity implements IPipeConnectable, MenuProvider {

    public final ItemStacksResourceHandler items = new ItemStacksResourceHandler(12);
    protected Map<EquatableItemResource, NetworkItem> networkItems;
    private final Queue<NetworkLock> existingRequests = new LinkedList<>();

    public ItemTerminalBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemTerminalBlockEntity(BlockPos pos, BlockState state) {
        this(Registry.itemTerminalBlockEntity, pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ItemTerminalBlockEntity terminal) {
        if (terminal.level.isClientSide())
            return;
        var network = PipeNetwork.get(terminal.level);
        var pipe = terminal.getConnectedPipe();
        if (pipe == null)
            return;

        var update = false;
        var interval = pipe.pressurizer != null ? 2 : 10;
        if (terminal.level.getGameTime() % interval == 0) {
            for (var i = 6; i < 12; i++) {
                var resource = terminal.items.getResource(i);
                if (resource.isEmpty())
                    continue;
                int canExtract;
                try (var transaction = Transaction.openRoot()) {
                    canExtract = terminal.items.extract(i, resource, Integer.MAX_VALUE, transaction);
                }
                if (canExtract <= 0)
                    continue;
                var extracted = network.routeItem(pipe.getBlockPos(), terminal.getBlockPos(), resource, canExtract, true);
                if (extracted <= 0)
                    continue;
                try (var transaction = Transaction.openRoot()) {
                    terminal.items.extract(i, resource, extracted, transaction);
                    transaction.commit();
                }
                break;
            }

            if (!terminal.existingRequests.isEmpty()) {
                var request = terminal.existingRequests.remove();
                network.resolveNetworkLock(request);
                network.requestExistingItem(request.location, pipe.getBlockPos(), terminal.getBlockPos(), request, request.resource, request.amount, ItemEquality.NBT);
                update = true;
            }
        }

        if (terminal.level.getGameTime() % 100 == 0 || update) {
            var lookingPlayers = terminal.getLookingPlayers();
            if (lookingPlayers.length > 0)
                terminal.updateItems(lookingPlayers);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        var network = PipeNetwork.get(this.level);
        for (var lock : this.existingRequests)
            network.resolveNetworkLock(lock);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null)
            Utility.dropInventory(this, this.items);
    }

    public String getInvalidTerminalReason() {
        var network = PipeNetwork.get(this.level);
        var pipes = Arrays.stream(Direction.values())
            .map(d -> network.getPipe(this.worldPosition.relative(d)))
            .filter(Objects::nonNull).count();
        if (pipes <= 0)
            return "info." + PrettyPipes.ID + ".no_pipe_connected";
        if (pipes > 1)
            return "info." + PrettyPipes.ID + ".too_many_pipes_connected";
        return null;
    }

    public PipeBlockEntity getConnectedPipe() {
        var network = PipeNetwork.get(this.level);
        for (var dir : Direction.values()) {
            var pipe = network.getPipe(this.worldPosition.relative(dir));
            if (pipe != null)
                return pipe;
        }
        return null;
    }

    public void updateItems(Player... playersToSync) {
        var pipe = this.getConnectedPipe();
        if (pipe == null)
            return;
        this.networkItems = this.collectItems(ItemEquality.NBT);
        if (playersToSync.length > 0) {
            var clientItems = this.networkItems.values().stream().map(NetworkItem::asStack).collect(Collectors.toList());
            var clientCraftables = PipeNetwork.get(this.level).getAllCraftables(pipe.getBlockPos()).stream().map(Pair::getRight).collect(Collectors.toList());
            var currentlyCrafting = this.getCurrentlyCrafting(true).stream().sorted(Comparator.comparingInt(ItemStack::getCount).reversed()).collect(Collectors.toList());
            for (var player : playersToSync) {
                if (!(player.containerMenu instanceof ItemTerminalContainer container))
                    continue;
                if (container.tile != this)
                    continue;
                ((ServerPlayer) player).connection.send(new PacketNetworkItems(clientItems, clientCraftables, currentlyCrafting));
            }
        }
    }

    public void requestItem(Player player, ItemResource resource, int amount, int componentsHash) {
        var network = PipeNetwork.get(this.level);
        network.startProfile("terminal_request_item");
        this.updateItems();
        if (componentsHash != 0) {
            var filter = resource;
            resource = this.networkItems.values().stream()
                .map(i -> i.asResource().getLeft())
                .filter(r -> {
                    // don't compare with nbt equality here or the data hashing thing is pointless
                    if (!ItemEquality.compare(this.level.registryAccess(), r, filter))
                        return false;
                    var stack = r.toStack();
                    return !stack.isComponentsPatchEmpty() && stack.getComponents().hashCode() == componentsHash;
                })
                .findFirst().orElse(filter);
        }
        var requested = this.requestItemImpl(resource, amount, ItemTerminalBlockEntity.onItemUnavailable(player, false));
        if (requested > 0) {
            player.sendSystemMessage(Component.translatable("info." + PrettyPipes.ID + ".sending", requested, resource.getHoverName()).setStyle(Style.EMPTY.applyFormat(ChatFormatting.GREEN)));
        } else {
            ItemTerminalBlockEntity.onItemUnavailable(player, false).accept(resource);
        }
        network.endProfile();
    }

    public int requestItemImpl(ItemResource resource, int amount, Consumer<ItemResource> unavailableConsumer) {
        var item = this.networkItems.get(new EquatableItemResource(this.level.registryAccess(), resource, ItemEquality.NBT));
        Collection<NetworkLocation> locations = item == null ? Collections.emptyList() : item.getLocations();
        var network = PipeNetwork.get(this.level);
        var ret = network.requestLocksAndStartCrafting(this.getConnectedPipe().getBlockPos(), locations, unavailableConsumer, resource, amount, new Stack<>(), ItemEquality.NBT);
        this.existingRequests.addAll(ret.getLeft());
        return ret.getMiddle();
    }

    public Player[] getLookingPlayers() {
        return this.level.players().stream().filter(p -> p.containerMenu instanceof ItemTerminalContainer container && container.tile == this).toArray(Player[]::new);
    }

    private Map<EquatableItemResource, NetworkItem> collectItems(ItemEquality... equalityTypes) {
        var network = PipeNetwork.get(this.level);
        network.startProfile("terminal_collect_items");
        var pipe = this.getConnectedPipe();
        Map<EquatableItemResource, NetworkItem> items = new HashMap<>();
        for (var location : network.getOrderedNetworkItems(pipe.getBlockPos())) {
            for (var entry : location.getAllItems(this.level)) {
                // make sure we can extract from this slot to display it
                var extractable = location.getExtractableAmount(this.level, entry.getKey(), equalityTypes);
                if (extractable <= 0)
                    continue;
                var equatable = new EquatableItemResource(this.level.registryAccess(), entry.getLeft(), equalityTypes);
                var item = items.computeIfAbsent(equatable, NetworkItem::new);
                item.add(location, extractable);
            }
        }
        network.endProfile();
        return items;
    }

    private List<ItemStack> getCurrentlyCrafting(boolean includeCanceled) {
        var network = PipeNetwork.get(this.level);
        var pipe = this.getConnectedPipe();
        if (pipe == null)
            return Collections.emptyList();
        var crafting = network.getCurrentlyCrafting(pipe.getBlockPos(), includeCanceled);
        return crafting.stream().map(Pair::getRight).collect(Collectors.toList());
    }

    public void cancelCrafting(boolean force) {
        var network = PipeNetwork.get(this.level);
        var pipe = this.getConnectedPipe();
        if (pipe == null)
            return;
        for (var craftable : network.getAllCraftables(pipe.getBlockPos())) {
            var otherPipe = network.getPipe(craftable.getLeft());
            if (otherPipe != null)
                otherPipe.getActiveCrafts().removeIf(c -> c.markCanceledOrResolve(network, force));
        }
        var lookingPlayers = this.getLookingPlayers();
        if (lookingPlayers.length > 0)
            this.updateItems(lookingPlayers);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.items.serialize(output.child("items"));
        var list = output.childrenList("requests");
        for (var request : this.existingRequests)
            request.serialize(list.addChild());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items.deserialize(input.childOrEmpty("items"));
        this.existingRequests.clear();
        for (var request : input.childrenListOrEmpty("requests"))
            this.existingRequests.add(new NetworkLock(request));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + PrettyPipes.ID + ".item_terminal");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inv, Player player) {
        return new ItemTerminalContainer(Registry.itemTerminalContainer, window, player, this.worldPosition);
    }

    @Override
    public ConnectionType getConnectionType(BlockPos pipePos, Direction direction) {
        return ConnectionType.CONNECTED;
    }

    @Override
    public int insertItem(BlockPos pipePos, Direction direction, ItemResource resource, int amount, TransactionContext transaction) {
        var pos = pipePos.relative(direction);
        var tile = Utility.getBlockEntity(ItemTerminalBlockEntity.class, this.level, pos);
        return tile != null ? ResourceHandlerUtil.insertStacking(RangedResourceHandler.of(tile.items, 0, 6), resource, amount, transaction) : 0;
    }

    @Override
    public boolean allowsModules(BlockPos pipePos, Direction direction) {
        return true;
    }

    public static Consumer<ItemResource> onItemUnavailable(Player player, boolean ignore) {
        return s -> {
            if (ignore)
                return;
            player.sendSystemMessage(Component.translatable("info." + PrettyPipes.ID + ".not_found", s.getHoverName()).setStyle(Style.EMPTY.applyFormat(ChatFormatting.RED)));
        };
    }

}
