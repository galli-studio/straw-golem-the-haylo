package dev.strawgolem.haylo.item;

import dev.strawgolem.haylo.entity.HayloTier;
import net.minecraft.world.item.Item;

public class HayloItem extends Item {
	private final HayloTier tier;

	public HayloItem(HayloTier tier, Properties properties) {
		super(properties);
		this.tier = tier;
	}

	public HayloTier getTier() {
		return tier;
	}
}
