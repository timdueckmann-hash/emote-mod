package de.emotemod;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.level.ServerPlayer;

/** Gemeinsamer Teil: Pakete registrieren und auf dem Server weiterleiten. */
public class EmoteMod implements ModInitializer {
    private record Active(Emote emote, int startTick) {}
    private final Map<UUID, Active> active = new HashMap<>();
    private final Map<UUID, Integer> lastPlay = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(Payloads.Play.ID, Payloads.Play.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.Sync.ID, Payloads.Sync.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Payloads.Play.ID, (payload, context) -> {
            ServerPlayer player = context.player();
            UUID id = player.getUUID();
            int now = context.server().getTickCount();
            String json = "";
            if (payload.json().isEmpty()) {
                if (active.remove(id) == null) return;
            } else {
                if (player.isSpectator() || now - lastPlay.getOrDefault(id, -100) < 5) return;
                try {
                    Emote emote = Emote.parse(payload.json()); // nie ungeprüft weiterleiten
                    active.put(id, new Active(emote, now));
                    json = emote.json;
                } catch (RuntimeException e) { return; }
                lastPlay.put(id, now);
            }
            var packet = new Payloads.Sync(id, json, 0);
            for (ServerPlayer other : PlayerLookup.tracking(player)) send(other, packet);
        });

        // Spieler, die später in Sichtweite kommen, steigen an der richtigen Stelle ein.
        EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
            Active a = active.get(entity.getUUID());
            if (a == null) return;
            int elapsed = watcher.level().getServer().getTickCount() - a.startTick();
            if (!a.emote().loop && elapsed >= a.emote().length) active.remove(entity.getUUID());
            else send(watcher, new Payloads.Sync(entity.getUUID(), a.emote().json, elapsed));
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            active.remove(handler.player.getUUID());
            lastPlay.remove(handler.player.getUUID());
        });
    }

    private static void send(ServerPlayer to, Payloads.Sync packet) {
        if (ServerPlayNetworking.canSend(to, Payloads.Sync.ID)) ServerPlayNetworking.send(to, packet);
    }
}
