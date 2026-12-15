package dev.strawgolem.haylo.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.entity.HayloTier;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Renders fullbright emissive layers:
 * 1. Radiant Haylo ring glowing in the dark
 * 2. Jack o'Lantern glowing pumpkin eyes (and glowing eyes in Strawng Mode)
 */
public class StrawGolemRadiantGlowLayer extends RenderLayer<StrawGolemRenderState, EntityModel<StrawGolemRenderState>> {
	private static final Identifier NORMAL_HAYLO_GLOW = Identifier.fromNamespaceAndPath(
			StrawGolemHayloMod.MOD_ID,
			"textures/entity/straw_golem_radiant_glow.png"
	);
	private static final Identifier STRAWNG_HAYLO_GLOW = Identifier.fromNamespaceAndPath(
			StrawGolemHayloMod.MOD_ID,
			"textures/entity/strawng_golem_radiant_glow.png"
	);
	private static final Identifier NORMAL_EYES_GLOW = Identifier.fromNamespaceAndPath(
			StrawGolemHayloMod.MOD_ID,
			"textures/entity/straw_golem_eyes_glow.png"
	);
	private static final Identifier STRAWNG_EYES_GLOW = Identifier.fromNamespaceAndPath(
			StrawGolemHayloMod.MOD_ID,
			"textures/entity/strawng_golem_eyes_glow.png"
	);

	public StrawGolemRadiantGlowLayer(RenderLayerParent<StrawGolemRenderState, EntityModel<StrawGolemRenderState>> parent) {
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
		if (state.hayloTier == HayloTier.RADIANT) {
			Identifier hayloTex = state.powerMode ? STRAWNG_HAYLO_GLOW : NORMAL_HAYLO_GLOW;
			submitNodeCollector.order(1).submitModel(
					this.getParentModel(),
					state,
					poseStack,
					RenderTypes.eyes(hayloTex),
					0x00F000F0,
					OverlayTexture.NO_OVERLAY,
					state.outlineColor
					//? if <26.3 {
					/*, null*/
					//?}
			);
		}

		if (state.glowingEyes || state.powerMode) {
			Identifier eyesTex = state.powerMode ? STRAWNG_EYES_GLOW : NORMAL_EYES_GLOW;
			submitNodeCollector.order(2).submitModel(
					this.getParentModel(),
					state,
					poseStack,
					RenderTypes.eyes(eyesTex),
					0x00F000F0,
					OverlayTexture.NO_OVERLAY,
					state.outlineColor
					//? if <26.3 {
					/*, null*/
					//?}
			);
		}
	}
}
