package de.ellpeck.prettypipes.pipe;

import com.mojang.blaze3d.vertex.PoseStack;
import de.ellpeck.prettypipes.network.PipeNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.Random;

public class PipeRenderer implements BlockEntityRenderer<PipeBlockEntity> {

    private static final Random RANDOM = new Random();

    public PipeRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(PipeBlockEntity tile, float partialTicks, PoseStack matrixStack, MultiBufferSource source, int light, int overlay) {
        PipeRenderer.renderItems(tile.getLevel(), tile.getBlockPos(), partialTicks, matrixStack, source, light, overlay);
        if (tile.cover != null) {
            matrixStack.pushPose();
            var renderer = Minecraft.getInstance().getBlockRenderer();
            var model = renderer.getBlockModel(tile.cover);
            for (var layer : model.getRenderTypes(tile.cover, RandomSource.create(tile.cover.getSeed(tile.getBlockPos())), ModelData.EMPTY)) {
                renderer.getModelRenderer().tesselateBlock(tile.getLevel(), model, tile.cover, tile.getBlockPos(), matrixStack, source.getBuffer(layer), true, RandomSource.create(), tile.cover.getSeed(tile.getBlockPos()), overlay, ModelData.EMPTY, layer);
            }
            matrixStack.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(PipeBlockEntity blockEntity) {
        // our render bounding box should always be the full block in case we're covered
        return new AABB(blockEntity.getBlockPos());
    }

    /**
     * Renders the items currently in the pipe at {@code pos}. Call from the block entity renderer at {@code pos}, with
     * the pose stack as passed to {@link BlockEntityRenderer#render}.
     */
    public static void renderItems(Level level, BlockPos pos, float partialTicks, PoseStack matrixStack, MultiBufferSource source, int light, int overlay) {
        var items = PipeNetwork.get(level).getItemsInPipe(pos);
        if (items.isEmpty())
            return;
        matrixStack.pushPose();
        matrixStack.translate(-pos.getX(), -pos.getY(), -pos.getZ());
        for (var item : items) {
            matrixStack.pushPose();
            item.render(level, pos, matrixStack, PipeRenderer.RANDOM, partialTicks, light, overlay, source);
            matrixStack.popPose();
        }
        matrixStack.popPose();
    }

}
