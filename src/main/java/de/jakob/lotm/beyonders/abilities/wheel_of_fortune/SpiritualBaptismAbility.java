package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;

import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class SpiritualBaptismAbility extends SelectableAbility {
    public SpiritualBaptismAbility(String id) {
        super(id, 5, "cleansing");
        hasOptimalDistance = false;
        canBeShared = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(7000f, 3500f, 2300f, 1750f));
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(12, 15, 18, 20));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 900;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.spiritual_baptism.on_self",
                "ability.lotmcraft.spiritual_baptism.on_target"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        switch(selectedAbility){
            case 0 -> onSelf(level, entity);
            case 1 -> onTarget(level, entity);
        }
    }

    private  void onSelf(Level level, LivingEntity entity){
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        CorruptionManager.resetMeter(entity);
        performBaptism(entity, entity, serverLevel);
    }

    private void onTarget(Level level, LivingEntity entity){
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = AbilityUtil.getTargetEntity(entity, (int) (15 * (multiplier(entity) * multiplier(entity))), 2, false, true);

        if(target == null) {
            target = entity;
        }
        CorruptionManager.resetMeter(target);
        performBaptism(entity, target, serverLevel);
    }

    private void performBaptism(LivingEntity caster, LivingEntity target, ServerLevel serverLevel){
        EffectManager.playEffect(EffectIds.SPIRITUAL_BAPTISM, target.getX(), target.getY(), target.getZ(), serverLevel);
        /*int entitySeq = AbilityUtil.getSeqWithArt(caster, this);
        float restoredHealth = getAmount(entitySeq);

        target.setHealth(Math.min(target.getMaxHealth(), target.getHealth() + restoredHealth));*/
        target.setRemainingFireTicks(0);

        List<MobEffectInstance> harmfulEffects = target.getActiveEffects()
                .stream()
                .filter(effectInstance -> effectInstance.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .toList();

        LivingEntity finalTarget = target;
        harmfulEffects.forEach(effectInstance -> finalTarget.removeEffect(effectInstance.getEffect()));

        if(target instanceof Player player) {
            player.getFoodData().setSaturation(20);
            player.getFoodData().setFoodLevel(20);
        }

        LuckComponent luckComponent = target.getData(ModAttachments.LUCK_COMPONENT);
        if(luckComponent.getLuck() < 0) {
            AbilityUtil.setTargetLuck(caster, target, 0);
        }
        TwilightAging.clear(target);
        SanityComponent sanityComponent = target.getData(ModAttachments.SANITY_COMPONENT);
        sanityComponent.setSanity(1);
        MaliceSeedAbility.purify(caster, target, AbilityUtil.getSeqWithArt(caster, this), 0);
        DisorderAuthorityAbility.cleanse(target);
        DisorderFateAbility.cleanse(target);
    }

    private static int getAmount(int seq){
        return switch (seq){
            case 3 -> 30;
            case 2 -> 35;
            case 1 -> 40;
            case 0 -> 50;
            default -> 0;
        };
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (NPCAI.hasHarmfulEffect(entity) || NPCAI.health(entity) < 0.5f) return npcFirst(entity, 0);
        return NPCAI.attack(entity, 15) && AbilityUtil.isUndead(NPCAI.target(entity)) ? npcFirst(entity, 1) : -1;
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.inDanger(entity) ? 3f : 1f;
    }
}