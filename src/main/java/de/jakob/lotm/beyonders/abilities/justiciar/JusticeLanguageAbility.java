package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class JusticeLanguageAbility extends SelectableAbility {

    public static final Set<UUID> FLOG_ACTIVE = ConcurrentHashMap.newKeySet();

    public JusticeLanguageAbility(String id) {
        super(id, 4f, "justice_language");
        interactionRadius = 20;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 2, 2, 2, 3, 3, 4));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1200f, 400f, 200f, 120f, 110f, 75f, 60f));

        baseDamage = 18.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 60;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.justice_language.maintain_secrecy",
                "ability.lotmcraft.justice_language.death",
                "ability.lotmcraft.justice_language.flog"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        switch (abilityIndex) {
            case 0 -> maintainSecrecy(serverLevel, entity);
            case 1 -> death(serverLevel, entity);
            case 2 -> flog(serverLevel, entity);
        }
    }

    private void maintainSecrecy(ServerLevel serverLevel, LivingEntity caster) {
        LivingEntity target = AbilityUtil.getTargetEntity(caster, (int) (20 * multiplier(caster)), 1.4f);
        if (target == null) return;

        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 600, 2, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 600, 1, false, false));

        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.2f, 0.7f);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.5f);

        FxHandler.playAtHead(serverLevel, "secrecy_seal", target);

        if (caster instanceof ServerPlayer sp) {
            AbilityUtil.sendChat(sp, Component.translatable("ability.lotmcraft.justice_language.secrecy_established")
                    .withStyle(ChatFormatting.GOLD));
        }

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, caster.position(), caster, this, interactionFlags, 20, 20 * 2));
    }

    private void death(ServerLevel serverLevel, LivingEntity caster) {
        LivingEntity target = AbilityUtil.getTargetEntity(caster, 8, 1.4f);
        if (target == null) {
            AbilityUtil.sendActionBar(caster, Component.translatable("lotmcraft.no_target").withStyle(ChatFormatting.GOLD));
            return;
        }

        int targetSeq = BeyonderData.getSequence(target);
        int seq       = BeyonderData.getSequence(caster);
        double failChance = targetSeq < seq ? 0.7 : targetSeq == seq ? 0.3 : 0.05;

        if (random.nextDouble() < failChance) {
            spawnResistEffect(serverLevel, caster, target);
            if (caster instanceof ServerPlayer sp) {
                AbilityUtil.sendChat(sp, Component.translatable("ability.lotmcraft.justice_language.verdict_failed")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.5f, 1.2f);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.8f);

        if (seq<=5) {
            Vec3 startPos = caster.getEyePosition().subtract(0, .2, 0).add(caster.getLookAngle().normalize());
            serverLevel.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, caster.getSoundSource(), 2.0f, .5f);
            target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.BEYONDER_GENERIC, caster),
                    baseDamage);
            target.hurtMarked = true;
            String targetName = target.getDisplayName().getString();
            FxHandler.playOnBody(serverLevel, "death_sentence", target);

            serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 0.6f);

            if (caster instanceof ServerPlayer sp) {
                AbilityUtil.sendChat(sp, Component.translatable("ability.lotmcraft.justice_language.death_declared",
                                Component.literal(targetName).withStyle(ChatFormatting.WHITE))
                        .withStyle(ChatFormatting.DARK_RED));
            }
        }else {
            float damage = baseDamage * .8f;
            AtomicBoolean done = new AtomicBoolean(false);
            AtomicInteger ticks = new AtomicInteger(0);
            Vec3 dashStart = caster.position().add(0, 1, 0);

            ServerScheduler.scheduleUntil(serverLevel, () -> {
                if (ticks.incrementAndGet() >= 30) {
                    FxHandler.playBeam(serverLevel, "death_dash_trail", dashStart, caster.position().add(0, 1, 0));
                    done.set(true);
                    return;
                }

                Vec3 casterCenter = caster.position().add(0, 0.5, 0);
                Vec3 targetCenter = target.position().add(0, 0.5, 0);
                Vec3 dir = targetCenter.subtract(casterCenter).normalize();
                double dist = casterCenter.distanceTo(targetCenter);

                if (dist <= 1.8) {
                    done.set(true);
                    FxHandler.playBeam(serverLevel, "death_dash_trail", dashStart, caster.position().add(0, 1, 0));
                    spawnDeathImpact(serverLevel, caster, target, dir, damage);
                    return;
                }

                caster.setDeltaMovement(dir.scale(1.5));
                caster.hurtMarked = true;
                caster.hasImpulse = true;

            }, 1, null, done, () -> AbilityUtil.getTimeInArea(caster, new de.jakob.lotm.util.data.Location(caster.position(), serverLevel)));
        };
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, caster.position(), caster, this, interactionFlags, 20, 20 * 2));
    }

    private void spawnDeathImpact(ServerLevel serverLevel, LivingEntity caster, LivingEntity target, Vec3 dir, float damage) {
        target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.BEYONDER_GENERIC, caster),
                damage);
        target.setDeltaMovement(dir.x * 2.2, 0.45, dir.z * 2.2);
        target.hurtMarked = true;

        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.2f, 0.6f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 0.5f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 0.6f);

        FxHandler.playOnBody(serverLevel, "death_sentence", target);
    }

    private void flog(ServerLevel serverLevel, LivingEntity caster) {
        FLOG_ACTIVE.add(caster.getUUID());

        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.6f);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5f, 1.4f);

        FxHandler.playOnBody(serverLevel, "flog_ready", caster);

        AbilityUtil.sendChat(caster, Component.translatableWithFallback("lotmcraft.text.next_strike_will_flog", "§6⚖ §eNext strike §fwill §eFlog §6⚖"));

        if (caster instanceof ServerPlayer sp) {
            AbilityUtil.sendChat(sp, Component.translatable("ability.lotmcraft.justice_language.flog_prepared")
                    .withStyle(ChatFormatting.GOLD));
        }

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, caster.position(), caster, this, interactionFlags, 5, 20 * 2));
    }

    private void spawnResistEffect(ServerLevel level, LivingEntity caster, LivingEntity target) {
        level.playSound(null, caster.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2f, 0.7f);
        level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.6f);
        FxHandler.playOnBody(level, "law_resist", target);
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (!FLOG_ACTIVE.remove(attacker.getUUID())) return;
        if (!(attacker.level() instanceof ServerLevel serverLevel)) return;

        LivingEntity target = event.getEntity();

        serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 0.5f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.2f);
        FxHandler.playOnBody(serverLevel, "flog_hit", target);

        ServerScheduler.scheduleRepeating(0, 20, 5, () -> {
            if (!target.isAlive()) return;
            float dmg = target.getMaxHealth() * 0.12f;
            target.setHealth(Math.max(0, target.getHealth() - dmg));
            target.hurtMarked = true;
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.6f, 0.7f);
            FxHandler.playOnBody(serverLevel, "flog_bleed", target);
        }, serverLevel, () -> target.isAlive());

        AbilityUtil.sendChat(attacker, Component.translatableWithFallback("lotmcraft.text.flog_applied", "§6⚖ §eFlog §fapplied §6⚖"));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 20)) return -1;
        if (NPCAI.within(entity, 8) && NPCAI.chance(entity, 0.5f) && npcHasSub(entity, 2)) return 2;
        if (NPCAI.targetHealth(entity) < 0.4f && npcHasSub(entity, 1)) return 1;
        return npcFirst(entity, 0);
    }
}