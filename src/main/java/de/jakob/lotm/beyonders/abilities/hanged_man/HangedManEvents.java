package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import de.jakob.lotm.beyonders.abilities.hanged_man.passives.FleshBloodImmortalityAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.passives.ShadowSubstituteAbility;
import de.jakob.lotm.item.custom.ConjuredWeaponItem;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.rituals.RitualResultRegistry;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.DepravedShadowEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshServantEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.RisenShadowEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowChrysalisEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowHoundEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowRavenEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowStalkerEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class HangedManEvents {

    private static final Set<UUID> FLURRY = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> IN_FORM = ConcurrentHashMap.newKeySet();
    private static final Map<Object, Float> MEAT = Map.of(
            Items.BEEF, 6f, Items.PORKCHOP, 6f, Items.MUTTON, 5f, Items.CHICKEN, 4f, Items.RABBIT, 4f,
            Items.COD, 3f, Items.SALMON, 3f, Items.ROTTEN_FLESH, 3f);

    private HangedManEvents() {
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SHADOW_HOUND.get(), ShadowHoundEntity.createAttributes().build());
        event.put(ModEntities.MOTHER_GOLEM.get(), de.jakob.lotm.entity.custom.mother.MotherGolemEntity.createAttributes().build());
        event.put(ModEntities.MOTHER_BROOD.get(), de.jakob.lotm.entity.custom.mother.MotherBroodEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_RAVEN.get(), ShadowRavenEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_STALKER.get(), ShadowStalkerEntity.createAttributes().build());
        event.put(ModEntities.FLESH_SERVANT.get(), FleshServantEntity.createAttributes().build());
        event.put(ModEntities.DEPRAVED_SHADOW.get(), DepravedShadowEntity.createAttributes().build());
        event.put(ModEntities.RISEN_SHADOW.get(), RisenShadowEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> RitualResultRegistry.register("hanged_man_rite", new HangedManRiteResult()));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FleshBloodFusionAbility.tickHost(player);
            GrazingHandler.tick(player);
            tickMythicalForm(player);
        }
    }

    private static void tickMythicalForm(ServerPlayer player) {
        if (player.tickCount % 20 != 0) return;
        TransformationComponent transformation = player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        boolean inForm = transformation.isTransformed()
                && transformation.getTransformationIndex() == TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex()
                && HangedManUtil.PATHWAY.equals(BeyonderData.getPathway(player)) && BeyonderData.getSequence(player) >= 3;
        boolean wasInForm = IN_FORM.contains(player.getUUID());
        if (inForm) {
            IN_FORM.add(player.getUUID());
            player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.012f, player);
        } else if (wasInForm) {
            IN_FORM.remove(player.getUUID());
            if (player.getRandom().nextFloat() < 0.35f) {
                player.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 20 * 15, 0));
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.hanged_man.form_backlash").withColor(0xC8243A));
            }
        }
    }

    private static boolean isFused(Entity entity) {
        return entity instanceof Player player && HangedManUtil.data(player).getForm() != HangedManComponent.FORM_NORMAL;
    }

    private static boolean rugExposed(LivingEntity target, Entity attacker, DamageSource source) {
        if (!(target instanceof Player player) || HangedManUtil.data(player).getForm() != HangedManComponent.FORM_RUG) return false;
        if (source.is(ModDamageTypes.PURIFICATION) || source.is(ModDamageTypes.HOLY) || source.is(ModDamageTypes.LIGHT)) return true;
        return attacker instanceof LivingEntity living && living != target && BeyonderData.isBeyonder(living)
                && BeyonderData.getSequence(living) <= BeyonderData.getSequence(target) - 2;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();
        boolean bypass = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);

        if (!bypass && ((isFused(target) && !rugExposed(target, attacker, source)) || ShadowChrysalisEntity.isHeld(target) || ProfaneWords.isImprisoned(target))) {
            event.setCanceled(true);
            return;
        }
        if (!bypass && target.level() instanceof ServerLevel targetLevel
                && (BlackArmorAbility.fracture(targetLevel, target, event.getAmount()) || (!SubstitutionHelper.bypassed(target) && ShadowSubstituteAbility.substitute(targetLevel, target, event.getAmount())))) {
            event.setCanceled(true);
            return;
        }
        boolean rugDigest = attacker instanceof Player rugPlayer && HangedManUtil.data(rugPlayer).getForm() == HangedManComponent.FORM_RUG
                && source.is(ModDamageTypes.CORROSION);
        if (attacker != null && attacker != target && !rugDigest && (isFused(attacker) || ShadowChrysalisEntity.isHeld(attacker) || ProfaneWords.isImprisoned(attacker))) {
            event.setCanceled(true);
            return;
        }

        boolean melee = attacker instanceof LivingEntity && source.getDirectEntity() == attacker;
        if (melee && attacker instanceof LivingEntity living && isCull(living) && target.level() instanceof ServerLevel cullLevel) {
            HangedManComponent prey = HangedManUtil.data(target);
            long now = cullLevel.getGameTime();
            float depravity = prey.getDepravity(now);
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * 0.5f);
            float amount = event.getAmount() * (1f + depravity / 100f);
            if (HangedManUtil.seq(living) <= 3) amount *= 1.25f;
            event.setAmount(amount);
            if (depravity >= 50f && now - prey.getLastCullHit() > 100) {
                target.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                target.removeEffect(MobEffects.ABSORPTION);
            }
            prey.setLastCullHit(now);
        }
        if (melee && attacker instanceof LivingEntity living && !living.level().isClientSide && ShadowLurkingAbility.isLurking(living)) {
            event.setAmount(event.getAmount() * 1.5f);
            HangedManUtil.chill(target, 60, 2);
            ShadowLurkingAbility.forceStop((ServerLevel) living.level(), living);
        }

        if (attacker instanceof LivingEntity presbyter && HangedManUtil.isHangedMan(presbyter, 2)
                && (source.is(ModDamageTypes.DARKNESS) || source.is(ModDamageTypes.CORROSION) || source.is(ModDamageTypes.CURSE) || source.is(ModDamageTypes.DEGENERATION))) {
            event.setAmount(event.getAmount() * 1.25f);
        }
        if (HangedManUtil.isHangedMan(target, 1)) {
            if (source.is(ModDamageTypes.DARKNESS) || source.is(ModDamageTypes.FORSAKEN_DARKNESS)) {
                event.setCanceled(true);
                return;
            }
            if (source.is(ModDamageTypes.PURIFICATION) || source.is(ModDamageTypes.HOLY) || source.is(ModDamageTypes.LIGHT)) {
                event.setAmount(event.getAmount() * 0.5f);
            }
        }
        if (!HangedManUtil.isHangedMan(target, 6)) return;
        float amount = event.getAmount();
        if (source.getDirectEntity() instanceof Projectile) {
            amount *= 0.6f;
        } else if (source.is(DamageTypeTags.IS_FALL)) {
            amount *= 0.5f;
        } else if (melee) {
            amount *= 0.85f;
        }
        if (FleshCloakAbility.isCloaked(target)) {
            boolean physical = melee || source.getDirectEntity() instanceof Projectile;
            amount *= physical ? 0.85f : 0.75f;
        }
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker) return;
        if (!(attacker.level() instanceof ServerLevel level) || FLURRY.contains(attacker.getUUID())) return;
        if (!ExtraLimbsAbility.hasLimbs(attacker) || event.getNewDamage() <= 0) return;
        LivingEntity target = event.getEntity();
        float damage = event.getNewDamage() * 0.4f;
        ServerScheduler.scheduleDelayed(4, () -> {
            if (!target.isAlive() || !attacker.isAlive() || attacker.distanceToSqr(target) > 25) return;
            FLURRY.add(attacker.getUUID());
            target.invulnerableTime = 0;
            target.hurt(attacker instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(attacker), damage);
            FLURRY.remove(attacker.getUUID());
            FxHandler.play(level, "flesh_bullet_impact", target.position().add(0, target.getBbHeight() * 0.6, 0), 1);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 0.7f);
        }, level);
    }

    private static boolean isCull(LivingEntity entity) {
        return entity.getMainHandItem().getItem() instanceof ConjuredWeaponItem weapon && weapon.kind() == ConjuredWeaponItem.Kind.CULL;
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        if (event.getEntity() != null) HangedManCurses.onAbilityUsed(event.getEntity());
    }

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getDamageSource().getEntity() instanceof LivingEntity attacker && isCull(attacker)) {
            event.setBlocked(false);
            if (event.getEntity() instanceof Player player && player.isBlocking()) player.disableShield();
        }
    }

    private static long deathSaveCooldown(int sequence) {
        return sequence <= 4 ? 20 * 240 : 20 * 300;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeathSave(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !HangedManUtil.isHangedMan(entity, 6)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (TrinityAbility.sever(level, entity)) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().is(ModDamageTypes.SOUL)) return;
        if (tryFleshSave(level, entity)) {
            event.setCanceled(true);
            return;
        }
        if (FleshBloodImmortalityAbility.tryRebuild(level, entity, event.getSource())) {
            event.setCanceled(true);
        }
    }

    private static boolean tryFleshSave(ServerLevel level, LivingEntity entity) {
        HangedManComponent data = HangedManUtil.data(entity);
        long now = level.getGameTime();
        if (now - data.getLastDeathSave() < deathSaveCooldown(HangedManUtil.seq(entity)) || data.getFleshReserve() < 30 * HangedManUtil.costMultiplier(HangedManUtil.seq(entity))) return false;
        data.consumeFleshReserve(30 * HangedManUtil.costMultiplier(HangedManUtil.seq(entity)));
        data.setLastDeathSave(now);
        data.sync(entity);
        entity.setHealth(Math.max(1f, entity.getMaxHealth() * 0.3f));
        entity.removeAllEffects();
        FxHandler.play(level, "flesh_revive", entity.position(), FxHandler.bodyScale(entity));
        level.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.5f, 0.3f);
        level.playSound(null, entity.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.4f, 0.5f);
        return true;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        HangedManCurses.end(victim.getUUID());
        if (GrazingHandler.isReleasedBody(victim)) GrazingHandler.onReleasedDied(level, victim);
        if (event.getSource().getEntity() instanceof LivingEntity killer) GrazingHandler.recordKill(victim, killer);
        float gain = Math.min(15f, Math.max(3f, victim.getMaxHealth() * 0.3f));
        for (Player player : level.getEntitiesOfClass(Player.class, victim.getBoundingBox().inflate(8))) {
            if (player == victim || !HangedManUtil.isHangedMan(player, 6)) continue;
            HangedManUtil.addReserve(player, gain);
            HangedManUtil.playLine(level, "blood_bolt_puff", victim.position().add(0, victim.getBbHeight() * 0.5, 0),
                    player.position().add(0, 1, 0), (int) Math.max(3, victim.distanceTo(player) * 1.5), 1);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (DevouringAbility.consumeDevoured(entity) || GrazingHandler.isReleasedBody(entity) || entity.getPersistentData().contains(ProfaneWords.EXPIRES_TAG)) {
            event.setCanceled(true);
            GrazingHandler.consumeSwallowed(entity);
            return;
        }
        if (GrazingHandler.consumeSwallowed(entity)) {
            event.getDrops().removeIf(drop -> drop.getItem().getItem() instanceof BeyonderCharacteristicItem);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide || entity.tickCount % 40 != 0) return;
        if (GrazingHandler.isReleasedBody(entity) && !GrazingHandler.isTracked(entity)) entity.discard();
        if (entity.getPersistentData().contains(ProfaneWords.EXPIRES_TAG) && entity.level().getGameTime() > entity.getPersistentData().getLong(ProfaneWords.EXPIRES_TAG)) {
            if (entity.level() instanceof ServerLevel level) FxHandler.play(level, "shadow_lurk_enter", entity.position(), 1);
            entity.discard();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GrazingHandler.recallAll(player);
            GrazingHandler.forget(player);
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !HangedManUtil.isHangedMan(entity, 6)) return;
        ItemStack item = event.getItem();
        Float gain = MEAT.get(item.getItem());
        if (gain != null) HangedManUtil.addReserve(entity, gain);
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && HangedManCurses.isHealBlocked(entity, entity.level().getGameTime())) {
            event.setCanceled(true);
        }
    }
}
