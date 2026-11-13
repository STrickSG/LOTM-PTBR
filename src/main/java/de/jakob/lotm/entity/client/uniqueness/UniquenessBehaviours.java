package de.jakob.lotm.entity.client.uniqueness;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Map;

@OnlyIn(Dist.CLIENT)
public final class UniquenessBehaviours {

    public record Look(float alpha, float glow) {
        static final Look DEFAULT = new Look(1, 1);
    }

    private UniquenessBehaviours() {
    }


    private static float hash(long key, long salt) {
        long h = key * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static ModelPart p(Map<String, ModelPart> parts, String name) {
        return parts.get(name);
    }

    private static void scale(ModelPart part, float s) {
        part.xScale = s;
        part.yScale = s;
        part.zScale = s;
    }


    public static Look animate(String pathway, ModelPart root, Map<String, ModelPart> parts, float t, long seed) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float ts = t + (seed % 1000);
        return switch (pathway) {
            case "fool" -> fool(parts, ts);
            case "door" -> door(parts, ts, seed);
            case "error" -> error(parts, ts, seed);
            case "visionary" -> visionary(parts, ts, seed);
            case "hanged_man" -> hangedMan(parts, ts);
            case "sun" -> sun(parts, ts);
            case "tyrant" -> tyrant(parts, ts, seed);
            case "white_tower" -> whiteTower(parts, ts);
            case "darkness" -> darkness(parts, ts);
            case "death" -> death(parts, ts);
            case "twilight_giant" -> twilightGiant(parts, ts);
            case "demoness" -> demoness(parts, ts);
            case "red_priest" -> redPriest(parts, ts);
            case "hermit" -> hermit(parts, ts, seed);
            case "paragon" -> paragon(parts, ts);
            case "wheel_of_fortune" -> die(root, parts, ts, seed);
            case "mother" -> mother(parts, ts);
            case "abyss" -> abyss(parts, ts);
            case "black_emperor" -> blackEmperor(parts, ts, seed);
            case "justiciar" -> justiciar(parts, ts);
            default -> Look.DEFAULT;
        };
    }


    private static Look fool(Map<String, ModelPart> parts, float t) {
        ModelPart mask = p(parts, "mask");
        mask.yRot = 0.6F * Mth.sin(t * 0.02F) + 0.25F * Mth.sin(t * 0.051F);
        mask.xRot = 0.15F * Mth.sin(t * 0.03F);
        mask.zRot = 0.08F * Mth.sin(t * 0.017F);
        return new Look(0.7F + 0.25F * Mth.sin(t * 0.05F), 0.8F + 0.2F * Mth.sin(t * 0.09F));
    }

    private static Look door(Map<String, ModelPart> parts, float t, long seed) {
        final float period = 70;
        long idx = (long) Math.floor(t / period);
        float phase = (t - idx * period) / period;
        ModelPart pair = p(parts, "pair");
        boolean jump = hash(idx, seed) > 0.35F;
        if (jump) {
            pair.x += (hash(idx, seed + 1) - 0.5F) * 12;
            pair.y += (hash(idx, seed + 2) - 0.5F) * 6;
            pair.z += (hash(idx, seed + 3) - 0.5F) * 12;
            float pop = phase < 0.08F ? smooth(phase / 0.08F) : phase > 0.95F ? smooth((1 - phase) / 0.05F) : 1;
            scale(pair, Math.max(0.05F, pop));
        }
        float g0 = hash((long) Math.floor(t / 25), seed + 7) - 0.5F, g1 = hash((long) Math.floor(t / 25) + 1, seed + 7) - 0.5F;
        float h0 = hash((long) Math.floor(t / 25), seed + 8) - 0.5F, h1 = hash((long) Math.floor(t / 25) + 1, seed + 8) - 0.5F;
        float k = smooth((t % 25) / 25F);
        float yaw = Mth.lerp(k, g0, g1) * 1.4F, pitch = Mth.lerp(k, h0, h1) * 0.8F;
        for (String eye : new String[]{"eye_l", "eye_r"}) {
            p(parts, eye).yRot = yaw;
            p(parts, eye).xRot = pitch;
        }
        p(parts, "motes").yRot = t * 0.05F;
        return new Look(1, 0.85F + 0.15F * Mth.sin(t * 0.3F));
    }

