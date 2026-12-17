package com.example.armoroff;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class ArmorOffClient implements ClientModInitializer {

	private static final int ARMOR_FIRST = 5;
	private static final int ARMOR_LAST = 8;
	private static final int INV_FIRST = 9;
	private static final int INV_LAST = 44;

	// Her parca arasindaki bekleme (milisaniye). 1000 = 1 saniye
	private static final long WEAR_DELAY_MS = 710;
	private static final long TAKEOFF_DELAY_MS = 150;

	private record Action(boolean take, int slot, ItemStack stack) {}

	private static KeyMapping toggleKey;
	private static final List<ItemStack> savedArmor = new ArrayList<>();
	private static final Deque<Action> queue = new ArrayDeque<>();
	private static long nextActionTime = 0;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath("armoroff", "main"));

		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.armoroff.toggle",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_R,
				category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.consumeClick()) {
				toggle(client);
			}
			processQueue(client);
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			savedArmor.clear();
			queue.clear();
			nextActionTime = 0;
		});
	}

	private static boolean canUse(Minecraft mc) {
		LocalPlayer p = mc.player;
		return p != null && mc.gameMode != null && p.isAlive() && !p.isSpectator();
	}

	private static void toggle(Minecraft mc) {
		if (!canUse(mc) || mc.screen != null) return;
		if (!queue.isEmpty()) return; // onceki islem suruyor

		LocalPlayer player = mc.player;
		InventoryMenu menu = player.inventoryMenu;

		int worn = 0;
		for (int i = ARMOR_FIRST; i <= ARMOR_LAST; i++) {
			if (!menu.getSlot(i).getItem().isEmpty()) worn++;
		}

		if (worn > 0) {
			int free = 0;
			for (int i = INV_FIRST; i <= INV_LAST; i++) {
				if (menu.getSlot(i).getItem().isEmpty()) free++;
			}
			if (free < worn) {
				player.displayClientMessage(Component.literal("Envanter dolu, zirh cikarilamadi"), true);
				return;
			}
			savedArmor.clear();
			for (int i = ARMOR_FIRST; i <= ARMOR_LAST; i++) {
				ItemStack stack = menu.getSlot(i).getItem();
				if (!stack.isEmpty()) {
					savedArmor.add(stack.copy());
					queue.add(new Action(true, i, stack.copy()));
				}
			}
			nextActionTime = 0;
			player.displayClientMessage(Component.literal("Zirh cikariliyor"), true);
		} else if (!savedArmor.isEmpty()) {
			for (ItemStack wanted : savedArmor) {
				queue.add(new Action(false, -1, wanted.copy()));
			}
			savedArmor.clear();
			nextActionTime = 0;
			player.displayClientMessage(Component.literal("Zirh giyiliyor"), true);
		}
	}

	private static void processQueue(Minecraft mc) {
		if (queue.isEmpty()) return;

		if (!canUse(mc) || mc.screen != null) {
			queue.clear();
			nextActionTime = 0;
			return;
		}
		if (System.currentTimeMillis() < nextActionTime) return;

		Action action = queue.poll();
		LocalPlayer player = mc.player;
		InventoryMenu menu = player.inventoryMenu;

		if (action.take()) {
			if (!menu.getSlot(action.slot()).getItem().isEmpty()) {
				quickMove(mc, player, action.slot());
			}
		} else {
			for (int i = INV_FIRST; i <= INV_LAST; i++) {
				ItemStack inSlot = menu.getSlot(i).getItem();
				if (!inSlot.isEmpty() && ItemStack.isSameItemSameComponents(inSlot, action.stack())) {
					quickMove(mc, player, i);
					break;
				}
			}
		}
		nextActionTime = System.currentTimeMillis() + (action.take() ? TAKEOFF_DELAY_MS : WEAR_DELAY_MS);
	}

	private static void quickMove(Minecraft mc, LocalPlayer player, int slotId) {
		mc.gameMode.handleInventoryMouseClick(
				player.inventoryMenu.containerId, slotId, 0, ClickType.QUICK_MOVE, player);
	}
}
