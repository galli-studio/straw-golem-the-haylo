package dev.strawgolem.haylo.menu;

import dev.strawgolem.haylo.entity.HeartCoreType;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import dev.strawgolem.haylo.item.HayloItem;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class StrawGolemMenu extends AbstractContainerMenu {
	public static final int SLOT_HEART_CORE = 0;
	public static final int SLOT_HAYLO = 1;
	public static final int GOLEM_SLOT_COUNT = 2;

	public static final int HEART_CORE_SLOT_X = 184;
	public static final int HEART_CORE_SLOT_Y = 28;
	public static final int HAYLO_SLOT_X = 208;
	public static final int HAYLO_SLOT_Y = 28;
	public static final int PLAYER_INV_X = 37;
	public static final int PLAYER_INV_Y = 148;

	@Nullable
	private final StrawGolemEntity golem;
	private final int entityId;

	public StrawGolemMenu(int syncId, Inventory playerInventory, int entityId) {
		super(ModMenus.STRAW_GOLEM_MENU, syncId);
		this.entityId = entityId;
		Entity entity = playerInventory.player.level().getEntity(entityId);
		this.golem = entity instanceof StrawGolemEntity sg ? sg : null;

		Container equipmentContainer = new GolemEquipmentContainer();

		// Slot 0: Heart Core (Iron / Gold / Diamond)
		//? if >=26.4 {
		/*this.addSlot(new Slot(equipmentContainer, SLOT_HEART_CORE, HEART_CORE_SLOT_X, HEART_CORE_SLOT_Y, Slot.Section.EQUIPMENT) {*/
		//?} else {
		this.addSlot(new Slot(equipmentContainer, SLOT_HEART_CORE, HEART_CORE_SLOT_X, HEART_CORE_SLOT_Y) {
		//?}
			@Override
			public boolean mayPlace(ItemStack stack) {
				return HeartCoreType.fromItem(stack.getItem()) != HeartCoreType.NONE;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});

		// Slot 1: Haylo (Straw / Golden / Radiant)
		//? if >=26.4 {
		/*this.addSlot(new Slot(equipmentContainer, SLOT_HAYLO, HAYLO_SLOT_X, HAYLO_SLOT_Y, Slot.Section.EQUIPMENT) {*/
		//?} else {
		this.addSlot(new Slot(equipmentContainer, SLOT_HAYLO, HAYLO_SLOT_X, HAYLO_SLOT_Y) {
		//?}
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.getItem() instanceof HayloItem;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});

		// Standard 3x9 player inventory + hotbar
		this.addStandardInventorySlots(playerInventory, PLAYER_INV_X, PLAYER_INV_Y);
	}

	@Nullable
	public StrawGolemEntity getGolem() {
		return this.golem;
	}

	public int getEntityId() {
		return this.entityId;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (this.golem != null && !player.level().isClientSide() && this.golem.isInteractingPlayer(player)) {
			this.golem.setInteractingPlayer(null);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return this.golem != null
				&& this.golem.isAlive()
				&& player.distanceToSqr(this.golem) <= 64.0
				&& (player.level().isClientSide() || this.golem.isInteractingPlayer(player));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		ItemStack moved = ItemStack.EMPTY;
		Slot slot = this.slots.get(slotIndex);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			moved = stack.copy();

			if (slotIndex < GOLEM_SLOT_COUNT) {
				if (!this.moveItemStackTo(stack, GOLEM_SLOT_COUNT, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (HeartCoreType.fromItem(stack.getItem()) != HeartCoreType.NONE) {
				if (!this.moveItemStackTo(stack, SLOT_HEART_CORE, SLOT_HEART_CORE + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else if (stack.getItem() instanceof HayloItem) {
				if (!this.moveItemStackTo(stack, SLOT_HAYLO, SLOT_HAYLO + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else {
				return ItemStack.EMPTY;
			}

			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
		}
		return moved;
	}

	private class GolemEquipmentContainer implements Container {
		@Override
		public int getContainerSize() {
			return GOLEM_SLOT_COUNT;
		}

		@Override
		public boolean isEmpty() {
			return getItem(SLOT_HEART_CORE).isEmpty() && getItem(SLOT_HAYLO).isEmpty();
		}

		@Override
		public ItemStack getItem(int slot) {
			return golem != null ? golem.getEquipmentStack(slot) : ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			if (golem == null || amount <= 0) {
				return ItemStack.EMPTY;
			}
			ItemStack current = golem.getEquipmentStack(slot);
			if (current.isEmpty()) {
				return ItemStack.EMPTY;
			}
			ItemStack split = current.split(amount);
			golem.setEquipmentStack(slot, current.isEmpty() ? ItemStack.EMPTY : current);
			return split;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			if (golem == null) {
				return ItemStack.EMPTY;
			}
			ItemStack current = golem.getEquipmentStack(slot);
			golem.setEquipmentStack(slot, ItemStack.EMPTY);
			return current;
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			if (golem != null) {
				golem.setEquipmentStack(slot, stack);
			}
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public void setChanged() {
		}

		@Override
		public boolean stillValid(Player player) {
			return StrawGolemMenu.this.stillValid(player);
		}

		@Override
		public void clearContent() {
			if (golem != null) {
				golem.setEquipmentStack(SLOT_HEART_CORE, ItemStack.EMPTY);
				golem.setEquipmentStack(SLOT_HAYLO, ItemStack.EMPTY);
			}
		}
	}
}
