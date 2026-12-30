package de.ellpeck.prettypipes.misc;

import de.ellpeck.prettypipes.Utility;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

public class FilterSlot extends SlotItemHandler {

    private final boolean onlyOneItem;
    private final RegistryAccess registryAccess;

    public FilterSlot(IItemHandler itemHandler, int index, int xPosition, int yPosition, boolean onlyOneItem, RegistryAccess registryAccess) {
        super(itemHandler, index, xPosition, yPosition);
        this.onlyOneItem = onlyOneItem;
        this.registryAccess = registryAccess;
    }

    public static boolean checkFilter(AbstractContainerMenu menu, int slotId) {
        if (slotId >= 0 && slotId < menu.slots.size()) {
            var slot = menu.getSlot(slotId);
            if (slot instanceof FilterSlot) {
                ((FilterSlot) slot).slotClick(menu);
                return true;
            }
        }
        return false;
    }

    public void slotClick(AbstractContainerMenu menu, ItemStack itemStack) {
        this.slotClickMethod(this.getItem(), itemStack);
    }

    private void slotClick(AbstractContainerMenu menu) {
        var heldStack = menu.getCarried();
        var stackInSlot = this.getItem();

        slotClickMethod(stackInSlot, heldStack);
    }

    @Override
    public void set(ItemStack stack) {
        if (!Utility.isTooLarge(stack, this.registryAccess))
            super.set(stack);
    }

    private void slotClickMethod(ItemStack stackInSlot, ItemStack itemStack) {
        if (!stackInSlot.isEmpty() && itemStack.isEmpty()) {
            this.set(ItemStack.EMPTY);
        } else if (!itemStack.isEmpty()) {
            var s = itemStack.copy();
            if (this.onlyOneItem)
                s.setCount(1);
            this.set(s);
        }
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player playerIn) {
        return false;
    }

}
