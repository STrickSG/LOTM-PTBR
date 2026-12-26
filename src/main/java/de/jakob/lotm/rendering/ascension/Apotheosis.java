package de.jakob.lotm.rendering.ascension;

import de.jakob.lotm.attachments.ApotheosisComponent;
import de.jakob.lotm.events.ApotheosisTickHandler;
import de.jakob.lotm.rendering.ascension.AscensionDraw.Col;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.Minecraft;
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
import java.util.Locale;

import static de.jakob.lotm.rendering.ascension.AscensionDraw.*;

public class Apotheosis {

    public enum Phase { AWAKENING, CONVERGENCE, DIVINITY, CRESCENDO }

    public enum State { ACTIVE, RELEASE, COLLAPSE }

    static final float RING_START = 0.10f;
    static final float RING_STEP = 0.038f;
    static final float GATE_OPEN = 0.45f;
    static final float COLUMNS = 0.55f;
    static final float CROWN = 0.6f;
    static final int CRESCENDO = ApotheosisTickHandler.CRESCENDO_TICKS;
    static final int IMPLODE = 60;
    static final int RELEASE_TICKS = 200;
    static final int COLLAPSE_TICKS = 90;
    static final float GATE_HEIGHT = 85;
    static final float GROUND_RADIUS = 24;
    static final float COLUMN_RADIUS = 30;

    public final int entityId;
    public final String pathway;
    final Vec3 anchor;
    final double groundY;
    final long seed;
    final PathwaySignature sig;
    public final Col primary;
    final Col secondary;
    final Col deep;

    int total;
    int age;
    State state = State.ACTIVE;
    int stateAge;
    private float frozenProgress;
    private Ascension core;
    private ClientLevel level;

    private int ignited;
    private Phase phase;
    private Vec3 center;
    private float yaw;
    private float height = 1.8f;
    float kick;

    private final List<Stream> streams = new ArrayList<>();
    private final List<Bolt> bolts = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();

    private record Stream(Vector3f from, int born, int life, Col col, float width) {}

    private record Bolt(Vector3f from, Vector3f to, long seed, int born) {}

    private record Wave(float y, int born, int life, float maxRadius, float width) {}

    Apotheosis(int entityId, String pathway, int ticksLeft, int total, Vec3 anchor) {
        this.entityId = entityId;
        this.pathway = pathway;
        this.total = Math.max(1, total);
        this.age = Mth.clamp(this.total - ticksLeft, 0, this.total);
        this.anchor = anchor;
        this.groundY = anchor.y;
        this.seed = anchor.hashCode() * 31L + entityId;
        this.sig = PathwaySignatures.get(pathway);
        int color = BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() : 0xFFFFFF;
        this.primary = Col.of(color);
        this.sig.primary = primary;
        this.secondary = sig.secondary;
        this.deep = primary.mix(Col.BLACK, 0.85f);
        while (ignited < 9 && age >= ringTime(ignited)) ignited++;
        this.phase = phaseAt(age);
        this.center = anchor.add(0, ApotheosisComponent.hoverOffset(age, this.total) + 0.9, 0);
    }

    // ---------------------------------------------------------------------------------------------- timing

    int ringTime(int ring) {
        return (int) (total * (RING_START + ring * RING_STEP));
    }

    Phase phaseAt(float t) {
        float p = t / total;
        if (p < RING_START) return Phase.AWAKENING;
        if (p < GATE_OPEN) return Phase.CONVERGENCE;
        if (t < total - CRESCENDO) return Phase.DIVINITY;
        return Phase.CRESCENDO;
    }

    public Phase phase() {
        return phase;
    }

    public float progress(float partial) {
        if (state != State.ACTIVE) return frozenProgress;
        return Mth.clamp((age + partial) / total, 0, 1);
    }

    public float crescendo(float partial) {
        if (state == State.RELEASE) return 1;
        if (state == State.COLLAPSE) return 0;
        return Mth.clamp((age + partial - (total - CRESCENDO)) / CRESCENDO, 0, 1);
    }

    float implode(float partial) {
        if (state != State.ACTIVE) return 0;
        return Mth.clamp((age + partial - (total - IMPLODE)) / IMPLODE, 0, 1);
    }

