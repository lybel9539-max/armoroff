package com.example.armoroff;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ArmorOffClient implements ClientModInitializer {

	// Oyuncu envanter menusunde zirh slotlari: 5=kask, 6=gogus, 7=pantolon, 8=bot
	private static final int ARMOR_FIRST = 5;
	private static final int ARMOR_LAST = 8;
	// Envanter + hotbar slotlari: 9..44
	private static final int INV_FIRST = 9;
	private static final int INV_LAST = 44;

	private static KeyMapping toggleKey;
	private static final List<ItemStack> savedArmor = new ArrayList<>();

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath("armoroff", "main"));

		toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.armoroff.toggle",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_R,
				category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.consumeClick()) {
				toggle(client);
			}
		});
	}

	private static void toggle(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null || mc.screen != null) return;

		InventoryMenu menu = player.inventoryMenu;

		boolean wearingSomething = false;
		for (int i = ARMOR_FIRST; i <= ARMOR_LAST; i++) {
			if (!menu.getSlot(i).getItem().isEmpty()) {
				wearingSomething = true;
				break;
			}
		}

		if (wearingSomething) {
			// ZIRHI CIKAR
			savedArmor.clear();
			for (int i = ARMOR_FIRST; i <= ARMOR_LAST; i++) {
				ItemStack stack = menu.getSlot(i).getItem();
				if (!stack.isEmpty()) {
					savedArmor.add(stack.copy());
					quickMove(mc, player, i);
				}
			}
			player.displayClientMessage(Component.literal("Zirh cikarildi"), true);
		} else if (!savedArmor.isEmpty()) {
			// ZIRHI GERI GIY
			for (ItemStack wanted : savedArmor) {
				for (int i = INV_FIRST; i <= INV_LAST; i++) {
					ItemStack inSlot = menu.getSlot(i).getItem();
					if (!inSlot.isEmpty() && ItemStack.isSameItemSameComponents(inSlot, wanted)) {
						quickMove(mc, player, i);
						break;
					}
				}
			}
			savedArmor.clear();
			player.displayClientMessage(Component.literal("Zirh giyildi"), true);
		}
	}

	private static void quickMove(Minecraft mc, LocalPlayer player, int slotId) {
		mc.gameMode.handleInventoryMouseClick(
				player.inventoryMenu.containerId, slotId, 0, ClickType.QUICK_MOVE, player);
	}
}
