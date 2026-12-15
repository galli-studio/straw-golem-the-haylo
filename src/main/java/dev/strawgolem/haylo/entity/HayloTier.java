package dev.strawgolem.haylo.entity;

public enum HayloTier {
	NONE(0, 0.0F, 1.0F, false, false),
	STRAW(1, 0.15F, 0.80F, false, false),
	GOLDEN(2, 0.35F, 0.60F, true, false),
	RADIANT(3, 0.55F, 0.40F, true, true);

	private final int id;
	private final float harvestBlessingChance;
	private final float hungerDrainMultiplier;
	private final boolean rainProtected;
	private final boolean glowing;

	HayloTier(
			int id,
			float harvestBlessingChance,
			float hungerDrainMultiplier,
			boolean rainProtected,
			boolean glowing
	) {
		this.id = id;
		this.harvestBlessingChance = harvestBlessingChance;
		this.hungerDrainMultiplier = hungerDrainMultiplier;
		this.rainProtected = rainProtected;
		this.glowing = glowing;
	}

	public int id() {
		return id;
	}

	public float harvestBlessingChance() {
		return harvestBlessingChance;
	}

	public float hungerDrainMultiplier() {
		return hungerDrainMultiplier;
	}

	public boolean rainProtected() {
		return rainProtected;
	}

	public boolean glowing() {
		return glowing;
	}

	public static HayloTier byId(int id) {
		for (HayloTier tier : values()) {
			if (tier.id == id) {
				return tier;
			}
		}
		return NONE;
	}
}
