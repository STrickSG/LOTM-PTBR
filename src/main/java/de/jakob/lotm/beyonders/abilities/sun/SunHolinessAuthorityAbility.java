package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SunHolinessAuthorityAbility extends ToggleAbility {

    public static final double RADIUS = 100;
    private static final int BUFF_TICKS = 40;
    private static final int SHORT_COOLDOWN = 15 * 20;
    private static final List<Holder<MobEffect>> VITALITY = List.of(MobEffects.HEALTH_BOOST, MobEffects.MOVEMENT_SPEED,
            MobEffects.REGENERATION, MobEffects.JUMP, MobEffects.NIGHT_VISION, MobEffects.FIRE_RESISTANCE);
    private static final int[] VITALITY_AMP = {9, 2, 1, 1, 0, 0};

    private final Map<UUID, UUID> fx = new HashMap<>();
    private static SunHolinessAuthorityAbility instance;

    public SunHolinessAuthorityAbility(String id) {
        super(id, "purification", "purification_holy", "light_strong", "morale_boost");
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        cannotBeStolen = true;
        tickRate = 10;
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1836;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        SunCombat.set(entity, SunCombat.State.HOLINESS_AUTHORITY, true);
        if (level instanceof ServerLevel serverLevel) {
            fx.put(entity.getUUID(), FxHandler.playOnBody(serverLevel, "holiness_authority", entity));
            level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 6f, .6f);
            level.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 6f, .8f);
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        vitality(entity);
        SunPurity.grantMorale(entity, BUFF_TICKS, 1);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RADIUS, false, true)) {
            if (AllyUtil.areAllies(entity, e)) {
                vitality(e);
                SunPurity.purify(e, entity, BUFF_TICKS);
                SunPurity.grantMorale(e, BUFF_TICKS, 1);
            } else if (SunPurity.isEvil(e)) {
                SunPurity.purify(e, entity, BUFF_TICKS, 1);
                SunPurity.drainDigestion(e, SolarRadiance.Tier.SUN.digestion);
            }
        }
    }

    private static void vitality(LivingEntity e) {
        for (int i = 0; i < VITALITY.size(); i++) {
            e.addEffect(new MobEffectInstance(VITALITY.get(i), BUFF_TICKS, VITALITY_AMP[i], true, false, false));
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        SunCombat.set(entity, SunCombat.State.HOLINESS_AUTHORITY, false);
        UUID id = fx.remove(entity.getUUID());
        if (id != null && level instanceof ServerLevel serverLevel) FxHandler.cancelOnEntity(serverLevel, id);
    }

    private static LivingEntity opposingSun(LivingEntity user) {
        if (instance == null || !(user.level() instanceof ServerLevel level)) return null;
        for (ServerPlayer p : level.players()) {
            if (p != user && instance.isActiveForEntity(p) && p.distanceTo(user) <= RADIUS && !AllyUtil.areAllies(p, user)) return p;
        }
        return null;
    }

    private static boolean damaging(Ability ability) {
        return ability.baseDamage > 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (user == null || user.level().isClientSide || !damaging(event.getAbility())) return;
        if (opposingSun(user) == null || BeyonderData.getSequence(user) < 2) return;
        event.setCanceled(true);
        Decrees.dispel(user, event.getAbility(), 1f);
        AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.holiness_authority.dispelled").withColor(0xffd04f));
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        LivingEntity user = event.getEntity();
        Ability ability = event.getAbility();
        if (user == null || ability == null || user.level().isClientSide || ability instanceof ToggleAbility || !damaging(ability)) return;
        int seq = BeyonderData.getSequence(user);
        if (seq > 1 || opposingSun(user) == null) return;
        AbilityCooldownComponent cd = user.getData(ModAttachments.COOLDOWN_COMPONENT);
        int base = ability.getCooldown(Math.max(0, seq));
        if (seq == 1) {
            if (base < SHORT_COOLDOWN) Decrees.seal(user, Set.of(ability.getId()), 30 * 20);
            else cd.setCooldown(ability.getId(), base * 2);
        } else {
            cd.setCooldown(ability.getId(), base < SHORT_COOLDOWN ? 22 * 20 : Math.round(base * 1.5f));
        }
        AbilityCooldownComponent.syncToClient(user);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
