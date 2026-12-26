package de.jakob.lotm.beyonders.abilities.hermit.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.MartialArtsAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CombatPryingAbility extends PassiveAbility {

    public static final int MAX_INSIGHT = 20;
    private static final ResourceLocation BLADE_SPEED = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_blade_study");

    private static final Map<UUID, Integer> HIT_COUNTER = EntityCleanup.track(new ConcurrentHashMap<>());
    private static final Map<UUID, Long> THROW_COOLDOWN = EntityCleanup.track(new ConcurrentHashMap<>());


    public CombatPryingAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 8));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        AttributeInstance speed = entity.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) return;
        boolean blade = HermitUtil.data(entity).stance() == MartialArtsAbility.BLADE && entity.getMainHandItem().getItem() instanceof SwordItem;
        if (blade && !speed.hasModifier(BLADE_SPEED)) {
            speed.addTransientModifier(new AttributeModifier(BLADE_SPEED, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!blade && speed.hasModifier(BLADE_SPEED)) {
            speed.removeModifier(BLADE_SPEED);
        }
    }

    @Override
    public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
        AttributeInstance speed = entity.getAttribute(Attributes.ATTACK_SPEED);
        if (speed != null) speed.removeModifier(BLADE_SPEED);
    }

    private static boolean scholar(LivingEntity entity) {
        return HermitUtil.atLeast(entity, 8);
    }

    public static String key(LivingEntity foe) {
        if (foe instanceof Player && BeyonderData.isBeyonder(foe)) return "pathway:" + BeyonderData.getPathway(foe);
        return BuiltInRegistries.ENTITY_TYPE.getKey(foe.getType()).toString();
    }

    private static void learn(LivingEntity scholar, LivingEntity foe) {
        HermitComponent data = HermitUtil.data(scholar);
        String key = key(foe);
        int before = data.insight(key);
        if (before >= MAX_INSIGHT) return;
        data.setInsight(key, before + 1);
        if (before + 1 == MAX_INSIGHT) {
            HermitUtil.message(scholar, "lotm.hermit.insight_mastered", foe.getType().getDescription());
            HermitUtil.addKnowledge(scholar, 5);
            HermitUtil.act(scholar, "insight_mastered");
        }
    }

    private static boolean melee(DamageSource source, LivingEntity attacker) {
        return source.getDirectEntity() == attacker && source.isDirect();
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource source = event.getSource();

        if (source.getEntity() instanceof LivingEntity attacker && scholar(attacker) && melee(source, attacker) && attacker != victim) {
            HermitComponent data = HermitUtil.data(attacker);
            int insight = data.insight(key(victim));
            float amount = event.getAmount() * (1f + 0.01f * insight);
            int stance = data.stance();
            ServerLevel level = (ServerLevel) victim.level();
            int hits = HIT_COUNTER.merge(attacker.getUUID(), 1, Integer::sum);

            if (stance == MartialArtsAbility.BOXING && attacker.getMainHandItem().isEmpty()) {
                int seq = BeyonderData.getSequence(attacker);
                amount = Math.max(amount, 5f + (8 - seq) * 1.5f);
                if (hits % 3 == 0) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, false));
                    Vec3 push = victim.position().subtract(attacker.position()).multiply(1, 0, 1).normalize().scale(0.6);
                    victim.setDeltaMovement(victim.getDeltaMovement().add(push).add(0, 0.2, 0));
                    victim.hurtMarked = true;
                    FxHandler.playOnBody(level, "hermit_stagger", victim);
                }
            }
            if (stance == MartialArtsAbility.GRAPPLING && attacker.isShiftKeyDown()) {
                long ready = THROW_COOLDOWN.getOrDefault(victim.getUUID(), 0L);
                if (level.getGameTime() >= ready) {
                    THROW_COOLDOWN.put(victim.getUUID(), level.getGameTime() + 120);
                    Vec3 dir = attacker.getLookAngle().multiply(1, 0, 1).normalize();
                    victim.setDeltaMovement(dir.scale(1.25).add(0, 0.75, 0));
                    victim.hurtMarked = true;
                    FxHandler.playOnBody(level, "hermit_stagger", victim);
                    level.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.2f, 0.7f);
                }
            }
            if (insight >= MAX_INSIGHT && hits % 4 == 0) {
                amount *= 1.6f;
                FxHandler.playOnBody(level, "hermit_insight_crit", victim);
                level.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1f, 0.8f);
            }
            event.setAmount(amount);
            learn(attacker, victim);
        }

        if (scholar(victim) && source.getEntity() instanceof LivingEntity attacker && melee(source, attacker)) {
            HermitComponent data = HermitUtil.data(victim);
            int insight = data.insight(key(attacker));
            learn(victim, attacker);
            ServerLevel level = (ServerLevel) victim.level();
            float dodge = insight >= MAX_INSIGHT ? 0.15f : insight >= 10 ? 0.10f : 0f;
            if (dodge > 0 && victim.getRandom().nextFloat() < dodge) {
                event.setCanceled(true);
                Vec3 away = victim.position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
                Vec3 side = new Vec3(-away.z, 0, away.x).scale(victim.getRandom().nextBoolean() ? 0.5 : -0.5);
                victim.setDeltaMovement(side.add(away.scale(0.25)).add(0, 0.1, 0));
                victim.hurtMarked = true;
                FxHandler.playOnBody(level, "hermit_dodge", victim);
                level.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1f, 1.4f);
                return;
            }
            if (data.stance() == MartialArtsAbility.BLADE && victim.swinging && victim.getMainHandItem().getItem() instanceof SwordItem) {
                event.setAmount(event.getAmount() * 0.5f);
                Vec3 back = attacker.position().subtract(victim.position()).multiply(1, 0, 1).normalize().scale(0.7);
                attacker.setDeltaMovement(attacker.getDeltaMovement().add(back).add(0, 0.2, 0));
                attacker.hurtMarked = true;
                FxHandler.play(level, "hermit_parry", victim.getEyePosition().add(victim.getLookAngle().scale(0.6)).add(0, -0.3, 0), 1);
                level.playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1f, 1.4f);
            }
        }
    }
}
