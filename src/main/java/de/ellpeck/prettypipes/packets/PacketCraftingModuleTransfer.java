package de.ellpeck.prettypipes.packets;

import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.pipe.modules.craft.CraftingModuleContainer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

import java.util.List;

public record PacketCraftingModuleTransfer(List<ItemStack> inputs, List<ItemStack> outputs) implements CustomPacketPayload {

    public static final Type<PacketCraftingModuleTransfer> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "crafting_module_transfer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCraftingModuleTransfer> CODEC = StreamCodec.composite(
        ItemStack.OPTIONAL_LIST_STREAM_CODEC, PacketCraftingModuleTransfer::inputs,
        ItemStack.OPTIONAL_LIST_STREAM_CODEC, PacketCraftingModuleTransfer::outputs,
        PacketCraftingModuleTransfer::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PacketCraftingModuleTransfer.TYPE;
    }

    public static void onMessage(PacketCraftingModuleTransfer message, IPayloadContext ctx) {
        var player = ctx.player();
        if (player.containerMenu instanceof CraftingModuleContainer container) {
            PacketCraftingModuleTransfer.copy(container.input, message.inputs, player.level().registryAccess());
            PacketCraftingModuleTransfer.copy(container.output, message.outputs, player.level().registryAccess());
            container.modified = true;
            container.broadcastChanges();
        }
    }

    private static void copy(ItemStacksResourceHandler container, List<ItemStack> contents, RegistryAccess registryAccess) {
        for (var i = 0; i < container.size(); i++) {
            if (i < contents.size()) {
                var stack = contents.get(i);
                if (Utility.isTooLarge(stack, registryAccess))
                    stack = ItemStack.EMPTY;
                container.set(i, ItemResource.of(stack), stack.count());
            } else {
                container.set(i, ItemResource.EMPTY, 0);
            }
        }
    }

}
