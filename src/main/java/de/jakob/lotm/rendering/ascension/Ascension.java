package de.jakob.lotm.rendering.ascension;

import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.rendering.ascension.AscensionDraw.Col;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static de.jakob.lotm.rendering.ascension.AscensionDraw.*;

public class Ascension {

    public enum State { CHANNEL, CLIMAX, SHATTER, FADE }

    public final int entityId;
    public final String pathway;
    public final int sequence;
    public final int tier;
    public final int duration;
    public final long seed;
    public final PathwaySignature sig;
    public final Col primary;
    public final Col secondary;
    // 0 at Sequence 9, 1 at Sequence 0
    public final float power;

    State state = State.CHANNEL;
    int age;
    int stateAge;
    // set by the apotheosis, which runs its own soundscape over the long channel
    boolean quiet;
    private float frozenCharge;
    private double groundY = Double.NaN;
    private Vec3 lastPos = Vec3.ZERO;
    private float lastHeight = 1.8f;
    private float yaw;

    private final List<Streak> streaks = new ArrayList<>();
    private final List<Bolt> bolts = new ArrayList<>();

    private record Streak(Vector3f from, int born, int life) {}

    private record Bolt(Vector3f from, Vector3f to, long seed, int born) {}

    public Ascension(int entityId, String pathway, int sequence, int duration) {
        this.entityId = entityId;
        this.pathway = pathway;
        this.sequence = sequence;
        this.tier = tierOf(sequence);
        this.duration = Math.max(20, duration);
        this.seed = RandomSource.create().nextLong();
        this.sig = PathwaySignatures.get(pathway);
        int color = BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() : 0xFFFFFF;
        this.primary = Col.of(color);
        this.sig.primary = primary;
        this.secondary = sig.secondary;
        this.power = Mth.clamp((9 - sequence) / 9f, 0, 1);
    }

    public static int tierOf(int sequence) {
        if (sequence >= 8) return 0;
        if (sequence >= 5) return 1;
        if (sequence >= 3) return 2;
        return 3;
    }

    public State state() {
        return state;
    }

    public int stateAge() {
        return stateAge;
    }

    public int climaxLength() {
        return switch (tier) {
            case 0 -> 50;
            case 1 -> 70;
            case 2 -> 100;
            default -> 140 + (sequence == 0 ? 60 : 0);
        };
    }

    public float charge(float partial) {
        if (state != State.CHANNEL) return frozenCharge;
        return Mth.clamp((age + partial) / duration, 0, 1);
    }

    public float c(float t) {
        return charge(t - age);
    }

    public float stateTime(float t) {
        return stateAge + (t - age);
    }

    public float crescendo(float t) {
        return state == State.CHANNEL ? Mth.clamp((c(t) - 0.85f) / 0.15f, 0, 1) : 0;
    }

    public float visibility(float partial) {
        float s = stateAge + partial;
        return switch (state) {
            case CHANNEL -> Mth.clamp((age + partial) / 15f, 0, 1);
            case CLIMAX -> {
                float l = climaxLength();
                yield s < l * 0.35f ? 1f : Mth.clamp(1 - (s - l * 0.35f) / (l * 0.65f), 0, 1);
            }
            case SHATTER -> Mth.clamp(1 - s / 50f, 0, 1);
            case FADE -> Mth.clamp(1 - s / 25f, 0, 1);
        };
    }

    public boolean finished() {
        return switch (state) {
            case CHANNEL -> age > duration + 200; // the server never answered: let it go quietly
            case CLIMAX -> stateAge > climaxLength();
            case SHATTER -> stateAge > 50;
            case FADE -> stateAge > 25;
        };
    }

    void succeed() {
        if (state != State.CHANNEL) return;
        frozenCharge = 1;
        state = State.CLIMAX;
        stateAge = 0;
        onClimax();
    }

    void fail() {
        if (state != State.CHANNEL) return;
        frozenCharge = charge(0);
        state = State.SHATTER;
        stateAge = 0;
        onShatter();
    }

    void cancel() {
        if (state == State.CHANNEL) {
            frozenCharge = charge(0);
            state = State.FADE;
            stateAge = 0;
        }
    }

    public ClientLevel level;

    public Entity entity() {
        return level == null ? null : level.getEntity(entityId);
    }

    public Vec3 center() {
        return lastPos.add(0, lastHeight * 0.5, 0);
    }

    public float height() {
        return lastHeight;
    }

