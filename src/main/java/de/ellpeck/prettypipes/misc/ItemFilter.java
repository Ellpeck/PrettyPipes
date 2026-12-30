package de.ellpeck.prettypipes.misc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.packets.PacketButton;
import de.ellpeck.prettypipes.pipe.PipeBlockEntity;
import de.ellpeck.prettypipes.pipe.modules.modifier.FilterModifierModuleItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ItemFilter {

    public final ItemStacksResourceHandler content;

    public boolean isWhitelist;
    public boolean canPopulateFromInventories;
    public boolean canModifyWhitelist = true;

    private final ItemStack stack;
    private final int moduleSlot;
    private final PipeBlockEntity pipe;

    private boolean modified;

    public ItemFilter(int size, ItemStack stack, int moduleSlot, PipeBlockEntity pipe) {
        this.content = new ItemStacksResourceHandler(size) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousContents) {
                ItemFilter.this.modified = true;
            }
        };
        this.stack = stack;
        this.moduleSlot = moduleSlot;
        this.pipe = pipe;
        this.load();
    }

    public List<Slot> getSlots(int x, int y) {
        List<Slot> slots = new ArrayList<>();
        for (var i = 0; i < this.content.size(); i++)
            slots.add(new FilterSlot(this.content, this.content::set, i, x + i % 9 * 18, y + i / 9 * 18, true, this.pipe.getLevel().registryAccess()));
        return slots;
    }

    public void onButtonPacket(IFilteredContainer menu, int id) {
        if (id == 0 && this.canModifyWhitelist) {
            this.isWhitelist = !this.isWhitelist;
            this.modified = true;
            this.save();
        } else if (id == 1 && this.canPopulateFromInventories) {
            var changed = false;
            // populate filter from inventories
            var filters = this.pipe.getFilters(null);
            for (var direction : Direction.values()) {
                var handler = this.pipe.getItemHandler(direction);
                if (handler == null)
                    continue;
                for (var i = 0; i < handler.size(); i++) {
                    var resource = handler.getResource(i);
                    if (resource.isEmpty() || this.isFiltered(resource, null) || Utility.isTooLarge(resource.toStack(), this.pipe.getLevel().registryAccess()))
                        continue;
                    // try inserting into ourselves and any filter increase modifiers
                    for (var filter : filters) {
                        // since items are saved as copies rather than modified, we need to use this instance here to make it display to players correctly
                        if (filter.moduleSlot == this.moduleSlot)
                            filter = this;
                        try (var transaction = Transaction.openRoot()) {
                            if (ResourceHandlerUtil.insertStacking(filter.content, resource, 1, transaction) > 0) {
                                transaction.commit();
                                changed = true;
                                filter.save();
                                break;
                            }
                        }
                    }
                }
            }
            if (changed)
                menu.onFilterPopulated();
        }
    }

    public boolean isAllowed(ItemResource resource, Direction direction) {
        return this.isFiltered(resource, direction) == this.isWhitelist;
    }

    private boolean isFiltered(ItemResource resource, Direction direction) {
        var types = ItemFilter.getEqualityTypes(this.pipe);
        // also check if any filter increase modules have the item we need
        for (var handler : this.pipe.getFilters(direction)) {
            // since items are saved as copies rather than modified, we need to use this instance here to make it display to players correctly
            if (handler.moduleSlot == this.moduleSlot)
                handler = this;
            for (var i = 0; i < handler.content.size(); i++) {
                var filter = handler.content.getResource(i);
                if (filter.isEmpty())
                    continue;
                if (ItemEquality.compare(this.pipe.getLevel().registryAccess(), resource, filter, types))
                    return true;
            }
        }
        return false;
    }

    public void save() {
        if (this.modified) {
            this.stack.set(Data.TYPE, new Data(this.content, this.isWhitelist));
            this.pipe.modules.set(this.moduleSlot, ItemResource.of(this.stack), this.stack.count());
            this.modified = false;
        }
    }

    public void load() {
        var content = this.stack.get(Data.TYPE);
        if (content != null) {
            for (var i = 0; i < this.content.size(); i++)
                this.content.set(i, content.items.getResource(i), content.items.getAmountAsInt(i));
            this.isWhitelist = content.whitelist;
        }
    }

    public static ItemEquality[] getEqualityTypes(PipeBlockEntity pipe) {
        return pipe.streamModules()
            .filter(m -> m.getRight() instanceof FilterModifierModuleItem)
            .map(m -> ((FilterModifierModuleItem) m.getRight()).getEqualityType(m.getLeft()))
            .toArray(ItemEquality[]::new);
    }

    public interface IFilteredContainer {

        ItemFilter getFilter();

        default void onFilterPopulated() {
        }

    }

    public record Data(ItemStacksResourceHandler items, boolean whitelist) {

        public static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
            Utility.ITEM_STACKS_RESOURCE_HANDLER_CODEC.fieldOf("items").forGetter(f -> f.items),
            Codec.BOOL.fieldOf("whitelist").forGetter(f -> f.whitelist)
        ).apply(i, Data::new));
        public static final DataComponentType<Data> TYPE = DataComponentType.<Data>builder().persistent(Data.CODEC).cacheEncoding().build();

    }

    public static class Widget {
        public static List<AbstractWidget> getButtons(ItemFilter filter, Screen gui, int x, int y, boolean rightAligned) {
            List<AbstractWidget> buttons = new ArrayList<>();
            if (filter.canModifyWhitelist) {
                var whitelistText = (Supplier<String>) () -> "info." + PrettyPipes.ID + "." + (filter.isWhitelist ? "whitelist" : "blacklist");
                var tooltip = (Supplier<Tooltip>) () -> Tooltip.create(Component.translatable(whitelistText.get() + ".description").withStyle(ChatFormatting.GRAY));
                buttons.add(Button.builder(Component.translatable(whitelistText.get()), button -> {
                    PacketButton.sendAndExecute(filter.pipe.getBlockPos(), PacketButton.ButtonResult.FILTER_CHANGE, List.of(0));
                    button.setMessage(Component.translatable(whitelistText.get()));
                    button.setTooltip(tooltip.get());
                }).bounds(x - 20, y, 20, 20).tooltip(tooltip.get()).build());
            }
            if (filter.canPopulateFromInventories) {
                buttons.add(Button.builder(Component.translatable("info." + PrettyPipes.ID + ".populate"), button -> PacketButton.sendAndExecute(filter.pipe.getBlockPos(), PacketButton.ButtonResult.FILTER_CHANGE, List.of(1))).bounds(x - 42, y, 20, 20).tooltip(Tooltip.create(Component.translatable("info." + PrettyPipes.ID + ".populate.description").withStyle(ChatFormatting.GRAY))).build());
            }
            return buttons;
        }
    }

}