    private static Look error(Map<String, ModelPart> parts, float t, long seed) {
        ModelPart mono = p(parts, "monocle");
        mono.zRot = 0.3F * Mth.sin(t * 0.07F);
        mono.yRot = 0.4F * Mth.sin(t * 0.023F);
        p(parts, "lens").zRot = t * 0.02F;
        long tick = (long) Math.floor(t / 3);
        if (hash(tick, seed + 11) > 0.93F) {
            mono.x += (hash(tick, seed + 12) - 0.5F) * 3;
            mono.y += (hash(tick, seed + 13) - 0.5F) * 2;
            mono.xScale = 1 + (hash(tick, seed + 14) - 0.5F) * 0.4F;
            return new Look(0.85F, 1.6F);
        }
        return Look.DEFAULT;
    }

    private static Look visionary(Map<String, ModelPart> parts, float t, long seed) {
        scale(p(parts, "brain"), 1 + 0.04F * Mth.sin(t * 0.1F));
        ModelPart mind = p(parts, "mind");
        mind.yRot = t * 0.02F;
        scale(mind, 1 + 0.06F * Mth.sin(t * 0.07F + 1));
        for (int i = 0; i < 8; i++) {
            ModelPart spark = p(parts, "spark_" + i);
            spark.visible = hash((long) Math.floor(t / 4) * 8 + i, seed + 21) > 0.35F;
        }
        return Look.DEFAULT;
    }

    private static Look hangedMan(Map<String, ModelPart> parts, float t) {
        p(parts, "shadow").yRot = t * 0.01F;
        for (int i = 0; i < 5; i++) {
            ModelPart blob = p(parts, "blob_" + i);
            blob.x += Mth.sin(t * 0.05F + i * 1.3F) * 1.2F;
            blob.y += Mth.cos(t * 0.04F + i * 1.7F) * 1.0F;
            blob.z += Mth.sin(t * 0.03F + i * 2.1F) * 1.2F;
            scale(blob, 1 + 0.15F * Mth.sin(t * 0.06F + i));
        }
        for (int i = 0; i < 6; i++) {
            ModelPart tendril = p(parts, "tendril_" + i);
            tendril.xRot = 0.35F * Mth.sin(t * 0.06F + i);
            tendril.zRot = 0.3F * Mth.cos(t * 0.05F + i * 1.4F);
        }
        return Look.DEFAULT;
    }

    private static Look sun(Map<String, ModelPart> parts, float t) {
        ModelPart sun = p(parts, "sun");
        sun.yRot = t * 0.015F;
        scale(sun, 1 + 0.05F * Mth.sin(t * 0.12F));
        p(parts, "corona").yRot = t * 0.01F;
        for (Map.Entry<String, ModelPart> e : parts.entrySet()) {
            if (!e.getKey().startsWith("ray_")) continue;
            int h = e.getKey().hashCode();
            e.getValue().xScale = 0.7F + 0.5F * (0.5F + 0.5F * Mth.sin(t * 0.17F + h));
        }
        p(parts, "prominence").yRot = -t * 0.04F;
        return new Look(1, 0.9F + 0.1F * Mth.sin(t * 0.2F));
    }

    private static Look tyrant(Map<String, ModelPart> parts, float t, long seed) {
        for (int k = 0; k < 5; k++) {
            p(parts, "cloud_" + k).yRot = t * (0.07F - k * 0.008F) * (k % 2 == 0 ? 1 : -1);
        }
        p(parts, "eye_wall").yRot = t * 0.12F;
        boolean flash = false;
        for (int i = 0; i < 3; i++) {
            long slot = (long) Math.floor(t / 2);
            ModelPart bolt = p(parts, "bolt_" + i);
            bolt.visible = hash(slot * 3 + i, seed + 31) > 0.82F;
            bolt.yRot += hash(slot / 6 * 3 + i, seed + 32) * Mth.TWO_PI;
            flash |= bolt.visible;
        }
        for (int i = 0; i < 6; i++) {
            p(parts, "rain_" + i).y += ((t * 0.6F + i * 1.3F) % 4F);
        }
        return new Look(1, flash ? 1.4F : 1);
    }

