package de.ellpeck.prettypipes.misc;

import de.ellpeck.prettypipes.Utility;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.IndexModifier;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import org.jetbrains.annotations.NotNull;

public class FilterSlot extends ResourceHandlerSlot {

    private final boolean onlyOneItem;
    private final RegistryAccess registryAccess;

    public FilterSlot(ResourceHandler<ItemResource> handler, IndexModifier<ItemResource> slotModifier, int handlerSlot, int xPosition, int yPosition, boolean onlyOneItem, RegistryAccess registryAccess) {
        super(handler, slotModifier, handlerSlot, xPosition, yPosition);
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
        this.slotClickMethod(stackInSlot, heldStack);
    }

    @Override
    protected void setStackCopy(ItemStack stack) {
        if (!Utility.isTooLarge(stack, this.registryAccess))
            super.setStackCopy(stack);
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
