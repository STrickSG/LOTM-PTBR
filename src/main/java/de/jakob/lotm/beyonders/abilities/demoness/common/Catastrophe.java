package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.TimeHandler;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.CycleOfFateAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.MeteorEntity;
import de.jakob.lotm.entity.custom.ability_entities.TimeChangeEntity;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.entity.custom.ability_entities.VolcanoEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.TsunamiEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class Catastrophe {

    private static final int MARK_MEMORY = 20 * 90;
    private static final int APOCALYPSE_MEMORY = 20 * 40;
    private static final int LOST_CONTROL_MEMORY = 20 * 60;

    private static final Set<String> TIME_ABILITIES = Set.of("time_manipulation_ability", "space_time_labyrinth_ability",
            "space_time_storm_ability", "loophole_creation_ability", "cycle_of_fate_ability", "stillness_and_stagnation_ability");
    private static final List<String> FATE_WORDS = List.of("fate", "luck", "misfortune", "prophecy", "probability", "divination", "calamity", "premonition");

    private static final class Marks {
        int count;
        long lastCatastrophe;
        long apocalypse;
    }

    private static final Map<UUID, Marks> MARKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DESTABILIZED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LOST_CONTROL = new ConcurrentHashMap<>();

    private Catastrophe() {
    }

    public static void mark(LivingEntity target) {
        Marks marks = MARKS.computeIfAbsent(target.getUUID(), k -> new Marks());
        long now = target.level().getGameTime();
        if (now - marks.lastCatastrophe > MARK_MEMORY) marks.count = 0;
        marks.count++;
        marks.lastCatastrophe = now;
    }

    public static void markAll(ServerLevel level, @Nullable LivingEntity caster, Vec3 center, double radius) {
        for (LivingEntity target : AbilityUtil.getNearbyEntities(caster, level, center, radius)) mark(target);
    }

    public static int marks(LivingEntity target) {
        Marks marks = MARKS.get(target.getUUID());
        if (marks == null || target.level().getGameTime() - marks.lastCatastrophe > MARK_MEMORY) return 0;
        return marks.count;
    }

    public static int strikeApocalypse(LivingEntity target) {
        int count = marks(target);
        Marks marks = MARKS.computeIfAbsent(target.getUUID(), k -> new Marks());
        marks.apocalypse = target.level().getGameTime();
        marks.count = 0;
        return count;
    }

    public static boolean readyToUnravel(LivingEntity target) {
        Marks marks = MARKS.get(target.getUUID());
        if (marks == null) return false;
        long now = target.level().getGameTime();
        boolean apocalypse = marks.apocalypse > 0 && now - marks.apocalypse <= APOCALYPSE_MEMORY;
        boolean catastrophe = marks.lastCatastrophe > 0 && now - marks.lastCatastrophe <= MARK_MEMORY;
        return apocalypse || catastrophe;
    }

    public static void consumeUnravel(LivingEntity target) {
        MARKS.remove(target.getUUID());
    }

    public static void destabilize(LivingEntity target, int ticks) {
        DESTABILIZED.merge(target.getUUID(), target.level().getGameTime() + ticks, Math::max);
    }

    public static boolean isDestabilized(LivingEntity target) {
        Long until = DESTABILIZED.get(target.getUUID());
        return until != null && until > target.level().getGameTime();
    }

    public static boolean recentlyLostControl(LivingEntity target) {
        if (target.hasEffect(ModEffects.LOOSING_CONTROL)) return true;
        Long at = LOST_CONTROL.get(target.getUUID());
        return at != null && target.level().getGameTime() - at <= LOST_CONTROL_MEMORY;
    }

    public static void deepenLosingControl(@Nullable LivingEntity source, LivingEntity target, float strength) {
        if (!(target.level() instanceof ServerLevel level)) return;
        MobEffectInstance current = target.getEffect(ModEffects.LOOSING_CONTROL);
        int amplifier = current == null ? 0 : Math.min(4, current.getAmplifier() + 1);
        int duration = (int) ((current == null ? 100 : current.getDuration() + 80) * Math.max(1f, strength));
        target.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, duration, amplifier, false, true, true));
        SanityComponent sanity = target.getData(ModAttachments.SANITY_COMPONENT);
        sanity.decreaseSanityAndSync(0.08f * strength, target);
        target.hurt(ModDamageTypes.source(level, ModDamageTypes.LOOSING_CONTROL, source), 3f * strength);
    }

    public static boolean isFateAbility(Ability ability) {
        if (ability.getRequirements().containsKey("wheel_of_fortune")) return true;
        String id = ability.getId();
        for (String word : FATE_WORDS) if (id.contains(word)) return true;
        return false;
    }

    public static boolean isTimeAbility(Ability ability) {
        return TIME_ABILITIES.contains(ability.getId());
    }

    public static void disruptFate(LivingEntity source, LivingEntity target, int ticks) {
        for (Ability ability : LOTMCraft.abilityHandler.getAllAbilitiesForEntity(target)) {
            if (isFateAbility(ability)) AbilityUtil.sealSpecificTargetAbility(source, target, ability.getId(), "demoness_fate_disruption", ticks);
        }
    }

    public static void sealTime(LivingEntity source, LivingEntity target, int ticks) {
        for (Ability ability : LOTMCraft.abilityHandler.getAllAbilitiesForEntity(target)) {
            if (isTimeAbility(ability)) AbilityUtil.sealSpecificTargetAbility(source, target, ability.getId(), "demoness_stillness", ticks);
        }
    }

    public static int endDurations(ServerLevel level, LivingEntity caster, Vec3 center, double radius) {
        int ended = 0;
        AABB box = AABB.ofSize(center, radius * 2, radius * 2, radius * 2);
        for (Entity entity : level.getEntities((Entity) null, box, e -> e.position().distanceTo(center) <= radius)) {
            if (entity == caster) continue;
            boolean calamity = entity instanceof TornadoEntity || entity instanceof VolcanoEntity || entity instanceof TsunamiEntity
                    || entity instanceof MeteorEntity;
            boolean voidSummon = entity.getPersistentData().getBoolean("VoidSummoned")
                    && !(entity.getPersistentData().hasUUID("VoidSummonOwner") && entity.getPersistentData().getUUID("VoidSummonOwner").equals(caster.getUUID()));
            if (calamity || voidSummon) {
                entity.discard();
                ended++;
                continue;
            }
            if (entity instanceof LivingEntity living && !AllyUtil.areAllies(caster, living)) {
                if (!ToggleAbility.getActiveAbilitiesForEntity(living).isEmpty()) {
                    ToggleAbility.cleanUp(level, living);
                    ended++;
                }
                if (living instanceof ServerPlayer player) ended += CycleOfFateAbility.endLoops(player);
            }
        }
        return ended;
    }

    public static int dispelTime(ServerLevel level, LivingEntity caster, Vec3 center, double radius) {
        int dispelled = TimeHandler.dispelNear(level, center, radius, caster.getUUID());
        List<TimeChangeEntity> fields = new ArrayList<>(level.getEntitiesOfClass(TimeChangeEntity.class, AABB.ofSize(center, radius * 2, radius * 2, radius * 2)));
        for (TimeChangeEntity field : fields) {
            if (field.getCasterEntity() == caster) continue;
            field.discard();
            dispelled++;
        }
        return dispelled;
    }

    private static float catastropheDamage(int sequence) {
        return switch (sequence) {
            case 2 -> 16f;
            case 1 -> 24f;
            case 0 -> 36f;
            default -> 10f;
        };
    }

    public static void unleash(ServerLevel level, LivingEntity victim, @Nullable LivingEntity curser, int sequence, boolean griefing) {
        boolean sensitive = DemonessUtil.isFateSensitive(victim);
        if (sensitive && level.random.nextBoolean()) {
            DemonessUtil.msg(victim, "ability.lotmcraft.curse_of_destiny.sidestepped");
            level.playSound(null, victim.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.6f);
            return;
        }
        float damage = catastropheDamage(sequence) * (sensitive ? 0.5f : 1f);
        Vec3 at = victim.position();
        mark(victim);
        switch (level.random.nextInt(4)) {
            case 0 -> de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake.quake(level, at, griefing, 14, damage * 0.35f, curser, false, 20 * 7, false);
            case 1 -> new de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado().spawnCalamity(level, at, damage * 0.4f, griefing, curser);
            case 2 -> new de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor().spawnCalamity(level, at, damage, griefing, curser);
            default -> {
                for (int i = 0; i < 3; i++) {
                    net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt == null) continue;
                    bolt.moveTo(at.add((level.random.nextDouble() - 0.5) * 4, 0, (level.random.nextDouble() - 0.5) * 4));
                    bolt.setVisualOnly(!griefing);
                    level.addFreshEntity(bolt);
                }
                victim.hurt(ModDamageTypes.source(level, ModDamageTypes.CHAOS, curser), damage * 0.6f);
            }
        }
        DemonessUtil.msg(victim, "ability.lotmcraft.curse_of_destiny.befallen");
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEffectInstance().getEffect().is(ModEffects.LOOSING_CONTROL)) {
            LOST_CONTROL.put(event.getEntity().getUUID(), event.getEntity().level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 600 != 0) return;
        long now = event.getServer().overworld().getGameTime();
        MARKS.values().removeIf(m -> now - Math.max(m.lastCatastrophe, m.apocalypse) > MARK_MEMORY);
        DESTABILIZED.values().removeIf(until -> until < now);
        LOST_CONTROL.values().removeIf(at -> now - at > LOST_CONTROL_MEMORY);
    }
}
