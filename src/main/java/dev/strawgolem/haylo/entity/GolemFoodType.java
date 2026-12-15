package dev.strawgolem.haylo.entity;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public enum GolemFoodType {
	WHEAT(Items.WHEAT, 4, 0.0F, 0, false),
	APPLE(Items.APPLE, 8, 2.0F, 20 * 15, false),
	GOLDEN_APPLE(Items.GOLDEN_APPLE, 10, 4.0F, 20 * 20, true);

	private final Item item;
	private final int hungerRestore;
	private final float instantHeal;
	private final int speedBoostTicks;
	private final boolean triggersPowerMode;

	GolemFoodType(Item item, int hungerRestore, float instantHeal, int speedBoostTicks, boolean triggersPowerMode) {
		this.item = item;
		this.hungerRestore = hungerRestore;
		this.instantHeal = instantHeal;
		this.speedBoostTicks = speedBoostTicks;
		this.triggersPowerMode = triggersPowerMode;
	}

	public Item item() {
		return item;
	}

	public int hungerRestore() {
		return hungerRestore;
	}

	public float instantHeal() {
		return instantHeal;
	}

	public int speedBoostTicks() {
		return speedBoostTicks;
	}

	public boolean triggersPowerMode() {
		return triggersPowerMode;
	}

	@Nullable
	public static GolemFoodType fromItem(Item item) {
		for (GolemFoodType type : values()) {
			if (type.item == item) {
				return type;
			}
		}
		return null;
	}
}
