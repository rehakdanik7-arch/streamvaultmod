package com.streamvault;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Saved profit/loss numbers plus helpers to parse "25k" / "1.5m" and format money. */
public final class StatsData {
    public static double auctionIncome, gambleIn, gambleOut;
    public static int lastType = -1;   // 0 auction, 1 gamble in, 2 gamble out
    public static double lastAmount;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("streamvault.json");

    private static class Data {
        double auctionIncome, gambleIn, gambleOut;
    }

    private StatsData() { }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    auctionIncome = d.auctionIncome;
                    gambleIn = d.gambleIn;
                    gambleOut = d.gambleOut;
                }
            }
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            Data d = new Data();
            d.auctionIncome = auctionIncome;
            d.gambleIn = gambleIn;
            d.gambleOut = gambleOut;
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) { }
    }

    public static double made() { return auctionIncome + gambleIn; }
    public static double net() { return made() - gambleOut; }

    /** Parses 5000, 25k, 1.5m, 2b, $1,000 ... Returns -1 if it is not a valid number. */
    public static double parse(String s) {
        if (s == null) return -1;
        String t = s.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("$", "").replace("_", "");
        if (t.isEmpty()) return -1;
        double mult = 1;
        char last = t.charAt(t.length() - 1);
        switch (last) {
            case 'k' -> mult = 1e3;
            case 'm' -> mult = 1e6;
            case 'b' -> mult = 1e9;
            case 't' -> mult = 1e12;
            default -> { }
        }
        if (mult != 1) t = t.substring(0, t.length() - 1);
        try {
            double v = Double.parseDouble(t) * mult;
            return v >= 0 ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String fmt(double v) {
        String sign = v < 0 ? "-" : "";
        double a = Math.abs(v);
        String body;
        if (a >= 1e12) body = trim(a / 1e12) + "T";
        else if (a >= 1e9) body = trim(a / 1e9) + "B";
        else if (a >= 1e6) body = trim(a / 1e6) + "M";
        else if (a >= 1e3) body = trim(a / 1e3) + "K";
        else body = trim(a);
        return sign + "$" + body;
    }

    private static String trim(double d) {
        String s = String.format(Locale.ROOT, "%.2f", d);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