    public float visibility(float partial) {
        float s = stateAge + partial;
        return switch (state) {
            case ACTIVE -> Mth.clamp((age + partial) / 30f, 0, 1) * (1 - implode(partial) * 0.65f);
            case RELEASE -> Mth.clamp(1 - s / RELEASE_TICKS, 0, 1);
            case COLLAPSE -> Mth.clamp(1 - s / COLLAPSE_TICKS, 0, 1);
        };
    }

    public float skyDarkness(float partial) {
        float p = progress(partial);
        float base = ease(p / 0.12f) * 0.5f + ease((p - GATE_OPEN) / 0.1f) * 0.25f + crescendo(partial) * 0.15f;
        float s = stateAge + partial;
        return switch (state) {
            case ACTIVE -> base;
            case RELEASE -> base * Mth.clamp(1 - (s - 20) / 160f, 0, 1);
            case COLLAPSE -> base * Mth.clamp(1 - s / COLLAPSE_TICKS, 0, 1);
        };
    }

    public float skyFlash(float partial) {
        if (state != State.RELEASE) return 0;
        float s = stateAge + partial;
        return Mth.clamp(1 - s / 50f, 0, 1);
    }

    public boolean finished() {
        return switch (state) {
            case ACTIVE -> false;
            case RELEASE -> stateAge > RELEASE_TICKS;
            case COLLAPSE -> stateAge > COLLAPSE_TICKS;
        };
    }

    public Vec3 center() {
        return center;
    }

    public Vec3 gateCenter() {
        return new Vec3(anchor.x, groundY + GATE_HEIGHT, anchor.z);
    }

    // ---------------------------------------------------------------------------------------------- server state

    void sync(int ticksLeft, int total) {
        this.total = Math.max(1, total);
        if (state != State.ACTIVE) return;
        int target = Mth.clamp(this.total - ticksLeft, 0, this.total);
        if (Math.abs(target - age) > 3) age = target;
    }

