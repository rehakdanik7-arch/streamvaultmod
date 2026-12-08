package com.streamvault;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Profit / loss tracker for the current run. */
public class StatsScreen extends Screen {
    private TextFieldWidget field;
    private ButtonWidget resetBtn;
    private boolean resetArmed;
    private String status = "";

    public StatsScreen() {
        super(Text.literal("StreamVault Stats"));
    }

    @Override
    protected void init() {
        int cx = width / 2;

        field = new TextFieldWidget(textRenderer, cx - 100, 100, 200, 16, Text.literal("Amount"));
        field.setPlaceholder(Text.literal("Amount: 5000 / 25k / 1.5m"));
        addDrawableChild(field);

        addDrawableChild(ButtonWidget.builder(Text.literal("+ Made: Auction sale"), b -> add(0))
                .dimensions(cx - 100, 122, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+ Made: Gambling (players lost)"), b -> add(1))
                .dimensions(cx - 100, 146, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+ Lost: Gambling payout"), b -> add(2))
                .dimensions(cx - 100, 170, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Undo last"), b -> undo())
                .dimensions(cx - 100, 196, 96, 20).build());
        resetBtn = ButtonWidget.builder(Text.literal("Reset run"), b -> reset())
                .dimensions(cx + 4, 196, 96, 20).build();
        addDrawableChild(resetBtn);

        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> client.setScreen(new VaultScreen()))
                .dimensions(cx - 100, 220, 200, 20).build());
    }

    private void add(int type) {
        double v = StatsData.parse(field.getText());
        if (v <= 0) {
            status = "Enter an amount like 5000, 25k or 1.5m.";
            return;
        }
        switch (type) {
            case 0 -> StatsData.auctionIncome += v;
            case 1 -> StatsData.gambleIn += v;
            default -> StatsData.gambleOut += v;
        }
        StatsData.lastType = type;
        StatsData.lastAmount = v;
        StatsData.save();
        field.setText("");
        status = "";
    }

    private void undo() {
        if (StatsData.lastType < 0) {
            status = "Nothing to undo.";
            return;
        }
        switch (StatsData.lastType) {
            case 0 -> StatsData.auctionIncome -= StatsData.lastAmount;
            case 1 -> StatsData.gambleIn -= StatsData.lastAmount;
            default -> StatsData.gambleOut -= StatsData.lastAmount;
        }
        StatsData.lastType = -1;
        StatsData.save();
        status = "Last entry undone.";
    }

    private void reset() {
        if (!resetArmed) {
            resetArmed = true;
            resetBtn.setMessage(Text.literal("Click again!"));
            return;
        }
        StatsData.auctionIncome = 0;
        StatsData.gambleIn = 0;
        StatsData.gambleOut = 0;
        StatsData.lastType = -1;
        StatsData.save();
        resetArmed = false;
        resetBtn.setMessage(Text.literal("Reset run"));
        status = "Run reset.";
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2;

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("StreamVault - Profit / Loss"), cx, 6, 0xFFFFD700);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Auction income: " + StatsData.fmt(StatsData.auctionIncome)), cx, 24, 0xFF55FF55);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Gambling income: " + StatsData.fmt(StatsData.gambleIn)), cx, 36, 0xFF55FF55);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Gambling payouts (lost): " + StatsData.fmt(StatsData.gambleOut)), cx, 48, 0xFFFF5555);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Total made: " + StatsData.fmt(StatsData.made())), cx, 62, 0xFFFFFFFF);

        double net = StatsData.net();
        String label = net >= 0 ? "NET PROFIT: " : "NET LOSS: ";
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal(label + StatsData.fmt(net)), cx, 78, net >= 0 ? 0xFF55FF55 : 0xFFFF5555);

        if (!status.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(status), cx, 246, 0xFFFFAA00);
        }
    }
}
