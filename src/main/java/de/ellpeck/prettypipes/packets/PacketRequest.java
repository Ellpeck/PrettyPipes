package de.ellpeck.prettypipes.packets;

import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Utility;
import de.ellpeck.prettypipes.terminal.ItemTerminalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.transfer.item.ItemResource;

public record PacketRequest(BlockPos pos, ItemResource resource, int componentsHash, int amount) implements CustomPacketPayload {

    public static final Type<PacketRequest> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PrettyPipes.ID, "request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketRequest> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, PacketRequest::pos,
        ItemResource.STREAM_CODEC, PacketRequest::resource,
        ByteBufCodecs.INT, PacketRequest::componentsHash,
        ByteBufCodecs.INT, PacketRequest::amount,
        PacketRequest::new);

    public PacketRequest(BlockPos pos, ItemResource resource, int amount) {
        this(pos, resource, !resource.isComponentsPatchEmpty() ? resource.getComponents().hashCode() : 0, amount);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PacketRequest.TYPE;
    }

    public static void onMessage(PacketRequest message, IPayloadContext ctx) {
        var player = ctx.player();
        var tile = Utility.getBlockEntity(ItemTerminalBlockEntity.class, player.level(), message.pos);
        tile.requestItem(player, message.resource, message.amount, message.componentsHash);

    }

}