    public Vector3f ground() {
        double gy = Double.isNaN(groundY) ? lastPos.y - 1.5 : groundY;
        return new Vector3f(0, (float) (gy - center().y) + 0.06f, 0);
    }

    public double groundWorldY() {
        return Double.isNaN(groundY) ? lastPos.y - 1.5 : groundY;
    }

    public Vector3f sky() {
        return add(ground(), Y, tier >= 3 ? 52 : 38);
    }

    public float groundRadius() {
        return switch (tier) {
            case 0 -> 2.2f;
            case 1 -> 3.6f;
            case 2 -> 6.5f;
            default -> 9.5f;
        };
    }

    public Vector3f facing() {
        float r = yaw * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(r), 0, Mth.cos(r));
    }

    public void particle(ParticleOptions o, Vec3 p, double vx, double vy, double vz) {
        if (level != null) level.addParticle(o, true, p.x, p.y, p.z, vx, vy, vz);
    }

    void setGroundY(double groundY) {
        this.groundY = groundY;
    }

    public void sound(SoundEvent s, float volume, float pitch) {
        if (level == null || (quiet && state == State.CHANNEL)) return;
        Vec3 c = center();
        level.playLocalSound(c.x, c.y, c.z, s, SoundSource.PLAYERS, volume, pitch, false);
    }

    public DustParticleOptions dust(Col c, float scale) {
        return new DustParticleOptions(new org.joml.Vector3f(c.r(), c.g(), c.b()), scale);
    }

    public Vec3 onGround(RandomSource r, float radius) {
        double ang = r.nextDouble() * Math.PI * 2, rr = Math.sqrt(r.nextDouble()) * radius;
        Vec3 c = center();
        return new Vec3(c.x + Math.cos(ang) * rr, groundWorldY() + 0.1, c.z + Math.sin(ang) * rr);
    }

    boolean prime(ClientLevel level) {
        this.level = level;
        Entity e = entity();
        if (e == null) return false;
        lastPos = e.position();
        lastHeight = e.getBbHeight();
        if (e instanceof LivingEntity le) yaw = le.yBodyRot;
        if (Double.isNaN(groundY)) groundY = findGround(level, e.position());
        return true;
    }

    void tick(ClientLevel level) {
        age++;
        stateAge++;
        if (!prime(level) && state == State.CHANNEL) cancel();
        RandomSource r = level.random;

        if (state == State.CHANNEL) tickChannel(level, r);
        if (state == State.CLIMAX) tickClimax(level, r);
        if (state == State.SHATTER) tickShatter(level, r);

        streaks.removeIf(s -> age - s.born() > s.life());
        bolts.removeIf(b -> age - b.born() > 5);
    }

    private static double findGround(ClientLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos p = BlockPos.containing(pos).mutable();
        for (int i = 0; i < 8; i++) {
            BlockState st = level.getBlockState(p.below());
            if (!st.getCollisionShape(level, p.below()).isEmpty()) return p.getY();
            p.move(0, -1, 0);
        }
        return pos.y - 0.01;
    }

    private void tickChannel(ClientLevel level, RandomSource r) {
        float c = charge(0);
        Vec3 ctr = center();
        float R = groundRadius();

        int motes = 1 + tier * 2 + (int) (c * (2 + tier * 2));
        for (int i = 0; i < motes; i++) {
            Vec3 p = onGround(r, R);
            Vec3 to = ctr.subtract(p).normalize().scale(0.08 + c * 0.12);
            particle(dust(r.nextFloat() < 0.3f ? secondary : primary, 0.8f + tier * 0.35f), p, to.x, to.y + 0.04, to.z);
        }
        for (int i = 0; i < 2 + tier * 2; i++) {
            double ox = (r.nextDouble() - 0.5) * 4, oy = (r.nextDouble() - 0.5) * 4, oz = (r.nextDouble() - 0.5) * 4;
            particle(ParticleTypes.ENCHANT, ctr, ox, oy, oz);
        }
        if (tier >= 1 && r.nextFloat() < 0.3f + c * 0.5f) {
            Vec3 p = onGround(r, R * 0.8f);
            particle(ParticleTypes.END_ROD, p, 0, 0.05 + r.nextDouble() * 0.1, 0);
        }

        if (tier >= 1) {
            int n = r.nextFloat() < 0.4f + c * 0.6f ? 1 + (int) (c * tier * 1.5f) : 0;
            for (int i = 0; i < n; i++) {
                Vector3f dir = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.35f, r.nextFloat() - 0.5f).normalize();
                streaks.add(new Streak(dir.mul(5 + r.nextFloat() * (4 + tier * 3)), age, 10 + r.nextInt(10)));
            }
        }

        if (tier >= 2) {
            if (r.nextFloat() < 0.35f + c * 0.6f) {
                Vec3 p = onGround(r, R);
                BlockState st = level.getBlockState(BlockPos.containing(p.x, groundWorldY() - 0.5, p.z));
                if (!st.isAir()) {
                    for (int i = 0; i < 3; i++)
                        particle(new BlockParticleOption(ParticleTypes.BLOCK, st), p, (r.nextDouble() - 0.5) * 0.2, 0.3 + r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.2);
                }
            }
            if (r.nextFloat() < 0.05f + c * 0.12f) {
                Vector3f s = sky();
                float hr = tier >= 3 ? 20 : 12;
                float a1 = r.nextFloat() * Mth.TWO_PI, a2 = r.nextFloat() * Mth.TWO_PI;
                Vector3f from = new Vector3f(s.x + Mth.cos(a1) * hr, s.y, s.z + Mth.sin(a1) * hr);
                Vector3f g = ground();
                float gr = R * (0.6f + r.nextFloat() * 0.6f);
                Vector3f to = new Vector3f(g.x + Mth.cos(a2) * gr, g.y, g.z + Mth.sin(a2) * gr);
                bolts.add(new Bolt(from, to, r.nextLong(), age));
                if (r.nextFloat() < 0.5f) sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f + tier * 0.4f, 1.3f + r.nextFloat() * 0.5f);
            }
        }

        if (r.nextFloat() < 0.35f + tier * 0.2f) sig.accent(this, level, r);
        if (tier >= 3) sig.channel(this, level, r);

        int beat = Math.max(8, (int) (22 - 14 * c));
        if (age % beat == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 0.5f + c * 0.8f + tier * 0.3f, 0.8f + c * 0.3f);
        if (r.nextFloat() < 0.04f + c * 0.06f) sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f + tier * 0.4f, 0.5f + r.nextFloat() * 1.2f);
        if (tier >= 1 && age % 60 == 1) sound(SoundEvents.BEACON_AMBIENT, 1.2f + tier * 0.6f, 0.6f + c * 0.6f);
        if (tier >= 3 && age % 80 == 20) sound(sig.ambient(), 2f + tier, 0.7f + c * 0.4f);
        if (age == 1) {
            switch (tier) {
                case 0 -> sound(SoundEvents.ENCHANTMENT_TABLE_USE, 1f, 0.7f);
                case 1 -> sound(SoundEvents.BEACON_POWER_SELECT, 1.5f, 0.7f);
                case 2 -> {
                    sound(SoundEvents.END_PORTAL_FRAME_FILL, 3f, 0.5f);
                    sound(SoundEvents.PORTAL_TRIGGER, 1.5f, 0.6f);
                }
                default -> {
                    sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 4f, 0.5f);
                    sound(SoundEvents.BEACON_ACTIVATE, 4f, 0.5f);
                }
            }
        }
        if (age == (int) (duration * 0.85f)) sound(SoundEvents.BEACON_POWER_SELECT, 1.5f + tier, 1.6f);
    }

    private void onClimax() {
        RandomSource r = level == null ? RandomSource.create() : level.random;
        Vec3 c = center();
        int n = 40 + tier * 60;
        for (int i = 0; i < n; i++) {
            Vector3f d = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f).normalize(0.3f + r.nextFloat() * (0.4f + tier * 0.3f));
            particle(i % 3 == 0 ? ParticleTypes.END_ROD : dust(i % 2 == 0 ? primary : secondary, 1.5f + tier * 0.4f), c, d.x, d.y, d.z);
        }
        if (tier >= 1) for (int i = 0; i < 30 + tier * 30; i++) {
            double ang = Math.PI * 2 * i / (30 + tier * 30);
            Vec3 p = new Vec3(c.x, groundWorldY() + 0.2, c.z);
            particle(ParticleTypes.CLOUD, p, Math.cos(ang) * (0.4 + tier * 0.25), 0.02, Math.sin(ang) * (0.4 + tier * 0.25));
        }
        particle(ParticleTypes.FLASH, c, 0, 0, 0);
        switch (tier) {
            case 0 -> {
                sound(SoundEvents.PLAYER_LEVELUP, 1f, 0.8f);
                sound(SoundEvents.AMETHYST_BLOCK_BREAK, 1f, 0.6f);
            }
            case 1 -> {
                sound(SoundEvents.BEACON_ACTIVATE, 2f, 1.2f);
                sound(SoundEvents.TOTEM_USE, 0.8f, 1.2f);
            }
            case 2 -> {
                sound(SoundEvents.END_PORTAL_SPAWN, 4f, 1.0f);
                sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 4f, 0.6f);
                sound(SoundEvents.TOTEM_USE, 1f, 0.8f);
            }
            default -> {
                sound(SoundEvents.END_PORTAL_SPAWN, 8f, 0.8f);
                sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 8f, 0.5f);
                sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.5f, 0.8f);
                sig.climax(this, level, r);
            }
        }
    }

    private void tickClimax(ClientLevel level, RandomSource r) {
        if (tier >= 2 && stateAge < 30 && stateAge % 3 == 0) {
            Vec3 c = center();
            for (int i = 0; i < 6 + tier * 4; i++) {
                particle(ParticleTypes.END_ROD, new Vec3(c.x + (r.nextDouble() - 0.5) * 1.5, groundWorldY() + r.nextDouble() * 30, c.z + (r.nextDouble() - 0.5) * 1.5),
                        0, 0.4 + r.nextDouble() * 0.6, 0);
            }
        }
        if (tier >= 2 && stateAge == 12) sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 4f, 0.5f);
    }

    private void onShatter() {
        Vec3 c = center();
        RandomSource r = level == null ? RandomSource.create() : level.random;
        for (int i = 0; i < 60 + tier * 30; i++) {
            Vector3f d = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.3f, r.nextFloat() - 0.5f).normalize(0.2f + r.nextFloat() * 0.5f);
            particle(i % 2 == 0 ? ParticleTypes.SMOKE : dust(new Col(0.5f, 0.02f, 0.02f), 1.6f), c, d.x, d.y, d.z);
        }
        particle(ModParticles.BLACK.get(), c, 0, 0, 0);
        sound(SoundEvents.GLASS_BREAK, 2f, 0.5f);
        sound(SoundEvents.ELDER_GUARDIAN_CURSE, 1f + tier * 0.5f, 0.6f);
        if (tier >= 2) sound(SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.5f);
    }

    private void tickShatter(ClientLevel level, RandomSource r) {
        if (stateAge < 30) {
            Vec3 p = onGround(r, groundRadius());
            particle(ParticleTypes.LARGE_SMOKE, p, 0, 0.05, 0);
        }
    }

    // d is already translated to the lerped body centre
    void render(AscensionDraw d, float partial) {
        float t = age + partial;
        float c = charge(partial);
        float vis = visibility(partial);
        Vector3f g = ground();
        float R = groundRadius();
        float spin = t * (0.008f + c * 0.02f + tier * 0.004f);

        if (state == State.SHATTER) {
            renderShatter(d, t, partial);
            return;
        }

        float crescendo = state == State.CHANNEL ? Mth.clamp((c - 0.85f) / 0.15f, 0, 1) : 0;
        float pulse = 0.85f + 0.15f * Mth.sin(t * 0.35f);

        float reveal = state == State.CHANNEL ? Mth.clamp((age + partial) / Math.max(20f, duration * 0.2f), 0, 1) : 1;
        // dark underlay so the additive circle still reads on snow, sand or in daylight
        d.shade();
        d.disk(add(g, Y, -0.01f), X, Z, R * 1.08f, 0.85f, primary.bright(0.18f), 0.35f * vis * reveal);
        d.glow();
        d.glyphCircle(g, X, Z, R, spin, primary, 0.8f * vis * pulse, sig.points, sig.step, seed, reveal);
        d.softDisk(g, X, Z, R * 1.15f, primary, (0.15f + 0.25f * c) * vis);
        if (tier >= 1)
            d.glyphCircle(add(g, Y, 0.02f), X, Z, R * 0.5f, -spin * 2.2f, secondary, 0.7f * vis, sig.points, Math.max(1, sig.step - 1), seed + 7, reveal);
        if (tier >= 2) {
            d.ring(g, X, Z, R * 1.35f, 0.08f, primary, 0.5f * vis * c, spin * 0.5f, Mth.TWO_PI, 96);
            for (int i = 0; i < 8; i++) {
                float ang = -spin * 0.5f + Mth.TWO_PI * i / 8;
                d.glyphCircle(on(g, X, Z, R * 1.35f, ang), X, Z, R * 0.12f, spin * 3, secondary, 0.7f * vis * c, sig.points, sig.step, seed + i, 1);
            }
        }

        d.glowBall(v(0, 0, 0), 1.0f + 0.8f * c + tier * 0.3f, primary, (0.25f + 0.35f * c) * vis * pulse);
        d.glowBall(v(0, 0, 0), 0.4f + crescendo * 1.5f, Col.WHITE, (0.15f + 0.6f * crescendo) * vis);

        if (tier >= 1) {
            int n = tier + 1;
            float contract = 1 - crescendo * 0.55f;
            for (int i = 0; i < n; i++) {
                float tx = Mth.sin(t * 0.013f * (i + 1) + i * 1.7f) * 1.2f + i * 0.6f;
                float tz = Mth.cos(t * 0.011f * (i + 2) + i * 2.3f) * 1.2f;
                Vector3f[] b = tilted(tx, tz);
                float rr = (1.4f + i * 0.35f + tier * 0.15f) * contract * (state == State.CLIMAX ? 1 + (stateAge + partial) * 0.08f : 1);
                float ra = vis * Mth.clamp(c * 3 - i * 0.3f, 0, 1);
                float rot = t * (0.05f + 0.04f * i) * (i % 2 == 0 ? 1 : -1) * (1 + crescendo * 3);
                Col rc = i % 2 == 0 ? primary : secondary;
                d.ring(v(0, 0, 0), b[0], b[1], rr, 0.05f, rc, ra * 0.9f, rot, Mth.TWO_PI * 0.82f, 40);
                d.ring(v(0, 0, 0), b[0], b[1], rr, 0.05f, rc, ra * 0.4f, rot + Mth.TWO_PI * 0.86f, Mth.TWO_PI * 0.1f, 6);
                for (int k = 0; k < 6; k++) d.glowBall(on(v(0, 0, 0), b[0], b[1], rr, rot + Mth.TWO_PI * k / 6), 0.12f, Col.WHITE, ra * 0.7f);
            }
        }

        for (Streak s : streaks) {
            float lt = (t - s.born()) / s.life();
            float e0 = Mth.clamp(lt, 0, 1), e1 = Mth.clamp(lt - 0.25f, 0, 1);
            Vector3f head = new Vector3f(s.from()).mul(1 - e0 * e0);
            Vector3f tail = new Vector3f(s.from()).mul(1 - e1 * e1);
            d.line(tail, head, 0.06f + tier * 0.02f, primary, 0, 0.9f * vis);
        }

        if (tier == 1) {
            float h = 6 * Mth.clamp(c * 1.5f, 0, 1);
            d.beam(g, h, 0.6f, primary, 0.25f * vis, 0);
        } else if (tier >= 2 && !sig.replacesPillar()) {
            renderPillar(d, t, c, vis, g, partial);
        }

        if (tier >= 2 && !sig.replacesHalo()) {
            Vector3f s = sky();
            float hr = tier >= 3 ? 20 : 12;
            float hv = vis * Mth.clamp(c * 2 - 0.3f, 0, 1);
            d.glyphCircle(s, X, Z, hr, -spin * 0.6f, primary, 0.85f * hv, sig.points, sig.step, seed + 99, Mth.clamp(c * 1.6f, 0, 1));
            d.softDisk(s, X, Z, hr * 1.4f, primary, 0.25f * hv);
            d.softRing(s, X, Z, hr * 1.25f, 2.5f, secondary, 0.25f * hv);
        }

        for (Bolt b : bolts) {
            float bl = 1 - (t - b.born()) / 5f;
            d.bolt(b.from(), b.to(), b.seed(), 3.5f, 0.15f, primary, Mth.clamp(bl, 0, 1) * vis);
        }

        if (tier >= 3) {
            renderWings(d, t, c, vis);
            sig.render(this, d, t, vis);
        }

        if (state == State.CLIMAX) renderClimax(d, stateAge + partial, g);
    }

    private void renderPillar(AscensionDraw d, float t, float c, float vis, Vector3f g, float partial) {
        float h = 240 * Mth.clamp(c * 1.4f, 0, 1);
        float flare = state == State.CLIMAX ? Mth.clamp(1 - (stateAge + partial) / 40f, 0, 1) : 0;
        // kept under ~3 blocks so a third-person camera (4 blocks back) never ends up inside the glow
        float w = 0.2f + c * 0.25f + flare * 1.2f;
        // through the body the core stays faint so the player is still visible; full strength from above the head
        float headRel = height() * 0.5f + 0.6f;
        float bodyH = Math.min(h, headRel - g.y);
        d.beam(g, bodyH, w, Col.WHITE.mix(primary, 0.3f), 0.12f * vis, 0.12f * vis);
        Vector3f top = add(g, Y, bodyH);
        float topH = h - bodyH;
        if (topH > 0) {
            d.beam(top, Math.min(1.5f, topH), w, Col.WHITE.mix(primary, 0.3f), 0.12f * vis, 0.5f * vis);
            if (topH > 1.5f) d.beam(add(top, Y, 1.5f), topH - 1.5f, w, Col.WHITE.mix(primary, 0.3f), 0.5f * vis, 0.15f * vis);
        }
        d.beam(g, h, w * 2.2f, primary, 0.14f * vis, 0.0f);
        d.beam(g, h, Math.min(w * 4, 3f), primary, 0.05f * vis, 0.0f);
        for (int j = 0; j < 6; j++) {
            float y = (t * (0.6f + c) + j * 40) % Math.max(1, h);
            d.softRing(add(g, Y, y), X, Z, w * 2.2f + 0.4f, 0.5f, primary, 0.5f * vis * (1 - y / Math.max(1, h)));
        }
    }

    private void renderClimax(AscensionDraw d, float s, Vector3f g) {
        float l = climaxLength();
        float maxR = switch (tier) {
            case 0 -> 7;
            case 1 -> 16;
            case 2 -> 34;
            default -> 70;
        };
        for (int w = 0; w <= tier; w++) {
            float ls = s - w * 6;
            if (ls < 0) continue;
            float f = Mth.clamp(ls / (l * 0.6f), 0, 1);
            float r = maxR * (1 - (1 - f) * (1 - f)) * (1 - w * 0.12f);
            float a = (1 - f);
            d.ring(add(g, Y, 0.1f), X, Z, r, 0.3f + tier * 0.25f, Col.WHITE.mix(primary, 0.4f), a * 0.9f);
            d.softRing(add(g, Y, 0.1f), X, Z, r, 1.2f + tier * 0.8f, primary, a * 0.6f);
        }
        float burst = Mth.clamp(1 - s / 14f, 0, 1);
        d.glowBall(v(0, 0, 0), 1 + (1 - burst) * (3 + tier * 4), Col.WHITE, burst);
        d.glowBall(v(0, 0, 0), 2 + (1 - burst) * (5 + tier * 6), primary, burst * 0.8f);
        if (tier >= 1) {
            float f = Mth.clamp(s / 25f, 0, 1);
            d.ring(v(0, 0, 0), X, Y, 1 + f * (6 + tier * 6), 0.2f, Col.WHITE, (1 - f) * 0.8f);
            d.ring(v(0, 0, 0), Z, Y, 1 + f * (6 + tier * 6), 0.2f, Col.WHITE, (1 - f) * 0.8f);
        }
    }

    private void renderShatter(AscensionDraw d, float t, float partial) {
        float s = stateAge + partial;
        float f = Mth.clamp(s / 50f, 0, 1);
        float vis = 1 - f;
        Col red = new Col(0.6f, 0.03f, 0.03f);
        Col col = primary.mix(red, Mth.clamp(s / 8f, 0, 1));
        Vector3f g = ground();
        float R = groundRadius();
        RandomSource r = RandomSource.create(seed);
        int pieces = 9;
        for (int i = 0; i < pieces; i++) {
            float a0 = Mth.TWO_PI * i / pieces;
            float out = s * 0.04f * (0.5f + r.nextFloat());
            float flick = r.nextFloat() < 0.3f ? (Mth.sin(t * 2.3f + i) > 0 ? 1 : 0.2f) : 1;
            Vector3f off = new Vector3f(Mth.cos(a0 + 0.3f), 0, Mth.sin(a0 + 0.3f)).mul(out);
            d.ring(add(g, off, 1), X, Z, R, 0.08f, col, vis * 0.9f * flick, a0, Mth.TWO_PI / pieces * 0.85f, 6);
        }
        if (tier >= 1) {
            for (int i = 0; i < tier + 1; i++) {
                float rr = 1.4f + i * 0.35f;
                for (int k = 0; k < 8; k++) {
                    float a0 = Mth.TWO_PI * k / 8 + i;
                    Vector3f dir = new Vector3f(Mth.cos(a0), (r.nextFloat() - 0.3f), Mth.sin(a0));
                    Vector3f c = new Vector3f(dir).mul(s * 0.08f).add(0, -s * s * 0.004f, 0);
                    Vector3f[] b = tilted(i * 0.8f + k, k * 0.5f);
                    d.ring(c, b[0], b[1], rr, 0.05f, col, vis, a0, Mth.TWO_PI / 8 * 0.8f, 4);
                }
            }
        }
        float implode = Mth.clamp(1 - s / 12f, 0, 1);
        d.glowBall(v(0, 0, 0), 0.5f + implode * 3, col, implode);
        d.shade();
        d.glowBall(v(0, 0, 0), 1.2f + f * 2.5f, Col.BLACK, 0.7f * vis);
        d.glow();
        if (tier >= 2) {
            Vector3f top = sky();
            for (int i = 0; i < 5; i++) {
                float ang = Mth.TWO_PI * i / 5 + seed;
                d.bolt(add(top, new Vector3f(Mth.cos(ang), 0, Mth.sin(ang)), 8), add(g, new Vector3f(Mth.cos(ang), 0, Mth.sin(ang)), 2),
                        seed + i + (long) (t / 3), 3, 0.12f, red, vis * (Mth.sin(t * 1.7f + i) > 0 ? 1 : 0.2f));
            }
        }
    }

    public int wingPairs() {
        return sequence <= 0 ? 6 : sequence == 1 ? 3 : 2;
    }

    private void renderWings(AscensionDraw d, float t, float c, float vis) {
        if (sig.wings == PathwaySignature.Wings.NONE) return;
        float unfold = Mth.clamp((c - 0.15f) * 1.8f, 0, 1);
        unfold = unfold * unfold * (3 - 2 * unfold);
        if (state == State.CLIMAX) unfold = 1 + Mth.clamp((stateAge + t - age) / 20f, 0, 1) * 0.15f;
        if (unfold <= 0.01f) return;
        Vector3f back = facing().negate();
        Vector3f right = new Vector3f(back).cross(Y).normalize();
        Vector3f root = add(v(0, height() * 0.18f, 0), back, 0.3f);
        Col wc = sig.wingColor();
        int pairs = wingPairs();
        float flap = Mth.sin(t * 0.09f) * 0.12f;
        for (int j = 0; j < pairs; j++) {
            float layer = pairs == 1 ? 0 : j / (float) (pairs - 1);
            float baseAng = Mth.lerp(layer, 0.75f, -0.55f) + flap * (1 - layer * 0.5f);
            float len = (3.2f + power * 2.5f) * (1 - layer * 0.25f) * unfold;
            for (int side = -1; side <= 1; side += 2) {
                Vector3f out = new Vector3f(right).mul(side);
                renderWing(d, t, root, out, back, baseAng, len, j, side, wc, vis);
            }
        }
    }

    private void renderWing(AscensionDraw d, float t, Vector3f root, Vector3f out, Vector3f back, float ang, float len,
                            int layer, int side, Col wc, float vis) {
        int feathers = 9;
        float fanTop = ang + 0.35f, fanBottom = ang - 1.0f;
        Vector3f wingNormal = new Vector3f(out).cross(Y).normalize();
        switch (sig.wings) {
            case FEATHER, DARK_FEATHER, FLAME, BLADES -> {
                boolean dark = sig.wings == PathwaySignature.Wings.DARK_FEATHER;
                for (int i = 0; i < feathers; i++) {
                    float f = i / (float) (feathers - 1);
                    float a = Mth.lerp(f, fanTop, fanBottom);
                    float l = len * (0.55f + 0.45f * Mth.sin(Mth.PI * (0.25f + f * 0.75f)));
                    if (sig.wings == PathwaySignature.Wings.FLAME) l *= 0.85f + 0.15f * Mth.sin(t * 0.6f + i * 1.3f + layer);
                    Vector3f dir = new Vector3f(out).mul(Mth.cos(a)).add(0, Mth.sin(a), 0).add(new Vector3f(back).mul(0.3f)).normalize();
                    Vector3f tip = add(root, dir, l);
                    Vector3f sideV = new Vector3f(dir).cross(wingNormal).normalize();
                    float rootW = sig.wings == PathwaySignature.Wings.BLADES ? 0.18f : 0.42f;
                    float tipW = sig.wings == PathwaySignature.Wings.BLADES ? 0.0f : 0.22f;
                    if (dark) {
                        d.shade();
                        d.feather(add(root, dir, 0.3f), tip, sideV, rootW, tipW, Col.BLACK, 0.85f * vis, 0.5f * vis);
                        d.glow();
                        d.line(add(root, dir, 0.3f), tip, 0.05f, wc, 0.6f * vis, 0.1f * vis);
                    } else {
                        Col fc = sig.wings == PathwaySignature.Wings.FLAME ? wc.mix(new Col(1, 0.85f, 0.3f), 1 - f) : Col.WHITE.mix(wc, 0.35f + f * 0.4f);
                        d.feather(add(root, dir, 0.3f), tip, sideV, rootW, tipW, fc, 0.5f * vis, 0.05f * vis);
                        d.line(add(root, dir, 0.3f), tip, 0.04f, Col.WHITE, 0.6f * vis, 0.1f * vis);
                    }
                }
            }
            case BONE, MEMBRANE -> {
                Vector3f armDir = new Vector3f(out).mul(Mth.cos(fanTop)).add(0, Mth.sin(fanTop), 0).add(new Vector3f(back).mul(0.3f)).normalize();
                Vector3f elbow = add(root, armDir, len * 0.45f);
                Col bone = sig.wings == PathwaySignature.Wings.BONE ? new Col(0.85f, 0.9f, 0.8f).mix(wc, 0.3f) : wc;
                d.line(root, elbow, 0.12f, bone, 0.8f * vis);
                d.glowBall(elbow, 0.2f, bone, 0.6f * vis);
                Vector3f prevTip = null;
                for (int i = 0; i < 5; i++) {
                    float f = i / 4f;
                    float a = Mth.lerp(f, fanTop + 0.2f, fanBottom);
                    Vector3f dir = new Vector3f(out).mul(Mth.cos(a)).add(0, Mth.sin(a), 0).add(new Vector3f(back).mul(0.2f)).normalize();
                    Vector3f tip = add(elbow, dir, len * (0.75f - f * 0.25f));
                    d.line(elbow, tip, 0.07f, bone, 0.8f * vis, 0.3f * vis);
                    if (sig.wings == PathwaySignature.Wings.MEMBRANE && prevTip != null) {
                        Vector3f sag = new Vector3f(prevTip).lerp(tip, 0.5f).lerp(elbow, 0.25f);
                        d.shade();
                        d.quad(elbow, prevTip, sag, tip, wc.bright(0.35f), 0.75f * vis, 0.55f * vis, 0.6f * vis, 0.55f * vis);
                        d.glow();
                        d.line(prevTip, sag, 0.04f, wc, 0.6f * vis);
                        d.line(sag, tip, 0.04f, wc, 0.6f * vis);
                    }
                    prevTip = tip;
                }
            }
            case LIGHTNING -> {
                for (int i = 0; i < 6; i++) {
                    float f = i / 5f;
                    float a = Mth.lerp(f, fanTop, fanBottom);
                    Vector3f dir = new Vector3f(out).mul(Mth.cos(a)).add(0, Mth.sin(a), 0).add(new Vector3f(back).mul(0.3f)).normalize();
                    d.bolt(root, add(root, dir, len * (1 - f * 0.3f)), seed + i * 31L + layer * 7L + side + (long) (t / 2), 0.7f, 0.08f, wc, 0.9f * vis);
                }
            }
            case WORMS -> {
                for (int i = 0; i < 6; i++) {
                    float f = i / 5f;
                    float a = Mth.lerp(f, fanTop, fanBottom);
                    Vector3f dir = new Vector3f(out).mul(Mth.cos(a)).add(0, Mth.sin(a), 0).add(new Vector3f(back).mul(0.3f)).normalize();
                    Vector3f perp = new Vector3f(dir).cross(wingNormal).normalize();
                    Vector3f prev = root;
                    int segs = 14;
                    for (int k = 1; k <= segs; k++) {
                        float u = k / (float) segs;
                        Vector3f p = add(add(root, dir, len * 1.1f * u), perp, Mth.sin(u * 9 - t * 0.25f + i) * 0.35f * u);
                        d.line(prev, p, 0.16f * (1 - u * 0.7f), wc, 0.55f * vis * (1 - u * 0.6f));
                        if (k % 2 == 0) d.glowBall(p, 0.09f, Col.WHITE, 0.4f * vis * (1 - u));
                        prev = p;
                    }
                }
            }
            default -> {
            }
        }
    }
}
