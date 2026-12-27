package ru.prismvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import ru.prismvisuals.config.ConfigManager;
import ru.prismvisuals.module.ModuleManager;
import ru.prismvisuals.render.HudRenderer;
import ru.prismvisuals.render.WorldRenderer;
import ru.prismvisuals.ui.ClickGuiScreen;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class PrismVisuals implements ClientModInitializer {
    public static final String MOD_ID = "prismvisuals";
    public enum ThemeMode { RAINBOW, ORANGE_SUNSET, CYBER_PURPLE, MINT_NEON, ICE_BLUE }

    public static ModuleManager moduleManager;
    public static ThemeMode currentTheme = ThemeMode.RAINBOW;
    private static KeyBinding guiKey;

    public static LivingEntity lastTarget = null;
    public static float lastTargetHp = 0f;
    public static long lastAttackTime = 0;
    public static double lastHitDistance = 0.0;
    private static boolean wasDead = false;
    private static boolean wasOnGround = true;
    private static boolean wasFullbrightEnabled = false;

    public static final List<JumpCircle> jumpCircles = new ArrayList<>();
    public static final List<DamagePopup> damagePopups = new ArrayList<>();

    public record JumpCircle(Vec3d pos, long time) {}
    public record DamagePopup(float damage, long time) {}

    @id86240433 (@Override)
    public void onInitializeClient() {
        moduleManager = new ModuleManager();
        ConfigManager.load();

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prismvisuals.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "PrismVisuals"
        ));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                lastTarget = living;
                lastTargetHp = living.getHealth();
                lastAttackTime = System.currentTimeMillis();
                lastHitDistance = player.getEyePos().distanceTo(living.getPos().add(0, living.getHeight() / 2.0, 0));

                if (moduleManager.isEnabled("HitParticles")) {
                    for (int i = 0; i < 12; i++) {
                        world.addParticle(ParticleTypes.CRIT,
                                living.getX() + (Math.random() - 0.5) * 0.8,
                                living.getY() + living.getHeight() * 0.5 + (Math.random() - 0.5) * 0.8,
                                living.getZ() + (Math.random() - 0.5) * 0.8,
                                (Math.random() - 0.5) * 0.3, 0.2, (Math.random() - 0.5) * 0.3);
                    }
                }
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ClickGuiScreen());
                }
            }
            if (client.player == null || client.world == null) return;

            // Корректное управление яркостью Fullbright с возвратом в норму
            boolean fbEnabled = moduleManager.isEnabled("Fullbright");
            if (fbEnabled) {
                c


lient.options.getGamma().setValue(16.0);
                wasFullbrightEnabled = true;
            } else if (wasFullbrightEnabled) {
                client.options.getGamma().setValue(1.0);
                wasFullbrightEnabled = false;
            }

            // AutoSprint
            if (moduleManager.isEnabled("AutoSprint") && client.player.input.movementForward > 0
                    && !client.player.isSneaking() && !client.player.horizontalCollision) {
                client.player.setSprinting(true);
            }

            // DeathCoords
            if (moduleManager.isEnabled("DeathCoords")) {
                if (client.player.isDead() && !wasDead) {
                    wasDead = true;
                    String msg = String.format("§d[Prism] §fВы умерли: §eX: %d, Y: %d, Z: %d",
                            (int) client.player.getX(), (int) client.player.getY(), (int) client.player.getZ());
                    client.player.sendMessage(Text.literal(msg), false);
                } else if (!client.player.isDead()) {
                    wasDead = false;
                }
            }

            // JumpCircles
            if (moduleManager.isEnabled("JumpCircles")) {
                if (wasOnGround && !client.player.isOnGround() && client.player.getVelocity().y > 0) {
                    jumpCircles.add(new JumpCircle(client.player.getPos(), System.currentTimeMillis()));
                }
                wasOnGround = client.player.isOnGround();
            }

            // DamageNumbers
            if (moduleManager.isEnabled("DamageNumbers") && lastTarget != null && lastTarget.isAlive()) {
                float currentHp = lastTarget.getHealth();
                if (currentHp < lastTargetHp) {
                    damagePopups.add(new DamagePopup(lastTargetHp - currentHp, System.currentTimeMillis()));
                    lastTargetHp = currentHp;
                }
            }
        });

        // Актуальная регистрация HUD для 1.21.4 (Fabric API 0.116+)
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer -> {
            layeredDrawer.attachLayerAfter(
                    IdentifiedLayer.HOTBAR_AND_BARS,
                    Identifier.of(MOD_ID, "hud"),
                    (context, tickCounter) -> HudRenderer.render(context)
            );
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(WorldRenderer::render);
    }

    public static int getAccent(int offset) {
        return switch (currentTheme) {
            case RAINBOW -> {
                float hue = ((System.currentTimeMillis() + offset) % 4000L) / 4000.0f;
                yield Color.HSBtoRGB(hue, 0.75f, 1.0f);
            }
            case ORANGE_SUNSET -> 0xFFFF6B1A;
            case CYBER_PURPLE -> 0xFFA855F7;
            case MINT_NEON -> 0xFF10B981;
            case ICE_BLUE -> 0xFF38BDF8;
        };
    }
}