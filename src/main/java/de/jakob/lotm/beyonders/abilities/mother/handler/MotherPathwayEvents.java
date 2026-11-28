package de.jakob.lotm.beyonders.abilities.mother.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.mother.passives.MutationPassiveAbility;
import de.jakob.lotm.beyonders.abilities.mother.passives.PoisonousBodyAbility;
import de.jakob.lotm.beyonders.abilities.mother.AnimalTransformationAbility;
import de.jakob.lotm.beyonders.abilities.mother.DeathAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.mother.EvilSpiritTransformationAbility;
import de.jakob.lotm.beyonders.abilities.mother.LifeAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.mother.TrialToggleAbility;
import de.jakob.lotm.beyonders.abilities.mother.MotherUtil;
import de.jakob.lotm.beyonders.abilities.mother.earth.EarthTravel;
import de.jakob.lotm.beyonders.abilities.mother.trial.DeathTrial;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MotherPathwayEvents {
    private static final String POISONOUS = "lotm_poisonous_meat";

    private MotherPathwayEvents() {
    }

    private static boolean isBlow(DamageSource source, LivingEntity attacker) {
        return source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || (source.getDirectEntity() instanceof Projectile projectile && projectile.getOwner() == attacker);
    }

    /**
     * Mob melee and shots land here. Player melee is handled in {@link #onMeleeSwing}: Beyonder fists add their own
     * impact hit before the vanilla one (DamageResistanceHandler), so the vanilla player_attack often never lands.
     */
    @SubscribeEvent
    public static void onDamageDealt(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (attacker == target || !isBlow(event.getSource(), attacker)) return;

        if (attacker.hasEffect(ModEffects.VENOMOUS))
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), attacker);

        boolean melee = event.getSource().getDirectEntity() == attacker;
        if (melee && !(attacker instanceof Player) && PoisonousBodyAbility.has(target)) PoisonousBodyAbility.poison(target, attacker);
        if (attacker instanceof Player && melee) return;
        if (melee && PoisonousBodyAbility.has(attacker)) PoisonousBodyAbility.poison(attacker, target);
        if (MutationPassiveAbility.has(attacker)) MutationPassiveAbility.mutate(level, attacker, target);
        castTrial(level, attacker, target);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMeleeSwing(AttackEntityEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level) || !(event.getTarget() instanceof LivingEntity target)) return;
        if (target == event.getEntity() || !target.isAlive() || target.isInvulnerable()) return;
        Player player = event.getEntity();
        if (PoisonousBodyAbility.has(player)) PoisonousBodyAbility.poison(player, target);
        if (PoisonousBodyAbility.has(target)) PoisonousBodyAbility.poison(target, player);
        if (MutationPassiveAbility.has(player)) MutationPassiveAbility.mutate(level, player, target);
        castTrial(level, player, target);
    }

    private static void castTrial(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        if (!target.isAlive()) return;
        Ability authority = LOTMCraft.abilityHandler.getById(DeathAuthorityAbility.ID);
        if (authority instanceof ToggleAbility toggle && toggle.isActiveForEntity(attacker)) {
            DeathTrial.start(level, attacker, target, DeathTrial.Kind.AUTHORITY, AbilityUtil.getSeqWithArt(attacker, authority));
            return;
        }
        DeathTrial.Kind kind = TrialToggleAbility.activeTrial(attacker);
        Ability deprivation = LOTMCraft.abilityHandler.getById("life_deprivation_ability");
        if (kind != null && deprivation != null) DeathTrial.start(level, attacker, target, kind, AbilityUtil.getSeqWithArt(attacker, deprivation));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        Entity source = event.getSource().getEntity();

        if (source instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.EVIL_SPIRIT)
                && attacker.getPersistentData().hasUUID(EvilSpiritTransformationAbility.MASTER)
                && attacker.getPersistentData().getUUID(EvilSpiritTransformationAbility.MASTER).equals(target.getUUID())) {
            event.setCanceled(true);
            return;
        }

        if (source instanceof Player bear && event.getSource().is(DamageTypes.PLAYER_ATTACK) && AnimalTransformationAbility.hasClaws(bear)) {
            float strength = Math.max(0.2f, bear.getAttackStrengthScale(0.5f));
            event.setAmount(AnimalTransformationAbility.clawDamage(bear) * strength);
        }
        if (AnimalTransformationAbility.hasClaws(target) && !event.getSource().is(DamageTypeTags.BYPASSES_RESISTANCE))
            event.setAmount(event.getAmount() * 0.75f);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!event.getEntity().hasEffect(ModEffects.VENOMOUS)) return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.get(DataComponents.FOOD) == null) continue;
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(POISONOUS, true));
            List<Component> lore = new ArrayList<>(List.of(Component.translatable("item.lotmcraft.poisonous_meat.lore").withStyle(ChatFormatting.DARK_GREEN)));
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
    }

    @SubscribeEvent
    public static void onEaten(LivingEntityUseItemEvent.Finish event) {
        LivingEntity eater = event.getEntity();
        if (!(eater.level() instanceof ServerLevel level)) return;
        ItemStack stack = event.getItem();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;

        if (data.copyTag().getBoolean(POISONOUS)) {
            eater.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 12, 1));
            eater.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 8, 0));
        }

        CompoundTag offering = EvilSpiritTransformationAbility.offering(stack);
        if (offering != null && eater instanceof ServerPlayer player) EvilSpiritTransformationAbility.haunt(level, player, offering);
    }

    @SubscribeEvent
    public static void onFeed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getTarget() instanceof Mob mob)) return;
        ItemStack stack = event.getItemStack();
        CompoundTag offering = EvilSpiritTransformationAbility.offering(stack);
        if (offering == null) return;
        event.setCanceled(true);

        UUID makerId = offering.getUUID("maker");
        if (!(level.getEntity(makerId) instanceof LivingEntity maker)) {
            AbilityUtil.sendActionBar(event.getEntity(), Component.translatable("ability.lotmcraft.evil_spirit_transformation.maker_absent").withColor(MotherUtil.COLOR_WARN));
            return;
        }
        int makerSeq = offering.getInt("seq");
        String refusal = mob.hasEffect(ModEffects.EVIL_SPIRIT) ? "ability.lotmcraft.evil_spirit_transformation.already"
                : MotherUtil.isBoss(mob) || MotherUtil.ownedBySomeoneElse(mob, maker) ? "ability.lotmcraft.creature_commanding.owned" : null;
        if (refusal == null && MotherUtil.countServants(maker, EvilSpiritTransformationAbility.KIND) >= EvilSpiritTransformationAbility.spiritLimit(makerSeq))
            refusal = "ability.lotmcraft.evil_spirit_transformation.maker_full";
        if (refusal != null) {
            AbilityUtil.sendActionBar(event.getEntity(), Component.translatable(refusal).withColor(MotherUtil.COLOR_WARN));
            return;
        }
        if (!event.getEntity().getAbilities().instabuild) stack.shrink(1);
        EvilSpiritTransformationAbility.makeSpirit(level, mob, maker);
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() == null || !(event.getEntity().level() instanceof ServerLevel level)) return;
        var effect = event.getEffectInstance().getEffect();
        if (effect.is(ModEffects.GESTATION)) LifeAuthorityAbility.hatch(level, event.getEntity());
        if (effect.is(ModEffects.EVIL_SPIRIT)) event.getEntity().getPersistentData().remove(EvilSpiritTransformationAbility.MASTER);
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide) return;
        if (event.getEffect().is(ModEffects.GESTATION)) event.getEntity().getPersistentData().remove(LifeAuthorityAbility.MOTHER_KEY);
        if (event.getEffect().is(ModEffects.EVIL_SPIRIT)) event.getEntity().getPersistentData().remove(EvilSpiritTransformationAbility.MASTER);
    }

    private static boolean handsBound(Player player) {
        return AnimalTransformationAbility.isTransformed(player) || EarthTravel.isTravelling(player);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (handsBound(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (handsBound(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (EarthTravel.isTravelling(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (EarthTravel.isTravelling(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (EarthTravel.isTravelling(event.getEntity())) event.setCanceled(true);
    }

    /** The animal shape is saved with the player but its toggle is not: after a crash or relog, drop a stale form. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLogin(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) AnimalTransformationAbility.dropStaleForm(player);
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || event.getAbility() == null || AnimalTransformationAbility.ID.equals(event.getAbility().getId())) return;
        if (!AnimalTransformationAbility.isTransformed(entity)) return;
        event.setCanceled(true);
        MotherUtil.warn(entity, "ability.lotmcraft.animal_transformation.no_abilities");
    }
}
