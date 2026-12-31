package de.emotemod;

import com.google.gson.*;
import java.util.*;

/** Keyframe-Emote. Wird von Client und Server genutzt (keine Client-Klassen!). */
public final class Emote {
    public static final int MAX_JSON = 16_000;
    private static final Set<String> BONES = Set.of("head", "torso", "rightArm", "leftArm", "rightLeg", "leftLeg", "root");
    private static final Set<String> CHANNELS = Set.of("pitch", "yaw", "roll", "x", "y", "z");

    public record Key(float tick, float value, boolean linear) {}

    public final String name, icon, json;
    public final boolean loop;
    public final int length;
    private final Map<String, List<Key>> tracks = new HashMap<>();

    private Emote(String json) {
        if (json.length() > MAX_JSON) throw new IllegalArgumentException("Emote zu groß");
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        this.json = o.toString(); // kompakt für das Netzwerk
        name = o.get("name").getAsString();
        icon = o.has("icon") ? o.get("icon").getAsString() : "minecraft:paper";
        loop = o.has("loop") && o.get("loop").getAsBoolean();
        length = o.get("length").getAsInt();
        if (length < 1 || length > 1200) throw new IllegalArgumentException("length: 1 bis 1200 Ticks");

        for (var bone : o.getAsJsonObject("tracks").entrySet()) {
            if (!BONES.contains(bone.getKey())) throw new IllegalArgumentException("Unbekannter Knochen: " + bone.getKey());
            for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                if (!CHANNELS.contains(channel.getKey())) throw new IllegalArgumentException("Unbekannter Kanal: " + channel.getKey());
                List<Key> keys = new ArrayList<>();
                for (JsonElement el : channel.getValue().getAsJsonArray()) {
                    JsonArray a = el.getAsJsonArray();
                    float t = a.get(0).getAsFloat(), v = a.get(1).getAsFloat();
                    if (!Float.isFinite(t) || !Float.isFinite(v) || Math.abs(v) > 720)
                        throw new IllegalArgumentException("Ungültiger Keyframe");
                    keys.add(new Key(t, v, a.size() > 2 && a.get(2).getAsString().equals("linear")));
                }
                if (keys.isEmpty()) continue;
                keys.sort(Comparator.comparingDouble(Key::tick));
                tracks.put(bone.getKey() + "." + channel.getKey(), keys);
            }
        }
    }

    public static Emote parse(String json) { return new Emote(json); }

    /** @return interpolierter Wert oder null, wenn der Kanal nicht animiert ist */
    public Float sample(String bone, String channel, float time) {
        List<Key> keys = tracks.get(bone + "." + channel);
        if (keys == null) return null;
        float t = loop ? time % length : Math.min(time, length);
        Key prev = keys.get(0);
        if (t <= prev.tick()) return prev.value();
        for (Key next : keys) {
            if (next.tick() >= t) {
                float span = next.tick() - prev.tick();
                float f = span <= 0 ? 1 : (t - prev.tick()) / span;
                if (!next.linear()) f = f * f * (3 - 2 * f); // Smoothstep
                return prev.value() + (next.value() - prev.value()) * f;
            }
            prev = next;
        }
        return prev.value();
    }
}
