package dev.strawgolem.haylo.registry;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Version-agnostic accessors for grass/hay block sounds across Minecraft 26.1-26.4+.
 */
public final class GolemSounds {
	private GolemSounds() {
	}

	public static SoundEvent grassStep() {
		//? if >=26.4 {
		/*return SoundEvents.GRASS.stepSound().map(Holder::value).orElse(SoundEvents.DRY_GRASS);*/
		//?} else {
		return SoundEvents.GRASS_STEP;
		//?}
	}

	public static SoundEvent grassHit() {
		//? if >=26.4 {
		/*return SoundEvents.GRASS.hitSound().map(Holder::value).orElse(SoundEvents.DRY_GRASS);*/
		//?} else {
		return SoundEvents.GRASS_HIT;
		//?}
	}

	public static SoundEvent grassBreak() {
		//? if >=26.4 {
		/*return SoundEvents.GRASS.breakSound().map(Holder::value).orElse(SoundEvents.DRY_GRASS);*/
		//?} else {
		return SoundEvents.GRASS_BREAK;
		//?}
	}

	public static SoundEvent grassPlace() {
		//? if >=26.4 {
		/*return SoundEvents.GRASS.placeSound().map(Holder::value).orElse(SoundEvents.DRY_GRASS);*/
		//?} else {
		return SoundEvents.GRASS_PLACE;
		//?}
	}
}
