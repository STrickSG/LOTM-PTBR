package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowStalkerEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class SummonShadowsAbility extends Ability {

    public SummonShadowsAbility(String id) {
        super(id, 45f, "shadow");
        hasOptimalDistance = false;
        baseDamage = 10.2f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 120;
    }

    public static ShadowStalkerEntity summon(ServerLevel level, LivingEntity owner, Vec3 pos, int disposition, int lifetime, float damage) {
        ShadowStalkerEntity stalker = new ShadowStalkerEntity(ModEntities.SHADOW_STALKER.get(), level);
        stalker.setup(owner, lifetime, damage);
        stalker.setDisposition(disposition);
        stalker.moveTo(pos.x, pos.y, pos.z, owner.getYRot() + 180f, 0);
        stalker.setYHeadRot(owner.getYRot() + 180f);
        level.addFreshEntity(stalker);
        return stalker;
    }

    private int rollDisposition(LivingEntity entity) {
        int seq = HangedManUtil.seq(entity);
        float loyal = 0.5f + Math.max(0, 7 - seq) * 0.08f;
        float ravenous = 0.2f - Math.max(0, 7 - seq) * 0.04f;
        if (entity instanceof Player player) {
            float sanity = player.getData(ModAttachments.SANITY_COMPONENT).getSanity();
            if (sanity < 0.6f) {
                float shift = (0.6f - sanity) * 0.6f;
                loyal -= shift;
                ravenous += shift;
            }
        }
        if (HangedManUtil.isInShadow(entity, 4)) loyal += 0.08f;
        float roll = random.nextFloat();
        if (roll < Math.max(0.05f, ravenous)) return ShadowStalkerEntity.RAVENOUS;
        if (roll < Math.max(0.05f, ravenous) + Math.max(0.1f, 1 - loyal - ravenous)) return ShadowStalkerEntity.NEUTRAL;
        return ShadowStalkerEntity.LOYAL;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Vec3 look = entity.getLookAngle();
        Vec3 base = entity.position().add(look.x * 3, 0, look.z * 3);
        BlockPos column = BlockPos.containing(base);
        int top = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
        double y = Math.abs(top - entity.getY()) < 4 ? top : entity.getY();
        Vec3 spawn = new Vec3(base.x, y, base.z);

        int disposition = entity instanceof Player ? rollDisposition(entity) : ShadowStalkerEntity.LOYAL;
        int lifetime = 20 * (75 + Math.max(0, 7 - HangedManUtil.seq(entity)) * 20);
        float damage = baseDamage;

        FxHandler.play(serverLevel, "shadow_rift", spawn, 1.0);
        serverLevel.playSound(null, BlockPos.containing(spawn), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 1f, 0.8f);
        if (entity instanceof Player player) {
            player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.01f, player);
            String key = switch (disposition) {
                case ShadowStalkerEntity.RAVENOUS -> "ability.lotmcraft.summon_shadows.ravenous";
                case ShadowStalkerEntity.NEUTRAL -> "ability.lotmcraft.summon_shadows.neutral";
                default -> "ability.lotmcraft.summon_shadows.loyal";
            };
            int color = disposition == ShadowStalkerEntity.RAVENOUS ? 0xFF4A4A : disposition == ShadowStalkerEntity.NEUTRAL ? 0xA8B4C4 : HangedManUtil.SHADOW_COLOR;
            ServerScheduler.scheduleDelayed(20, () -> AbilityUtil.sendActionBar(player, Component.translatable(key).withColor(color)), serverLevel);
        }
        ServerScheduler.scheduleDelayed(6, () -> summon(serverLevel, entity, spawn, disposition, lifetime, damage), serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
