package de.ellpeck.prettypipes.terminal;

import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Registry;
import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.misc.EquatableItemResource;
import de.ellpeck.prettypipes.misc.ItemEquality;
import de.ellpeck.prettypipes.network.NetworkLocation;
import de.ellpeck.prettypipes.network.PipeNetwork;
import de.ellpeck.prettypipes.packets.PacketGhostSlot;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import de.ellpeck.prettypipes.terminal.containers.CraftingTerminalContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public class CraftingTerminalBlockEntity extends ItemTerminalBlockEntity {

    public final ItemStacksResourceHandler craftItems = new ItemStacksResourceHandler(9) {
        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            for (var playerEntity : CraftingTerminalBlockEntity.this.getLookingPlayers())
                playerEntity.containerMenu.slotsChanged(null);
        }
    };
    public final ItemStacksResourceHandler ghostItems = new ItemStacksResourceHandler(9);

    public CraftingTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(Registry.craftingTerminalBlockEntity, pos, state);
    }

    public Pair<ItemResource, Integer> getRequestedCraftItem(int slot) {
        var item = this.craftItems.getResource(slot);
        if (!item.isEmpty())
            return Pair.of(item, this.craftItems.getAmountAsInt(slot));
        return Pair.of(this.ghostItems.getResource(slot), this.ghostItems.getAmountAsInt(slot));
    }

    public boolean isGhostItem(int slot) {
        return this.craftItems.getResource(slot).isEmpty() && !this.ghostItems.getResource(slot).isEmpty();
    }

    public void setGhostItems(List<PacketGhostSlot.Entry> stacks) {
        this.updateItems();
        for (var i = 0; i < this.ghostItems.size(); i++) {
            var items = stacks.get(i).getStacks(this.level);
            if (items.isEmpty()) {
                this.ghostItems.set(i, ItemResource.EMPTY, 0);
                continue;
            }
            var toSet = items.getFirst();
            // if we have more than one item to choose from, we want to pick the one that we have most of in the system
            if (items.size() > 1) {
                var highestAmount = 0;
                for (var stack : items) {
                    var amount = 0;
                    // check existing items
                    var network = this.networkItems.get(new EquatableItemResource(this.level.registryAccess(), stack, ItemEquality.NBT));
                    if (network != null) {
                        amount = network.getLocations().stream()
                            .mapToInt(l -> l.getExtractableAmount(this.level, stack, ItemEquality.NBT))
                            .sum();
                    }
                    // check craftables
                    if (amount <= 0 && highestAmount <= 0) {
                        var pipe = this.getConnectedPipe();
                        if (pipe != null)
                            amount = PipeNetwork.get(this.level).getCraftableAmount(pipe.getBlockPos(), null, stack, new Stack<>(), ItemEquality.NBT);
                    }
                    if (amount > highestAmount) {
                        highestAmount = amount;
                        toSet = stack;
                    }
                }
            }
            this.ghostItems.set(i, toSet, toSet.isEmpty() ? 0 : 1);
        }

        if (!this.level.isClientSide()) {
            List<PacketGhostSlot.Entry> clients = new ArrayList<>();
            for (var i = 0; i < this.ghostItems.size(); i++)
                clients.add(PacketGhostSlot.Entry.fromStacks(this.level, List.of(this.ghostItems.getResource(i))));
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) this.level, ChunkPos.containing(this.getBlockPos()), new PacketGhostSlot(this.getBlockPos(), clients));
        }
    }

    public void requestCraftingItems(Player player, int maxAmount, boolean force) {
        var pipe = this.getConnectedPipe();
        if (pipe == null)
            return;
        var network = PipeNetwork.get(this.level);
        network.startProfile("terminal_request_crafting");
        this.updateItems();
        // get the amount of crafts that we can do
        var lowestAvailable = CraftingTerminalBlockEntity.getAvailableCrafts(pipe, this.craftItems.size(), i -> Pair.of(this.getRequestedCraftItem(i).getKey(), 1), this::isGhostItem, s -> {
            var item = this.networkItems.get(s);
            return item != null ? item.getLocations() : Collections.emptyList();
        }, ItemTerminalBlockEntity.onItemUnavailable(player, force), new Stack<>(), ItemEquality.NBT);
        // if we're forcing, just pretend we have one available
        if (lowestAvailable <= 0 && force)
            lowestAvailable = maxAmount;
        if (lowestAvailable > 0) {
            // if we're limiting the amount, pretend we only have that amount available
            if (maxAmount < lowestAvailable)
                lowestAvailable = maxAmount;
            for (var i = 0; i < this.craftItems.size(); i++) {
                var requested = this.getRequestedCraftItem(i).getLeft();
                if (requested.isEmpty())
                    continue;
                this.requestItemImpl(requested, lowestAvailable, ItemTerminalBlockEntity.onItemUnavailable(player, force));
            }
            player.sendSystemMessage(Component.translatable("info." + PrettyPipes.ID + ".sending_ingredients", lowestAvailable).setStyle(Style.EMPTY.applyFormat(ChatFormatting.GREEN)));
        } else {
            player.sendSystemMessage(Component.translatable("info." + PrettyPipes.ID + ".hold_alt"));
        }
        network.endProfile();
    }

    public void sendItemsBack() {
        var outputInventory = RangedResourceHandler.of(this.items, 6, 12);
        for (var i = 0; i < this.craftItems.size(); i++) {
            var resource = this.craftItems.getResource(i);
            if (!resource.isEmpty()) {
                try (var transaction = Transaction.openRoot()) {
                    var inserted = ResourceHandlerUtil.insertStacking(outputInventory, resource, this.craftItems.getAmountAsInt(i), transaction);
                    if (inserted > 0)
                        this.craftItems.extract(resource, inserted, transaction);
                    transaction.commit();
                }
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.craftItems.serialize(output.child("craft_items"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.craftItems.deserialize(input.childOrEmpty("craft_items"));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + PrettyPipes.ID + ".crafting_terminal");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inv, Player player) {
        return new CraftingTerminalContainer(Registry.craftingTerminalContainer, window, player, this.worldPosition);
    }

    @Override
    public int insertItem(BlockPos pipePos, Direction direction, ItemResource resource, int amount, TransactionContext transaction) {
        var inserted = 0;
        var pos = pipePos.relative(direction);
        var tile = Utility.getBlockEntity(CraftingTerminalBlockEntity.class, this.level, pos);
        if (tile != null) {
            var lowestSlot = -1;
            do {
                for (var i = 0; i < tile.craftItems.size(); i++) {
                    var requested = tile.getRequestedCraftItem(i);
                    var count = tile.isGhostItem(i) ? 0 : requested.getRight();
                    if (!requested.getLeft().equals(resource))
                        continue;
                    // ensure that a single non-stackable item can still enter a ghost slot
                    if (!requested.getKey().test(ItemStack::isStackable) && count >= 1)
                        continue;
                    if (lowestSlot < 0 || !tile.isGhostItem(lowestSlot) && count < tile.getRequestedCraftItem(lowestSlot).getRight())
                        lowestSlot = i;
                }
                if (lowestSlot >= 0) {
                    // if there were remaining items inserting into the slot with lowest contents, we're overflowing
                    if (tile.craftItems.insert(lowestSlot, resource, 1, transaction) <= 0)
                        break;
                    inserted++;
                    if (inserted >= amount)
                        break;
                }
            }
            while (lowestSlot >= 0);
            if (inserted < amount)
                inserted += ResourceHandlerUtil.insertStacking(RangedResourceHandler.of(tile.items, 0, 6), resource, amount - inserted, transaction);
        }
        return inserted;
    }

    public static int getAvailableCrafts(PipeBlockEntity tile, int slots, Function<Integer, Pair<ItemResource, Integer>> inputFunction, Predicate<Integer> isGhost, Function<EquatableItemResource, Collection<NetworkLocation>> locationsFunction, Consumer<ItemResource> unavailableConsumer, Stack<ItemStack> dependencyChain, ItemEquality... equalityTypes) {
        var network = PipeNetwork.get(tile.getLevel());
        // the highest amount we can craft with the items we have
        var lowestAvailable = Integer.MAX_VALUE;
        // this is the amount of items required for each ingredient when crafting ONE
        Map<EquatableItemResource, MutableInt> requiredItems = new HashMap<>();
        for (var i = 0; i < slots; i++) {
            var requested = inputFunction.apply(i);
            if (requested.getLeft().isEmpty() || requested.getRight() <= 0)
                continue;
            var amount = requiredItems.computeIfAbsent(new EquatableItemResource(tile.level().registryAccess(), requested.getLeft(), equalityTypes), _ -> new MutableInt());
            amount.add(requested.getRight());
            // if no items fit into the crafting input, we still want to pretend they do for requesting
            var fit = Math.max(requested.getLeft().getMaxStackSize() - (isGhost.test(i) ? 0 : requested.getRight()), 1);
            if (lowestAvailable > fit)
                lowestAvailable = fit;
        }
        for (var entry : requiredItems.entrySet()) {
            var stack = entry.getKey();

            // total amount of available items of this type
            var available = 0;
            for (var location : locationsFunction.apply(stack)) {
                var amount = location.getExtractableAmount(tile.getLevel(), stack.resource(), equalityTypes);
                if (amount <= 0)
                    continue;
                amount -= network.getLockedAmount(location.getPos(), stack.resource(), null, equalityTypes);
                available += amount;
            }
            // divide the total by the amount required to get the amount that
            // we have available for each crafting slot that contains this item
            available /= entry.getValue().intValue();

            // check how many craftable items we have and add those on if we need to
            if (available < lowestAvailable) {
                var craftable = network.getCraftableAmount(tile.getBlockPos(), unavailableConsumer, stack.resource(), dependencyChain, equalityTypes);
                if (craftable > 0)
                    available += craftable / entry.getValue().intValue();
            }

            // clamp to the lowest available
            if (available < lowestAvailable)
                lowestAvailable = available;

            if (available <= 0 && unavailableConsumer != null)
                unavailableConsumer.accept(stack.resource());
        }
        return lowestAvailable;
    }

}
