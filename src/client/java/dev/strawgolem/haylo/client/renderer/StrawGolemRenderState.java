package dev.strawgolem.haylo.client.renderer;

import dev.strawgolem.haylo.entity.GolemIdleEmote;
import dev.strawgolem.haylo.entity.HayloTier;
import dev.strawgolem.haylo.entity.HeartCoreType;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public class StrawGolemRenderState extends LivingEntityRenderState {
	public boolean pouting;
	public boolean powerMode;
	public boolean carrying;
	public boolean shivering;
	public boolean harvesting;
	public boolean glowingEyes;
	public int attackAnimTicks;
	public HeartCoreType heartCore = HeartCoreType.NONE;
	public HayloTier hayloTier = HayloTier.NONE;
	public GolemIdleEmote idleEmote = GolemIdleEmote.NONE;
	public final ItemStackRenderState carriedItem = new ItemStackRenderState();
}
