package dev.strawgolem.haylo.client.screen;

import dev.strawgolem.haylo.entity.GolemFoodType;
import dev.strawgolem.haylo.entity.GolemIdleEmote;
import dev.strawgolem.haylo.entity.HayloTier;
import dev.strawgolem.haylo.entity.HeartCoreType;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import dev.strawgolem.haylo.menu.StrawGolemMenu;
import dev.strawgolem.haylo.network.GolemTogglePayload;
import dev.strawgolem.haylo.registry.GolemCompatRegistry;
import dev.strawgolem.haylo.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=26.4 {
/*import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;*/
//?} else {
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//?}
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class StrawGolemScreen extends AbstractContainerScreen<StrawGolemMenu> {
	private static final int GUI_WIDTH = 236;
	private static final int GUI_HEIGHT = 232;

	private static final int TAB_CROPS = 0;
	private static final int TAB_CONTAINERS = 1;
	private static final int GRID_COLS = 6;
	private static final int GRID_ROWS = 2;
	private static final int ITEMS_PER_PAGE = GRID_COLS * GRID_ROWS;

	private static final ItemStack WHEAT_ICON = new ItemStack(Items.WHEAT);
	private static final ItemStack APPLE_ICON = new ItemStack(Items.APPLE);
	private static final ItemStack GOLDEN_APPLE_ICON = new ItemStack(Items.GOLDEN_APPLE);
	private static final ItemStack HEART_CORE_GHOST = new ItemStack(Items.IRON_INGOT);
	private static final ItemStack HAYLO_GHOST = new ItemStack(ModItems.STRAW_HAYLO);

	private final List<GolemCompatRegistry.FilterEntry> cropEntries;
	private final List<GolemCompatRegistry.FilterEntry> containerEntries;

	private int activeTab = TAB_CROPS;
	private int page = 0;

	private Button cropsTabButton;
	private Button storageTabButton;
	private Button prevPageButton;
	private Button nextPageButton;
	private final List<ToggleTileButton> filterTileButtons = new ArrayList<>();

	public StrawGolemScreen(StrawGolemMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
		this.titleLabelX = 8;
		this.titleLabelY = 6;
		this.inventoryLabelX = StrawGolemMenu.PLAYER_INV_X;
		this.inventoryLabelY = 138;

		this.cropEntries = GolemCompatRegistry.discoverCrops();
		this.containerEntries = GolemCompatRegistry.discoverContainers();
	}

	@Override
	protected void init() {
		super.init();

		int x = this.leftPos;
		int y = this.topPos;

		this.cropsTabButton = this.addRenderableWidget(
				Button.builder(Component.translatable("screen.strawgolem_haylo.straw_golem.tab.crops"), btn -> {
							this.activeTab = TAB_CROPS;
							this.page = 0;
							updateTabWidgetState();
						})
						.bounds(x + 80, y + 76, 56, 14)
						.tooltip(Tooltip.create(Component.translatable("screen.strawgolem_haylo.straw_golem.tab.crops.hint")))
						.build()
		);

		this.storageTabButton = this.addRenderableWidget(
				Button.builder(Component.translatable("screen.strawgolem_haylo.straw_golem.tab.containers"), btn -> {
							this.activeTab = TAB_CONTAINERS;
							this.page = 0;
							updateTabWidgetState();
						})
						.bounds(x + 138, y + 76, 58, 14)
						.tooltip(Tooltip.create(Component.translatable("screen.strawgolem_haylo.straw_golem.tab.containers.hint")))
						.build()
		);

		this.prevPageButton = this.addRenderableWidget(
				Button.builder(Component.literal("<"), btn -> {
							if (this.page > 0) {
								this.page--;
								updateTabWidgetState();
							}
						})
						.bounds(x + 199, y + 76, 14, 14)
						.build()
		);

		this.nextPageButton = this.addRenderableWidget(
				Button.builder(Component.literal(">"), btn -> {
							if (this.page < maxPage()) {
								this.page++;
								updateTabWidgetState();
							}
						})
						.bounds(x + 214, y + 76, 14, 14)
						.build()
		);

		// Compact "Set Home" button right below the two equipment slots
		this.addRenderableWidget(
				Button.builder(Component.translatable("screen.strawgolem_haylo.straw_golem.set_home"), btn ->
								sendToggle(GolemTogglePayload.CATEGORY_SET_HOME, "here")
						)
						.bounds(x + 183, y + 53, 44, 14)
						.tooltip(Tooltip.create(Component.translatable("screen.strawgolem_haylo.straw_golem.set_home.hint")))
						.build()
		);

		// Food toggles (real AbstractButton widgets for native MC 26.3 click/cursor/sound handling)
		GolemFoodType[] foodTypes = {GolemFoodType.WHEAT, GolemFoodType.APPLE, GolemFoodType.GOLDEN_APPLE};
		ItemStack[] foodIcons = {WHEAT_ICON, APPLE_ICON, GOLDEN_APPLE_ICON};
		String[] foodKeys = {"wheat", "apple", "golden_apple"};
		for (int i = 0; i < 3; i++) {
			final GolemFoodType foodType = foodTypes[i];
			final ItemStack icon = foodIcons[i];
			final String key = foodKeys[i];
			this.addRenderableWidget(new ToggleTileButton(
					x + 9 + i * 22,
					y + 93,
					icon.getHoverName(),
					() -> icon,
					() -> {
						StrawGolemEntity golem = this.menu.getGolem();
						return golem != null && golem.isFoodAllowed(foodType);
					},
					() -> sendToggle(GolemTogglePayload.CATEGORY_FOOD, key)
			));
		}

		// Filter grid tiles (crops / containers, dynamically rebound when switching tab/page)
		this.filterTileButtons.clear();
		for (int i = 0; i < ITEMS_PER_PAGE; i++) {
			final int slotIndex = i;
			int col = i % GRID_COLS;
			int row = i / GRID_COLS;
			ToggleTileButton tileButton = new ToggleTileButton(
					x + 81 + col * 24,
					y + 93 + row * 22,
					Component.empty(),
					() -> {
						GolemCompatRegistry.FilterEntry entry = getEntryForGridSlot(slotIndex);
						return entry != null ? entry.icon() : ItemStack.EMPTY;
					},
					() -> {
						GolemCompatRegistry.FilterEntry entry = getEntryForGridSlot(slotIndex);
						StrawGolemEntity golem = this.menu.getGolem();
						if (entry == null || golem == null) {
							return true;
						}
						return this.activeTab == TAB_CROPS
								? !golem.getDisabledCrops().contains(entry.blockId())
								: !golem.getDisabledContainers().contains(entry.blockId());
					},
					() -> {
						GolemCompatRegistry.FilterEntry entry = getEntryForGridSlot(slotIndex);
						if (entry != null) {
							byte category = this.activeTab == TAB_CROPS
									? GolemTogglePayload.CATEGORY_CROP
									: GolemTogglePayload.CATEGORY_CONTAINER;
							sendToggle(category, entry.blockId().toString());
						}
					}
			);
			this.filterTileButtons.add(this.addRenderableWidget(tileButton));
		}

		updateTabWidgetState();
	}

	private GolemCompatRegistry.FilterEntry getEntryForGridSlot(int slotIndex) {
		List<GolemCompatRegistry.FilterEntry> entries = currentEntries();
		int idx = this.page * ITEMS_PER_PAGE + slotIndex;
		return (idx >= 0 && idx < entries.size()) ? entries.get(idx) : null;
	}

	private void updateTabWidgetState() {
		if (this.cropsTabButton != null) {
			this.cropsTabButton.active = this.activeTab != TAB_CROPS;
		}
		if (this.storageTabButton != null) {
			this.storageTabButton.active = this.activeTab != TAB_CONTAINERS;
		}
		int max = maxPage();
		boolean showPaging = max > 0;
		if (this.prevPageButton != null) {
			setWidgetVisible(this.prevPageButton, showPaging);
			this.prevPageButton.active = this.page > 0;
		}
		if (this.nextPageButton != null) {
			setWidgetVisible(this.nextPageButton, showPaging);
			this.nextPageButton.active = this.page < max;
		}
		for (int i = 0; i < this.filterTileButtons.size(); i++) {
			GolemCompatRegistry.FilterEntry entry = getEntryForGridSlot(i);
			ToggleTileButton tileButton = this.filterTileButtons.get(i);
			boolean present = entry != null;
			setWidgetVisible(tileButton, present);
			tileButton.active = present;
			if (present) {
				tileButton.setMessage(entry.label());
			}
		}
	}

	private static void setWidgetVisible(AbstractWidget widget, boolean visible) {
		//? if >=26.4 {
		/*widget.setVisible(visible);*/
		//?} else {
		widget.visible = visible;
		//?}
	}

	private List<GolemCompatRegistry.FilterEntry> currentEntries() {
		return this.activeTab == TAB_CROPS ? this.cropEntries : this.containerEntries;
	}

	private int maxPage() {
		int size = currentEntries().size();
		return Math.max(0, (size - 1) / ITEMS_PER_PAGE);
	}

	//? if >=26.4 {
	/*@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		renderGolemBackground(graphics, graphics.mouseX(), graphics.mouseY());
	}*/
	//?} else {
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		renderGolemBackground(graphics, mouseX, mouseY);
	}
	//?}

	private void renderGolemBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int x = this.leftPos;
		int y = this.topPos;

		// Outer Vanilla-style beveled gray panel
		drawPanel(graphics, x, y, this.imageWidth, this.imageHeight);

		// 3D Golem portrait frame (top-left)
		drawRecessedBox(graphics, x + 8, y + 18, 50, 52, 0xFF1F2329);

		StrawGolemEntity golem = this.menu.getGolem();
		if (golem != null) {
			int previewScale = golem.isPowerMode() ? 18 : 28;
			//? if >=26.4 {
			/*EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
					graphics,
					x + 9,
					y + 19,
					x + 57,
					y + 69,
					(float) previewScale,
					0.0625F,
					golem
			);*/
			//?} else {
			InventoryScreen.extractEntityInInventoryFollowsMouse(
					graphics,
					x + 9,
					y + 19,
					x + 57,
					y + 69,
					previewScale,
					0.0625F,
					mouseX,
					mouseY,
					golem
			);
			//?}
			drawStatusBars(graphics, golem, x + 64, y + 20);
		}

		// Equipment slot frames (Heart Core + Haylo) with subtle ghost icons when empty
		drawSlotFrame(graphics, x + StrawGolemMenu.HEART_CORE_SLOT_X - 1, y + StrawGolemMenu.HEART_CORE_SLOT_Y - 1);
		drawSlotFrame(graphics, x + StrawGolemMenu.HAYLO_SLOT_X - 1, y + StrawGolemMenu.HAYLO_SLOT_Y - 1);

		if (!this.menu.slots.get(StrawGolemMenu.SLOT_HEART_CORE).hasItem()) {
			graphics.item(HEART_CORE_GHOST, x + StrawGolemMenu.HEART_CORE_SLOT_X, y + StrawGolemMenu.HEART_CORE_SLOT_Y);
			graphics.fill(
					x + StrawGolemMenu.HEART_CORE_SLOT_X,
					y + StrawGolemMenu.HEART_CORE_SLOT_Y,
					x + StrawGolemMenu.HEART_CORE_SLOT_X + 16,
					y + StrawGolemMenu.HEART_CORE_SLOT_Y + 16,
					0xAA8B8B8B
			);
		}
		if (!this.menu.slots.get(StrawGolemMenu.SLOT_HAYLO).hasItem()) {
			graphics.item(HAYLO_GHOST, x + StrawGolemMenu.HAYLO_SLOT_X, y + StrawGolemMenu.HAYLO_SLOT_Y);
			graphics.fill(
					x + StrawGolemMenu.HAYLO_SLOT_X,
					y + StrawGolemMenu.HAYLO_SLOT_Y,
					x + StrawGolemMenu.HAYLO_SLOT_X + 16,
					y + StrawGolemMenu.HAYLO_SLOT_Y + 16,
					0xAA8B8B8B
			);
		}

		// Divider line above filters
		graphics.fill(x + 8, y + 73, x + this.imageWidth - 8, y + 74, 0xFF8B8B8B);
		graphics.fill(x + 8, y + 74, x + this.imageWidth - 8, y + 75, 0xFFFFFFFF);

		// Food section header + subtle recessed tray behind the filter grid widgets
		graphics.text(
				this.font,
				Component.translatable("screen.strawgolem_haylo.straw_golem.food"),
				x + 9,
				y + 79,
				0xFF404040,
				false
		);
		drawRecessedBox(graphics, x + 78, y + 91, 150, 46, 0xFF9E9E9E);

		// Player inventory & hotbar slot frames
		for (int i = StrawGolemMenu.GOLEM_SLOT_COUNT; i < this.menu.slots.size(); i++) {
			Slot slot = this.menu.slots.get(i);
			drawSlotFrame(graphics, x + slot.x - 1, y + slot.y - 1);
		}
	}

	private void drawStatusBars(GuiGraphicsExtractor graphics, StrawGolemEntity golem, int bx, int by) {
		int barWidth = 110;

		// Health bar
		float hp = golem.getHealth();
		float maxHp = Math.max(1.0F, golem.getMaxHealth());
		float hpRatio = Math.clamp(hp / maxHp, 0.0F, 1.0F);
		drawRecessedBox(graphics, bx, by, barWidth, 12, 0xFF3A1A1A);
		int hpFill = Math.round((barWidth - 2) * hpRatio);
		if (hpFill > 0) {
			graphics.fill(bx + 1, by + 1, bx + 1 + hpFill, by + 11, 0xFFD63939);
			graphics.fill(bx + 1, by + 1, bx + 1 + hpFill, by + 4, 0xFFF05E5E);
		}
		String hpText = String.format(java.util.Locale.ROOT, "%s %d/%d",
				Component.translatable("screen.strawgolem_haylo.straw_golem.hp").getString(),
				Math.round(hp),
				Math.round(maxHp)
		);
		graphics.text(this.font, hpText, bx + 4, by + 2, 0xFFFFFFFF, true);

		// Hunger bar
		int hunger = golem.getHunger();
		float hungerRatio = Math.clamp(hunger / (float) StrawGolemEntity.MAX_HUNGER, 0.0F, 1.0F);
		int hy = by + 16;
		drawRecessedBox(graphics, bx, hy, barWidth, 12, 0xFF382A14);
		int hungerFill = Math.round((barWidth - 2) * hungerRatio);
		if (hungerFill > 0) {
			graphics.fill(bx + 1, hy + 1, bx + 1 + hungerFill, hy + 11, 0xFFD99526);
			graphics.fill(bx + 1, hy + 1, bx + 1 + hungerFill, hy + 4, 0xFFF2BC4E);
		}
		String hungerText = String.format(java.util.Locale.ROOT, "%s %d/%d",
				Component.translatable("screen.strawgolem_haylo.straw_golem.hunger").getString(),
				hunger,
				StrawGolemEntity.MAX_HUNGER
		);
		graphics.text(this.font, hungerText, bx + 4, hy + 2, 0xFFFFFFFF, true);

		// Status badge
		int sy = by + 33;
		Component status;
		int badgeColor;
		if (golem.isPowerMode()) {
			int secondsLeft = Math.max(1, (golem.getPowerModeTicks() + 19) / 20);
			status = Component.translatable("screen.strawgolem_haylo.straw_golem.status.power_timer", secondsLeft);
			badgeColor = 0xFFB8860B;
		} else if (golem.isPouting()) {
			status = Component.translatable("screen.strawgolem_haylo.straw_golem.status.pouting");
			badgeColor = 0xFF9E3A2B;
		} else if (golem.isStorageFull()) {
			status = Component.translatable("screen.strawgolem_haylo.straw_golem.status.storage_full");
			badgeColor = 0xFFB8621B;
		} else if (golem.isShivering()) {
			status = Component.translatable("screen.strawgolem_haylo.straw_golem.status.rain");
			badgeColor = 0xFF3E638C;
		} else if (golem.getIdleEmote() == GolemIdleEmote.NAP_BY_LIGHT) {
			status = Component.translatable("screen.strawgolem_haylo.straw_golem.status.cozy");
			badgeColor = 0xFF5D4B8A;
		} else {
			status = Component.translatable("screen.strawgolem_haylo.straw_golem.status.active");
			badgeColor = 0xFF3D7A38;
		}
		drawRecessedBox(graphics, bx, sy, barWidth, 13, badgeColor);
		graphics.text(this.font, status, bx + 4, sy + 3, 0xFFFFFFFF, true);
	}

	//? if >=26.4 {
	/*@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		renderGolemLabels(graphics);
	}*/
	//?} else {
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		renderGolemLabels(graphics);
	}
	//?}

	private void renderGolemLabels(GuiGraphicsExtractor graphics) {
		graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
		graphics.text(
				this.font,
				Component.translatable("screen.strawgolem_haylo.straw_golem.equipment"),
				StrawGolemMenu.HEART_CORE_SLOT_X - 2,
				18,
				0xFF404040,
				false
		);
		graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
	}

	//? if >=26.4 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		renderGolemTooltips(graphics, graphics.mouseX(), graphics.mouseY());
	}*/
	//?} else {
	@Override
	protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		super.extractTooltip(graphics, mouseX, mouseY);
		renderGolemTooltips(graphics, mouseX, mouseY);
	}
	//?}

	private Slot getCurrentHoveredSlot() {
		//? if >=26.4 {
		/*SlotWidget sw = this.getHoveredSlot();
		return sw != null ? sw.slot() : null;*/
		//?} else {
		return this.hoveredSlot;
		//?}
	}

	private void renderGolemTooltips(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int x = this.leftPos;
		int y = this.topPos;
		StrawGolemEntity golem = this.menu.getGolem();

		// Empty Equipment Slot hints
		Slot currentHovered = getCurrentHoveredSlot();
		if (currentHovered != null && !currentHovered.hasItem()) {
			if (currentHovered.index == StrawGolemMenu.SLOT_HEART_CORE) {
				graphics.setTooltipForNextFrame(this.font, List.of(
						Component.translatable("screen.strawgolem_haylo.straw_golem.slot.heart_core").withStyle(ChatFormatting.GOLD),
						Component.translatable("screen.strawgolem_haylo.straw_golem.slot.heart_core.hint").withStyle(ChatFormatting.GRAY)
				), Optional.empty(), mouseX, mouseY);
				return;
			}
			if (currentHovered.index == StrawGolemMenu.SLOT_HAYLO) {
				graphics.setTooltipForNextFrame(this.font, List.of(
						Component.translatable("screen.strawgolem_haylo.straw_golem.slot.haylo").withStyle(ChatFormatting.AQUA),
						Component.translatable("screen.strawgolem_haylo.straw_golem.slot.haylo.hint").withStyle(ChatFormatting.GRAY)
				), Optional.empty(), mouseX, mouseY);
				return;
			}
		}

		// Live stats hover tooltip on the status badge (home coords, armor, blessing, carried count)
		if (golem != null && isInside(mouseX, mouseY, x + 64, y + 53, 110, 13)) {
			List<Component> lines = new ArrayList<>();
			lines.add(Component.translatable("screen.strawgolem_haylo.straw_golem.stats.title").withStyle(ChatFormatting.GOLD));
			BlockPos home = golem.getHomePos();
			if (home != null) {
				lines.add(Component.translatable(
						"screen.strawgolem_haylo.straw_golem.stats.home",
						home.getX(), home.getY(), home.getZ()
				).withStyle(ChatFormatting.GRAY));
			}
			HeartCoreType core = golem.getHeartCore();
			int armorPct = Math.round(core.damageReduction() * 100.0F);
			lines.add(Component.translatable(
					"screen.strawgolem_haylo.straw_golem.stats.armor",
					armorPct
			).withStyle(armorPct > 0 ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));

			HayloTier tier = golem.getHayloTier();
			int blessPct = Math.round(tier.harvestBlessingChance() * 100.0F);
			int hungerPct = Math.round((1.0F - tier.hungerDrainMultiplier()) * 100.0F);
			lines.add(Component.translatable(
					"screen.strawgolem_haylo.straw_golem.stats.haylo",
					blessPct, hungerPct
			).withStyle(tier != HayloTier.NONE ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));

			lines.add(Component.translatable(
					"screen.strawgolem_haylo.straw_golem.stats.carrying",
					golem.getSyncedCarriedCount()
			).withStyle(ChatFormatting.GREEN));

			graphics.setTooltipForNextFrame(this.font, lines, Optional.empty(), mouseX, mouseY);
			return;
		}

		// Food toggle tooltips
		GolemFoodType[] foodTypes = {GolemFoodType.WHEAT, GolemFoodType.APPLE, GolemFoodType.GOLDEN_APPLE};
		ItemStack[] foodIcons = {WHEAT_ICON, APPLE_ICON, GOLDEN_APPLE_ICON};
		String[] foodHints = {
				"screen.strawgolem_haylo.straw_golem.food.wheat.hint",
				"screen.strawgolem_haylo.straw_golem.food.apple.hint",
				"screen.strawgolem_haylo.straw_golem.food.golden_apple.hint"
		};
		for (int i = 0; i < 3; i++) {
			int tx = x + 9 + i * 22;
			int ty = y + 93;
			if (isInside(mouseX, mouseY, tx, ty, 20, 20)) {
				boolean enabled = golem != null && golem.isFoodAllowed(foodTypes[i]);
				List<Component> lines = List.of(
						foodIcons[i].getHoverName(),
						Component.translatable(foodHints[i]).withStyle(ChatFormatting.GRAY),
						stateLine(enabled)
				);
				graphics.setTooltipForNextFrame(this.font, lines, Optional.empty(), mouseX, mouseY);
				return;
			}
		}

		// Filter grid tooltips (crops / containers)
		List<GolemCompatRegistry.FilterEntry> entries = currentEntries();
		int startIndex = this.page * ITEMS_PER_PAGE;
		for (int i = 0; i < ITEMS_PER_PAGE; i++) {
			int idx = startIndex + i;
			if (idx >= entries.size()) {
				break;
			}
			int col = i % GRID_COLS;
			int row = i / GRID_COLS;
			int tx = x + 81 + col * 24;
			int ty = y + 93 + row * 22;
			if (isInside(mouseX, mouseY, tx, ty, 20, 20)) {
				GolemCompatRegistry.FilterEntry entry = entries.get(idx);
				boolean enabled = golem == null || (this.activeTab == TAB_CROPS
						? !golem.getDisabledCrops().contains(entry.blockId())
						: !golem.getDisabledContainers().contains(entry.blockId()));
				List<Component> lines = new ArrayList<>();
				lines.add(entry.label());
				if (entry.modded()) {
					lines.add(Component.literal(entry.blockId().getNamespace()).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
				}
				lines.add(stateLine(enabled));
				graphics.setTooltipForNextFrame(this.font, lines, Optional.empty(), mouseX, mouseY);
				return;
			}
		}
	}

	private void sendToggle(byte category, String key) {
		ClientPlayNetworking.send(new GolemTogglePayload(this.menu.getEntityId(), category, key));
	}

	private final class ToggleTileButton extends AbstractButton {
		private final Supplier<ItemStack> iconSupplier;
		private final BooleanSupplier enabledSupplier;
		private final Runnable onPressAction;

		ToggleTileButton(
				int x,
				int y,
				Component narration,
				Supplier<ItemStack> iconSupplier,
				BooleanSupplier enabledSupplier,
				Runnable onPressAction
		) {
			super(x, y, 20, 20, narration);
			this.iconSupplier = iconSupplier;
			this.enabledSupplier = enabledSupplier;
			this.onPressAction = onPressAction;
		}

		@Override
		public void onPress(InputWithModifiers input) {
			this.onPressAction.run();
		}

		//? if >=26.4 {
		/*@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			renderTile(graphics);
		}*/
		//?} else {
		@Override
		protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
			renderTile(graphics);
		}
		//?}

		private void renderTile(GuiGraphicsExtractor graphics) {
			drawToggleTile(
					graphics,
					this.getX(),
					this.getY(),
					this.iconSupplier.get(),
					this.enabledSupplier.getAsBoolean(),
					this.isHovered() || this.isFocused()
			);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	private static Component stateLine(boolean enabled) {
		return Component.translatable(
				enabled ? "screen.strawgolem_haylo.straw_golem.enabled" : "screen.strawgolem_haylo.straw_golem.disabled"
		).withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED);
	}

	private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static void drawPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, 0xFF000000);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
		g.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
		g.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
		g.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
		g.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, 0xFF555555);
	}

	private static void drawRecessedBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int fillColor) {
		g.fill(x, y, x + w, y + h, 0xFF373737);
		g.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fillColor);
	}

	private static void drawSlotFrame(GuiGraphicsExtractor g, int x, int y) {
		drawRecessedBox(g, x, y, 18, 18, 0xFF8B8B8B);
	}

	private void drawToggleTile(
			GuiGraphicsExtractor g,
			int x,
			int y,
			ItemStack icon,
			boolean enabled,
			boolean hovered
	) {
		int border = enabled ? 0xFF2F8A2F : 0xFF8C3535;
		int fill = enabled ? (hovered ? 0xFF6B8E67 : 0xFF547252) : (hovered ? 0xFF594848 : 0xFF453B3B);
		g.fill(x, y, x + 20, y + 20, border);
		g.fill(x + 1, y + 1, x + 19, y + 19, fill);
		g.item(icon, x + 2, y + 2);
		int pipColor = enabled ? 0xFF6EEB6E : 0xFFE85656;
		g.fill(x + 15, y + 15, x + 18, y + 18, pipColor);
	}
}
