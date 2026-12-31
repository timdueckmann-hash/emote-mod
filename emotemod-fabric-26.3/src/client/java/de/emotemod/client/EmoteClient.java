package de.emotemod.client;

import de.emotemod.Emote;
import de.emotemod.Payloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class EmoteClient implements ClientModInitializer {
    public static KeyMapping wheelKey;
    private static Vec3 startPos;              // != null: eigenes Emote läuft
    private static CameraType savedCamera;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("emotemod", "main"));
        wheelKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emotemod.wheel", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, category));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.Sync.ID, (payload, context) -> {
            if (context.player() != null && payload.player().equals(context.player().getUUID())) return;
            if (payload.json().isEmpty()) { Animator.stop(payload.player()); return; }
            try { Animator.play(payload.player(), Emote.parse(payload.json()), payload.elapsed()); }
            catch (RuntimeException ignored) {}
        });

        ClientTickEvents.END_CLIENT_TICK.register(EmoteClient::tick);
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof Player) Animator.remove(entity.getUUID());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            restoreCamera(client);
            startPos = null;
            Animator.clear();
        });
    }

    private static void tick(Minecraft client) {
        if (client.isPaused()) return;
        Animator.tick();
        while (wheelKey.consumeClick()) {
            if (client.gui.screen() == null && client.player != null) client.gui.setScreen(new EmoteWheelScreen());
        }
        var player = client.player;
        if (player == null || startPos == null) return;

        boolean moved = Config.cancelOnMove && (player.position().distanceToSqr(startPos) > 0.01
                || client.options.keyJump.isDown() || client.options.keyShift.isDown());
        boolean fight = Config.cancelOnCombat && (client.options.keyAttack.isDown() || player.hurtTime > 0);
        if (moved || fight || !player.isAlive() || !Animator.isPlaying(player.getUUID())) stop(client);
    }

    public static void start(Minecraft client, Emote emote) {
        var player = client.player;
        if (player == null || player.isSpectator()) return;
        Animator.play(player.getUUID(), emote, 0); // lokal sofort, ohne Ping
        startPos = player.position();
        if (ClientPlayNetworking.canSend(Payloads.Play.ID)) ClientPlayNetworking.send(new Payloads.Play(emote.json));
        if (Config.autoThirdPerson && savedCamera == null && client.options.getCameraType().isFirstPerson()) {
            savedCamera = client.options.getCameraType();
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
    }

    public static void stop(Minecraft client) {
        if (client.player != null && startPos != null) {
            Animator.stop(client.player.getUUID());
            if (ClientPlayNetworking.canSend(Payloads.Play.ID)) ClientPlayNetworking.send(new Payloads.Play(""));
        }
        startPos = null;
        restoreCamera(client);
    }

    private static void restoreCamera(Minecraft client) {
        // Nur zurücksetzen, wenn der Spieler nicht selbst mit F5 umgeschaltet hat.
        if (savedCamera != null && client.options.getCameraType() == CameraType.THIRD_PERSON_FRONT)
            client.options.setCameraType(savedCamera);
        savedCamera = null;
    }
}