    void complete() {
        if (state != State.ACTIVE) return;
        frozenProgress = 1;
        age = total;
        state = State.RELEASE;
        stateAge = 0;
        kick = Math.max(kick, 1.5f);
        waves.add(new Wave(0, age, 70, 140, 1.6f));
        waves.add(new Wave((float) (groundY - center.y) + 0.2f, age, 90, 110, 2.2f));
        ApotheosisClient.subtitle(this, "lotm.apotheosis.subtitle.complete", true);
        globalSound(SoundEvents.END_PORTAL_SPAWN, 0.9f, 1.25f, 0.05f);
        globalSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 0.5f, 0.05f);
    }

    void collapse() {
        if (state != State.ACTIVE) return;
        frozenProgress = progress(0);
        state = State.COLLAPSE;
        stateAge = 0;
        if (core != null) {
            core.cancel();
            core = null;
        }
        ApotheosisClient.subtitle(this, "lotm.apotheosis.subtitle.collapse", false);
        globalSound(SoundEvents.BEACON_DEACTIVATE, 1f, 0.5f, 0.05f);
        localSound(SoundEvents.GLASS_BREAK, 3f, 0.5f);
        localSound(SoundEvents.ELDER_GUARDIAN_CURSE, 2f, 0.5f);
    }

    Ascension takeCore(ClientLevel level) {
        complete();
        Ascension c = core;
        core = null;
        if (c != null && c.state != Ascension.State.CHANNEL) return null;
        return c;
    }

    // ---------------------------------------------------------------------------------------------- ticking

    void tick(ClientLevel level) {
        this.level = level;
        Entity e = level.getEntity(entityId);
        if (e != null) {
            center = e.position().add(0, e.getBbHeight() * 0.5, 0);
            height = e.getBbHeight();
            if (e instanceof LivingEntity le) yaw = le.yBodyRot;
        } else {
            center = anchor.add(0, ApotheosisComponent.hoverOffset(Math.min(age, total), total) + 0.9, 0);
        }
        RandomSource r = level.random;

        if (state == State.ACTIVE) {
            if (age < total) age++;
            tickCore(e);
            tickEvents(r);
            tickSpawns(level, r);
        } else {
            stateAge++;
            if (state == State.RELEASE) tickRelease(r);
        }

        streams.removeIf(s -> age + stateAge - s.born() > s.life());
        bolts.removeIf(b -> age + stateAge - b.born() > 6);
        waves.removeIf(w -> age + stateAge - w.born() > w.life());
        kick *= 0.9f;
    }

    private int now() {
        return age + stateAge;
    }

    private void tickCore(Entity e) {
        if (core == null && e != null) {
            core = new Ascension(entityId, pathway, 0, total);
            core.quiet = true;
            core.setGroundY(groundY);
            core.age = age;
            core.stateAge = age;
            if (!core.prime(level)) core = null;
        }
        if (core != null) {
            core.age = age - 1;
            core.tick(level);
            if (core.state != Ascension.State.CHANNEL) core = null;
        }
    }

    private void tickEvents(RandomSource r) {
        while (ignited < 9 && age >= ringTime(ignited)) {
            ignite(ignited++);
        }

        Phase now = phaseAt(age);
        if (now != phase) {
            phase = now;
            onPhase(now);
        }

        float p = age / (float) total;
        if (p >= GATE_OPEN && age % 300 == 150) {
            waves.add(new Wave((float) (groundY - center.y) + 0.2f, now(), 80, 70, 1.4f));
            localSound(SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.4f);
            kick = Math.max(kick, 0.5f);
        }

        if (age % 100 == 0) globalSound(SoundEvents.BEACON_AMBIENT, 0.6f, 0.5f + p * 0.6f, 0.1f);
        if (p >= GATE_OPEN && age % 160 == 40) globalSound(sig.ambient(), 0.8f, 0.6f + p * 0.4f, 0.1f);
        if (phase == Phase.AWAKENING && age % 40 == 0) globalSound(SoundEvents.WARDEN_HEARTBEAT, 0.7f, 0.6f, 0.15f);
        if (phase == Phase.CRESCENDO) {
            float c = crescendo(0);
            int beat = Math.max(5, (int) (26 - 21 * c));
            if (age % beat == 0) globalSound(SoundEvents.WARDEN_HEARTBEAT, 0.8f + c * 0.6f, 0.7f + c * 0.5f, 0.1f);
            if (age % 50 == 0) globalSound(SoundEvents.BEACON_POWER_SELECT, 0.6f + c, 0.5f + c, 0.1f);
        }
        if (age == total - IMPLODE) {
            globalSound(SoundEvents.WARDEN_SONIC_CHARGE, 1.2f, 0.6f, 0.05f);
            globalSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1f, 0.5f, 0.05f);
        }
        if (age == 2) {
            ApotheosisClient.subtitle(this, "lotm.apotheosis.subtitle.awakening", false);
            globalSound(SoundEvents.WITHER_SPAWN, 0.5f, 0.5f, 0.05f);
            globalSound(SoundEvents.BEACON_ACTIVATE, 1f, 0.5f, 0.05f);
            localSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 4f, 0.5f);
        }
    }

    private void ignite(int ring) {
        float pitch = 0.5f + ring * 0.11f;
        globalSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, pitch, 0.1f);
        globalSound(SoundEvents.BELL_RESONATE, 0.5f, 0.6f + ring * 0.08f, 0.15f);
        localSound(SoundEvents.BEACON_POWER_SELECT, 3f, 0.7f + ring * 0.08f);
        kick = Math.max(kick, 0.35f);
        waves.add(new Wave(ringY(ring, 0), now(), 30, 16 - ring, 0.5f));
        Vec3 c = center;
        for (int i = 0; i < 40; i++) {
            double ang = Math.PI * 2 * i / 40;
            float rr = ringRadius(ring, 0);
            Vec3 pos = new Vec3(c.x + Math.cos(ang) * rr, c.y + ringY(ring, 0), c.z + Math.sin(ang) * rr);
            particle(i % 4 == 0 ? ParticleTypes.END_ROD : dust(i % 2 == 0 ? primary : secondary, 1.4f), pos,
                    Math.cos(ang) * 0.12, 0.1, Math.sin(ang) * 0.12);
        }
        ApotheosisClient.ringToast(this, 9 - ring);
    }

    private void onPhase(Phase p) {
        // Divinity passes without a title
        if (p != Phase.DIVINITY) ApotheosisClient.subtitle(this, "lotm.apotheosis.subtitle." + p.name().toLowerCase(Locale.ROOT), false);
        switch (p) {
            case CONVERGENCE -> globalSound(SoundEvents.END_PORTAL_FRAME_FILL, 1f, 0.5f, 0.1f);
            case DIVINITY -> {
                globalSound(SoundEvents.END_PORTAL_SPAWN, 0.8f, 0.6f, 0.05f);
                globalSound(SoundEvents.PORTAL_TRIGGER, 0.5f, 0.5f, 0.1f);
                kick = Math.max(kick, 1f);
            }
            case CRESCENDO -> {
                globalSound(SoundEvents.ELDER_GUARDIAN_CURSE, 0.7f, 0.5f, 0.1f);
                globalSound(SoundEvents.BEACON_ACTIVATE, 1f, 1.2f, 0.1f);
                kick = Math.max(kick, 0.8f);
            }
            default -> {
            }
        }
    }

    private void tickSpawns(ClientLevel level, RandomSource r) {
        float p = age / (float) total;
        float cres = crescendo(0);
        float G = (float) (groundY - center.y);

        float rate = p < RING_START ? 0.25f : 0.8f + p * 2.4f + cres * 4f;
        int n = (int) rate + (r.nextFloat() < rate - (int) rate ? 1 : 0);
        for (int i = 0; i < n && streams.size() < 90; i++) {
            Vector3f dir = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() * 0.9f - 0.2f, r.nextFloat() - 0.5f).normalize();
            float dist = (22 + r.nextFloat() * 36) * (1 - cres * 0.5f);
            Col col = r.nextFloat() < 0.25f ? Col.WHITE : r.nextFloat() < 0.35f ? secondary : primary;
            streams.add(new Stream(dir.mul(dist), now(), 22 + r.nextInt(20), col, 0.1f + r.nextFloat() * 0.12f));
        }

        if (p >= GATE_OPEN + 0.04f && r.nextFloat() < 0.015f + p * 0.03f + cres * 0.08f) {
            float a1 = r.nextFloat() * Mth.TWO_PI, a2 = a1 + (r.nextFloat() - 0.5f) * 1.2f;
            float gate = GATE_HEIGHT + G;
            Vector3f from = new Vector3f(Mth.cos(a1) * 30, gate, Mth.sin(a1) * 30);
            float gr = GROUND_RADIUS * (0.4f + r.nextFloat() * 0.8f);
            Vector3f to = new Vector3f(Mth.cos(a2) * gr, G, Mth.sin(a2) * gr);
            bolts.add(new Bolt(from, to, r.nextLong(), now()));
            Vec3 hit = center.add(to.x, to.y, to.z);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, hit, 2.5f, 0.8f + r.nextFloat() * 0.5f);
            kick = Math.max(kick, 0.25f);
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.position().distanceToSqr(center) > 140 * 140) return;

        int motes = 1 + (int) (p * 4);
        for (int i = 0; i < motes; i++) {
            Vec3 pos = onGround(r, GROUND_RADIUS);
            particle(dust(r.nextFloat() < 0.3f ? secondary : primary, 1.1f + p), pos, 0, 0.08 + r.nextDouble() * 0.12, 0);
        }
        if (p >= RING_START && r.nextFloat() < 0.6f) {
            int ring = r.nextInt(Math.max(1, ignited));
            double ang = r.nextDouble() * Math.PI * 2;
            float rr = ringRadius(ring, 0);
            particle(ParticleTypes.END_ROD, new Vec3(center.x + Math.cos(ang) * rr, center.y + ringY(ring, 0), center.z + Math.sin(ang) * rr),
                    0, 0.06 + r.nextDouble() * 0.08, 0);
        }
        if (r.nextFloat() < 0.25f + p * 0.4f) {
            Vec3 pos = onGround(r, 10);
            BlockState st = level.getBlockState(BlockPos.containing(pos.x, groundY - 0.5, pos.z));
            if (!st.isAir()) {
                for (int i = 0; i < 2; i++)
                    particle(new BlockParticleOption(ParticleTypes.BLOCK, st), pos, (r.nextDouble() - 0.5) * 0.1, 0.3 + r.nextDouble() * 0.5, (r.nextDouble() - 0.5) * 0.1);
            }
        }
        if (cres > 0) {
            for (int i = 0; i < 2 + (int) (cres * 6); i++) {
                Vector3f d = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f).normalize();
                float dist = 4 + r.nextFloat() * 5;
                Vec3 pos = center.add(d.x * dist, d.y * dist, d.z * dist);
                particle(r.nextBoolean() ? ParticleTypes.END_ROD : dust(primary, 1.5f), pos, -d.x * dist * 0.06, -d.y * dist * 0.06, -d.z * dist * 0.06);
            }
        }
    }

    private void tickRelease(RandomSource r) {
        if (stateAge == 1) {
            Vec3 c = center;
            for (int i = 0; i < 160; i++) {
                Vector3f d = new Vector3f(r.nextFloat() - 0.5f, (r.nextFloat() - 0.5f) * 0.6f, r.nextFloat() - 0.5f).normalize(0.6f + r.nextFloat() * 1.2f);
                particle(i % 3 == 0 ? ParticleTypes.END_ROD : dust(i % 2 == 0 ? primary : Col.WHITE, 2f), c, d.x, d.y, d.z);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- helpers

    private Vec3 onGround(RandomSource r, float radius) {
        double ang = r.nextDouble() * Math.PI * 2, rr = Math.sqrt(r.nextDouble()) * radius;
        return new Vec3(anchor.x + Math.cos(ang) * rr, groundY + 0.1, anchor.z + Math.sin(ang) * rr);
    }

    private DustParticleOptions dust(Col c, float scale) {
        return new DustParticleOptions(new Vector3f(c.r(), c.g(), c.b()), Math.min(4, scale));
    }

    private void particle(ParticleOptions o, Vec3 p, double vx, double vy, double vz) {
        if (level != null) level.addParticle(o, true, p.x, p.y, p.z, vx, vy, vz);
    }

    private void localSound(SoundEvent s, float volume, float pitch) {
        sound(s, center, volume, pitch);
    }

    private void sound(SoundEvent s, Vec3 at, float volume, float pitch) {
        if (level == null) return;
        level.playLocalSound(at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch, false);
    }

    private void globalSound(SoundEvent s, float volume, float pitch, float minWeight) {
        Minecraft mc = Minecraft.getInstance();
        if (level == null || mc.player == null) return;
        float w = ApotheosisClient.weight(this);
        if (w < minWeight) return;
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        level.playLocalSound(at.x, at.y, at.z, s, SoundSource.PLAYERS, volume * w, pitch, false);
    }

    static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    static float easeOut(float x) {
        x = Mth.clamp(x, 0, 1);
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    float ringLit(int ring, float t) {
        if (ring >= 9) return 0;
        float since = t - ringTime(ring);
        return since < 0 ? 0 : easeOut(since / 45f);
    }

    float ringFlare(int ring, float t) {
        float since = t - ringTime(ring);
        return since < 0 ? 0 : Mth.clamp(1 - since / 35f, 0, 1);
    }

    float ringY(int ring, float partial) {
        float G = (float) (groundY - center.y);
        float bottom = G + 1.2f, top = -height * 0.5f - 0.6f;
        float y = Mth.lerp((ring + 0.5f) / 9f, bottom, top);
        float c = crescendo(partial);
        y = Mth.lerp(c * c, y, 0);
        if (state == State.COLLAPSE) {
            float f = Mth.clamp((stateAge + partial) / COLLAPSE_TICKS, 0, 1);
            y -= f * f * 14 * (1 + ring * 0.1f);
        }
        return y;
    }

    float ringRadius(int ring, float partial) {
        return Mth.lerp(ring / 8f, 7.5f, 2.4f) * (1 - crescendo(partial) * 0.75f);
    }

    Vector3f facing() {
        float rad = yaw * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(rad), 0, Mth.cos(rad));
    }

    // ---------------------------------------------------------------------------------------------- rendering

    void renderCore(AscensionDraw d, float partial) {
        if (core != null && state == State.ACTIVE) core.render(d, partial);
    }

    // d is translated to the Beyonder's (lerped) centre
    void render(AscensionDraw d, float partial, Vec3 at) {
        float t = (state == State.ACTIVE ? age : total) + partial + (state == State.ACTIVE ? 0 : stateAge);
        float p = progress(partial);
        float cres = crescendo(partial);
        float vis = visibility(partial);
        float spinMul = 1 + cres * 3;
        float G = (float) (groundY - at.y);
        if (vis <= 0.002f && state != State.RELEASE) return;

        renderGround(d, t, p, cres, vis, spinMul, G);
        renderLadder(d, t, partial, p, vis, spinMul);
        renderOrbs(d, t, partial, cres, vis, spinMul);
        renderStreams(d, t, vis);
        renderGate(d, t, p, cres, vis, spinMul, G);
        renderColumns(d, t, p, cres, vis, spinMul, G);
        renderCrown(d, t, p, vis);

        for (Bolt b : bolts) {
            float bl = 1 - (now() + partial - b.born()) / 6f;
            d.bolt(b.from(), b.to(), b.seed(), 5f, 0.22f, primary, Mth.clamp(bl, 0, 1) * Math.max(vis, 0.3f));
        }
        for (Wave w : waves) {
            float f = Mth.clamp((now() + partial - w.born()) / w.life(), 0, 1);
            float rr = w.maxRadius() * easeOut(f);
            float a = (1 - f);
            Vector3f c = v(0, w.y(), 0);
            d.ring(c, X, Z, rr, w.width(), Col.WHITE.mix(primary, 0.4f), a * 0.8f);
            d.softRing(c, X, Z, rr, w.width() * 4, primary, a * 0.45f);
        }

        float implode = implode(partial);
        if (implode > 0) {
            d.glowBall(v(0, 0, 0), 0.6f + implode * 3f, Col.WHITE, implode * 0.9f);
            d.glowBall(v(0, 0, 0), 1.5f + implode * 6f, primary, implode * 0.5f);
        }
        if (state == State.RELEASE) renderRelease(d, stateAge + partial, G);
    }

    private void renderGround(AscensionDraw d, float t, float p, float cres, float vis, float spinMul, float G) {
        Vector3f g = v(0, G + 0.05f, 0);
        float R = GROUND_RADIUS * (1 - cres * 0.3f);
        float reveal = Mth.clamp(p / 0.08f, 0, 1);
        float spin = t * 0.003f * spinMul;
        d.shade();
        d.disk(add(g, Y, -0.02f), X, Z, R * 1.06f, 0.9f, primary.bright(0.15f), 0.3f * vis * reveal);
        d.glow();
        d.glyphCircle(g, X, Z, R, spin, primary, 0.75f * vis, sig.points, sig.step, seed, reveal);
        d.glyphCircle(add(g, Y, 0.02f), X, Z, R * 0.72f, -spin * 1.6f, secondary, 0.55f * vis, sig.points, Math.max(1, sig.step - 1), seed + 3, reveal);
        d.softDisk(g, X, Z, R * 1.2f, primary, 0.1f * vis * (0.5f + 0.5f * p));
        for (int i = 0; i < 9; i++) {
            float ang = -spin * 0.5f + Mth.TWO_PI * i / 9;
            Vector3f pos = on(g, X, Z, R * 1.12f, ang);
            float lit = ringLit(i, t);
            Col col = primary.mix(Col.WHITE, 0.35f * lit);
            d.glyphCircle(add(pos, Y, 0.03f), X, Z, 1.7f, spin * 4 + i, col, (0.15f + 0.7f * lit) * vis * reveal, 3 + i % 5, 1 + i % 2, seed + i * 13L, reveal);
            if (lit > 0) d.softDisk(pos, X, Z, 2.6f, primary, 0.25f * lit * vis);
        }
    }

    private void renderLadder(AscensionDraw d, float t, float partial, float p, float vis, float spinMul) {
        float awaken = Mth.clamp(p / RING_START, 0, 1);
        boolean allLit = ignited >= 9 || p > RING_START + RING_STEP * 9;
        for (int i = 0; i < 9; i++) {
            float y = ringY(i, partial), r = ringRadius(i, partial);
            Vector3f c = v(0, y, 0);
            float rot = t * (0.02f + i * 0.004f) * (i % 2 == 0 ? 1 : -1) * spinMul;
            float lit = state == State.RELEASE ? 1 : ringLit(i, t);
            if (lit <= 0) {
                d.ring(c, X, Z, r, 0.05f, primary, 0.1f * vis * awaken, rot, Mth.TWO_PI * 0.7f, 40);
                continue;
            }
            float flare = ringFlare(i, t);
            float wave = allLit ? 0.5f + 0.5f * Mth.sin(t * 0.12f - i * 0.8f) : 0;
            Col col = primary.mix(Col.WHITE, 0.15f + 0.5f * flare + 0.2f * wave);
            float a = vis * (0.55f + 0.25f * wave + 0.45f * flare);
            d.glyphCircle(c, X, Z, r, rot, col, a, sig.points, sig.step, seed + i * 17L, lit);
            d.softRing(c, X, Z, r, 0.35f + flare * 0.9f, primary, (0.18f + 0.5f * flare) * vis);
            d.softDisk(c, X, Z, r * 0.9f, primary, 0.06f * vis * (1 + wave));
        }
    }

    private void renderOrbs(AscensionDraw d, float t, float partial, float cres, float vis, float spinMul) {
        float orbitR = (2.5f + 0.3f * Mth.sin(t * 0.05f)) * (1 - cres * 0.8f);
        Vector3f[] plane = tilted(0.35f * Mth.sin(t * 0.01f), 0.25f);
        for (int k = 0; k < 9; k++) {
            float since = t - ringTime(k);
            if (since < 0 && state != State.RELEASE) continue;
            float ang = t * 0.04f * spinMul + Mth.TWO_PI * k / 9;
            float travel = state == State.RELEASE ? 1 : easeOut((since - 10) / 40f);
            Vector3f orbit = on(v(0, 0, 0), plane[0], plane[1], orbitR, ang);
            Vector3f start = on(v(0, ringY(k, partial), 0), X, Z, ringRadius(k, partial), ang);
            Vector3f pos = new Vector3f(start).lerp(orbit, travel);
            d.glowBall(pos, 0.5f, primary, 0.5f * vis);
            d.glowBall(pos, 0.17f, Col.WHITE, 0.9f * vis);
            if (travel < 1) d.line(start, pos, 0.08f, primary, 0, 0.7f * vis);
        }
    }

    private void renderStreams(AscensionDraw d, float t, float vis) {
        float now = now() + (t - (int) t);
        for (Stream s : streams) {
            float lt = (now - s.born()) / s.life();
            float e0 = (float) Math.pow(Mth.clamp(lt, 0, 1), 2.2);
            float e1 = (float) Math.pow(Mth.clamp(lt - 0.18f, 0, 1), 2.2);
            Vector3f head = new Vector3f(s.from()).mul(1 - e0);
            Vector3f tail = new Vector3f(s.from()).mul(1 - e1);
            d.line(tail, head, s.width(), s.col(), 0, 0.85f * vis);
        }
    }

    private float gateOpen(float p) {
        if (state == State.RELEASE) return 1;
        return easeOut((p - GATE_OPEN) / 0.08f);
    }

    private void renderGate(AscensionDraw d, float t, float p, float cres, float vis, float spinMul, float G) {
        float open = gateOpen(p);
        if (open <= 0) return;
        float release = state == State.RELEASE ? Mth.clamp(stateAge / (float) RELEASE_TICKS, 0, 1) : 0;
        float a = open * vis;
        Vector3f gc = v(0, G + GATE_HEIGHT, 0);
        float GR = 38f * (0.55f + 0.45f * open) * (1 - cres * 0.35f) * (1 + release * 0.8f);
        float gs = t * 0.0025f * spinMul;

        d.shade();
        d.disk(gc, X, Z, GR * 0.95f, 0.7f, deep, 0.5f * a);
        d.glow();
        d.glyphCircle(gc, X, Z, GR, gs, primary, 0.85f * a, sig.points, sig.step, seed + 101, open);
        d.glyphCircle(add(gc, Y, -0.6f), X, Z, GR * 0.62f, -gs * 1.7f, secondary, 0.6f * a, sig.points, Math.max(1, sig.step - 1), seed + 102, open);
        d.softRing(gc, X, Z, GR * 1.08f, 4f, primary, 0.3f * a);
        for (int arm = 0; arm < 6; arm++) {
            Vector3f prev = null;
            for (int k = 0; k <= 24; k++) {
                float u = k / 24f;
                float rr = Mth.lerp(u, GR * 0.08f, GR * 0.9f);
                float ang = gs * 3 + arm * Mth.TWO_PI / 6 + u * 3.4f;
                Vector3f pt = on(add(gc, Y, -0.3f), X, Z, rr, ang);
                if (prev != null) d.flatLine(prev, pt, X, Z, 0.3f + u * 0.8f, primary.mix(Col.WHITE, 1 - u), (1 - u * 0.8f) * 0.5f * a);
                prev = pt;
            }
        }
        d.glowBall(gc, 5f + cres * 9f, Col.WHITE.mix(primary, 0.3f), 0.55f * a);
        d.glowBall(gc, 14f + cres * 10f, primary, 0.25f * a);

        float headY = height * 0.5f + 0.4f;
        float w = 0.35f + cres * 0.9f;
        d.beam(v(0, headY, 0), gc.y - headY, w, Col.WHITE.mix(primary, 0.35f), 0.35f * a, 0.15f * a);
        d.beam(v(0, headY, 0), gc.y - headY, w * 3.5f, primary, 0.08f * a, 0.03f * a);
    }

    private void renderColumns(AscensionDraw d, float t, float p, float cres, float vis, float spinMul, float G) {
        float gate = G + GATE_HEIGHT;
        float release = state == State.RELEASE ? Mth.clamp(stateAge / 60f, 0, 1) : 0;
        for (int k = 0; k < 12; k++) {
            float appear = state == State.RELEASE ? 1 : Mth.clamp((p - (COLUMNS + k * 0.012f)) / 0.02f, 0, 1);
            if (appear <= 0) continue;
            float cr = COLUMN_RADIUS * (1 - cres * 0.7f);
            float ang = Mth.TWO_PI * k / 12 + t * 0.0015f * spinMul;
            Vector3f foot = on(v(0, G, 0), X, Z, cr, ang);
            float full = gate - G;
            float len = full * easeOut(appear) * (1 - release);
            Vector3f bottom = release > 0 ? add(foot, Y, full * release) : add(foot, Y, full - len);
            float a = vis * appear;
            d.beam(bottom, len, 0.45f, Col.WHITE.mix(primary, 0.35f), 0.55f * a, 0.15f * a);
            d.beam(bottom, len, 1.4f, primary, 0.12f * a, 0.02f * a);
            if (appear >= 1 && release <= 0) {
                d.softDisk(add(foot, Y, 0.1f), X, Z, 3.2f, primary, 0.35f * a);
                d.ring(add(foot, Y, 0.08f), X, Z, 1.8f + 0.4f * Mth.sin(t * 0.2f + k), 0.12f, Col.WHITE, 0.5f * a);
            }
        }
    }

    private void renderCrown(AscensionDraw d, float t, float p, float vis) {
        float crown = (state == State.RELEASE ? 1 : Mth.clamp((p - CROWN) / 0.05f, 0, 1)) * vis;
        if (crown <= 0.01f) return;
        Vector3f head = v(0, height * 0.5f + 0.5f, 0);
        float rot = t * 0.03f;
        d.ring(head, X, Z, 0.55f, 0.06f, Col.WHITE.mix(primary, 0.2f), 0.9f * crown, rot, Mth.TWO_PI, 32);
        for (int k = 0; k < 12; k++) {
            Vector3f base = on(head, X, Z, 0.55f, rot + Mth.TWO_PI * k / 12);
            Vector3f tip = add(base, Y, k % 2 == 0 ? 0.45f : 0.25f);
            d.line(base, tip, 0.07f, Col.WHITE.mix(primary, 0.3f), 0.9f * crown, 0.15f * crown);
        }
        Vector3f back = facing().negate();
        Vector3f right = new Vector3f(back).cross(Y).normalize();
        Vector3f hc = add(v(0, height * 0.22f, 0), back, 0.65f);
        d.ring(hc, right, Y, 2.3f, 0.08f, primary.mix(Col.WHITE, 0.4f), 0.7f * crown, -t * 0.01f, Mth.TWO_PI, 64);
        d.glyphCircle(hc, right, Y, 1.9f, t * 0.008f, primary, 0.5f * crown, sig.points, sig.step, seed + 77, 1);
        d.softRing(hc, right, Y, 2.3f, 0.6f, primary, 0.3f * crown);
    }

    private void renderRelease(AscensionDraw d, float s, float G) {
        float f = Mth.clamp(s / RELEASE_TICKS, 0, 1);
        float a = 1 - f;
        float r1 = 6 + easeOut(s / 90f) * 190;
        d.ring(v(0, 0, 0), X, Z, r1, 1.6f, Col.WHITE.mix(primary, 0.3f), a * 0.9f);
        d.softRing(v(0, 0, 0), X, Z, r1, 7f, primary, a * 0.5f);
        float r2 = 4 + easeOut(s / 120f) * 130;
        d.ring(v(0, G + 0.3f, 0), X, Z, r2, 2.2f, Col.WHITE.mix(primary, 0.4f), a * 0.7f);
        float burst = Mth.clamp(1 - s / 70f, 0, 1);
        d.beam(v(0, G, 0), 320, 1.5f + (1 - burst) * 5, Col.WHITE.mix(primary, 0.2f), 0.6f * burst, 0.25f * burst);
        d.beam(v(0, G, 0), 320, 5f + (1 - burst) * 10, primary, 0.2f * burst, 0.05f * burst);
    }
}
