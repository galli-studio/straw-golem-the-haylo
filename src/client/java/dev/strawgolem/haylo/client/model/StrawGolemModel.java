package dev.strawgolem.haylo.client.model;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.client.renderer.StrawGolemRenderState;
import dev.strawgolem.haylo.entity.GolemIdleEmote;
import dev.strawgolem.haylo.entity.HayloTier;
import dev.strawgolem.haylo.entity.HeartCoreType;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class StrawGolemModel extends EntityModel<StrawGolemRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "straw_golem"),
			"main"
	);

	private final ModelPart head;
	private final ModelPart body;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	private final ModelPart coreIron;
	private final ModelPart coreGold;
	private final ModelPart coreDiamond;

	private final ModelPart hayloPivot;
	private final ModelPart hayloStraw;
	private final ModelPart hayloGolden;
	private final ModelPart hayloRadiant;

	public StrawGolemModel(ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		this.body = root.getChild("body");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");

		this.coreIron = this.body.getChild("core_iron");
		this.coreGold = this.body.getChild("core_gold");
		this.coreDiamond = this.body.getChild("core_diamond");

		this.hayloPivot = root.getChild("haylo_pivot");
		this.hayloStraw = this.hayloPivot.getChild("haylo_straw");
		this.hayloGolden = this.hayloPivot.getChild("haylo_golden");
		this.hayloRadiant = this.hayloPivot.getChild("haylo_radiant");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		// Upgraded cute 8x7x8 carved pumpkin head with tilted organic stem and little green leaf!
		PartDefinition head = root.addOrReplaceChild(
				"head",
				CubeListBuilder.create()
						.texOffs(0, 0)
						.addBox(-4.0F, -7.0F, -4.0F, 8.0F, 7.0F, 8.0F),
				PartPose.offset(0.0F, 13.0F, 0.0F)
		);
		head.addOrReplaceChild(
				"stem",
				CubeListBuilder.create()
						.texOffs(32, 0)
						.addBox(-1.0F, -2.5F, -1.0F, 2.0F, 3.0F, 2.0F),
				PartPose.offsetAndRotation(0.0F, -6.8F, 0.2F, -0.26F, 0.0F, 0.14F)
		);
		head.addOrReplaceChild(
				"leaf",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F),
				PartPose.offsetAndRotation(0.6F, -7.2F, 0.2F, 0.12F, -0.35F, 0.24F)
		);

		// Bound hay-bale torso
		PartDefinition body = root.addOrReplaceChild(
				"body",
				CubeListBuilder.create()
						.texOffs(0, 16)
						.addBox(-4.0F, -7.0F, -3.5F, 8.0F, 7.0F, 7.0F),
				PartPose.offset(0.0F, 20.0F, 0.0F)
		);

		// Visual Heart Core emblems embedded on the chest front
		body.addOrReplaceChild(
				"core_iron",
				CubeListBuilder.create().texOffs(36, 16).addBox(-1.5F, -5.0F, -3.85F, 3.0F, 3.0F, 1.0F),
				PartPose.ZERO
		);
		body.addOrReplaceChild(
				"core_gold",
				CubeListBuilder.create().texOffs(44, 16).addBox(-1.5F, -5.0F, -3.85F, 3.0F, 3.0F, 1.0F),
				PartPose.ZERO
		);
		body.addOrReplaceChild(
				"core_diamond",
				CubeListBuilder.create().texOffs(52, 16).addBox(-1.5F, -5.0F, -3.85F, 3.0F, 3.0F, 1.0F),
				PartPose.ZERO
		);

		// Stubby straw arms
		root.addOrReplaceChild(
				"right_arm",
				CubeListBuilder.create()
						.texOffs(24, 32)
						.addBox(-1.0F, -0.5F, -1.0F, 2.0F, 6.0F, 2.0F),
				PartPose.offset(-5.0F, 14.0F, 0.0F)
		);
		root.addOrReplaceChild(
				"left_arm",
				CubeListBuilder.create()
						.texOffs(32, 32)
						.addBox(-1.0F, -0.5F, -1.0F, 2.0F, 6.0F, 2.0F),
				PartPose.offset(5.0F, 14.0F, 0.0F)
		);

		// Little stubby straw legs
		root.addOrReplaceChild(
				"right_leg",
				CubeListBuilder.create()
						.texOffs(0, 32)
						.addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
				PartPose.offset(-2.0F, 20.0F, 0.0F)
		);
		root.addOrReplaceChild(
				"left_leg",
				CubeListBuilder.create()
						.texOffs(12, 32)
						.addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
				PartPose.offset(2.0F, 20.0F, 0.0F)
		);

		// Floating Haylo rings above the pumpkin stem
		PartDefinition hayloPivot = root.addOrReplaceChild(
				"haylo_pivot",
				CubeListBuilder.create(),
				PartPose.offset(0.0F, 2.0F, 0.0F)
		);
		addHayloRing(hayloPivot, "haylo_straw", 42);
		addHayloRing(hayloPivot, "haylo_golden", 49);
		addHayloRing(hayloPivot, "haylo_radiant", 56);

		return LayerDefinition.create(mesh, 64, 64);
	}

	private static void addHayloRing(PartDefinition parent, String name, int vOffset) {
		parent.addOrReplaceChild(
				name,
				CubeListBuilder.create()
						.texOffs(0, vOffset).addBox(-3.5F, -0.5F, -3.5F, 7.0F, 1.0F, 1.0F)
						.texOffs(0, vOffset).addBox(-3.5F, -0.5F, 2.5F, 7.0F, 1.0F, 1.0F)
						.texOffs(16, vOffset).addBox(2.5F, -0.5F, -2.5F, 1.0F, 1.0F, 5.0F)
						.texOffs(16, vOffset).addBox(-3.5F, -0.5F, -2.5F, 1.0F, 1.0F, 5.0F),
				PartPose.ZERO
		);
	}

	@Override
	public void setupAnim(StrawGolemRenderState state) {
		super.setupAnim(state);

		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

		float walkPos = state.walkAnimationPos;
		float walkSpeed = state.walkAnimationSpeed;

		// Never visually butt-slide if the golem is actively walking, fleeing, or being led on a leash!
		boolean sitting = (state.pouting || state.idleEmote == GolemIdleEmote.NAP_BY_LIGHT) && walkSpeed < 0.08F;
		if (sitting) {
			// Sitting pose (used for both hungry pouting and cozy nighttime napping by a light!)
			this.body.y = 22.5F;
			this.head.y = 15.5F;
			this.rightArm.y = 16.5F;
			this.leftArm.y = 16.5F;
			this.rightArm.xRot = -0.35F;
			this.leftArm.xRot = -0.35F;
			this.rightLeg.y = 22.5F;
			this.leftLeg.y = 22.5F;
			this.rightLeg.xRot = -1.35F;
			this.leftLeg.xRot = -1.35F;
			this.rightLeg.yRot = 0.25F;
			this.leftLeg.yRot = -0.25F;

			if (state.pouting) {
				this.head.xRot = 0.35F;
			} else {
				// Cozy sleepy head nod by the lantern
				this.head.xRot = 0.15F + Mth.sin(state.ageInTicks * 0.08F) * 0.12F;
				this.body.zRot = Mth.sin(state.ageInTicks * 0.06F) * 0.04F;
			}
		} else {
			// Energetic waddling walk cycle
			this.rightLeg.xRot = Mth.cos(walkPos * 0.6662F) * 1.1F * walkSpeed;
			this.leftLeg.xRot = Mth.cos(walkPos * 0.6662F + Mth.PI) * 1.1F * walkSpeed;
			if (state.harvesting) {
				// Cute rapid picking arm wiggle when harvesting crops!
				float pick = Mth.sin(state.ageInTicks * 1.1F) * 0.45F;
				this.rightArm.xRot = -1.05F + pick;
				this.leftArm.xRot = -1.05F - pick;
				this.head.xRot = 0.25F;
			} else if (state.carrying) {
				// Cradle the harvested crop gently in front of the chest
				this.rightArm.xRot = -0.95F;
				this.leftArm.xRot = -0.95F;
				this.rightArm.yRot = 0.2F;
				this.leftArm.yRot = -0.2F;
			} else {
				this.rightArm.xRot = Mth.cos(walkPos * 0.6662F + Mth.PI) * 0.9F * walkSpeed;
				this.leftArm.xRot = Mth.cos(walkPos * 0.6662F) * 0.9F * walkSpeed;
			}

			// Harmless daytime idle personality antics!
			if (!state.harvesting && !state.carrying) {
				switch (state.idleEmote) {
					case WAVE -> {
						this.rightArm.xRot = -2.4F;
						this.rightArm.zRot = 0.35F + Mth.sin(state.ageInTicks * 0.85F) * 0.45F;
						this.head.zRot = -0.15F;
					}
					case PIROUETTE -> {
						float spin = state.ageInTicks * 0.35F;
						this.body.yRot = spin;
						this.head.yRot = spin;
						this.rightArm.zRot = 1.25F + Mth.sin(state.ageInTicks * 0.6F) * 0.25F;
						this.leftArm.zRot = -1.25F - Mth.sin(state.ageInTicks * 0.6F) * 0.25F;
					}
					case ADMIRE_PLANT -> {
						this.head.zRot = Mth.sin(state.ageInTicks * 0.14F) * 0.32F;
						this.head.xRot = 0.32F;
					}
					default -> {
					}
				}
			}
		}

		// Subtle rain shiver when exposed without a Golden/Radiant Haylo
		if (state.shivering) {
			float shiver = Mth.sin(state.ageInTicks * 2.5F) * 0.06F;
			this.body.zRot = shiver;
			this.head.zRot = shiver * 1.2F;
		}

		// Toggle Heart Core chest emblem
		this.coreIron.visible = state.heartCore == HeartCoreType.IRON;
		this.coreGold.visible = state.heartCore == HeartCoreType.GOLD;
		this.coreDiamond.visible = state.heartCore == HeartCoreType.DIAMOND;

		// Toggle and gently animate the floating Haylo ring
		this.hayloStraw.visible = state.hayloTier == HayloTier.STRAW;
		this.hayloGolden.visible = state.hayloTier == HayloTier.GOLDEN;
		this.hayloRadiant.visible = state.hayloTier == HayloTier.RADIANT;

		boolean hasHaylo = state.hayloTier != HayloTier.NONE;
		this.hayloPivot.visible = hasHaylo;
		if (hasHaylo) {
			float baseY = sitting ? 4.5F : 2.0F;
			this.hayloPivot.y = baseY + Mth.sin(state.ageInTicks * 0.12F) * 0.65F;
			this.hayloPivot.yRot = state.ageInTicks * 0.045F;
			this.hayloPivot.xScale = 0.85F;
			this.hayloPivot.yScale = 0.85F;
			this.hayloPivot.zScale = 0.85F;
		}
	}
}