    private static Look whiteTower(Map<String, ModelPart> parts, float t) {
        for (int k = 0; k < 6; k++) {
            p(parts, "floor_" + k).yRot += t * 0.012F * (k % 2 == 0 ? 1 : -1) * (1 + k * 0.3F);
        }
        for (int i = 0; i < 4; i++) {
            ModelPart page = p(parts, "page_" + i);
            float a = t * 0.03F + i * Mth.HALF_PI;
            page.x = Mth.cos(a) * 6.5F;
            page.z = Mth.sin(a) * 6.5F;
            page.y += Mth.sin(t * 0.05F + i) * 1.5F;
            page.yRot = -a;
            page.zRot = 0.3F * Mth.sin(t * 0.1F + i);
        }
        return Look.DEFAULT;
    }

    private static Look darkness(Map<String, ModelPart> parts, float t) {
        ModelPart scythe = p(parts, "scythe");
        final float period = 120, sweep = 26;
        float local = t % period;
        scythe.zRot += 0.08F * Mth.sin(t * 0.04F);
        if (local < sweep) {
            float k = local / sweep;
            float eased = k < 0.5F ? 4 * k * k * k : 1 - (float) Math.pow(-2 * k + 2, 3) / 2;
            scythe.zRot -= eased * Mth.TWO_PI;
        }
        scythe.yRot = 0.3F * Mth.sin(t * 0.02F);
        return new Look(1, local < sweep ? 1.5F : 1);
    }

    private static Look death(Map<String, ModelPart> parts, float t) {
        float open = 0.25F * Mth.sin(t * 0.04F);
        p(parts, "cover_l").yRot -= open;
        p(parts, "cover_r").yRot += open;
        p(parts, "book").yRot = 0.4F * Mth.sin(t * 0.015F);
        p(parts, "serpents").yRot = t * 0.03F;
        return Look.DEFAULT;
    }

    private static Look twilightGiant(Map<String, ModelPart> parts, float t) {
        ModelPart sword = p(parts, "sword");
        sword.yRot = t * 0.01F;
        float local = t % 110;
        if (local < 18) {
            float k = local / 18;
            sword.y += Mth.sin(k * Mth.PI) * 3;
        }
        return new Look(1, 0.75F + 0.35F * (0.5F + 0.5F * Mth.sin(t * 0.06F)));
    }

    private static Look demoness(Map<String, ModelPart> parts, float t) {
        p(parts, "statue").yRot = t * 0.008F;
        float local = t % 160;
        float tilt = local < 60 ? Mth.sin(local / 60F * Mth.PI) : 0;
        p(parts, "head").zRot = 0.35F * tilt;
        p(parts, "head").xRot = 0.12F * tilt;
        p(parts, "arm_l").zRot += 0.05F * Mth.sin(t * 0.05F);
        p(parts, "arm_r").zRot -= 0.05F * Mth.sin(t * 0.05F);
        return Look.DEFAULT;
    }

    private static Look redPriest(Map<String, ModelPart> parts, float t) {
        for (int k = 0; k < 5; k++) {
            ModelPart cloth = p(parts, "cloth_" + k);
            cloth.yRot = 0.22F * Mth.sin(t * 0.13F - k * 0.8F);
            cloth.xRot = 0.08F * Mth.sin(t * 0.09F - k * 0.6F);
        }
        return new Look(1, 0.7F + 0.3F * Mth.sin(t * 0.21F) * Mth.sin(t * 0.07F));
    }

    private static Look hermit(Map<String, ModelPart> parts, float t, long seed) {
        long i = (long) Math.floor(t / 80);
        float k = smooth((t % 80) / 30F);
        float x = Mth.lerp(k, hash(i - 1, seed + 41), hash(i, seed + 41)) - 0.5F;
        float y = Mth.lerp(k, hash(i - 1, seed + 42), hash(i, seed + 42)) - 0.5F;
        ModelPart gaze = p(parts, "gaze");
        gaze.x += x * 2.2F;
        gaze.y += y * 1.6F;
        float local = t % 150;
        float blink = local < 16 ? Mth.sin(local / 16F * Mth.PI) : 0;
        float close = 0.45F + 0.55F * blink;
        ModelPart top = p(parts, "lid_top"), bottom = p(parts, "lid_bottom");
        top.xRot *= 1 - close;
        bottom.xRot *= 1 - close;
        top.y += 0.8F * close;
        bottom.y -= 0.8F * close;
        p(parts, "eye").yRot = 0.2F * Mth.sin(t * 0.01F);
        return Look.DEFAULT;
    }

