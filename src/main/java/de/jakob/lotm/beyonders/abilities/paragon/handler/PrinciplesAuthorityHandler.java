package de.jakob.lotm.beyonders.abilities.paragon.handler;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos;
import de.jakob.lotm.util.mixin.AbstractFurnaceAccessor;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.paragon.InformationTransformationAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.StoneGolemEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class PrinciplesAuthorityHandler {
    public enum Principle {
        NEGATE_GRAVITY,
        INCREASE_GRAVITY,
        THIRD_LAW,
        ELECTROMAGNETIC,
        ENHANCE_REALITY,
        MANIPULATE_COMBUSTION
    }

    private record Field(Principle principle, UUID caster, ResourceKey<Level> dimension, Vec3 center, double radius, int casterSequence, long expires) {
        boolean contains(Entity entity) {
            return entity.level().dimension().equals(dimension) && entity.position().distanceToSqr(center) <= radius * radius;
        }
    }

    private static final double RADIUS = 20;
    private static final long DURATION = 20L * 20;
    private static final long COMBUSTION_DURATION = 20L * 60 * 5;
    private static final int COMBUSTION_BURN = 200;
    private static final float FALL_BASE_DAMAGE = 6f;
    private static final float FALL_DAMAGE_PER_BLOCK = 4f;
    private static final double HEAVY_PULL = 0.15;
    private static final float COHERENCY_DAMAGE = 12f;
    private static final float EQUAL_LIGHTNING_MULTIPLIER = 0.5f;
    private static final float POWER_MULTIPLIER = 0.5f;
    private static final float ORDINARY_MULTIPLIER = 2f;

    private static final List<Field> FIELDS = new ArrayList<>();
    private static final Map<UUID, Vec3> FROZEN = new HashMap<>();
    private static final Set<Entity> WEIGHTLESS = new HashSet<>();
    private static final Set<Mob> SILENCED = new HashSet<>();
    private static boolean reflecting = false;

    private PrinciplesAuthorityHandler() {
    }

    public static void create(ServerLevel level, LivingEntity caster, Principle principle) {
        int sequence = BeyonderData.isBeyonder(caster) ? BeyonderData.getSequence(caster, false, true) : 9;
        FIELDS.removeIf(field -> field.caster().equals(caster.getUUID()) && field.principle() == principle);
        long duration = principle == Principle.MANIPULATE_COMBUSTION ? COMBUSTION_DURATION : DURATION;
        FIELDS.add(new Field(principle, caster.getUUID(), level.dimension(), caster.position(), RADIUS, sequence, level.getGameTime() + duration));
    }

    private static Field find(Entity entity, Principle principle) {
        if (FIELDS.isEmpty()) return null;
        for (Field field : FIELDS) {
            if (field.principle() == principle && field.contains(entity)) return field;
        }
        return null;
    }

    private static Field fieldOf(Entity caster, Principle principle) {
        for (Field field : FIELDS) {
            if (field.principle() == principle && field.caster().equals(caster.getUUID())) return field;
        }
        return null;
    }

    private static boolean casterOf(Entity entity, Principle principle) {
        for (Field field : FIELDS) {
            if (field.principle() == principle && field.caster().equals(entity.getUUID())) return true;
        }
        return false;
    }

    public static boolean disruptsModifications(LivingEntity entity) {
        return find(entity, Principle.ELECTROMAGNETIC) != null;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        FIELDS.removeIf(field -> field.expires() < now);
        Set<Entity> weightless = new HashSet<>();
        Set<Mob> silenced = new HashSet<>();
        Set<UUID> frozen = new HashSet<>();
        for (Field field : FIELDS) {
            if (!field.dimension().equals(level.dimension())) continue;
            AABB box = AABB.ofSize(field.center(), field.radius() * 2, field.radius() * 2, field.radius() * 2);
            List<Entity> entities = level.getEntities((Entity) null, box, field::contains);
            switch (field.principle()) {
                case NEGATE_GRAVITY -> {
                    for (Entity entity : entities) {
                        if (entity.onGround() && !WEIGHTLESS.contains(entity) && !FROZEN.containsKey(entity.getUUID())) continue;
                        if (entity instanceof ServerPlayer player) {
                            if (player.isCreative() || player.isSpectator()) continue;
                            Vec3 hold = FROZEN.getOrDefault(player.getUUID(), player.position());
                            frozen.add(player.getUUID());
                            FROZEN.put(player.getUUID(), hold);
                            player.getAbilities().flying = false;
                            player.onUpdateAbilities();
                            player.connection.teleport(hold.x, hold.y, hold.z, player.getYRot(), player.getXRot());
                            player.resetFallDistance();
                        }
                        else {
                            entity.setNoGravity(true);
                            entity.setDeltaMovement(Vec3.ZERO);
                            entity.resetFallDistance();
                            weightless.add(entity);
                        }
                    }
                }
                case INCREASE_GRAVITY -> {
                    for (Entity entity : entities) {
                        if (entity.onGround() || entity instanceof Player) continue;
                        entity.setDeltaMovement(entity.getDeltaMovement().add(0, -HEAVY_PULL, 0));
                    }
                }
                case MANIPULATE_COMBUSTION -> {
                    if (now % 10 == 0) feedFurnaces(level, field);
                }
                case ELECTROMAGNETIC -> {
                    for (Entity entity : entities) {
                        if (entity instanceof Mob mob && (mob instanceof AbstractGolem || mob instanceof StoneGolemEntity)) {
                            mob.setNoAi(true);
                            silenced.add(mob);
                        }
                        if (now % 20 == 0 && entity instanceof LivingEntity living && unstableForm(living)) {
                            LivingEntity caster = casterEntity(level, field);
                            living.hurt(ModDamageTypes.source(level, ModDamageTypes.INFORMATION_DESTRUCTION, caster), COHERENCY_DAMAGE);
                            InformationTransformationAbility.disrupt(living);
                        }
                    }
                }
                default -> {
                }
            }
        }
        for (Entity entity : WEIGHTLESS) {
            if (!weightless.contains(entity) && entity.level() == level) entity.setNoGravity(false);
        }
        WEIGHTLESS.removeIf(entity -> entity.level() == level && !weightless.contains(entity));
        WEIGHTLESS.addAll(weightless);
        for (Mob mob : SILENCED) {
            if (!silenced.contains(mob) && mob.level() == level) mob.setNoAi(false);
        }
        SILENCED.removeIf(mob -> mob.level() == level && !silenced.contains(mob));
        SILENCED.addAll(silenced);
        FROZEN.keySet().removeIf(id -> level.getPlayerByUUID(id) != null && !frozen.contains(id));
    }

    private static void feedFurnaces(ServerLevel level, Field field) {
        int minX = SectionPos.blockToSectionCoord(field.center().x - field.radius());
        int maxX = SectionPos.blockToSectionCoord(field.center().x + field.radius());
        int minZ = SectionPos.blockToSectionCoord(field.center().z - field.radius());
        int maxZ = SectionPos.blockToSectionCoord(field.center().z + field.radius());
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                for (BlockEntity blockEntity : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) continue;
                    BlockPos pos = furnace.getBlockPos();
                    if (pos.getCenter().distanceToSqr(field.center()) > field.radius() * field.radius()) continue;
                    if (furnace.getItem(0).isEmpty()) continue;
                    AbstractFurnaceAccessor accessor = (AbstractFurnaceAccessor) furnace;
                    if (accessor.getLitTime() > COMBUSTION_BURN / 2) continue;
                    accessor.setLitTime(COMBUSTION_BURN);
                    accessor.setLitDuration(COMBUSTION_BURN);
                    BlockState state = level.getBlockState(pos);
                    if (state.hasProperty(AbstractFurnaceBlock.LIT) && !state.getValue(AbstractFurnaceBlock.LIT)) {
                        level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, true), 3);
                    }
                    furnace.setChanged();
                    level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 3, 0.2, 0.05, 0.2, 0.01);
                }
            }
        }
    }

    private static LivingEntity casterEntity(ServerLevel level, Field field) {
        return level.getEntity(field.caster()) instanceof LivingEntity living ? living : null;
    }

    private static boolean unstableForm(LivingEntity entity) {
        if (InformationTransformationAbility.isActive(entity)) return true;
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (!transformation.isTransformed()) return false;
        int index = transformation.getTransformationIndex();
        return index == TransformationComponent.TransformationType.ENERGY.getIndex() || index == TransformationComponent.TransformationType.FLAME_TRANSFORMATION.getIndex();
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || event.getDistance() < 1) return;
        Field field = find(entity, Principle.INCREASE_GRAVITY);
        if (field == null || BodyModifications.has(entity, "bone_density")) return;
        float damage = FALL_BASE_DAMAGE + FALL_DAMAGE_PER_BLOCK * event.getDistance();
        entity.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, casterEntity(level, field)), damage);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (FIELDS.isEmpty()) return;
        LivingEntity victim = event.getEntity();
        if (reflecting) {
            if (casterOf(victim, Principle.THIRD_LAW)) event.setCanceled(true);
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) return;
        DamageSource source = event.getSource();
        Entity attackerEntity = source.getEntity();
        LivingEntity attacker = attackerEntity instanceof LivingEntity living ? living : null;

        boolean protectedCaster = casterOf(victim, Principle.THIRD_LAW);
        Field third = find(victim, Principle.THIRD_LAW);
        if (third == null && protectedCaster) third = fieldOf(victim, Principle.THIRD_LAW);
        if (third != null && attacker != null && attacker != victim) {
            event.setCanceled(true);
            float amount = event.getAmount();
            reflecting = true;
            try {
                attacker.hurt(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, casterEntity(level, third)), amount);
            } finally {
                reflecting = false;
            }
            return;
        }
        if (protectedCaster) {
            event.setCanceled(true);
            return;
        }

        Field electromagnetic = find(victim, Principle.ELECTROMAGNETIC);
        if (electromagnetic != null && attacker != null && BeyonderData.isBeyonder(attacker)
                && (source.is(DamageTypeTags.IS_LIGHTNING) || source.is(ModDamageTypes.LIGHTNING))) {
            int attackerSequence = BeyonderData.getSequence(attacker);
            if (attackerSequence > electromagnetic.casterSequence() && "tyrant".equals(BeyonderData.getPathway(attacker))) {
                event.setCanceled(true);
                return;
            }
            if (attackerSequence == electromagnetic.casterSequence()) event.setAmount(event.getAmount() * EQUAL_LIGHTNING_MULTIPLIER);
        }

        if (find(victim, Principle.ENHANCE_REALITY) != null || (attacker != null && find(attacker, Principle.ENHANCE_REALITY) != null)) {
            boolean beyonderPower = source.typeHolder().unwrapKey().map(key -> key.location().getNamespace().equals(LOTMCraft.MOD_ID)).orElse(false);
            if (beyonderPower) event.setAmount(event.getAmount() * POWER_MULTIPLIER);
            else if (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) {
                event.setAmount(event.getAmount() * ORDINARY_MULTIPLIER);
            }
        }
    }
}
