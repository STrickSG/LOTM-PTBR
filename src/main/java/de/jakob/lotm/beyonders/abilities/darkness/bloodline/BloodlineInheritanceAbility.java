package de.jakob.lotm.beyonders.abilities.darkness.bloodline;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.passives.FadingLightAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.AvatarEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class BloodlineInheritanceAbility extends SelectableAbility {

    public BloodlineInheritanceAbility(String id) {
        super(id, 0);
        canBeCopied = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        canBeImitated = false;
        cannotBeStolen = true;
        canBeUsedByNPC = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    private static final Map<String, String> SELECTABLE = Map.of(
            "visionary", "placate_ability");

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"lotmcraft.bloodline_inheritance_ability"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
        String bloodline = DarknessBloodline.get(entity);
        if (bloodline.equals("black_emperor")) {
            String[] names = new String[DarknessBloodline.temptationCount()];
            for (int i = 0; i < names.length; i++) names[i] = "ability.lotmcraft.bribe." + DarknessBloodline.temptationName(i);
            return names;
        }
        String id = SELECTABLE.get(bloodline);
        if (id != null && LOTMCraft.abilityHandler.getById(id) instanceof SelectableAbility selectable) return selectable.getAbilityNamesCopy();
        String name = switch (bloodline) {
            case "fool" -> "ability.lotmcraft.bloodline_inheritance.grand_performance";
            case "error" -> "lotmcraft.mental_disruption_ability";
            case "door" -> "ability.lotmcraft.blink.blink";
            case "white_tower", "hermit" -> "ability.lotmcraft.bloodline_inheritance.rituals_name";
            case "sun" -> "ability.lotmcraft.bloodline_inheritance.pure_domain";
            case "tyrant" -> "ability.lotmcraft.bloodline_inheritance.wrath";
            case "hanged_man" -> "ability.lotmcraft.bloodline_inheritance.degenerating";
            case "death" -> "lotmcraft.spirit_world_traversal_ability";
            case "darkness" -> "ability.lotmcraft.bloodline_inheritance.darkness_blood";
            case "twilight_giant" -> "ability.lotmcraft.fading_light_ability";
            case "demoness" -> "lotmcraft.charm_ability";
            case "red_priest" -> "ability.lotmcraft.bloodline_inheritance.burning";
            case "paragon" -> "ability.lotmcraft.bloodline_inheritance.increase_intelligence";
            case "mother" -> "lotmcraft.life_aura_ability";
            case "abyss" -> "ability.lotmcraft.desire_control.single_target";
            case "justiciar" -> "ability.lotmcraft.chaos_hunting_justiciar_ability";
            case "wheel_of_fortune" -> "ability.lotmcraft.bloodline_inheritance.stroke_of_luck";
            default -> null;
        };
        return name == null ? getAllAbilityNames() : new String[]{name};
    }

    private static int color() {
        return BeyonderData.pathwayInfos.get("darkness").color();
    }

    private static void bar(ServerPlayer player, String key, Object... args) {
        AbilityUtil.sendActionBar(player, Component.translatable(key, args).withColor(color()));
    }

    private void cast(ServerPlayer player, String pathway, String id, int sub) {
        Ability ability = LOTMCraft.abilityHandler.getById(id);
        if (ability == null) return;
        if (sub >= 0 && ability instanceof SelectableAbility selectable) selectable.addSubAbilityOverride(player, sub);
        AbilityUtil.setArtifactScaling(player, pathway, 4);
        ability.useAbility(player.serverLevel(), player, true, false, false, false);
        AbilityUtil.removeArtifactScaling(player);
        AbilityCooldownComponent cooldowns = player.getData(ModAttachments.COOLDOWN_COMPONENT);
        if (cooldowns.isOnCooldown(id)) ownCooldown(player, ability.getCooldown(4));
    }

    private void ownCooldown(ServerPlayer player, int ticks) {
        if (ticks <= 0) return;
        player.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), ticks);
        AbilityCooldownComponent.syncToClient(player);
    }

    private static boolean spend(ServerPlayer player, float cost) {
        if (BeyonderData.getSpirituality(player) < cost * BeyonderData.getSpiritualityCostMultiplier()) return false;
        BeyonderData.reduceSpirituality(player, cost);
        return true;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        String bloodline = DarknessBloodline.get(player);
        if (bloodline.isEmpty()) {
            bar(player, "ability.lotmcraft.bloodline_inheritance.none");
            return;
        }
        switch (bloodline) {
            case "fool" -> grandPerformance(serverLevel, player);
            case "error" -> cast(player, bloodline, "mental_disruption_ability", -1);
            case "door" -> cast(player, bloodline, "blink_ability", 0);
            case "visionary" -> cast(player, bloodline, "placate_ability", selected);
            case "death" -> cast(player, bloodline, "spirit_world_traversal_ability", -1);
            case "demoness" -> cast(player, bloodline, "charm_ability", -1);
            case "mother" -> cast(player, bloodline, "life_aura_ability", -1);
            case "abyss" -> cast(player, bloodline, "desire_control_ability", 0);
            case "tyrant" -> {
                wrath(serverLevel, player);
                ownCooldown(player, 20 * 30);
            }
            case "twilight_giant" -> {
                FadingLightAbility.grant(player, 20 * 30);
                ownCooldown(player, 20 * 60);
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.6f);
                bar(player, "ability.lotmcraft.bloodline_inheritance.fading_light");
            }
            case "hermit", "white_tower" -> {
                int learned = DarknessBloodline.teachRituals(player);
                bar(player, learned < 0 ? "ability.lotmcraft.bloodline_inheritance.rituals_done" : "ability.lotmcraft.bloodline_inheritance.rituals", learned);
            }
            case "paragon" -> {
                if (!spend(player, 150)) return;
                intelligence(serverLevel, player);
                ownCooldown(player, 20 * 30);
            }
            case "wheel_of_fortune" -> {
                if (!spend(player, 150)) return;
                ownCooldown(player, 20 * 30);
                AbilityUtil.addTargetLuck(player, player, 500);
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.4f);
                bar(player, "ability.lotmcraft.bloodline_inheritance.stroke_of_luck");
            }
            case "black_emperor" -> {
                if (DarknessBloodline.toggleTemptation(player, selected)) bar(player, "ability.lotmcraft.bloodline_inheritance.tempting", Component.translatable("ability.lotmcraft.bribe." + DarknessBloodline.temptationName(selected)));
                else bar(player, "ability.lotmcraft.bloodline_inheritance.tempting_off");
            }
            default -> bar(player, "ability.lotmcraft.bloodline_inheritance.passive", Component.translatable("lotm.pathway." + bloodline));
        }
    }

    private void grandPerformance(ServerLevel level, ServerPlayer player) {
        if (!spend(player, 80)) return;
        Vec3 origin = player.position();
        Vec3 escape = origin.add(player.getLookAngle().scale(-6));
        AvatarEntity clone = new AvatarEntity(ModEntities.AVATAR.get(), level, player.getUUID(), BeyonderData.getPathway(player), BeyonderData.getSequence(player));
        clone.setPos(origin.x, origin.y, origin.z);
        clone.setYRot(player.getYRot());
        level.addFreshEntity(clone);
        for (LivingEntity nearby : AbilityUtil.getNearbyEntities(player, level, origin, 16)) {
            if (nearby instanceof Mob mob && mob.getTarget() == player) mob.setTarget(clone);
        }
        player.teleportTo(escape.x, escape.y, escape.z);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 0.7f);
        ServerScheduler.scheduleDelayed(20 * 5, clone::discard, level);
        ownCooldown(player, 20 * 12);
        bar(player, "ability.lotmcraft.bloodline_inheritance.grand_performance");
    }

    private static void wrath(ServerLevel level, ServerPlayer player) {
        BeyonderData.reduceSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.15f / BeyonderData.getSpiritualityCostMultiplier());
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 30, 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 30, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 30, 2));
        level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1f, 1.2f);
        bar(player, "ability.lotmcraft.bloodline_inheritance.wrath");
    }

    private static void intelligence(ServerLevel level, ServerPlayer player) {
        LivingEntity looked = AbilityUtil.getTargetEntity(player, 20, 1.5f, true, true);
        LivingEntity target = looked == null ? player : looked;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 30, 1));
        ServerScheduler.scheduleForDuration(0, 20, 20 * 30, () -> {
            if (target.isAlive() && target.hasData(ModAttachments.SANITY_COMPONENT))
                target.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(0.01f, target);
        }, level);
        level.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 1.3f);
        bar(player, "ability.lotmcraft.bloodline_inheritance.intelligence", target.getDisplayName());
    }
}
