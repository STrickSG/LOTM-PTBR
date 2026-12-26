package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ParagonVfx;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.StoneGolemEntity;
import de.jakob.lotm.gui.custom.manufacturing.ModifyKnowledgeMenu;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

public class RealityKnowledgeAbility extends SelectableAbility {
    private static final double DESTRUCTION_RADIUS = 12;
    private static final float DESTRUCTION_DAMAGE = 100f;
    private static final int MAX_DESTROYED_BLOCKS = 8000;
    private static final int TARGET_RANGE = 40;
    private static final int LOSS_OF_CONTROL_TICKS = 20 * 15;
    private static final int LOSS_OF_CONTROL_LEVEL = 3;

    public RealityKnowledgeAbility(String id) {
        super(id, 5f);
        canBeCopied = false;
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 5000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.reality_knowledge.destruction",
                "ability.lotmcraft.reality_knowledge.corrupt",
                "ability.lotmcraft.reality_knowledge.modify",
                "ability.lotmcraft.reality_knowledge.civilization"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> destroyInformation(serverLevel, entity);
            case 1 -> corruptKnowledge(serverLevel, entity);
            case 2 -> {
                if (entity instanceof ServerPlayer player) {
                    player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ModifyKnowledgeMenu(containerId, inventory),
                            Component.translatable("ability.lotmcraft.reality_knowledge.modify")));
                }
            }
            case 3 -> {
                if (entity instanceof ServerPlayer player) {
                    player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ModifyKnowledgeMenu(containerId, inventory, ModifyKnowledgeMenu.Page.RECIPES),
                            Component.translatable("ability.lotmcraft.reality_knowledge.civilization")));
                }
            }
        }
    }

    private static void stripArtifacts(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (ArtifactInfluenceHandler.isArtifact(inventory.getItem(i))) inventory.setItem(i, ItemStack.EMPTY);
        }
    }

    private static boolean isInformation(LivingEntity target) {
        if (InformationTransformationAbility.isActive(target)) return true;
        TransformationComponent transformation = target.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        return transformation.isTransformed() && transformation.getTransformationIndex() == TransformationComponent.TransformationType.CONCEPTUALIZATION.getIndex();
    }

    private static void disableInformationAbilities(LivingEntity target) {
        InformationTransformationAbility.disrupt(target);
        TransformationComponent transformation = target.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (transformation.isTransformed() && transformation.getTransformationIndex() == TransformationComponent.TransformationType.CONCEPTUALIZATION.getIndex()) {
            transformation.setTransformedAndSync(false, target);
        }
    }

    private void destroyInformation(ServerLevel level, LivingEntity entity) {
        AABB area = entity.getBoundingBox().inflate(DESTRUCTION_RADIUS);
        for (Entity target : level.getEntities(entity, area, other -> other.distanceTo(entity) <= DESTRUCTION_RADIUS)) {
            if (target instanceof ItemEntity item) {
                if (ArtifactInfluenceHandler.isArtifact(item.getItem())) item.discard();
                continue;
            }
            if (target instanceof AbstractGolem || target instanceof StoneGolemEntity) {
                target.discard();
                continue;
            }
            if (!(target instanceof LivingEntity living) || AllyUtil.areAllies(entity, living)) continue;
            if (living instanceof Player player) stripArtifacts(player);
            if (!isInformation(living)) continue;
            living.hurt(ModDamageTypes.source(level, ModDamageTypes.INFORMATION_DESTRUCTION, entity), DESTRUCTION_DAMAGE);
            disableInformationAbilities(living);
        }
        if (BeyonderData.isGriefingEnabled(entity)) {
            int destroyed = 0;
            BlockPos center = entity.blockPosition();
            int radius = (int) DESTRUCTION_RADIUS;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
                if (destroyed >= MAX_DESTROYED_BLOCKS) break;
                if (pos.distSqr(center) > DESTRUCTION_RADIUS * DESTRUCTION_RADIUS) continue;
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.getDestroySpeed(level, pos) < 0) continue;
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                destroyed++;
            }
        }
        ParagonVfx.zone(level, ParagonVfxPacket.DIST_INF, entity.position(), entity.getYRot());
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3f, 0.5f);
    }

    private void corruptKnowledge(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 1.5f, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.civilization_authority.no_target").withStyle(ChatFormatting.RED));
            return;
        }
        target.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, LOSS_OF_CONTROL_TICKS, LOSS_OF_CONTROL_LEVEL, false, true));
        if (target instanceof ServerPlayer player && BeyonderData.isBeyonder(player) && !player.isCreative() && !CorruptionImmunity.hasImmunity(player)) {
            String pathway = BeyonderData.getPathway(player);
            if (BeyonderData.pathwayInfos.containsKey(pathway) && !CorruptionManager.get(player).getTier(pathway).isAbove(CorruptionTier.NORMAL)) {
                CorruptionManager.setPermanentTier(player, pathway, CorruptionTier.MAJOR);
            }
        }
        ParagonVfx.targeted(level, ParagonVfxPacket.COR_KNOW, entity, target);
        level.playSound(null, target.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 2f, 0.6f);
    }
}
