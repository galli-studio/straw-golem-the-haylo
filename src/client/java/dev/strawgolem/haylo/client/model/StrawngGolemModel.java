package dev.strawgolem.haylo.client.model;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.client.renderer.StrawGolemRenderState;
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

/**
 * Larger "Strawng Golem" form activated by eating a Golden Apple.
 * 3-tier V-taper hay-bale torso combined with single-piece Minecraft-style arms & legs,
 * classic red farmer's twine belt & cuffs, and carved pumpkin head with a slim vine headband.
 */
public class StrawngGolemModel extends EntityModel<StrawGolemRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "strawng_golem"),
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

	public StrawngGolemModel(ModelPart root) {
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

		// Sculpted pumpkin head (#1 Stoic Low) sitting directly on the broad chest (no neck!)
		PartDefinition head = root.addOrReplaceChild(
				"head",
				CubeListBuilder.create()
						.texOffs(0, 0)
						.addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, -2.0F, 0.0F)
		);
		head.addOrReplaceChild(
				"stem",
				CubeListBuilder.create()
						.texOffs(32, 0)
						.addBox(-1.0F, -2.5F, -1.0F, 2.0F, 3.0F, 2.0F),
				PartPose.offsetAndRotation(0.0F, -7.8F, 0.2F, -0.22F, 0.0F, 0.12F)
		);
		head.addOrReplaceChild(
				"leaf",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F),
				PartPose.offsetAndRotation(0.6F, -8.2F, 0.2F, 0.12F, -0.35F, 0.24F)
		);
		head.addOrReplaceChild(
				"vine_crown",
				CubeListBuilder.create()
						.texOffs(64, 0).addBox(-4.5F, -7.2F, -4.55F, 9.0F, 1.0F, 1.0F)
						.texOffs(64, 0).addBox(-4.5F, -7.2F, 3.55F, 9.0F, 1.0F, 1.0F)
						.texOffs(86, 0).addBox(3.55F, -7.2F, -4.5F, 1.0F, 1.0F, 9.0F)
						.texOffs(86, 0).addBox(-4.55F, -7.2F, -4.5F, 1.0F, 1.0F, 9.0F),
				PartPose.rotation(-0.07F, 0.0F, 0.0F)
		);

		// Athletic 3-tier V-taper hay torso: broad chest (12) -> ribcage (10) -> waist (8) -> hips (8)
		PartDefinition body = root.addOrReplaceChild(
				"body",
				CubeListBuilder.create()
						.texOffs(0, 16)
						.addBox(-6.0F, -12.5F, -3.0F, 12.0F, 6.0F, 6.0F)
						.texOffs(38, 16)
						.addBox(-5.0F, -6.5F, -2.5F, 10.0F, 3.0F, 5.0F)
						.texOffs(38, 25)
						.addBox(-4.0F, -3.5F, -2.0F, 8.0F, 3.0F, 4.0F)
						.texOffs(0, 29)
						.addBox(-4.0F, -0.5F, -2.0F, 8.0F, 2.0F, 4.0F),
				PartPose.offset(0.0F, 10.5F, 0.0F)
		);

		// Clean Heart Core chest emblems centered on the upper chest
		body.addOrReplaceChild(
				"core_iron",
				CubeListBuilder.create().texOffs(40, 34).addBox(-2.0F, -11.5F, -3.4F, 4.0F, 4.0F, 1.0F),
				PartPose.ZERO
		);
		body.addOrReplaceChild(
				"core_gold",
				CubeListBuilder.create().texOffs(50, 34).addBox(-2.0F, -11.5F, -3.4F, 4.0F, 4.0F, 1.0F),
				PartPose.ZERO
		);
		body.addOrReplaceChild(
				"core_diamond",
				CubeListBuilder.create().texOffs(60, 34).addBox(-2.0F, -11.5F, -3.4F, 4.0F, 4.0F, 1.0F),
				PartPose.ZERO
		);

		// Sturdy single-piece Minecraft arms with slightly longer Iron-Golem-inspired reach (4x17x4)
		root.addOrReplaceChild(
				"right_arm",
				CubeListBuilder.create()
						.texOffs(72, 16)
						.addBox(-3.6F, -0.5F, -2.0F, 4.0F, 17.0F, 4.0F),
				PartPose.offset(-6.0F, -0.5F, 0.0F)
		);
		root.addOrReplaceChild(
				"left_arm",
				CubeListBuilder.create()
						.texOffs(90, 16)
						.addBox(-0.4F, -0.5F, -2.0F, 4.0F, 17.0F, 4.0F),
				PartPose.offset(6.0F, -0.5F, 0.0F)
		);

		// Sturdy single-piece Minecraft legs (classic Golem stance)
		root.addOrReplaceChild(
				"right_leg",
				CubeListBuilder.create()
						.texOffs(0, 36)
						.addBox(-2.0F, 0.0F, -2.0F, 4.0F, 13.0F, 4.0F),
				PartPose.offset(-2.15F, 11.0F, 0.0F)
		);
		root.addOrReplaceChild(
				"left_leg",
				CubeListBuilder.create()
						.texOffs(18, 36)
						.addBox(-2.0F, 0.0F, -2.0F, 4.0F, 13.0F, 4.0F),
				PartPose.offset(2.15F, 11.0F, 0.0F)
		);

		// Floating Haylo above the pumpkin stem
		PartDefinition hayloPivot = root.addOrReplaceChild(
				"haylo_pivot",
				CubeListBuilder.create(),
				PartPose.offset(0.0F, -14.0F, 0.0F)
		);
		addHayloRing(hayloPivot, "haylo_straw", 40);
		addHayloRing(hayloPivot, "haylo_golden", 48);
		addHayloRing(hayloPivot, "haylo_radiant", 56);

		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void addHayloRing(PartDefinition parent, String name, int vOffset) {
		parent.addOrReplaceChild(
				name,
				CubeListBuilder.create()
						.texOffs(64, vOffset).addBox(-4.5F, -0.5F, -4.5F, 9.0F, 1.0F, 1.0F)
						.texOffs(64, vOffset).addBox(-4.5F, -0.5F, 3.5F, 9.0F, 1.0F, 1.0F)
						.texOffs(84, vOffset).addBox(3.5F, -0.5F, -3.5F, 1.0F, 1.0F, 7.0F)
						.texOffs(84, vOffset).addBox(-4.5F, -0.5F, -3.5F, 1.0F, 1.0F, 7.0F),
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

		// Sturdy Iron-Golem-like stride
		this.rightLeg.xRot = Mth.cos(walkPos * 0.6662F) * 0.78F * walkSpeed;
		this.leftLeg.xRot = Mth.cos(walkPos * 0.6662F + Mth.PI) * 0.78F * walkSpeed;

		if (state.attackAnimTicks > 0) {
			float swing = Mth.sin((state.attackAnimTicks / 10.0F) * Mth.PI);
			this.rightArm.xRot = -1.9F * swing;
			this.leftArm.xRot = -1.9F * swing;
			this.rightArm.zRot = 0.04F;
			this.leftArm.zRot = -0.04F;
		} else if (state.harvesting) {
			float pick = Mth.sin(state.ageInTicks * 0.9F) * 0.35F;
			this.rightArm.xRot = -0.85F + pick;
			this.leftArm.xRot = -0.85F - pick;
		} else if (state.carrying) {
			this.rightArm.xRot = -0.78F;
			this.leftArm.xRot = -0.78F;
			this.rightArm.yRot = 0.20F;
			this.leftArm.yRot = -0.20F;
		} else {
			this.rightArm.xRot = Mth.cos(walkPos * 0.6662F + Mth.PI) * 0.62F * walkSpeed;
			this.leftArm.xRot = Mth.cos(walkPos * 0.6662F) * 0.62F * walkSpeed;
			this.rightArm.zRot = 0.045F + Mth.sin(state.ageInTicks * 0.08F) * 0.02F;
			this.leftArm.zRot = -0.045F - Mth.sin(state.ageInTicks * 0.08F) * 0.02F;
		}

		// Heart Core chest emblem
		this.coreIron.visible = state.heartCore == HeartCoreType.IRON;
		this.coreGold.visible = state.heartCore == HeartCoreType.GOLD;
		this.coreDiamond.visible = state.heartCore == HeartCoreType.DIAMOND;

		// Floating Haylo ring
		this.hayloStraw.visible = state.hayloTier == HayloTier.STRAW;
		this.hayloGolden.visible = state.hayloTier == HayloTier.GOLDEN;
		this.hayloRadiant.visible = state.hayloTier == HayloTier.RADIANT;

		boolean hasHaylo = state.hayloTier != HayloTier.NONE;
		this.hayloPivot.visible = hasHaylo;
		if (hasHaylo) {
			this.hayloPivot.y = -14.0F + Mth.sin(state.ageInTicks * 0.12F) * 0.7F;
			this.hayloPivot.yRot = state.ageInTicks * 0.055F;
			this.hayloPivot.xScale = 0.85F;
			this.hayloPivot.yScale = 0.85F;
			this.hayloPivot.zScale = 0.85F;
		}
	}
}
