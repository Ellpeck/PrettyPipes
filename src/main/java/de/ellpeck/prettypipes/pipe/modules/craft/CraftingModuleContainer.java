package de.ellpeck.prettypipes.pipe.modules.craft;

import de.ellpeck.prettypipes.misc.FilterSlot;
import de.ellpeck.prettypipes.pipe.containers.AbstractPipeContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

public class CraftingModuleContainer extends AbstractPipeContainer<CraftingModuleItem> {

    public ItemStacksResourceHandler input;
    public ItemStacksResourceHandler output;
    public boolean emitRedstone;
    public CraftingModuleItem.InsertionType insertionType;
    public boolean insertUnstacked;
    public boolean modified;

    public CraftingModuleContainer(MenuType<?> type, int id, Player player, BlockPos pos, int moduleIndex) {
        super(type, id, player, pos, moduleIndex);
    }

    @Override
    protected void addSlots() {
        var contents = this.moduleStack.get(CraftingModuleItem.Contents.TYPE);
        this.emitRedstone = contents.emitRedstone();
        this.insertionType = contents.insertionType();
        this.insertUnstacked = contents.insertUnstacked();

        this.input = new ItemStacksResourceHandler(contents.input().copyToList()) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousContents) {
                super.onContentsChanged(index, previousContents);
                CraftingModuleContainer.this.modified = true;
            }
        };
        for (var i = 0; i < this.input.size(); i++)
            this.addSlot(new FilterSlot(this.input, this.input::set, i, (176 - this.input.size() * 18) / 2 + 1 + i % 9 * 18, 17 + 32 + i / 9 * 18, false, this.tile.getLevel().registryAccess()));

        this.output = new ItemStacksResourceHandler(contents.output().copyToList()) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousContents) {
                super.onContentsChanged(index, previousContents);
                CraftingModuleContainer.this.modified = true;
            }
        };
        for (var i = 0; i < this.output.size(); i++)
            this.addSlot(new FilterSlot(this.output, this.output::set, i, (176 - this.output.size() * 18) / 2 + 1 + i % 9 * 18, 85 + i / 9 * 18, false, this.tile.getLevel().registryAccess()));
    }

    @Override
    public void removed(Player playerIn) {
        super.removed(playerIn);
        if (this.modified) {
            this.moduleStack.set(CraftingModuleItem.Contents.TYPE, new CraftingModuleItem.Contents(this.input, this.output, this.emitRedstone, this.insertionType, this.insertUnstacked));
            this.storeModuleStack();
        }
    }

}
