package de.emotemod.client;

import de.emotemod.Emote;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.HumanoidModel;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Speichert laufende Emotes und wendet sie auf das Spielermodell an. */
public final class Animator {
    private static final float FADE = 5f;
    private static final float RAD = (float) Math.PI / 180f;

    private static final class Playback {
        final Emote emote; final float start; float stopAt = -1;
        Playback(Emote e, float s) { emote = e; start = s; }
    }

    private static final Map<UUID, Playback> PLAYING = new HashMap<>();
    private static long ticks;

    public static void tick() {
        ticks++;
        float now = ticks;
        PLAYING.values().removeIf(p -> (p.stopAt >= 0 && now - p.stopAt >= FADE)
                || (!p.emote.loop && now - p.start >= p.emote.length));
    }

    private static float now() {
        return ticks + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    public static void play(UUID id, Emote e, int elapsed) { PLAYING.put(id, new Playback(e, ticks - elapsed)); }
    public static void stop(UUID id) {
        Playback p = PLAYING.get(id);
        if (p != null && p.stopAt < 0) p.stopAt = ticks;
    }
    public static void remove(UUID id) { PLAYING.remove(id); }
    public static void clear() { PLAYING.clear(); }
    public static boolean isPlaying(UUID id) {
        Playback p = PLAYING.get(id);
        return p != null && p.stopAt < 0;
    }

    private record Frame(Emote emote, float time, float weight) {
        float blend(String bone, String channel, float vanilla, float scale) {
            Float v = emote.sample(bone, channel, time);
            return v == null ? vanilla : vanilla + (v * scale - vanilla) * weight;
        }
        float offset(String bone, String channel) {
            Float v = emote.sample(bone, channel, time);
            return v == null ? 0 : v * weight;
        }
    }

    private static Frame frame(int entityId) {
        var world = Minecraft.getInstance().level;
        if (world == null) return null;
        var entity = world.getEntity(entityId);
        if (entity == null) return null;
        Playback p = PLAYING.get(entity.getUUID());
        if (p == null) return null;
        float now = now(), time = Math.max(0, now - p.start);
        float w = Math.min(1, time / FADE);
        if (!p.emote.loop) w = Math.min(w, (p.emote.length - time) / FADE);
        if (p.stopAt >= 0) w *= 1 - (now - p.stopAt) / FADE;
        return new Frame(p.emote, time, Math.max(0, Math.min(1, w)));
    }

    public static void apply(int entityId, HumanoidModel<?> model) {
        Frame f = frame(entityId);
        if (f == null) return;
        part(f, "head", model.head);
        part(f, "rightArm", model.rightArm);
        part(f, "leftArm", model.leftArm);
        part(f, "rightLeg", model.rightLeg);
        part(f, "leftLeg", model.leftLeg);

        // Oberkörper: Rumpf, Kopf und Arme drehen sich gemeinsam um die Hüfte.
        Quaternionf q = new Quaternionf().rotationZYX(
                f.offset("torso", "roll") * RAD, f.offset("torso", "yaw") * RAD, f.offset("torso", "pitch") * RAD);
        for (ModelPart m : new ModelPart[] { model.head, model.body, model.rightArm, model.leftArm }) {
            Vector3f pos = q.transform(new Vector3f(m.x, m.y - 12, m.z));
            m.x = pos.x; m.y = pos.y + 12; m.z = pos.z;
            Vector3f rot = new Quaternionf(q)
                    .mul(new Quaternionf().rotationZYX(m.zRot, m.yRot, m.xRot))
                    .getEulerAnglesZYX(new Vector3f());
            m.xRot = rot.x; m.yRot = rot.y; m.zRot = rot.z;
        }
    }

    private static void part(Frame f, String bone, ModelPart m) {
        m.xRot = f.blend(bone, "pitch", m.xRot, RAD);
        m.yRot = f.blend(bone, "yaw", m.yRot, RAD);
        m.zRot = f.blend(bone, "roll", m.zRot, RAD);
        m.x += f.offset(bone, "x");
        m.y += f.offset(bone, "y");
        m.z += f.offset(bone, "z");
    }

    /** Verschiebung der ganzen Figur in Pixeln (y nach oben) und Drehung um die Hochachse. */
    public static float[] root(int entityId) {
        Frame f = frame(entityId);
        if (f == null) return null;
        return new float[] { f.offset("root", "x"), f.offset("root", "y"), f.offset("root", "z"), f.offset("root", "yaw") };
    }
}
