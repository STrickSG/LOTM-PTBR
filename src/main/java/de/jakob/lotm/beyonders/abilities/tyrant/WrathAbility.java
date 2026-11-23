package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WrathAbility extends SelectableAbility {
    private static final int SOURCE_MIN_RAGE = 40;
    private static final String[] SUPPORT_WORDS = {"teleport", "blink", "heal", "flight", "fly", "float", "travel", "door", "dash", "boost", "leap", "regenerat", "recover", "cure", "escape", "substitut", "phase", "walk", "swim", "haste", "bless", "restor", "revive", "sanctuary"};
    private static final Map<UUID, Seal> seals = new ConcurrentHashMap<>();
    private static final Map<UUID, Imbue> imbues = new ConcurrentHashMap<>();

    public WrathAbility(String id) {
        super(id, 12);
        canBeUsedByNPC = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1500f, 1000f, 650f, 650f, 380f, 300f, 200f, 100f));
    }

    @Override
    public MutableComponent getName() {
        if (ClientBeyonderCache.localSequence() <= 2) return Component.translatable("ability.lotmcraft.source_of_wrath");
        return super.getName();
    }

    @Override
    public Component getDescription() {
        if (ClientBeyonderCache.localSequence() <= 2) return Component.translatable("ability.lotmcraft.source_of_wrath.description").withStyle(ChatFormatting.DARK_GRAY);
        return super.getDescription();
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.wrath.wrath",
                "ability.lotmcraft.wrath.imbue_self",
                "ability.lotmcraft.wrath.imbue_others"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 2 ? Arrays.copyOfRange(all, 1, 3) : Arrays.copyOf(all, 1);
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (entity instanceof Player && !entity.level().isClientSide && AbilityUtil.getSeqWithArt(entity, this) <= 2 && RageHandler.hasRage(entity) && RageHandler.get(entity) < SOURCE_MIN_RAGE) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.wrath.no_rage", SOURCE_MIN_RAGE).withColor(0xFFb33a1e));
            return false;
        }
        if (entity instanceof Player && !entity.level().isClientSide && AbilityUtil.getSeqWithArt(entity, this) <= 2 && getCastSubAbilityIndex(entity) == 1 && AbilityUtil.getTargetEntity(entity, 25, 2) == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.wrath.no_target").withColor(0xFFb33a1e));
            return false;
        }
        return super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (AbilityUtil.getSeqWithArt(entity, this) <= 2) abilityIndex++;
        if (abilityIndex == 0) {
            wrath(level, entity);
            return;
        }
        if (level.isClientSide) {
            if (entity instanceof Player player) player.playSound(SoundEvents.RAVAGER_ROAR, 1, 0.6f);
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        LivingEntity target = abilityIndex == 2 ? AbilityUtil.getTargetEntity(entity, 25, 2) : null;
        if (abilityIndex == 2 && target == null) return;
        int rage = RageHandler.hasRage(entity) ? RageHandler.consume(entity) : 60;
        int duration = 20 * 10 + rage * 2;
        if (abilityIndex == 1) {
            imbueSelf(serverLevel, entity, duration);
            return;
        }
        if (AllyUtil.areAllies(entity, target)) imbueAlly(serverLevel, target, duration);
        else imbueEnemy(serverLevel, entity, target, duration);
    }

    private void wrath(Level level, LivingEntity entity) {
        if(level.isClientSide) {
            if(entity instanceof Player player)
                player.playSound(SoundEvents.RAVAGER_ROAR, 1, 1);
            return;
        }

        entity.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(.2f, entity, BeyonderData.getSequence(entity), BeyonderData.getSequence(entity));
        BeyonderData.addModifier(entity, "folk_of_rage_wrath", 1.75f);
        if (RageHandler.hasRage(entity)) RageHandler.add(entity, 30);
        PhysicalEnhancementsAbility.addEnhancementBoost(entity, PhysicalEnhancementsAbility.EnhancementType.STRENGTH, "folk_of_rage_wrath_strength", 3);
        PhysicalEnhancementsAbility.addEnhancementBoost(entity, PhysicalEnhancementsAbility.EnhancementType.SPEED, "folk_of_rage_wrath_speed", 2);
        UUID entityId = entity.getUUID();
        ServerScheduler.scheduleDelayed(20 * 10, () -> {
            LivingEntity target = (LivingEntity) ((ServerLevel) level).getEntity(entityId);
            if (target == null) return;

            PhysicalEnhancementsAbility.removeEnhancementBoost(target, "folk_of_rage_wrath_strength");
            PhysicalEnhancementsAbility.removeEnhancementBoost(target, "folk_of_rage_wrath_speed");
            BeyonderData.removeModifier(target, "folk_of_rage_wrath");
        }, (ServerLevel) level);
    }

    private static void imbueEffects(ServerLevel level, LivingEntity target, int duration, int health, float damage, float resistance, int speed) {
        target.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, duration, health, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, speed, false, true, true));
        target.heal(health * 4 + 4);
        imbues.put(target.getUUID(), new Imbue(level.getGameTime() + duration, damage, resistance));
    }

    private static Imbue activeImbue(Entity entity) {
        if (entity == null || imbues.isEmpty()) return null;
        Imbue imbue = imbues.get(entity.getUUID());
        if (imbue == null) return null;
        if (entity.level().getGameTime() > imbue.end()) {
            imbues.remove(entity.getUUID(), imbue);
            return null;
        }
        return imbue;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (imbues.isEmpty() || event.getEntity().level().isClientSide) return;
        Imbue victim = activeImbue(event.getEntity());
        if (victim != null) event.setAmount(event.getAmount() * (1 - victim.resistance()));
        Imbue attacker = activeImbue(event.getSource().getEntity());
        if (attacker != null) event.setAmount(event.getAmount() * attacker.damage());
    }

    private static void imbueVisuals(ServerLevel level, LivingEntity target) {
        FxHandler.playAtFeet(level, "mighty_blow", target);
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, target.getX(), target.getEyeY() + 0.3, target.getZ(), 8, 0.5, 0.4, 0.5, 0);
        level.playSound(null, target.blockPosition(), SoundEvents.RAVAGER_ROAR, target.getSoundSource(), 1.5f, 0.6f);
    }

    private void imbueSelf(ServerLevel level, LivingEntity entity, int duration) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (sequence <= 1) {
            imbueEffects(level, entity, duration, 7, 1.6f, 0.45f, 3);
            FxHandler.play(level, "explosion", entity.position().add(0, 1, 0), 1.5);
        }
        else imbueEffects(level, entity, duration, 4, 1.3f, 0.3f, 2);
        double current = Math.max(1, BeyonderData.getMultiplierForSequence(sequence) / 4);
        double higher = sequence > 0 ? Math.max(1, BeyonderData.getMultiplierForSequence(sequence - 1) / 4) : current * 1.25;
        BeyonderData.addModifierWithTimeLimit(entity, "source_of_wrath", Math.max(1.0, higher / current), duration * 50L);
        seal(level, entity, duration, false);
        imbueVisuals(level, entity);
    }

    private void imbueAlly(ServerLevel level, LivingEntity target, int duration) {
        imbueEffects(level, target, duration, 3, 1.2f, 0.2f, 1);
        seal(level, target, duration, false);
        imbueVisuals(level, target);
    }

    private void imbueEnemy(ServerLevel level, LivingEntity entity, LivingEntity target, int duration) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1, false, true, true));
        imbues.put(target.getUUID(), new Imbue(level.getGameTime() + duration, 1.1f, 0f));
        seal(level, target, duration, true);
        imbueVisuals(level, target);
    }

    private static void seal(ServerLevel level, LivingEntity target, int duration, boolean enemy) {
        seals.put(target.getUUID(), new Seal(level.getGameTime() + duration, enemy));
        AbilityUtil.sendActionBar(target, Component.translatable(enemy ? "ability.lotmcraft.wrath.sealed_enemy" : "ability.lotmcraft.wrath.sealed").withColor(0xFFb33a1e));
    }

    private static boolean isSupport(Ability ability) {
        String id = ability.getId().toLowerCase(Locale.ROOT);
        for (String word : SUPPORT_WORDS) {
            if (id.contains(word)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        if (seals.isEmpty()) return;
        LivingEntity user = event.getEntity();
        if (!(user.level() instanceof ServerLevel level)) return;
        Seal seal = seals.get(user.getUUID());
        if (seal == null) return;
        if (level.getGameTime() > seal.end()) {
            seals.remove(user.getUUID(), seal);
            return;
        }
        Ability ability = event.getAbility();
        if (ability instanceof WrathAbility) return;
        if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(user)) return;
        boolean blocked = isSupport(ability) || (seal.enemy() && ability.baseDamage <= 0);
        if (!blocked) return;
        event.setCanceled(true);
        AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.wrath.blocked").withColor(0xFFb33a1e));
    }

    private record Seal(long end, boolean enemy) {}

    private record Imbue(long end, float damage, float resistance) {}

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 90;
    }
}
