package ru.prismvisuals.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import ru.prismvisuals.PrismVisuals;
import ru.prismvisuals.module.Module;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HudRenderer {
    private static final List<Long> leftClicks = new ArrayList<>();
    private static final List<Long> rightClicks = new ArrayList<>();
    private static boolean wasLeftDown = false, wasRightDown = false;

    public static void render(DrawContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        updateClicks(mc);
        int accent = PrismVisuals.getAccent(0);
        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();
        int ping = mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) != null
                ? mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()).getLatency() : 0;

        if (PrismVisuals.moduleManager.isEnabled("Watermark")) {
            String text = "PRISM PRO | " + mc.getCurrentFps() + " FPS | " + ping + " ms";
            int w = mc.textRenderer.getWidth(text) + 12;
            context.fill(8, 8, 8 + w, 24, 0xCC111116);
            context.fill(8, 8, 8 + w, 10, accent);
            context.drawTextWithShadow(mc.textRenderer, text, 14, 13, 0xFFFFFFFF);
        }

        if (PrismVisuals.moduleManager.isEnabled("Keystrokes")) {
            int kx = 28, ky = 32;
            drawKey(context, mc, "W", kx, ky, 18, mc.options.forwardKey.isPressed(), accent);
            drawKey(context, mc, "A", kx - 20, ky + 20, 18, mc.options.leftKey.isPressed(), accent);
            drawKey(context, mc, "S", kx, ky + 20, 18, mc.options.backKey.isPressed(), accent);
            drawKey(context, mc, "D", kx + 20, ky + 20, 18, mc.options.rightKey.isPressed(), accent);
            drawKey(context, mc, "LMB " + leftClicks.size(), kx - 20, ky + 40, 28, mc.options.attackKey.isPressed(), accent);
            drawKey(context, mc, "RMB " + rightClicks.size(), kx + 10, ky + 40, 28, mc.options.useKey.isPressed(), accent);
        }

        int bottomY = screenH - 22;
        if (PrismVisuals.moduleManager.isEnabled("Coordinates")) {
            int x = (int) mc.player.getX(), y = (int) mc.player.getY(), z = (int) mc.player.getZ();
            String coords = String.format("XYZ: %d, %d, %d  §7[Nether: %d, %d]", x, y, z, x / 8, z / 8);
            int w = mc.textRenderer.getWidth(coords) + 10;
            context.fill(8, bottomY, 8 + w, bottomY + 14, 0xCC111116);
            context.drawTextWithShadow(mc.textRenderer, coords, 13, bottomY + 3, 0xFFFFFFFF);
            bottomY -= 16;
        }

        if (PrismVisuals.moduleManager.isEnabled("Speedometer")) {
            double dx = mc.player.getX() - mc.player.prevX, dz = mc.player.getZ() - mc.player.prevZ;
            String speed = String.format("Speed: %.2f BPS", Math.sqrt(dx * dx + dz * dz) * 20.0);
            int w = mc.textRenderer.getWidth(speed) + 10;
            context.fill(8, bottomY, 8 + w, bottomY + 14, 0xCC111116);
            context.drawTextWithShadow(mc.textRenderer, speed, 13, bottomY + 3, 0xFFFFFFFF);
            bottomY -= 16;
        }

        if (PrismVisuals.moduleManager.isEnabled("BiomeDisplay") && mc.world != null) {
            String biome = mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue().getPath().replace("_", " ")).orElse("unknown");
            String info = "Биом: " + biome + ((mc.world.getTimeOfDay() % 24000 < 12000) ? " (День)" : " (Ночь)");
            int w = mc.textRe


