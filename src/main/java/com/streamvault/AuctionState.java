package com.streamvault;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Everything about the current auction and the setup screen's remembered choices. */
public final class AuctionState {
    // remembered setup choices
    public static Item selItem = Items.DIAMOND;
    public static int selAmount = 1;
    public static int selSeconds = 60;
    public static String selPriceText = "1000";
    public static boolean announce = true;

    // running auction
    public static boolean active;
    public static boolean showEnded;
    public static Item item = Items.DIAMOND;
    public static int amount = 1;
    public static double startPrice;
    public static long endMillis;
    public static long endedAt;
    private static boolean tenSecSent;

    private AuctionState() { }

    public static String name(Item i) {
        return new ItemStack(i).getName().getString();
    }

    public static String time(long millis) {
        long s = Math.max(0, (millis + 999) / 1000);
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    public static long remaining() {
        return Math.max(0, endMillis - System.currentTimeMillis());
    }

    public static void start(MinecraftClient c, double price) {
        item = selItem;
        amount = selAmount;
        startPrice = price;
        endMillis = System.currentTimeMillis() + selSeconds * 1000L;
        active = true;
        showEnded = false;
        tenSecSent = false;
        if (announce) {
            say(c, "[Auction] " + amount + "x " + name(item) + " | Start: " + StatsData.fmt(price)
                    + " | Ends in " + time(selSeconds * 1000L) + " - bid now!");
        }
    }

    public static void stop() {
        active = false;
        showEnded = false;
    }

    public static void tick(MinecraftClient c) {
        long now = System.currentTimeMillis();
        if (active) {
            long left = endMillis - now;
            if (announce && !tenSecSent && left <= 10_000 && left > 0) {
                tenSecSent = true;
                say(c, "[Auction] 10 seconds left for " + amount + "x " + name(item) + "!");
            }
            if (left <= 0) {
                active = false;
                showEnded = true;
                endedAt = now;
                if (announce) say(c, "[Auction] Auction for " + amount + "x " + name(item) + " has ended!");
            }
        } else if (showEnded && now - endedAt > 15_000) {
            showEnded = false;
        }
    }

    private static void say(MinecraftClient c, String msg) {
        if (c.player != null && c.player.networkHandler != null) {
            c.player.networkHandler.sendChatMessage(msg);
        }
    }
}
