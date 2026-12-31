package pl.sepaok.luckvisuals;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.item.BlockItem;
import pl.sepaok.luckvisuals.fx.Wave;
import pl.sepaok.luckvisuals.fx.Ghost;
import pl.sepaok.luckvisuals.gui.HudEditorScreen;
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
import pl.sepaok.luckvisuals.gui.DeckScreen;
import net.minecraft.client.Minecraft;
import pl.sepaok.luckvisuals.module.CombatState;

public class LuckVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "luckvisuals";
    private static KeyMapping openGui;
    private static KeyMapping openHud;
    private static KeyMapping zoomKey;
    private static KeyMapping emoteKey;
    private static KeyMapping inspectKey;
    private static KeyMapping wpAddKey;
    private static KeyMapping wpRemoveKey;
    private static volatile int pendingScreen = 0; // 1 = GUI, 2 = edytor HUD

    @Override
    public void onInitializeClient() {
        Config.load();
        pl.sepaok.luckvisuals.fx.NeonLayer.register();
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_ENTITIES.register(pl.sepaok.luckvisuals.fx.KillShow::render);
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        openGui = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.gui", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));

        openHud = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.hud", InputConstants.Type.KEYSYM, InputConstants.KEY_RCONTROL, category));

        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.zoom", InputConstants.Type.KEYSYM, InputConstants.KEY_C, category));

        inspectKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.inspect", InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_F6, category));

        wpAddKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.wp_add", InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_N, category));
        wpRemoveKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.wp_remove", InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE, category));

        emoteKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.luckvisuals.emote", InputConstants.Type.KEYSYM, InputConstants.KEY_B, category));
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_ENTITIES.register(pl.sepaok.luckvisuals.emote.Emotes::renderWorld);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_ENTITIES.register(pl.sepaok.luckvisuals.fx.Lyrics::renderDeep);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_ENTITIES.register(pl.sepaok.luckvisuals.fx.CoinAura::render);

        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_ENTITIES.register(pl.sepaok.luckvisuals.fx.Characters::render);

        ClientLifecycleEvents.CLIENT_STOPPING.register(c -> { CameraTools.restoreAll(c); pl.sepaok.luckvisuals.fx.MiscTweaks.restoreSneak(c); pl.sepaok.luckvisuals.lyrics.MediaWatcher.stop(); });

        ClientPlayerBlockBreakEvents.AFTER.register((world, player, pos, state) -> {
            var m = Modules.BLOCK_SHOCKWAVE;
            if (m.on() && m.b("break_").value)
                Wave.spawn(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, m.n("radius").value, (long) m.n("duration").value, Palette.rgb(m.m("color").index, Palette.phase()), false);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var m = Modules.BLOCK_SHOCKWAVE;
            if (level.isClientSide() && m.on() && m.b("place").value && player.getItemInHand(hand).getItem() instanceof BlockItem) {
                var p = hit.getBlockPos().relative(hit.getDirection());
                Wave.spawn(p.getX() + 0.5, p.getY() + 0.05, p.getZ() + 0.5, m.n("radius").value, (long) m.n("duration").value, Palette.rgb(m.m("color").index, Palette.phase()), false);
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGui.consumeClick()) {
                if (client.screen == null) client.setScreen(new DeckScreen());
            }
            while (openHud.consumeClick()) {
                if (client.screen == null) client.setScreen(new HudEditorScreen());
            }
            if (pendingScreen != 0 && client.screen == null) {
                client.setScreen(pendingScreen == 1 ? new DeckScreen() : new HudEditorScreen());
                pendingScreen = 0;
            }
            while (emoteKey.consumeClick()) {
                if (client.screen == null && Modules.EMOTES.on()) client.setScreen(new pl.sepaok.luckvisuals.gui.EmoteWheel(emoteKey));
            }
            pl.sepaok.luckvisuals.emote.Emotes.tick(client);
            while (inspectKey.consumeClick()) if (client.screen == null) pl.sepaok.luckvisuals.knife.KnifeHand.inspect();
            pl.sepaok.luckvisuals.knife.KnifeHand.tick(client);
            pl.sepaok.luckvisuals.net.Sync.tick(client);
            pl.sepaok.luckvisuals.world.TimeChanger.tick(client);
            Effects.tick(client);
            while (wpAddKey.consumeClick()) if (client.screen == null && Modules.WAYPOINTS.on()) pl.sepaok.luckvisuals.world.Waypoints.add(client, null);
            while (wpRemoveKey.consumeClick()) if (client.screen == null && Modules.WAYPOINTS.on()) pl.sepaok.luckvisuals.world.Waypoints.removeNearest(client);
            pl.sepaok.luckvisuals.world.Waypoints.tick(client);
            pl.sepaok.luckvisuals.fx.MiscTweaks.tick(client);
            Ghost.tick(client);
            CameraTools.tick(client, zoomKey.isDown());
            pl.sepaok.luckvisuals.fx.Lyrics.tick();
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> registerCommands(dispatcher));

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "hud"), HudRenderer::render);

        HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, original -> (g, dt) -> {
            if (!(Modules.CLEAN_VIEW.on() && Modules.CLEAN_VIEW.b("hide_health").value && Modules.HEALTH_HUD.on())) original.render(g, dt);
        });
        HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, original -> (g, dt) -> {
            if (!(Modules.CLEAN_VIEW.on() && Modules.CLEAN_VIEW.b("hide_food").value && Modules.HEALTH_HUD.on())) original.render(g, dt);
        });
        HudElementRegistry.replaceElement(VanillaHudElements.ARMOR_BAR, original -> (g, dt) -> {
            if (!(Modules.CLEAN_VIEW.on() && Modules.CLEAN_VIEW.b("hide_armor").value && Modules.HEALTH_HUD.on())) original.render(g, dt);
        });

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, dt) -> {
            if (Modules.CROSSHAIR.on()) HudRenderer.crosshair(g);
            else original.render(g, dt);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level instanceof ClientLevel && entity instanceof LivingEntity le) {
                boolean crit = player.fallDistance > 0.0F && !player.onGround() && !player.onClimbable()
                        && !player.isInWater() && !player.hasEffect(MobEffects.BLINDNESS) && !player.isPassenger();
                Minecraft mc = Minecraft.getInstance();
                Effects.onHit(mc, le, crit);
                if (Ghost.isGhost(le)) {
                    Ghost.hit(mc, player, le, crit);
                    return InteractionResult.FAIL; // fałszywy gracz – nie wysyłamy ataku na serwer
                }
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

    private static void say(FabricClientCommandSource src, String msg) {
        src.sendFeedback(Component.literal("§a[Luck] §f" + msg));
    }

    private static void registerCommands(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommandManager.literal("luck")
                .executes(ctx -> {
                    say(ctx.getSource(), "/luck ghost [armor|remove|walk|respawn|look]  •  /luck hud  •  /luck gui");
                    return 1;
                })
                .then(ClientCommandManager.literal("gui").executes(ctx -> { pendingScreen = 1; return 1; }))
                .then(ClientCommandManager.literal("hud").executes(ctx -> { pendingScreen = 2; return 1; }))
                .then(ClientCommandManager.literal("wp")
                        .executes(ctx -> { say(ctx.getSource(), "/luck wp add <nazwa> | remove | clear  (włącz moduł Waypointy)"); return 1; })
                        .then(ClientCommandManager.literal("add")
                                .executes(ctx -> { say(ctx.getSource(), "Dodano: " + pl.sepaok.luckvisuals.world.Waypoints.add(Minecraft.getInstance(), null)); return 1; })
                                .then(ClientCommandManager.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> { say(ctx.getSource(), "Dodano: " + pl.sepaok.luckvisuals.world.Waypoints.add(Minecraft.getInstance(),
                                                com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"))); return 1; })))
                        .then(ClientCommandManager.literal("remove").executes(ctx -> { String n = pl.sepaok.luckvisuals.world.Waypoints.removeNearest(Minecraft.getInstance()); say(ctx.getSource(), n == null ? "Brak punktów." : "Usunięto: " + n); return 1; }))
                        .then(ClientCommandManager.literal("clear").executes(ctx -> { say(ctx.getSource(), "Usunięto punktów: " + pl.sepaok.luckvisuals.world.Waypoints.clear(Minecraft.getInstance())); return 1; })))
                .then(ClientCommandManager.literal("ghost")
                        .executes(ctx -> { Ghost.spawn(Minecraft.getInstance(), false); say(ctx.getSource(), "Ghost zrespiony – możesz go bić."); return 1; })
                        .then(ClientCommandManager.literal("armor").executes(ctx -> { Ghost.spawn(Minecraft.getInstance(), true); say(ctx.getSource(), "Ghost w zbroi zrespiony."); return 1; }))
                        .then(ClientCommandManager.literal("remove").executes(ctx -> { Ghost.clear(); say(ctx.getSource(), "Usunięto wszystkie duchy."); return 1; }))
                        .then(ClientCommandManager.literal("walk").executes(ctx -> { Ghost.walk = !Ghost.walk; say(ctx.getSource(), "Chodzenie: " + (Ghost.walk ? "włączone" : "wyłączone")); return 1; }))
                        .then(ClientCommandManager.literal("respawn").executes(ctx -> { Ghost.autoRespawn = !Ghost.autoRespawn; say(ctx.getSource(), "Auto-respawn: " + (Ghost.autoRespawn ? "włączony" : "wyłączony")); return 1; }))
                        .then(ClientCommandManager.literal("look").executes(ctx -> { Ghost.lookAt = !Ghost.lookAt; say(ctx.getSource(), "Patrzenie na ciebie: " + (Ghost.lookAt ? "włączone" : "wyłączone")); return 1; }))));
    }
}
