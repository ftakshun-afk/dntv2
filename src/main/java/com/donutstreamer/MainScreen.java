package com.donutstreamer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class MainScreen extends Screen {
    private TextFieldWidget nameField, reasonField, linkField;
    private final SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");

    public MainScreen() { super(Text.literal("DonutStreamer")); }

    private static Text toggle(String label, boolean on) {
        return Text.literal(label + ": " + (on ? "\u00A7aON" : "\u00A7cOFF"));
    }

    @Override
    protected void init() {
        int lx = 20, rx = width / 2 + 10, w = width / 2 - 40;
        Data d = Data.I;

        // ---- Streamer panel (left) ----
        linkField = new TextFieldWidget(textRenderer, lx, 50, w, 20, Text.literal("Stream link"));
        linkField.setMaxLength(100);
        linkField.setPlaceholder(Text.literal("twitch.tv/yourname"));
        linkField.setText(d.link);
        addDrawableChild(linkField);

        ButtonWidget liveBtn = ButtonWidget.builder(toggle("LIVE badge", d.live), b -> {
            d.live = !d.live;
            d.link = linkField.getText().trim();
            Data.save();
            b.setMessage(toggle("LIVE badge", d.live));
        }).dimensions(lx, 76, w, 20).build();
        addDrawableChild(liveBtn);

        addDrawableChild(ButtonWidget.builder(toggle("Hide join/leave msgs", d.hideJoinLeave), b -> {
            d.hideJoinLeave = !d.hideJoinLeave; Data.save();
            b.setMessage(toggle("Hide join/leave msgs", d.hideJoinLeave));
        }).dimensions(lx, 102, w, 20).build());

        addDrawableChild(ButtonWidget.builder(toggle("Mention popups", d.mentionAlerts), b -> {
            d.mentionAlerts = !d.mentionAlerts; Data.save();
            b.setMessage(toggle("Mention popups", d.mentionAlerts));
        }).dimensions(lx, 128, w, 20).build());

        addDrawableChild(ButtonWidget.builder(toggle("Lock my activities when I owe", d.lockWhenOwing), b -> {
            d.lockWhenOwing = !d.lockWhenOwing; Data.save();
            b.setMessage(toggle("Lock my activities when I owe", d.lockWhenOwing));
        }).dimensions(lx, 154, w, 20).build());

        // ---- Citation panel (right) ----
        nameField = new TextFieldWidget(textRenderer, rx, 50, w, 20, Text.literal("Player"));
        nameField.setMaxLength(16);
        nameField.setPlaceholder(Text.literal("Player name"));
        addDrawableChild(nameField);

        reasonField = new TextFieldWidget(textRenderer, rx, 76, w, 20, Text.literal("Reason"));
        reasonField.setMaxLength(80);
        reasonField.setPlaceholder(Text.literal("Reason for citation"));
        addDrawableChild(reasonField);

        addDrawableChild(ButtonWidget.builder(Text.literal("\u00A7cIssue citation"), b -> {
            String n = nameField.getText().trim(), r = reasonField.getText().trim();
            if (n.isEmpty() || r.isEmpty()) return;
            Data.I.issue(n, r);
            reasonField.setText("");
        }).dimensions(rx, 102, w / 2 - 2, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("\u00A7aMark all paid"), b -> {
            String n = nameField.getText().trim();
            if (!n.isEmpty()) Data.I.payAll(n);
        }).dimensions(rx + w / 2 + 2, 102, w / 2 - 2, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> {
            Data.I.link = linkField.getText().trim();
            Data.save();
            close();
        }).dimensions(width / 2 - 50, height - 28, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int lx = 20, rx = width / 2 + 10;
        ctx.drawCenteredTextWithShadow(textRenderer, "DonutStreamer", width / 2, 12, 0xFFFFAA00);
        ctx.drawTextWithShadow(textRenderer, "Streamer", lx, 36, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Citations", rx, 36, 0xFFFFFFFF);

        String n = nameField == null ? "" : nameField.getText().trim();
        if (n.isEmpty()) return;
        List<Data.Cite> list = Data.I.of(n);
        int y = 130;
        ctx.drawTextWithShadow(textRenderer, n + " - " + list.size() + " citation(s), owes $"
                + String.format("%,.0f", Data.I.owed(n)), rx, y, 0xFFFFD966);
        y += 12;
        int start = Math.max(0, list.size() - 8);
        for (int i = list.size() - 1; i >= start; i--) {
            Data.Cite c = list.get(i);
            String line = "#" + c.id + " " + fmt.format(new Date(c.time)) + " " + c.reason
                    + " $" + String.format("%,.0f", c.fine) + (c.paid ? " \u00A7a[PAID]" : " \u00A7c[UNPAID]");
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(line, width - rx - 10), rx, y, 0xFFCCCCCC);
            y += 11;
        }
    }
}