nderer.getWidth(info) + 10;
            context.fill(8, bottomY, 8 + w, bottomY + 14, 0xCC111116);
            context.drawTextWithShadow(mc.textRenderer, info, 13, bottomY + 3, 0xFFFFFFFF);
        }

        if (PrismVisuals.moduleManager.isEnabled("TargetHUD") && PrismVisuals.lastTarget != null
                && PrismVisuals.lastTarget.isAlive() && (System.currentTimeMillis() - PrismVisuals.lastAttackTime < 5000)) {
            int tx = screenW / 2 + 16, ty = screenH / 2 + 16;
            float hp = PrismVisuals.lastTarget.getHealth(), abs = PrismVisuals.lastTarget.getAbsorptionAmount();
            int barW = (int) (106 * Math.min(1.0f, hp / Math.max(1.0f, PrismVisuals.lastTarget.getMaxHealth())));
            context.fill(tx, ty, tx + 116, ty + 34, 0xDD111116);
            context.fill(tx, ty, tx + 116, ty + 2, accent);
            context.drawTextWithShadow(mc.textRenderer, PrismVisuals.lastTarget.getName().getString(), tx + 5, ty + 5, 0xFFFFFFFF);
            String hpText = String.format("%.1f HP%s", hp, abs > 0 ? String.format(" §e+%.1f", abs) : "");
            context.drawTextWithShadow(mc.textRenderer, hpText, tx + 5, ty + 15, 0xFFCCCCCC);
            context.fill(tx + 5, ty + 26, tx + 111, ty + 30, 0xFF2A2A35);
            context.fill(tx + 5, ty + 26, tx + 5 + barW, ty + 30, accent);
        }

        if (PrismVisuals.moduleManager.isEnabled("ReachDisplay") && (System.currentTimeMillis() - PrismVisuals.lastAttackTime < 3000) && PrismVisuals.lastHitDistance > 0) {
            String reach = String.format("Reach: %.2f m", PrismVisuals.lastHitDistance);
            int rw = mc.textRenderer.getWidth(reach) + 10;
            context.fill(screenW / 2 - rw / 2, screenH / 2 + 56, screenW / 2 + rw / 2, screenH / 2 + 70, 0xAA111116);
            context.drawTextWithShadow(mc.textRenderer, reach, screenW / 2 - rw / 2 + 5, screenH / 2 + 59, 0xFFFFFFFF);
        }

        if (PrismVisuals.moduleManager.isEnabled("DamageNumbers") && !PrismVisuals.damagePopups.isEmpty()) {
            long now = System.currentTimeMillis();
            PrismVisuals.damagePopups.removeIf(p -> now - p.time() > 1000);
            int offset = 0;
            for (PrismVisuals.DamagePopup p : PrismVisuals.damagePopups) {
                context.drawTextWithShadow(mc.textRenderer, String.format("-%.1f", p.damage()), screenW / 2 + 12, screenH / 2 - 15 - offset, 0xFFFF5555);
                offset += 10;
            }
        }

        if (PrismVisuals.moduleManager.isEnabled("ItemAlerts")) {
            for (ItemStack armor : mc.player.getArmorItems()) {
                if (!armor.isEmpty() && armor.isDamageable()) {
                    float left = (float) (armor.getMaxDamage() - armor.getDamage()) / armor.getMaxDamage();
                    if (left < 0.15f) {
                        String warn = "⚠ БРОНЯ ПОЧТИ СЛОМАНА! (" + (int) (left * 100) + "%)";
                        context.drawTextWithShadow(mc.textRenderer, warn, screenW / 2 - mc.textRenderer.getWidth(warn) / 2, 45, 0xFFFF3333);
                        break;
                    }
                }
            }
        }

        if (PrismVisuals.moduleManager.isEnabled("PearlAlert") && mc.world != null) {
            for (Entity e : mc.world.getEntities()) {
                if (e instanceof EnderPearlEntity && e.distanceTo(mc.player) < 25) {
                    String pWarn = "🔮 РЯДОМ ЛЕТИТ ЭНДЕР-ПЕРЛ!";
                    context.drawTextWithShadow(mc.textRenderer, pWarn, screenW / 2 - mc.textRenderer.getWidth(pWarn) / 2, 60, accent);
                    break;
                }
            }
        }

        if (PrismVisuals.moduleManager.isEnabled("TotemCounter")) {
            int totems = 0;
            for (int i = 0; i < mc.player.getInventory().size(); i++) {
                if (mc.player.getInventory().getStack(i).getItem() == Items.TOTEM_OF_UNDYING) totems += mc.player.getInventory().getStack(i).getCount();
            }
            if (totems > 0) {
                in


t tx = screenW / 2 - 10, ty = screenH - 72;
                context.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), tx, ty);
                context.drawTextWithShadow(mc.textRenderer, String.valueOf(totems), tx + 12, ty + 9, 0xFFFFFF55);
            }
        }

        if (PrismVisuals.moduleManager.isEnabled("ArmorHUD")) {
            int ax = screenW / 2 + 12, ay = screenH - 56;
            for (ItemStack armor : mc.player.getArmorItems()) {
                if (!armor.isEmpty()) {
                    context.drawItem(armor, ax, ay);
                    context.drawStackOverlay(mc.textRenderer, armor, ax, ay);
                    ax += 18;
                }
            }
        }

        if (PrismVisuals.moduleManager.isEnabled("Cooldowns")) {
            Item[] tracked = {Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.CHORUS_FRUIT, Items.SHIELD};
            int cy = screenH / 2 - 30;
            for (Item item : tracked) {
                ItemStack stack = new ItemStack(item);
                if (mc.player.getItemCooldownManager().isCoolingDown(stack)) {
                    float progress = mc.player.getItemCooldownManager().getCooldownProgress(stack, 0);
                    context.fill(8, cy, 78, cy + 16, 0xBB111116);
                    context.drawItem(stack, 9, cy);
                    context.drawTextWithShadow(mc.textRenderer, String.format("%.1fs", progress * 10), 28, cy + 4, 0xFFFFFFFF);
                    cy += 18;
                }
            }
        }

        if (PrismVisuals.moduleManager.isEnabled("PotionHUD")) {
            int py = screenH - 40;
            for (StatusEffectInstance effect : mc.player.getStatusEffects()) {
                String name = effect.getEffectType().value().getName().getString() + " " + (effect.getDuration() / 20) + "s";
                int pw = mc.textRenderer.getWidth(name) + 8;
                context.fill(screenW - pw - 8, py, screenW - 8, py + 13, 0xAA111116);


context.drawTextWithShadow(mc.textRenderer, name, screenW - pw - 4, py + 3, 0xFFFFFFFF);
                py -= 15;
            }
        }

        if (PrismVisuals.moduleManager.isEnabled("ArrayList")) {
            List<Module> activeMods = PrismVisuals.moduleManager.getAll().stream()
                    .filter(Module::isEnabled)
                    .sorted(Comparator.comparingInt((Module m) -> mc.textRenderer.getWidth(m.getName())).reversed())
                    .toList();
            int yOff = 8;
            for (Module m : activeMods) {
                int mw = mc.textRenderer.getWidth(m.getName()) + 8;
                context.fill(screenW - mw - 8, yOff, screenW - 8, yOff + 13, 0xAA111116);
                context.fill(screenW - 8, yOff, screenW - 6, yOff + 13, PrismVisuals.getAccent(yOff * 20));
                context.drawTextWithShadow(mc.textRenderer, m.getName(), screenW - mw - 4, yOff + 3, 0xFFFFFFFF);
                yOff += 13;
            }
        }

        int cx = screenW / 2, cy = screenH / 2;
        if (PrismVisuals.moduleManager.isEnabled("CustomCrosshair")) {
            int crossCol = (mc.targetedEntity != null) ? 0xFFFF3333 : accent;
            context.fill(cx - 5, cy, cx + 6, cy + 1, crossCol);
            context.fill(cx, cy - 5, cx + 1, cy + 6, crossCol);
        }
        if (PrismVisuals.moduleManager.isEnabled("AttackIndicator")) {
            float charge = mc.player.getAttackCooldownProgress(0.0f);
            if (charge < 1.0f) {
                int barW = (int) (20 * charge);
                context.fill(cx - 10, cy + 9, cx + 10, cy + 11, 0xAA111116);
                context.fill(cx - 10, cy + 9, cx - 10 + barW, cy + 11, accent);
            }
        }
    }

    private static void updateClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean left = mc.options.attackKey.isPressed(), right = mc.options.useKey.isPressed();
        if (left && !wasLeftDown) leftClicks.add(now);
        if (right && !wasRightDown) rightClicks.add(now);
        wasLeftDown = left; wasRightDown = right;
        leftClicks.removeIf(t -> now - t > 1000);
        rightClicks.removeIf(t -> now - t > 1000);
    }

    private static void drawKey(DrawContext ctx, MinecraftClient mc, String label, int x, int y, int w, boolean pressed, int accent) {
        ctx.fill(x, y, x + w, y + 18, pressed ? accent : 0xAA111116);
        ctx.drawTextWithShadow(mc.textRenderer, label, x + (w - mc.textRenderer.getWidth(label)) / 2, y + 5, pressed ? 0xFF111116 : 0xFFFFFFFF);
    }
}