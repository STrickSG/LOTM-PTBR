package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.darkness.NightmareAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.ProhibitionAbility;
import de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class GodSaysItsNotEffectiveAbility extends SelectableAbility {

    private enum Decree {
        GENERAL(6), DREAMS(4), PROHIBITIONS(4), HIDING(4), REALMS(4), TELEPORT(4), MIND(4), STAND_INS(4), HEALING(4),
        FLIGHT(4), SPEAKING(4), LUCK(2), THEFT(2), SPACE(2);

        final int sequence;
        Decree(int sequence) { this.sequence = sequence; }
        String key() { return "ability.lotmcraft.god_says_ineffective." + name().toLowerCase(Locale.ROOT); }
    }

    private static final int DEMIGOD = 4;
    private static final double RANGE = 20;
    private static final int SEAL_TICKS = 5 * 20;
    private static final int LONG_TICKS = 10 * 20;

    public GodSaysItsNotEffectiveAbility(String id) {
        super(id, 20);
        hasOptimalDistance = false;
        canAlwaysBeUsed = true;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1100f, 670f, 420f, 410f, 270f, 240f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 25;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return Arrays.stream(Decree.values()).map(Decree::key).toArray(String[]::new);
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return Arrays.stream(Decree.values()).filter(d -> sequence <= d.sequence).map(Decree::key).toArray(String[]::new);
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        return !Decrees.isSilenced(entity) && super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        String[] names = getSequenceDependantAbilityNames(listSequence(entity));
        if (selected < 0 || selected >= names.length) return;
        Decree decree = Decree.values()[Arrays.asList(getAllAbilityNames()).indexOf(names[selected])];
        boolean demigod = seq <= DEMIGOD;

        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, .8f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.2f, .6f);
        FxHandler.play(serverLevel, "notary_decree", entity.position().add(0, .05, 0), 1);

        List<LivingEntity> enemies;
        if (demigod) {
            FxHandler.play(serverLevel, "notary_decree_cone", entity.getEyePosition().subtract(0, .3, 0), 1, FxHandler.facing(entity, 0));
            enemies = Decrees.cone(entity, RANGE).stream()
                    .filter(e -> !Decrees.isAlly(entity, e) && Decrees.inReach(seq, BeyonderData.getSequence(e), true)).toList();
        } else {
            LivingEntity aimed = AbilityUtil.getTargetEntity(entity, (int) RANGE, 2, true);
            enemies = aimed == null || Decrees.isAlly(entity, aimed) ? List.of() : List.of(aimed);
        }

        switch (decree) {
            case GENERAL -> enemies.forEach(e -> Decrees.nullify(e, seq, demigod));
            case DREAMS -> {
                NightmareAbility.dispelFor(entity);
                enemies.forEach(NightmareAbility::dispelFor);
            }
            case PROHIBITIONS -> dispelProhibitions(entity, enemies, seq);
            case HIDING -> enemies.forEach(e -> {
                e.removeEffect(MobEffects.INVISIBILITY);
                Decrees.seal(e, Decrees.HIDING, SEAL_TICKS);
            });
            case REALMS -> enemies.stream().filter(e -> !isDoorOfSameSequence(e, seq)).forEach(e -> Decrees.seal(e, Decrees.REALMS, SEAL_TICKS));
            case TELEPORT -> enemies.forEach(e -> Decrees.seal(e, Decrees.TELEPORT, SEAL_TICKS));
            case MIND -> wardAllies(serverLevel, entity);
            case STAND_INS -> enemies.forEach(e -> Decrees.forbidSubstitutes(e, LONG_TICKS));
            case HEALING -> enemies.forEach(e -> Decrees.forbidHealing(e, LONG_TICKS));
            case FLIGHT -> enemies.forEach(GodSaysItsNotEffectiveAbility::ground);
            case SPEAKING -> enemies.forEach(e -> Decrees.silence(e, SEAL_TICKS));
            case LUCK -> dispelLuck(entity, seq);
            case THEFT -> enemies.forEach(e -> Decrees.seal(e, Decrees.THEFT, SEAL_TICKS));
            case SPACE -> enemies.forEach(e -> Decrees.seal(e, Decrees.SPACE, SEAL_TICKS));
        }

        if (decree != Decree.MIND && decree != Decree.LUCK) {
            enemies.forEach(e -> FxHandler.playOnBody(serverLevel, "notary_suppression", e));
            if (enemies.isEmpty() && entity instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.god_says.no_target").withColor(0xffd04f));
            }
        }
    }

    private static boolean isDoorOfSameSequence(LivingEntity e, int seq) {
        return BeyonderData.isBeyonder(e) && "door".equals(BeyonderData.getPathway(e)) && BeyonderData.getSequence(e) == seq;
    }

    private static void dispelProhibitions(LivingEntity caster, List<LivingEntity> enemies, int seq) {
        if (!(caster.level() instanceof ServerLevel level)) return;
        List<Vec3> points = new ArrayList<>();
        points.add(caster.position());
        enemies.forEach(e -> points.add(e.position()));
        ProhibitionAbility.ACTIVE_ZONES.removeIf(zone -> Decrees.inReach(seq, zone.casterSequence, true)
                && points.stream().anyMatch(p -> zone.isInZone(p, level)));
    }

    private static void wardAllies(ServerLevel level, LivingEntity caster) {
        Decrees.wardMind(caster, LONG_TICKS);
        FxHandler.playOnBody(level, "notary_blessing", caster);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, caster.position(), RANGE, false, true)) {
            if (Decrees.isAlly(caster, e)) {
                Decrees.wardMind(e, LONG_TICKS);
                FxHandler.playOnBody(level, "notary_blessing", e);
            }
        }
    }

    private static void ground(LivingEntity e) {
        Decrees.seal(e, Decrees.FLIGHT, SEAL_TICKS);
        var lock = e.getData(ModAttachments.FLIGHT_DISABLE_COMPONENT);
        lock.setCooldownTicks(Math.max(lock.getCooldownTicks(), SEAL_TICKS));
        if (e instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()) {
            p.getAbilities().flying = false;
            p.getAbilities().mayfly = false;
            p.onUpdateAbilities();
        }
        e.setNoGravity(false);
        e.setDeltaMovement(e.getDeltaMovement().x * .2, Math.min(-1.2, e.getDeltaMovement().y), e.getDeltaMovement().z * .2);
        e.hurtMarked = true;
    }

    private static void dispelLuck(LivingEntity caster, int seq) {
        List<LivingEntity> all = new ArrayList<>(Decrees.cone(caster, RANGE));
        all.add(caster);
        for (LivingEntity e : all) {
            if (BeyonderData.isBeyonder(e) && BeyonderData.getSequence(e) < seq) continue;
            var luck = e.getData(ModAttachments.LUCK_COMPONENT);
            luck.setLuck(0);
            luck.clearLucky();
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.within(entity, RANGE) && NPCAI.worthy(entity) ? 0 : -1;
    }
}
