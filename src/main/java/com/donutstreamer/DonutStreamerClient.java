package com.donutstreamer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class DonutStreamerClient implements ClientModInitializer {
    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        Data.load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.donutstreamer.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.donutstreamer"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) mc.setScreen(new MainScreen());
        });

        // LIVE badge on the HUD
        HudRenderCallback.EVENT.register((ctx, tick) -> {
            if (!Data.I.live) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            String s = "\u25CF LIVE" + (Data.I.link.isEmpty() ? "" : "  " + Data.I.link);
            ctx.drawTextWithShadow(mc.textRenderer, s, 6, 6, 0xFFFF5555);
        });

        // Chat: hide join/leave + mention popups
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            String text = message.getString();
            String lower = text.toLowerCase();
            if (Data.I.hideJoinLeave && (lower.endsWith("joined the game") || lower.endsWith("left the game")))
                return false;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (Data.I.mentionAlerts && !overlay && mc.getSession() != null) {
                String me = mc.getSession().getUsername().toLowerCase();
                if (lower.contains(me)) {
                    SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION,
                            Text.literal("You were mentioned"), Text.literal(text.length() > 60 ? text.substring(0, 60) + "..." : text));
                    mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1f));
                }
            }
            return true;
        });

        // Self-lock: block activity commands while YOU owe an unpaid fine in the ledger
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if (!Data.I.lockWhenOwing) return true;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.getSession() == null || mc.player == null) return true;
            String root = command.trim().split(" ")[0].toLowerCase();
            if (root.contains(":")) root = root.substring(root.indexOf(':') + 1);
            if (!Data.I.blocked.contains(root)) return true;
            double owed = Data.I.owed(mc.getSession().getUsername());
            if (owed <= 0) return true;
            mc.player.sendMessage(Text.literal("\u00A7cLocked: you owe $" + String.format("%,.0f", owed)
                    + " in citations. Press K and pay to unlock."), false);
            return false;
        });
    }
}
