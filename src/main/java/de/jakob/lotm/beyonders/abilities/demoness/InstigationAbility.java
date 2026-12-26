package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class InstigationAbility extends ToggleAbility {
    public static final String ID = "instigation_ability";
    private static final double HEARING = 30;
    private static final Map<UUID, Stack> STACKS = new ConcurrentHashMap<>();
    private static final DustParticleOptions DOUBT = new DustParticleOptions(new Vector3f(133 / 255f, 28 / 255f, 214 / 255f), 1.2f);

    private record Stack(int count, long changed) {}

    public InstigationAbility(String id) {
        super(id);
        clientTicks = false;
        tickRate = 20;
        canBeUsedByNPC = false;
        canBeCopied = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 8));
    }

    @Override
    public float getSpiritualityCost() {
        return 2;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        entity.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 60, 0, false, false, true));
        DemonessUtil.msg(entity, "ability.lotmcraft.instigation.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        entity.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 60, 0, false, false, true));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        entity.removeEffect(MobEffects.HERO_OF_THE_VILLAGE);
        DemonessUtil.msg(entity, "ability.lotmcraft.instigation.off");
    }

    public static int stacks(LivingEntity entity) {
        Stack stack = STACKS.get(entity.getUUID());
        if (stack == null) return 0;
        long now = entity.level().getGameTime();
        int decayed = (int) ((now - stack.changed) / (20 * 60));
        if (decayed <= 0) return stack.count;
        int left = stack.count - decayed;
        if (left <= 0) {
            STACKS.remove(entity.getUUID());
            return 0;
        }
        STACKS.put(entity.getUUID(), new Stack(left, stack.changed + decayed * 20L * 60));
        return left;
    }

    public static boolean consume(LivingEntity entity, int amount) {
        int current = stacks(entity);
        if (current < amount) return false;
        if (current == amount) STACKS.remove(entity.getUUID());
        else STACKS.put(entity.getUUID(), new Stack(current - amount, entity.level().getGameTime()));
        return true;
    }

    private static int cap(int sequence) {
        return 5 + (8 - Math.min(8, sequence)) * 2;
    }

    private static int gain(int sequence) {
        return sequence >= 8 ? 1 : sequence >= 4 ? 2 : 3;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        speaker.server.execute(() -> instigate(speaker));
    }

    private static void instigate(ServerPlayer speaker) {
        if (!(LOTMCraft.abilityHandler.getById(ID) instanceof InstigationAbility ability) || !ability.isActiveForEntity(speaker)) return;
        ServerLevel level = speaker.serverLevel();
        int sequence = AbilityUtil.getSeqWithArt(speaker, ability);
        int cap = cap(sequence);
        for (LivingEntity listener : level.getEntitiesOfClass(LivingEntity.class, speaker.getBoundingBox().inflate(HEARING),
                living -> living != speaker && living.isAlive() && !(living instanceof ArmorStand) && !living.isSpectator() && living.distanceTo(speaker) <= HEARING)) {
            double resisted = AbilityUtil.getSequenceResistanceFactor(sequence, BeyonderData.getSequence(listener));
            if (level.random.nextDouble() < resisted) continue;
            int current = stacks(listener);
            if (current >= cap) continue;
            int bonus = sequence <= 6 ? CharmStacks.stacks(listener) / 2 : 0;
            STACKS.put(listener.getUUID(), new Stack(Math.min(cap + bonus, current + gain(sequence) + bonus), level.getGameTime()));
            level.sendParticles(speaker, DOUBT, true, listener.getX(), listener.getEyeY() + 0.5, listener.getZ(), 4, 0.2, 0.1, 0.2, 0);
        }
    }

    public static void addAttackGoalIfAbsent(Mob mob) {
        AttributeInstance attackAttribute = mob.getAttribute(Attributes.ATTACK_DAMAGE);

        if (attackAttribute == null) {
            return;
        }

        if (attackAttribute.getBaseValue() < 5) attackAttribute.setBaseValue(5);

        boolean hasAttackGoal = mob.goalSelector.getAvailableGoals().stream()
                .map(WrappedGoal::getGoal)
                .anyMatch(goal -> goal instanceof MeleeAttackGoal);

        boolean hasTargetGoal = mob.targetSelector.getAvailableGoals().stream()
                .map(WrappedGoal::getGoal)
                .anyMatch(goal -> goal instanceof NearestAttackableTargetGoal);

        if (!hasAttackGoal && mob instanceof PathfinderMob pathfinderMob) {
            mob.goalSelector.addGoal(4, new MeleeAttackGoal(pathfinderMob, 1.2D, true));
        }

        if (!hasTargetGoal) {
            mob.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(mob, LivingEntity.class, true));
        }
    }
}
