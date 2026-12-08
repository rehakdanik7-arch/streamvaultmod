package com.streamvault;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.Comparator;
import java.util.List;

/** Auction setup: pick any item, set amount, timer and start price, then start. */
public class VaultScreen extends Screen {
    private static final int COLS = 9, ROWS = 5, CELL = 20, PER_PAGE = COLS * ROWS;
    private static List<Item> ALL;

    private List<Item> filtered = List.of();
    private int page;
    private int originX, top, rx;
    private TextFieldWidget search, priceField;
    private ButtonWidget announceBtn;
    private String status = "";

    public VaultScreen() {
        super(Text.literal("StreamVault"));
    }

    private static List<Item> allItems() {
        if (ALL == null) {
            ALL = Registries.ITEM.stream()
                    .filter(i -> i != Items.AIR)
                    .sorted(Comparator.comparing(i -> Registries.ITEM.getId(i).getPath()))
                    .toList();
        }
        return ALL;
    }

    private void applyFilter() {
        String q = search == null ? "" : search.getText().toLowerCase().trim().replace(' ', '_');
        filtered = allItems().stream()
                .filter(i -> q.isEmpty() || Registries.ITEM.getId(i).getPath().contains(q))
                .toList();
        page = Math.min(page, maxPage());
    }

    private int maxPage() {
        return Math.max(0, (filtered.size() - 1) / PER_PAGE);
    }

    @Override
    protected void init() {
        originX = width / 2 - 175;
        top = 40;
        rx = originX + 200;

        search = new TextFieldWidget(textRenderer, originX, 18, COLS * CELL, 16, Text.literal("Search"));
        search.setPlaceholder(Text.literal("Search items (e.g. diamond)"));
        search.setChangedListener(s -> { page = 0; applyFilter(); });
        addDrawableChild(search);
        applyFilter();

        // item grid cells
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int idx = r * COLS + c;
                addDrawableChild(ButtonWidget.builder(Text.empty(), b -> pick(idx))
                        .dimensions(originX + c * CELL, top + r * CELL, CELL, CELL).build());
            }
        }
        int pageY = top + ROWS * CELL + 4;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> page = Math.max(0, page - 1))
                .dimensions(originX, pageY, 40, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> page = Math.min(maxPage(), page + 1))
                .dimensions(originX + COLS * CELL - 40, pageY, 40, 18).build());

        // amount
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b ->
                AuctionState.selAmount = Math.max(1, AuctionState.selAmount - 1))
                .dimensions(rx, 62, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b ->
                AuctionState.selAmount = Math.min(AuctionState.selItem.getMaxCount(), AuctionState.selAmount + 1))
                .dimensions(rx + 130, 62, 20, 20).build());

        // timer
        addDrawableChild(ButtonWidget.builder(Text.literal("-1m"), b -> addTime(-60))
                .dimensions(rx, 98, 35, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("-10s"), b -> addTime(-10))
                .dimensions(rx + 37, 98, 35, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+10s"), b -> addTime(10))
                .dimensions(rx + 74, 98, 35, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+1m"), b -> addTime(60))
                .dimensions(rx + 111, 98, 35, 18).build());

        // price
        priceField = new TextFieldWidget(textRenderer, rx, 134, 150, 16, Text.literal("Price"));
        priceField.setText(AuctionState.selPriceText);
        priceField.setChangedListener(s -> AuctionState.selPriceText = s);
        addDrawableChild(priceField);

        announceBtn = ButtonWidget.builder(announceLabel(), b -> {
            AuctionState.announce = !AuctionState.announce;
            b.setMessage(announceLabel());
        }).dimensions(rx, 158, 150, 20).build();
        addDrawableChild(announceBtn);

        addDrawableChild(ButtonWidget.builder(Text.literal("START"), b -> startAuction())
                .dimensions(rx, 182, 72, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Stop"), b -> {
            AuctionState.stop();
            status = "Auction stopped.";
        }).dimensions(rx + 78, 182, 72, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Profit / Loss"), b ->
                client.setScreen(new StatsScreen()))
                .dimensions(rx, 206, 150, 20).build());
    }

    private Text announceLabel() {
        return Text.literal("Chat announce: " + (AuctionState.announce ? "ON" : "OFF"));
    }

    private void addTime(int delta) {
        AuctionState.selSeconds = Math.max(10, AuctionState.selSeconds + delta);
    }

    private void pick(int idx) {
        int i = page * PER_PAGE + idx;
        if (i < filtered.size()) {
            AuctionState.selItem = filtered.get(i);
            AuctionState.selAmount = Math.min(AuctionState.selAmount, AuctionState.selItem.getMaxCount());
        }
    }

    private void startAuction() {
        if (AuctionState.active) {
            status = "An auction is already running. Press Stop first.";
            return;
        }
        double price = StatsData.parse(AuctionState.selPriceText);
        if (price < 0) {
            status = "Bad price. Try 5000, 25k or 1.5m.";
            return;
        }
        AuctionState.start(client, price);
        close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("StreamVault - Auction setup"), width / 2, 5, 0xFFFFD700);

        // item icons in the grid + hover name
        String hover = "";
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int i = page * PER_PAGE + r * COLS + c;
                if (i >= filtered.size()) continue;
                Item it = filtered.get(i);
                int x = originX + c * CELL, y = top + r * CELL;
                ctx.drawItem(new ItemStack(it), x + 2, y + 2);
if (it == AuctionState.selItem) {
    int g = 0xFF55FF55;
    ctx.fill(x, y, x + CELL, y + 1, g);
    ctx.fill(x, y + CELL - 1, x + CELL, y + CELL, g);
    ctx.fill(x, y, x + 1, y + CELL, g);
    ctx.fill(x + CELL - 1, y, x + CELL, y + CELL, g);
}                if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) {
                    hover = AuctionState.name(it);
                }
            }
        }
        int pageY = top + ROWS * CELL + 4;
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Page " + (page + 1) + "/" + (maxPage() + 1)), originX + COLS * CELL / 2, pageY + 5, 0xFFFFFFFF);
        if (!hover.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, Text.literal(hover), originX, pageY + 24, 0xFFAAAAAA);
        }

        // right panel
        ctx.drawItem(new ItemStack(AuctionState.selItem), rx, 36);
        ctx.drawTextWithShadow(textRenderer, Text.literal(AuctionState.name(AuctionState.selItem)), rx + 22, 41, 0xFFFFFFFF);

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Amount: " + AuctionState.selAmount), rx + 75, 68, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Timer: " + AuctionState.time(AuctionState.selSeconds * 1000L)), rx + 75, 87, 0xFFFFFF55);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Start price (5000 / 25k / 1.5m):"), rx, 122, 0xFFFFFFFF);

        if (!status.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, Text.literal(status), rx, 232, 0xFFFF5555);
        }
        if (AuctionState.active) {
            ctx.drawTextWithShadow(textRenderer,
                    Text.literal("Live: " + AuctionState.time(AuctionState.remaining())), rx, 244, 0xFF55FF55);
        }
    }
}
