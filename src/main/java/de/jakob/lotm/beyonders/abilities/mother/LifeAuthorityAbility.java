package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.mother.MotherBroodEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class LifeAuthorityAbility extends SelectableAbility {
    public static final String MOTHER_KEY = "lotm_gestation_mother";
    private static final int MUTATE = 0, ACT_OF_LIFE = 1;
    private static final int MUTATE_TICKS = 20 * 15;
    private static final int GESTATION_TICKS = 20 * 20;

    public LifeAuthorityAbility(String id) {
        super(id, 25);
        optimalDistance = 20;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeUsedInArtifact = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 8000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.life_authority.mutate", "ability.lotmcraft.life_authority.act_of_life"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 30, 2f);
        if (target == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.life_authority.no_target");
            if (entity instanceof net.minecraft.world.entity.player.Player player) AbilityUtil.refund(player, this);
            return;
        }
        boolean god = BeyonderData.isBeyonder(target) && BeyonderData.getSequence(target) <= 0;
        switch (abilityIndex) {
            case MUTATE -> mutate(serverLevel, entity, target, god);
            case ACT_OF_LIFE -> actOfLife(serverLevel, entity, target, god);
        }
    }

    private void mutate(ServerLevel level, LivingEntity caster, LivingEntity target, boolean god) {
        int ticks = god ? MUTATE_TICKS / 3 : MUTATE_TICKS;
        MotherUtil.addVisibleEffect(target, new MobEffectInstance(ModEffects.OVERGROWN, ticks, god ? 0 : 2, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 2), caster);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, 1), caster);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1), caster);
        int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 9;
        target.getData(de.jakob.lotm.attachments.ModAttachments.SANITY_COMPONENT)
                .decreaseSanityWithSequenceDifference(god ? 0.15f : 0.35f, target, BeyonderData.getSequence(caster), targetSeq);
        FxHandler.playOnBody(level, "mutate_bloom", target);
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2 + random.nextDouble(-.4, .4);
            net.minecraft.world.phys.Vec3 root = target.position().add(Math.cos(angle) * (target.getBbWidth() + .6), 0, Math.sin(angle) * (target.getBbWidth() + .6));
            de.jakob.lotm.entity.custom.ability_entities.TendrilEntity.spawn(level, de.jakob.lotm.entity.custom.ability_entities.TendrilEntity.Kind.VINE,
                    root, target, root, 8 + i * 2, 20 * 3, 12, (float) random.nextDouble(1.2, 1.8), .055f);
        }
        level.playSound(null, target.blockPosition(), SoundEvents.BIG_DRIPLEAF_TILT_UP, SoundSource.PLAYERS, 1.6f, 0.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.6f, 0.8f);
    }

    private void actOfLife(ServerLevel level, LivingEntity caster, LivingEntity target, boolean god) {
        if (target.hasEffect(ModEffects.GESTATION)) {
            MotherUtil.warn(caster, "ability.lotmcraft.life_authority.already_carrying");
            return;
        }
        CompoundTag mother = new CompoundTag();
        mother.putUUID("caster", caster.getUUID());
        mother.putBoolean("god", god);
        target.getPersistentData().put(MOTHER_KEY, mother);
        MotherUtil.addVisibleEffect(target, new MobEffectInstance(ModEffects.GESTATION, god ? GESTATION_TICKS * 2 : GESTATION_TICKS, 0, false, true, true));
        FxHandler.playOnBody(level, "act_of_life", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SNIFFER_EGG_PLOP, SoundSource.PLAYERS, 1.4f, 0.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 0.5f);
    }

    public static void hatch(ServerLevel level, LivingEntity host) {
        CompoundTag mother = host.getPersistentData().getCompound(MOTHER_KEY);
        host.getPersistentData().remove(MOTHER_KEY);
        boolean god = mother.getBoolean("god");
        LivingEntity caster = mother.hasUUID("caster") && level.getEntity(mother.getUUID("caster")) instanceof LivingEntity living ? living : null;

        host.hurt(host.damageSources().magic(), host.getMaxHealth() * (god ? 0.1f : 0.25f));
        float health = god ? 200 : 120;
        float damage = god ? 20 : 14;
        MotherBroodEntity brood = MotherBroodEntity.hatch(level, host, health, damage);
        level.addFreshEntity(brood);

        if (BeyonderData.isBeyonder(host)) {
            List<Ability> abilities = new ArrayList<>(LOTMCraft.abilityHandler.getAllAbilitiesForEntity(host));
            Collections.shuffle(abilities);
            int sealTicks = god ? 20 * 15 : 20 * 40;
            for (Ability ability : abilities.subList(0, Math.min(2, abilities.size()))) {
                AbilityUtil.sealSpecificTargetAbility(caster, host, ability.getId(), "act_of_life", sealTicks);
            }
        }

        FxHandler.playOnBody(level, "brood_hatch", host);
        level.playSound(null, host.blockPosition(), SoundEvents.SNIFFER_EGG_HATCH, SoundSource.HOSTILE, 1.8f, 0.5f);
        level.playSound(null, host.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.4f, 0.4f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, 30) ? npcPick(entity, MUTATE, ACT_OF_LIFE) : -1;
    }
}
