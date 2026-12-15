package dev.strawgolem.haylo.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class StrawGolemCarriedItemLayer extends RenderLayer<StrawGolemRenderState, EntityModel<StrawGolemRenderState>> {
	public StrawGolemCarriedItemLayer(RenderLayerParent<StrawGolemRenderState, EntityModel<StrawGolemRenderState>> parent) {
		super(parent);
	}

	@Override
	public void submit(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			StrawGolemRenderState state,
			float yRot,
			float xRot
	) {
		if (state.carriedItem.isEmpty()) {
			return;
		}

		poseStack.pushPose();
		if (state.powerMode) {
			// Held cleanly between the Strawng Golem's arms
			poseStack.translate(0.0F, 0.42F, -0.44F);
			//? if >=26.3 {
			poseStack.rotateDegrees(Axis.XP, 180.0F);
			poseStack.rotateDegrees(Axis.YP, 180.0F);
			//?} else {
			/*poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
			poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));*/
			//?}
			poseStack.scale(0.85F, 0.85F, 0.85F);
		} else {
			// Cradled upright between the small Straw Golem's outstretched arms
			float yOffset = state.pouting ? 1.12F : 1.02F;
			poseStack.translate(0.0F, yOffset, -0.32F);
			//? if >=26.3 {
			poseStack.rotateDegrees(Axis.XP, 180.0F);
			poseStack.rotateDegrees(Axis.YP, 180.0F);
			//?} else {
			/*poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
			poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));*/
			//?}
			poseStack.scale(0.60F, 0.60F, 0.60F);
		}
		state.carriedItem.submit(poseStack, submitNodeCollector, packedLight, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
