package de.ellpeck.prettypipes.entities;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class PipeFrameRenderer extends ItemFrameRenderer<PipeFrameEntity> {

    public PipeFrameRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public void submit(ItemFrameRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        poseStack.pushPose();
        var vec3d = this.getRenderOffset(state);
        poseStack.translate(-vec3d.x, -vec3d.y, -vec3d.z);
        poseStack.translate(state.direction.getStepX() * 0.46875, state.direction.getStepY() * 0.46875, state.direction.getStepZ() * 0.46875);
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.rotation * 360.0F / 8.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));

        var font = this.getFont();
        var amount = ((RenderState) state).amount;
        var amountStrg = amount < 0 ? "?" : String.valueOf(amount);
        var amountSequence = FormattedCharSequence.forward(amountStrg, Style.EMPTY);
        var x = 0.5F - font.width(amountStrg) / 2F;
        poseStack.translate(0, 0.285F, 0.415F);
        poseStack.scale(-0.02F, -0.02F, 0.02F);
        submitNodeCollector.submitText(poseStack, x, 0, amountSequence, false, Font.DisplayMode.NORMAL, state.lightCoords, 0xFFFFFF, 0, 0);

        poseStack.popPose();
    }

    @Override
    public ItemFrameRenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(PipeFrameEntity entity, ItemFrameRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        ((RenderState) state).amount = entity.getAmount();
    }

    @OnlyIn(Dist.CLIENT)
    public static class RenderState extends ItemFrameRenderState {
        public int amount;
    }
}
