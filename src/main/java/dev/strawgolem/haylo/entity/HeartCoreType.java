package dev.strawgolem.haylo.entity;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public enum HeartCoreType {
	NONE(0, null, 0.0F, 0.0F, 0.0F),
	IRON(1, Items.IRON_INGOT, 0.30F, 0.0F, 0.15F),
	GOLD(2, Items.GOLD_INGOT, 0.40F, 0.04F, 0.15F),
	DIAMOND(3, Items.DIAMOND, 0.60F, 0.0F, 0.50F);

	private final int id;
	@Nullable
	private final Item item;
	private final float damageReduction;
	private final float speedBonus;
	private final float knockbackResistance;

	HeartCoreType(
			int id,
			@Nullable Item item,
			float damageReduction,
			float speedBonus,
			float knockbackResistance
	) {
		this.id = id;
		this.item = item;
		this.damageReduction = damageReduction;
		this.speedBonus = speedBonus;
		this.knockbackResistance = knockbackResistance;
	}

	public int id() {
		return id;
	}

	@Nullable
	public Item item() {
		return item;
	}

	public float damageReduction() {
		return damageReduction;
	}

	public float speedBonus() {
		return speedBonus;
	}

	public float knockbackResistance() {
		return knockbackResistance;
	}

	public boolean preventsAnimalNibbling() {
		return this != NONE;
	}

	public static HeartCoreType byId(int id) {
		for (HeartCoreType type : values()) {
			if (type.id == id) {
				return type;
			}
		}
		return NONE;
	}

	public static HeartCoreType fromItem(Item item) {
		for (HeartCoreType type : values()) {
			if (type.item != null && type.item == item) {
				return type;
			}
		}
		return NONE;
	}
}
