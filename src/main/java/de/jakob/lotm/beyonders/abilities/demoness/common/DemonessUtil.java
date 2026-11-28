package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.MirrorKingdomEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.Random;
import java.util.Set;

public final class DemonessUtil {

    public static final String PATHWAY = "demoness";
    public static final int COLOR = 0xFFB15CE6;
    public static final int FLAME_COLOR = 0xFF7A3FA8;
    public static final int FROST_COLOR = 0xFF9FD8FF;
    public static final int PLAGUE_COLOR = 0xFF9DB04A;
    public static final int CHARM_COLOR = 0xFFF27AC8;

    public static final Set<String> FATE_SENSITIVE = Set.of("wheel_of_fortune", "error", "fool");

    private static final Random RANDOM = new Random();
    private static final String GARBLE = "⍟⌬⏃⏚⍜⎎⊑⟒⌇⋔⍙☊⟟⏁⍀⌰⎅⟊⌖⏆";

    private DemonessUtil() {
    }

    public static void msg(LivingEntity entity, String key, Object... args) {
        AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(COLOR));
    }

    public static void msg(LivingEntity entity, int color, String key, Object... args) {
        AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(color));
    }

    public static boolean isDemoness(LivingEntity entity, int maxSequence) {
        return PATHWAY.equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= maxSequence;
    }

    public static boolean isMirrorBlock(BlockState state) {
        return state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES) || state.is(BlockTags.ICE);
    }

    public static boolean isMirror(Level level, BlockPos pos) {
        return isMirrorBlock(level.getBlockState(pos)) || (!level.getBlockState(pos).isAir() && MirrorKingdomEntity.covers(level, pos));
    }

    @Nullable
    public static BlockPos lookedAtMirror(LivingEntity entity, double range) {
        Vec3 eye = entity.getEyePosition();
        BlockHitResult hit = entity.level().clip(new ClipContext(eye, eye.add(entity.getLookAngle().scale(range)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, entity));
        if (hit.getType() == HitResult.Type.BLOCK && isMirror(entity.level(), hit.getBlockPos())) {
            return hit.getBlockPos();
        }
        return null;
    }

    @Nullable
    public static BlockPos nearestMirror(ServerLevel level, Vec3 center, int radius) {
        BlockPos origin = BlockPos.containing(center);
        if (MirrorKingdomEntity.covers(level, origin) && !level.getBlockState(origin.below()).isAir()) return origin.below();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int dy = -radius; dy <= radius; dy++) {
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance >= bestDistance || distance > radius * radius) continue;
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) continue;
                    if (isMirrorBlock(level.getBlockState(cursor))) {
                        bestDistance = distance;
                        best = cursor.immutable();
                    }
                }
            }
        }
        return best;
    }

    public static boolean isPhysical(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypes.FALLING_BLOCK) || source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.FALLING_STALACTITE) || source.is(DamageTypes.STING) || source.is(DamageTypes.CRAMMING)
                || source.is(DamageTypes.FLY_INTO_WALL) || source.is(ModDamageTypes.IMPACT);
    }

    public static boolean isFemaleEligible(LivingEntity entity) {
        String pathway = BeyonderData.getPathway(entity);
        int sequence = BeyonderData.getSequence(entity);
        if (PATHWAY.equals(pathway) && sequence <= 7) return true;
        if ("mother".equals(pathway) && sequence <= 2) return true;
        if ("moon".equals(pathway) && sequence <= 1) return true;
        if (entity instanceof Player player) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic) {
                    String path = characteristic.getPathway();
                    if (PATHWAY.equals(path) || "mother".equals(path) || "moon".equals(path)) return true;
                }
            }
        }
        return false;
    }

    public static boolean isFateSensitive(LivingEntity entity) {
        return BeyonderData.isBeyonder(entity) && FATE_SENSITIVE.contains(BeyonderData.getPathway(entity));
    }

    public static String garble(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            out.append(Character.isWhitespace(c) ? c : GARBLE.charAt(RANDOM.nextInt(GARBLE.length())));
        }
        return out.toString();
    }

    public static int sequenceOf(LivingEntity entity) {
        return BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity) : 10;
    }

    public static boolean outclasses(int casterSeq, LivingEntity target) {
        return AbilityUtil.isTargetSignificantlyStronger(casterSeq, BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10);
    }
}
