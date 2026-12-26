package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.GiantLightningEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HeavenlyPunishmentAbility extends Ability {
    private static final float GRIEF_EXPLOSION = 3f;
    private static final Map<UUID, Float> piercingAmounts = new ConcurrentHashMap<>();
    public HeavenlyPunishmentAbility(String id) {
        super(id, 8, "purification");
        optimalDistance = 15.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 8));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(10000f, 4500f));

        baseDamage = 52f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 3000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, baseDistance, 2, true);
        for(int i = 0; i < 35; i++) {
            BlockState state = level.getBlockState(BlockPos.containing(targetLoc.subtract(0, 1, 0)));
            if(state.getCollisionShape(level, BlockPos.containing(targetLoc)).isEmpty())
                targetLoc = targetLoc.subtract(0, 1, 0);
        }

        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        GiantLightningEntity lightning = new GiantLightningEntity(level, entity, targetLoc, 50, 6, baseDamage, griefing, griefing ? GRIEF_EXPLOSION : 0, 200* multiplier(entity), 0x6522a8);
        lightning.setPiercing(true);
        level.addFreshEntity(lightning);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPiercingDamageStart(LivingIncomingDamageEvent event) {
        if (GiantLightningEntity.PIERCING_TARGETS.contains(event.getEntity().getUUID())) piercingAmounts.put(event.getEntity().getUUID(), event.getAmount());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onPiercingDamageEnd(LivingIncomingDamageEvent event) {
        Float original = piercingAmounts.remove(event.getEntity().getUUID());
        if (original == null) return;
        if (!piercesForm(event.getEntity())) return;
        event.setCanceled(false);
        event.setAmount(Math.max(event.getAmount(), original));
    }

    private static boolean piercesForm(LivingEntity entity) {
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (!transformation.isTransformed()) return false;
        int index = transformation.getTransformationIndex();
        return index == TransformationComponent.TransformationType.CONCEPTUALIZATION.getIndex();
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, NPCAI.castRange(entity)) && NPCAI.canSee(entity);
    }
}
