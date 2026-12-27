package ru.prismvisuals.ui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import ru.prismvisuals.PrismVisuals;
import ru.prismvisuals.config.ConfigManager;
import ru.prismvisuals.module.Module;

import java.util.List;

public class ClickGuiScreen extends Screen {
    private Module.Category selectedCategory = Module.Category.COMBAT;

    public ClickGuiScreen() {
        super(Text.literal("PrismVisuals"));
    }

    @id86240433 (@Override)
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int w = 480, h = 290;
        int x = (this.width - w) / 2, y = (this.height - h) / 2;
        int accent = PrismVisuals.getAccent(0);

        context.fill(x - 1, y - 1, x + w + 1, y + h + 1, accent);
        context.fill(x, y, x + w, y + h, 0xF5111116);

        context.fill(x, y, x + 115, y + h, 0xFF17171F);
        context.drawTextWithShadow(this.textRenderer, "§lPRISM §rPRO", x + 16, y + 16, accent);

        int catY = y + 48;
        for (Module.Category cat : Module.Category.values()) {
            boolean active = (cat == selectedCategory);
            if (active) {
                context.fill(x + 8, catY - 4, x + 107, catY + 14, PrismVisuals.getAccent(catY * 12));
            }
            context.drawTextWithShadow(this.textRenderer, cat.name(), x + 16, catY + 1, active ? 0xFF111116 : 0xFFCCCCCC);
            catY += 26;
        }

        context.drawTextWithShadow(this.textRenderer, "§l" + selectedCategory.name(), x + 130, y + 16, 0xFFFFFFFF);

        if (selectedCategory == Module.Category.THEME) {
            int ty = y + 46;
            for (PrismVisuals.ThemeMode mode : PrismVisuals.ThemeMode.values()) {
                boolean active = (mode == PrismVisuals.currentTheme);
                context.fill(x + 130, ty, x + 320, ty + 24, active ? accent : 0xFF1C1C26);
                context.drawTextWithShadow(this.textRenderer, mode.name(), x + 140, ty + 8, active ? 0xFF111116 : 0xFFFFFFFF);
                ty += 32;
            }
            return;
        }

        List<Module> list = PrismVisuals.moduleManager.getByCategory(selectedCategory);
        int col = 0, rowY = y + 44;
        for (Module m : list) {
            int cx = x + 130 + (col * 170);
            int cw = 160, ch = 44;

            context.fill(cx, rowY, cx + cw, rowY + ch, 0xFF1C1C26);
            context.drawTextWithShadow(this.textRenderer, m.getName(), cx + 8, rowY + 7, 0xFFFFFFFF);
            context.drawTextWithShadow(this.textRenderer, "§7" + m.getDescription(), cx + 8, rowY + 24, 0xFF888899);

            int tx = cx + cw - 26, ty = rowY + 7;
            context.fill(tx, ty, tx + 20, ty + 10, m.isEnabled() ? PrismVisuals.getAccent(cx * 5) : 0xFF333344);
            context.fill(m.isEnabled() ? tx + 11 : tx + 1, ty + 1, m.isEnabled() ? tx + 19 : tx + 9, ty + 9, 0xFFFFFFFF);

            col++;
            if (col > 1) { col = 0; rowY += 52; }
        }
    }

    @id86240433 (@Override)
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int w = 480, h = 290;
        int x = (this.width - w) / 2, y = (this.height - h) / 2;

        int catY = y + 48;
        for (Module.Category cat : Module.Category.values()) {
            if (mouseX >= x + 8 && mouseX <= x + 107 && mouseY >= catY - 4 && mouseY <= catY + 14) {
                selectedCategory = cat;
                return true;
            }
            catY += 26;
        }

        if (selectedCategory == Module.Category.THEME) {
            int ty = y + 46;
            for (PrismVisuals.ThemeMode mode : PrismVisuals.ThemeMode.values()) {
                if (mouseX >= x + 130 && mouseX <= x + 320 && mouseY >= ty && mouseY <= ty + 24) {
                    PrismVisuals.currentTheme = mode;
                    ConfigManager.save();
                    return true;
                }
                ty += 32;


}
            return super.mouseClicked(mouseX, mouseY, button);
        }

        List<Module> list = PrismVisuals.moduleManager.getByCategory(selectedCategory);
        int col = 0, rowY = y + 44;
        for (Module m : list) {
            int cx = x + 130 + (col * 170);
            if (mouseX >= cx && mouseX <= cx + 160 && mouseY >= rowY && mouseY <= rowY + 44) {
                m.toggle();
                ConfigManager.save();
                return true;
            }
            col++;
            if (col > 1) { col = 0; rowY += 52; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @id86240433 (@Override)
    public void close() {
        ConfigManager.save();
        super.close();
    }

    @id86240433 (@Override)
    public boolean shouldPause() { return false; }
}