package de.ellpeck.prettypipes.terminal.containers;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.List;
import java.util.stream.IntStream;

public class WrappedCraftingInventory implements CraftingContainer {

    private final ItemStacksResourceHandler items;
    private final CraftingTerminalContainer eventHandler;

    public WrappedCraftingInventory(ItemStacksResourceHandler items, CraftingTerminalContainer eventHandlerIn) {
        this.eventHandler = eventHandlerIn;
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        for (var i = 0; i < this.items.size(); i++) {
            if (!this.items.getResource(i).isEmpty())
                return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int index) {
        return ItemUtil.getStack(this.items, index);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        var before = this.getItem(index);
        this.items.set(index, ItemResource.EMPTY, 0);
        return before;
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        var slotStack = this.getItem(index);
        var ret = !slotStack.isEmpty() && count > 0 ? slotStack.split(count) : ItemStack.EMPTY;
        if (!ret.isEmpty()) {
            this.eventHandler.slotsChanged(this);
        }
        return ret;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        this.items.set(index, ItemResource.of(stack), stack.count());
        this.eventHandler.slotsChanged(this);
    }

    @Override
    public void setChanged() {
        this.eventHandler.slotsChanged(this);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        for (var i = 0; i < this.items.size(); i++)
            this.items.set(i, ItemResource.EMPTY, 0);
    }

    @Override
    public void fillStackedContents(StackedItemContents contents) {
        for (var i = 0; i < this.items.size(); i++)
            contents.accountStack(this.getItem(i));
    }

    @Override
    public int getWidth() {
        return 3;
    }

    @Override
    public int getHeight() {
        return 3;
    }

    @Override
    public List<ItemStack> getItems() {
        return IntStream.range(0, this.getContainerSize()).mapToObj(this::getItem).toList();
    }

}