    private static Look paragon(Map<String, ModelPart> parts, float t) {
        p(parts, "orbit_0").yRot = t * 0.04F;
        p(parts, "orbit_1").yRot = -t * 0.06F;
        p(parts, "orbit_2").yRot = t * 0.08F;
        scale(p(parts, "core"), 1 + 0.05F * Mth.sin(t * 0.15F));
        return new Look(1, 0.85F + 0.15F * Mth.sin(t * 0.11F));
    }

    private static Look die(ModelPart root, Map<String, ModelPart> parts, float t, long seed) {
        final float period = 90, roll = 16;
        long n = (long) Math.floor(t / period);
        float local = t - n * period;
        float[] from = face(n - 1, seed), to = face(n, seed);
        ModelPart die = p(parts, "die");
        if (local < roll) {
            float k = local / roll;
            float e = 1 - (1 - k) * (1 - k) * (1 - k);
            float extraX = hash(n, seed + 51) > 0.5F ? Mth.TWO_PI : 0;
            float extraZ = extraX == 0 ? Mth.TWO_PI : 0;
            die.xRot = Mth.lerp(e, from[0], to[0] + extraX);
            die.zRot = Mth.lerp(e, from[1], to[1] + extraZ);
            die.y -= Mth.sin(k * Mth.PI) * 5;
            die.x += (hash(n, seed + 52) - 0.5F) * 4 * Mth.sin(k * Mth.PI);
        } else {
            die.xRot = to[0];
            die.zRot = to[1];
        }
        return Look.DEFAULT;
    }

    private static float[] face(long n, long seed) {
        return new float[]{Mth.HALF_PI * (int) (hash(n, seed + 53) * 4), Mth.HALF_PI * (int) (hash(n, seed + 54) * 4)};
    }

    private static Look mother(Map<String, ModelPart> parts, float t) {
        p(parts, "soil").yRot = t * 0.006F;
        p(parts, "tree").zRot = 0.08F * Mth.sin(t * 0.05F);
        for (int i = 0; i < 4; i++) p(parts, "grass_" + i).zRot = 0.18F * Mth.sin(t * 0.09F + i * 1.3F);
        for (int i = 0; i < 2; i++) p(parts, "grain_" + i).zRot = 0.15F * Mth.sin(t * 0.07F + i * 2.1F);
        for (int i = 0; i < 2; i++) scale(p(parts, "mushroom_" + i), 1 + 0.05F * Mth.sin(t * 0.06F + i));
        for (int i = 0; i < 3; i++) scale(p(parts, "organ_" + i), 1 + 0.18F * Mth.sin(t * 0.14F + i * 2));
        return Look.DEFAULT;
    }

    private static Look abyss(Map<String, ModelPart> parts, float t) {
        for (int k = 0; k < 8; k++) {
            ModelPart layer = p(parts, "layer_" + k);
            float dir = k % 2 == 0 ? 1 : -1;
            layer.yRot += t * 0.015F * dir * (1 + k * 0.3F);
            layer.xRot += t * 0.007F * dir;
            float sink = ((t * 0.01F + k / 8F) % 1F);
            scale(layer, 1.04F - 0.08F * sink);
        }
        return new Look(1, 0.7F + 0.3F * Mth.sin(t * 0.05F));
    }

    private static Look blackEmperor(Map<String, ModelPart> parts, float t, long seed) {
        p(parts, "crown").yRot = t * 0.012F;
        long slot = (long) Math.floor(t / 12);
        int glint = (int) (hash(slot, seed + 61) * 7);
        float k = (t % 12) / 12F;
        for (int i = 0; i < 7; i++) {
            scale(p(parts, "gem_" + i), i == glint ? 1 + 0.35F * Mth.sin(k * Mth.PI) : 1);
        }
        return Look.DEFAULT;
    }

    private static Look justiciar(Map<String, ModelPart> parts, float t) {
        p(parts, "book").yRot = 0.35F * Mth.sin(t * 0.015F);
        float local = t % 160;
        float open = local < 70 ? Mth.sin(local / 70F * Mth.PI) : 0;
        p(parts, "cover_l").yRot -= 0.55F * open;
        p(parts, "cover_r").yRot += 0.55F * open;
        return new Look(1, 0.8F + 0.6F * open);
    }
}
