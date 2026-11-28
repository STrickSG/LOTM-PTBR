package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class MatterAuthorityAbility extends SelectableAbility {
    private static final double BOMB_SPEED = 5;
    private static final int BOMB_TICKS = 36;
    private static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(0.2f, 0.45f, 1f), 1.4f);

    public MatterAuthorityAbility(String id) {
        super(id, 2, "explosion");
        optimalDistance = 20.0f;
        canBeShared = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f));

        baseDamage = 10f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.matter_authority.matter_bomb"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (abilityIndex == 0) matterBomb(serverLevel, entity);
    }

    private BlockState heldBlock(LivingEntity entity) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = entity.getItemInHand(hand);
            if (stack.getItem() instanceof BlockItem blockItem) {
                if (entity instanceof Player player && !player.isCreative()) stack.shrink(1);
                return blockItem.getBlock().defaultBlockState();
            }
        }
        return entity instanceof Player ? null : Blocks.STONE.defaultBlockState();
    }

    private void matterBomb(ServerLevel level, LivingEntity entity) {
        BlockState block = heldBlock(entity);
        if (block == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.matter_authority.no_block").withColor(0xFF4a23e8));
            return;
        }

        float damage = baseDamage * 1.5f;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        Vec3 direction = entity.getLookAngle().normalize();
        Vec3[] position = {entity.getEyePosition().add(direction.scale(1.5))};
        Set<UUID> hit = new HashSet<>();
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, block);

        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3f, 1.4f);
        Vec3 start = position[0], end = start.add(direction.scale(BOMB_SPEED * BOMB_TICKS));
        EffectManager.playEffect(EffectIds.MATTER_BOMB, start.x, start.y, start.z, level, null, false,
                EffectParams.directionWithParams(BOMB_TICKS, start.x, start.y, start.z, end.x, end.y, end.z, net.minecraft.world.level.block.Block.getId(block)));

        ServerScheduler.scheduleForDuration(0, 1, BOMB_TICKS, () -> {
            Vec3 from = position[0];
            Vec3 to = from.add(direction.scale(BOMB_SPEED));
            for (double d = 0; d <= BOMB_SPEED; d += 0.5) {
                Vec3 point = from.add(direction.scale(d));
                if (d % 1.0 == 0) level.sendParticles(particle, point.x, point.y, point.z, 1, 0.3, 0.3, 0.3, 0.1);
                if (griefing) {
                    for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(point.add(-1.2, -1.2, -1.2)), BlockPos.containing(point.add(1.2, 1.2, 1.2)))) {
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || pos.getCenter().distanceToSqr(point) > 1.44 * 1.44) continue;
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
                for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, point, 1.8)) {
                    if (!hit.add(target.getUUID())) continue;
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, entity), damage);
                    target.setDeltaMovement(direction.scale(3).add(0, 0.6, 0));
                    target.hurtMarked = true;
                    FxHandler.play(level, "explosion", target.position().add(0, target.getBbHeight() / 2, 0), 1.2);
                }
            }
            level.playSound(null, BlockPos.containing(to), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5f, 1.6f);
            position[0] = to;
        }, () -> FxHandler.play(level, "explosion", position[0], 2), level);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 40)) return -1;
        return npcHasSub(entity, 0) ? 0 : -1;
    }
}
