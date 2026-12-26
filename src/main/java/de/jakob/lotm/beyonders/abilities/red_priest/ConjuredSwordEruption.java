package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PriestFlameVariants;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AnimationUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ConjuredSwordEruption {

    private static final int SWORD_COOLDOWN = 20 * 8;
    private static final float[] WAVE_RADII = {2.5f, 4.75f, 7f};
    private static final int[] WAVE_DELAY = {6, 10, 14};

    private ConjuredSwordEruption() {
    }

    public static boolean unlocked(LivingEntity entity) {
        return "red_priest".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= 4;
    }

    private static float cost(int seq) {
        return switch (Math.max(0, Math.min(4, seq))) {
            case 4 -> 150f;
            case 3 -> 300f;
            case 2 -> 600f;
            case 1 -> 1000f;
            default -> 1500f;
        };
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().is(ModItems.CONJURED_SWORD)) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || !unlocked(player)) return;
        if (player.getCooldowns().isOnCooldown(event.getItemStack().getItem())) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        ServerLevel level = player.serverLevel();
        if (AbilityUtil.distanceToGround(level, player) > 2.5) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.conjure.eruption_needs_ground").withColor(0xFFff124d));
            return;
        }
        int seq = BeyonderData.getSequence(player);
        float cost = cost(seq);
        if (!player.hasInfiniteMaterials()) {
            if (BeyonderData.getSpirituality(player) < cost) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.conjure.eruption_no_spirituality").withColor(0xFFff124d));
                return;
            }
            BeyonderData.reduceSpirituality(player, cost);
        }
        player.getCooldowns().addCooldown(event.getItemStack().getItem(), SWORD_COOLDOWN);
        erupt(level, player, seq);
    }

    private static void erupt(ServerLevel level, ServerPlayer player, int seq) {
        AnimationUtil.playAnimation(player, "plant_sword");
        Vec3 center = player.position();
        float scale = (float) Math.min(1.6, BeyonderData.getMultiplier(player));
        float damage = (26.5f + 5f * (4 - Math.min(4, seq))) * scale;
        boolean griefing = BeyonderData.isGriefingEnabled(player);
        String color = switch (PriestFlameVariants.byId(seq)) {
            case WHITE, WHITISH_RED -> "white";
            case WHITISH_BLUE, AZURE -> "blue";
            case VIOLENT, AZURE_VIOLENT, DARK -> "purple";
            default -> "red";
        };

        level.playSound(null, BlockPos.containing(center), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6f, 0.5f);
        Set<UUID> struck = new HashSet<>();
        ServerScheduler.scheduleDelayed(WAVE_DELAY[0] - 2, () -> FxHandler.play(level, "sword_eruption_" + color, center, scale), level);
        for (int wave = 0; wave < WAVE_RADII.length; wave++) {
            float radius = WAVE_RADII[wave] * scale;
            float inner = wave == 0 ? 0 : WAVE_RADII[wave - 1] * scale;
            ServerScheduler.scheduleDelayed(WAVE_DELAY[wave], () -> {
                level.playSound(null, BlockPos.containing(center), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.4f, 0.55f);
                for (LivingEntity victim : AbilityUtil.getNearbyEntities(player, level, center, radius)) {
                    if (!struck.add(victim.getUUID())) continue;
                    victim.hurt(Destruction.source(level, ModDamageTypes.FIRE, player, victim), damage);

                    victim.igniteForSeconds(6);
                    Vec3 push = victim.position().subtract(center).multiply(1, 0, 1);
                    push = push.lengthSqr() < 1.0e-4 ? new Vec3(0, 0.7, 0) : push.normalize().scale(0.45).add(0, 0.65, 0);
                    victim.setDeltaMovement(victim.getDeltaMovement().add(push));
                    victim.hurtMarked = true;
                }
                if (griefing) igniteRing(level, center, inner, radius);
            }, level);
        }
    }

    private static void igniteRing(ServerLevel level, Vec3 center, float inner, float outer) {
        for (BlockPos pos : AbilityUtil.getBlocksInCircle(level, center, outer)) {
            double d = Math.sqrt(pos.distToCenterSqr(center.x, pos.getY() + 0.5, center.z));
            if (d < inner || level.random.nextFloat() > 0.3f) continue;
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos at = pos.offset(0, dy, 0);
                if (level.getBlockState(at).isAir() && BaseFireBlock.canBePlacedAt(level, at, net.minecraft.core.Direction.UP)) {
                    level.setBlockAndUpdate(at, BaseFireBlock.getState(level, at));
                    break;
                }
            }
        }
    }
}
