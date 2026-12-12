package pl.sepaok.luckvisuals;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import pl.sepaok.luckvisuals.module.Modules;
import net.minecraft.world.entity.LivingEntity;
import pl.sepaok.luckvisuals.gui.ClickGuiScreen;
import net.minecraft.client.Minecraft;
import pl.sepaok.luckvisuals.module.CombatState;

public class LuckVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "luckvisuals";
    private static KeyMapping openGui;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        openGui = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.gui", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGui.consumeClick()) {
                if (client.screen == null) client.setScreen(new ClickGuiScreen());
            }
            Effects.tick(client);
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "hud"), HudRenderer::render);

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, dt) -> {
            if (Modules.CROSSHAIR.on()) HudRenderer.crosshair(g);
            else original.render(g, dt);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level instanceof ClientLevel && entity instanceof LivingEntity le) {
                boolean crit = player.fallDistance > 0.0F && !player.onGround() && !player.onClimbable()
                        && !player.isInWater() && !player.hasEffect(MobEffects.BLINDNESS) && !player.isPassenger();
                Effects.onHit(Minecraft.getInstance(), le, crit);
            }
            return InteractionResult.PASS;
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof DeathScreen) {
                DeathOverlay.onOpen();
                CombatState.reset();
                ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> DeathOverlay.render(g));
            }
        });
    }
}
