package dev.strawgolem.haylo.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.client.model.StrawGolemModel;
import dev.strawgolem.haylo.client.model.StrawngGolemModel;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class StrawGolemRenderer extends MobRenderer<StrawGolemEntity, StrawGolemRenderState, EntityModel<StrawGolemRenderState>> {
	private static final Identifier NORMAL_TEXTURE = Identifier.fromNamespaceAndPath(
			StrawGolemHayloMod.MOD_ID,
			"textures/entity/straw_golem.png"
	);
	private static final Identifier STRAWNG_TEXTURE = Identifier.fromNamespaceAndPath(
			StrawGolemHayloMod.MOD_ID,
			"textures/entity/strawng_golem.png"
	);

	private final StrawGolemModel normalModel;
	private final StrawngGolemModel strawngModel;

	public StrawGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new StrawGolemModel(context.bakeLayer(StrawGolemModel.LAYER_LOCATION)), 0.35F);
		this.normalModel = (StrawGolemModel) this.model;
		this.strawngModel = new StrawngGolemModel(context.bakeLayer(StrawngGolemModel.LAYER_LOCATION));
		this.addLayer(new StrawGolemCarriedItemLayer(this));
		this.addLayer(new StrawGolemRadiantGlowLayer(this));
	}

	@Override
	public StrawGolemRenderState createRenderState() {
		return new StrawGolemRenderState();
	}

	@Override
	public void extractRenderState(StrawGolemEntity entity, StrawGolemRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.pouting = entity.isPouting();
		state.powerMode = entity.isPowerMode();
		state.shivering = entity.isShivering();
		state.harvesting = entity.isHarvesting();
		state.glowingEyes = entity.hasGlowingEyes();
		state.attackAnimTicks = entity.getAttackAnimTicks();
		state.heartCore = entity.getHeartCore();
		state.hayloTier = entity.getHayloTier();
		state.idleEmote = entity.getIdleEmote();

		ItemStack carried = entity.getDisplayedCarriedItem();
		state.carrying = !carried.isEmpty();
		if (state.carrying) {
			this.itemModelResolver.updateForLiving(state.carriedItem, carried, ItemDisplayContext.GROUND, entity);
		} else {
			state.carriedItem.clear();
		}
	}

	@Override
	public void submit(
			StrawGolemRenderState state,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			CameraRenderState cameraRenderState
	) {
		this.model = state.powerMode ? this.strawngModel : this.normalModel;
		super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
	}

	@Override
	protected float getShadowRadius(StrawGolemRenderState state) {
		return state.powerMode ? 0.6F : 0.35F;
	}

	@Override
	public Identifier getTextureLocation(StrawGolemRenderState state) {
		return state.powerMode ? STRAWNG_TEXTURE : NORMAL_TEXTURE;
	}
}
