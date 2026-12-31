package de.emotemod.client;

import de.emotemod.Emote;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class EmoteWheelScreen extends Screen {
    private static final int SLOTS = 8, RADIUS = 80;
    private static int page;
    private final List<Emote> emotes = EmoteLibrary.load(); // lädt bei jedem Öffnen neu
    private int hovered = -1;                               // -1 nichts, -2 Mitte (Stopp)

    public EmoteWheelScreen() { super(Component.translatable("screen.emotemod.wheel")); }

    private int pages() { return Math.max(1, (emotes.size() + SLOTS - 1) / SLOTS); }
    private void turn(int dir) { page = Math.floorMod(page + dir, pages()); }

    private int slotAt(double mx, double my) {
        double dx = mx - width / 2.0, dy = my - height / 2.0, dist = Math.hypot(dx, dy);
        if (dist < 28) return -2;
        if (dist > RADIUS + 40) return -1;
        double angle = Math.atan2(dx, -dy); // 0 = oben, im Uhrzeigersinn
        return Math.floorMod((int) Math.round(angle / (Math.PI * 2 / SLOTS)), SLOTS);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mx, int my, float delta) {
        context.fill(0, 0, width, height, 0x66000000); // ohne Blur
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mx, int my, float delta) {
        super.extractRenderState(context, mx, my, delta);
        page = Math.min(page, pages() - 1);
        hovered = slotAt(mx, my);
        int cx = width / 2, cy = height / 2;
        for (int i = 0; i < SLOTS; i++) {
            double a = i * Math.PI * 2 / SLOTS;
            int x = cx + (int) (Math.sin(a) * RADIUS), y = cy - (int) (Math.cos(a) * RADIUS);
            context.fill(x - 24, y - 20, x + 24, y + 20, i == hovered ? 0xCC2E9BFF : 0xAA101418);
            context.text(font, String.valueOf(i + 1), x - 21, y - 17, 0xFFAAAAAA);
            int index = page * SLOTS + i;
            if (index >= emotes.size()) continue;
            Emote e = emotes.get(index);
            Identifier icon = Identifier.tryParse(e.icon);
            if (icon != null) context.item(new ItemStack(BuiltInRegistries.ITEM.getValue(icon)), x - 8, y - 12);
            context.centeredText(font, font.plainSubstrByWidth(e.name, 46), x, y + 8, 0xFFFFFFFF);
        }
        context.centeredText(font, "Stopp", cx, cy - 4, hovered == -2 ? 0xFFFF5555 : 0xFFFFFFFF);
        context.centeredText(font,
                "Seite " + (page + 1) + "/" + pages() + "  (Mausrad)  |  C: Kamera "
                        + (Config.autoThirdPerson ? "auto" : "aus"),
                cx, cy + RADIUS + 28, 0xFFCCCCCC);
    }

    private void choose(int slot) {
        if (slot == -2) EmoteClient.stop(minecraft);
        else {
            int index = page * SLOTS + slot;
            if (slot < 0 || index >= emotes.size()) return;
            EmoteClient.start(minecraft, emotes.get(index));
        }
        onClose();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        choose(slotAt(event.x(), event.y()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (vertical != 0) turn(vertical > 0 ? -1 : 1);
        return true;
    }

    private static final int[] NUMBER_KEYS = {
            InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3, InputConstants.KEY_4,
            InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7, InputConstants.KEY_8 };

    @Override
    public boolean keyPressed(KeyEvent event) {
        for (int i = 0; i < NUMBER_KEYS.length; i++) {
            if (event.key() == NUMBER_KEYS[i]) { choose(i); return true; }
        }
        if (event.key() == InputConstants.KEY_C) { Config.autoThirdPerson = !Config.autoThirdPerson; Config.save(); return true; }
        return super.keyPressed(event);
    }

    /** Halten, zielen, loslassen. */
    @Override
    public boolean keyReleased(KeyEvent event) {
        if (EmoteClient.wheelKey.matches(event) && hovered >= 0) { choose(hovered); return true; }
        return super.keyReleased(event);
    }

    @Override public boolean isPauseScreen() { return false; }
}
