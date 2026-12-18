package com.example.armoroff;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ArmorOffClient implements ClientModInitializer {

    // PlayerScreenHandler zırh slotları: 5 = kask, 6 = göğüslük, 7 = pantolon, 8 = bot
    private static final int[] ARMOR_SLOTS = {5, 6, 7, 8};

    private static KeyBinding removeKey;
    private static KeyBinding slowerKey; // süreyi artırır
    private static KeyBinding fasterKey; // süreyi azaltır

    private boolean running = false;
    private int tickCounter = 0;
    private int removedCount = 0;

    @Override
    public void onInitializeClient() {
        ArmorOffConfig.load();

        removeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.armoroff.remove", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R, "category.armoroff"));
        slowerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.armoroff.longer", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UP, "category.armoroff"));
        fasterKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.armoroff.shorter", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_DOWN, "category.armoroff"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.interactionManager == null) return;

            while (slowerKey.wasPressed()) changeLevel(client, +1);
            while (fasterKey.wasPressed()) changeLevel(client, -1);

            while (removeKey.wasPressed()) {
                if (!running) {
                    running = true;
                    tickCounter = 0;
                    removedCount = 0;
                }
            }

            if (!running) return;

            int totalTicks = ArmorOffConfig.speedLevel * 2; // 1 sn = 20 tick
            int target = Math.round(Math.min(removedCount, 3) * totalTicks / 3.0f);

            if (tickCounter >= target) {
                if (removeNextPiece(client)) {
                    removedCount++;
                } else {
                    running = false; // zırh kalmadı
                    return;
                }
            }
            tickCounter++;
        });
    }

    private void changeLevel(MinecraftClient client, int delta) {
        int newLevel = ArmorOffConfig.clamp(ArmorOffConfig.speedLevel + delta);
        if (newLevel != ArmorOffConfig.speedLevel) {
            ArmorOffConfig.speedLevel = newLevel;
            ArmorOffConfig.save();
        }
        client.player.sendMessage(
                Text.literal("ArmorOff süre: " + (ArmorOffConfig.speedLevel / 10.0) + " sn"), true);
    }

    private boolean removeNextPiece(MinecraftClient client) {
        for (int slot : ARMOR_SLOTS) {
            if (client.player.playerScreenHandler.getSlot(slot).hasStack()) {
                client.interactionManager.clickSlot(
                        0, slot, 0, SlotActionType.QUICK_MOVE, client.player);
                return true;
            }
        }
        return false;
    }
}
