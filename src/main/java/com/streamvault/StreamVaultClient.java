package com.streamvault;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class StreamVaultClient implements ClientModInitializer {
    private boolean middleWasDown;

    @Override
    public void onInitializeClient() {
        StatsData.load();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void tick(MinecraftClient client) {
        if (client.getWindow() != null) {
            boolean down = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
            if (down && !middleWasDown && client.currentScreen == null && client.player != null) {
                client.setScreen(new VaultScreen());
            }
            middleWasDown = down;
        }
        AuctionState.tick(client);
    }

    private void renderHud(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;
        if (!AuctionState.active && !AuctionState.showEnded) return;

        TextRenderer tr = mc.textRenderer;
        int cx = ctx.getScaledWindowWidth() / 2;
        ctx.fill(cx - 100, 2, cx + 100, 36, 0x99000000);

        String what = AuctionState.amount + "x " + AuctionState.name(AuctionState.item);
        if (AuctionState.active) {
            long left = AuctionState.remaining();
            int color = left <= 10_000 ? 0xFFFF5555 : 0xFFFFFF55;
            ctx.drawCenteredTextWithShadow(tr, Text.literal("AUCTION: " + what), cx, 6, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(tr, Text.literal(AuctionState.time(left)), cx, 18, color);
            ctx.drawCenteredTextWithShadow(tr, Text.literal("Start: " + StatsData.fmt(AuctionState.startPrice)), cx, 27, 0xFFAAAAAA);
        } else {
            ctx.drawCenteredTextWithShadow(tr, Text.literal("AUCTION ENDED"), cx, 8, 0xFFFF5555);
            ctx.drawCenteredTextWithShadow(tr, Text.literal(what), cx, 20, 0xFFFFFFFF);
        }
    }
}
