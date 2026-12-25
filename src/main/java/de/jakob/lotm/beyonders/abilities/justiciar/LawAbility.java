package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class LawAbility extends SelectableAbility {

    public static final Set<UUID>         SOLACE_KILLED      = Collections.newSetFromMap(new ConcurrentHashMap<>());
    public static final Map<UUID, String> LAST_USED_ABILITY  = EntityCleanup.track(new ConcurrentHashMap<>());

    public LawAbility(String id) {
        super(id, 5f, "law");
        interactionRadius = 40;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 800;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.law.weaken_mysticism",
                "ability.lotmcraft.law.enhance_mysticism",
                "ability.lotmcraft.law.solace",
                "ability.lotmcraft.law.law_of_sealing"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        switch (abilityIndex) {
            case 0 -> weakenMysticism(serverLevel, entity);
            case 1 -> enhanceMysticism(serverLevel, entity);
            case 2 -> solace(serverLevel, entity);
            case 3 -> lawOfSealing(serverLevel, entity);
        }

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, interactionRadius, 20 * 2));
    }

    private void weakenMysticism(ServerLevel serverLevel, LivingEntity entity) {
        int duration = (int) (20 * 30 * multiplier(entity));
        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 40);

        nearby.stream()
                .filter(BeyonderData::isBeyonder)
                .forEach(ex -> ex.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT)
                        .addMultiplierForTime("law_weaken", 0.25f, duration));
        entity.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT)
                .addMultiplierForTime("law_weaken", 0.25f, duration);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE,   SoundSource.PLAYERS, 1.2f, 0.45f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.7f, 0.6f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 0.4f);

        FxHandler.play(serverLevel, "law_weaken", entity.position(), 1.0);

        for (LivingEntity e : nearby) {
            if (!BeyonderData.isBeyonder(e)) continue;
            FxHandler.playOnBody(serverLevel, "law_weaken_mark", e);
        }

        broadcastToNearby(serverLevel, entity, Component.translatable("ability.lotmcraft.law.weaken_declared").withStyle(ChatFormatting.GOLD));
    }

    private void enhanceMysticism(ServerLevel serverLevel, LivingEntity entity) {
        int duration = (int) (20 * 60 * multiplier(entity));
        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 40);

        nearby.stream()
                .filter(BeyonderData::isBeyonder)
                .forEach(ex -> ex.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT)
                        .addMultiplierForTime("law_enhance", 2.5f, duration));
        entity.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT)
                .addMultiplierForTime("law_enhance", 2.5f, duration);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE,      SoundSource.PLAYERS, 1.0f, 0.55f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.TOTEM_USE,            SoundSource.PLAYERS, 0.6f, 0.5f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.6f);

        FxHandler.play(serverLevel, "law_enhance", entity.position(), 1.0);

        for (LivingEntity e : nearby) {
            if (!BeyonderData.isBeyonder(e)) continue;
            FxHandler.playOnBody(serverLevel, "law_enhance_mark", e);
        }

        broadcastToNearby(serverLevel, entity, Component.translatable("ability.lotmcraft.law.enhance_declared").withStyle(ChatFormatting.GOLD));
    }

    private void solace(ServerLevel serverLevel, LivingEntity caster) {
        broadcastToNearby(serverLevel, caster, Component.translatable("ability.lotmcraft.law.solace_declared").withStyle(ChatFormatting.GOLD));

        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE,       SoundSource.PLAYERS, 1.5f, 0.4f);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,  SoundSource.PLAYERS, 1.2f, 0.35f);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,    SoundSource.PLAYERS, 0.6f, 1.1f);

        FxHandler.play(serverLevel, "law_solace", caster.position(), 1.0);

        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(caster, serverLevel, caster.position(), 40 * multiplier(caster));
        for (LivingEntity e : nearby) {
            if (!e.getType().is(EntityTypeTags.UNDEAD)) continue;

            FxHandler.play(serverLevel, "law_solace_smite", e.position(), FxHandler.bodyScale(e));
            serverLevel.playSound(null, e.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 0.6f);

            SOLACE_KILLED.add(e.getUUID());
            if (e instanceof ServerPlayer) {
                e.hurt(serverLevel.damageSources().magic(), Float.MAX_VALUE);
            } else {
                e.kill();
            }
            UUID uuid = e.getUUID();
            ServerScheduler.scheduleDelayed(2, () -> SOLACE_KILLED.remove(uuid), serverLevel);
        }
    }

    private void lawOfSealing(ServerLevel serverLevel, LivingEntity caster) {
        LivingEntity target = AbilityUtil.getTargetEntity(caster, (int) (20 * multiplier(caster)), 1.5f);
        if (target == null) {
            if (caster instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.law.sealing_no_target").withStyle(ChatFormatting.RED));
            }
            return;
        }

        String abilityId = LAST_USED_ABILITY.get(target.getUUID());
        if (abilityId == null) {
            if (caster instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.law.sealing_no_ability").withStyle(ChatFormatting.RED));
            }
            return;
        }

        target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT)
                .disableSpecificAbilityForTime(abilityId, "law_of_sealing", (int) (20 * 60 * 2 * multiplier(caster)));

        serverLevel.playSound(null, caster.blockPosition(),  SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, 0.5f);
        serverLevel.playSound(null, caster.blockPosition(),  SoundEvents.BEACON_ACTIVATE,      SoundSource.PLAYERS, 0.7f, 0.6f);
        serverLevel.playSound(null, target.blockPosition(),  SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.4f);
        serverLevel.playSound(null, target.blockPosition(),  SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.6f, 0.8f);

        FxHandler.playAtFeet(serverLevel, "law_sealing", target);

        String abilityName = abilityId;
        de.jakob.lotm.beyonders.abilities.core.Ability sealed = LOTMCraft.abilityHandler.getById(abilityId);
        if (sealed != null) abilityName = sealed.getName().getString();

        if (caster instanceof ServerPlayer player) {
            AbilityUtil.sendChat(player, Component.translatable("ability.lotmcraft.law.sealing_broadcast_prefix")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(target.getDisplayName().getString()).withStyle(ChatFormatting.WHITE))
                    .append(Component.translatable("ability.lotmcraft.law.sealing_broadcast_middle").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(abilityName).withStyle(ChatFormatting.YELLOW))
                    .append(Component.translatable("ability.lotmcraft.law.sealing_broadcast_suffix").withStyle(ChatFormatting.GOLD)));
        }
        if (target instanceof ServerPlayer targetPlayer) {
            AbilityUtil.sendChat(targetPlayer, Component.translatable("ability.lotmcraft.law.sealing_target_prefix")
                    .withStyle(ChatFormatting.RED)
                    .append(Component.literal(abilityName).withStyle(ChatFormatting.YELLOW))
                    .append(Component.translatable("ability.lotmcraft.law.sealing_target_suffix").withStyle(ChatFormatting.RED)));
        }
    }

    private static void broadcastToNearby(ServerLevel level, LivingEntity source, Component msg) {
        level.getServer().getPlayerList().getPlayers().forEach(p -> {
            if (p.level().equals(level) && p.distanceTo(source) <= 40) {
                AbilityUtil.sendChat(p, msg);
            }
        });
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        if (event.getAbility() == null || event.getEntity() == null) return;
        LAST_USED_ABILITY.put(event.getEntity().getUUID(), event.getAbility().getId());
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.within(entity, 35)) return -1;
        if (NPCAI.targetHas(entity, ModEffects.LOOSING_CONTROL) && npcHasSub(entity, 2)) return 2;
        if (NPCAI.targetIsBeyonder(entity)) return NPCAI.worthy(entity) ? npcPick(entity, 0, 3) : npcFirst(entity, 0);
        return NPCAI.chance(entity, 0.3f) ? npcFirst(entity, 1) : -1;
    }
}