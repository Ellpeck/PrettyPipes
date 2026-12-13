package de.ellpeck.prettypipes.packets;

import com.google.common.collect.Streams;
import com.mojang.datafixers.util.Pair;
import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.terminal.CraftingTerminalBlockEntity;
import kotlin.collections.builders.ListBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public record PacketGhostSlot(BlockPos pos, List<Entry> stacks) implements CustomPacketPayload {

    public static final Type<PacketGhostSlot> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "ghost_slot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketGhostSlot> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, PacketGhostSlot::pos,
        ByteBufCodecs.collection(ArrayList::new, Entry.CODEC), PacketGhostSlot::stacks,
        PacketGhostSlot::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PacketGhostSlot.TYPE;
    }

    public static void onMessage(PacketGhostSlot message, IPayloadContext ctx) {
        var player = ctx.player();
        var tile = Utility.getBlockEntity(CraftingTerminalBlockEntity.class, player.level(), message.pos);
        if (tile != null)
            tile.setGhostItems(message.stacks);
    }

    // TODO the crafting module should probably also use a system like this to allow recipes that have multiple options & to also pick the items we have most of (like the terminal does in setGhostItems)
    public record Entry(Optional<List<ItemResource>> stacks, Optional<TagKey<Item>> tag) {

        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.collection(NonNullList::createWithCapacity, ItemResource.STREAM_CODEC)), Entry::stacks,
            ByteBufCodecs.optional(ByteBufCodecs.fromCodec(TagKey.codec(Registries.ITEM))), Entry::tag,
            Entry::new);

        public static Entry fromStacks(Level level, List<ItemResource> stacks) {
            var tag = Entry.getTagForStacks(level, stacks);
            if (tag != null) {
                return new Entry(Optional.empty(), Optional.of(tag));
            } else {
                return new Entry(Optional.of(stacks), Optional.empty());
            }
        }

        public List<ItemResource> getStacks(Level level) {
            return this.stacks.orElseGet(() ->
                Streams.stream(level.registryAccess().lookup(Registries.ITEM).orElseThrow().getTagOrEmpty(this.tag.orElseThrow()).iterator())
                    .filter(h -> h.value() != null & h.value() != Items.AIR)
                    .map(h -> ItemResource.of(h.value())).collect(Collectors.toList()));
        }

        private static TagKey<Item> getTagForStacks(Level level, List<ItemResource> stacks) {
            return level.registryAccess().lookup(Registries.ITEM).orElseThrow().getTags().filter(e -> {
                var tag = e.contents();
                if (tag.size() != stacks.size())
                    return false;
                for (var i = 0; i < tag.size(); i++) {
                    if (stacks.get(i).getItem() != tag.get(i).value())
                        return false;
                }
                return true;
            }).map(HolderSet.Named::key).findFirst().orElse(null);
        }

    }

}
