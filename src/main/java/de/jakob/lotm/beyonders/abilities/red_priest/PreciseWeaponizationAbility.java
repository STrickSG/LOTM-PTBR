package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.red_priest.weaponize.Payload;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.ThrownWeaponEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenPreciseWeaponizationPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class PreciseWeaponizationAbility extends Ability {

    public static final String ID = "precise_weaponization_ability";
    public static final int MAX_DISTANCE = 500;
    private static final int STRIKE_COOLDOWN = 20 * 30;
    private static final int FAILED_COOLDOWN = 20 * 10;

    public PreciseWeaponizationAbility(String id) {
        super(id, 1);
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        hasOptimalDistance = false;
        baseDamage = 26.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    private static float strikeCost(int seq) {
        return switch (Math.max(0, Math.min(4, seq))) {
            case 4 -> 500f;
            case 3 -> 800f;
            case 2 -> 1200f;
            case 1 -> 1800f;
            default -> 2600f;
        };
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (player.getMainHandItem().isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.precise_weaponization.empty_hand").withColor(0xFFff124d));
            return;
        }
        PacketHandler.sendToPlayer(player, new OpenPreciseWeaponizationPacket());
    }

    public static void launch(ServerPlayer player, int x, int z) {
        if (!(LOTMCraft.abilityHandler.getById(ID) instanceof PreciseWeaponizationAbility ability) || !ability.hasAbility(player, false)) return;
        AbilityCooldownComponent cooldowns = player.getData(ModAttachments.COOLDOWN_COMPONENT);
        if (cooldowns.isOnCooldown(ID) || !player.isAlive()) return;

        ServerLevel level = player.serverLevel();
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            fail(player, "ability.lotmcraft.precise_weaponization.empty_hand");
            return;
        }
        double distance = Math.sqrt(Math.pow(x + 0.5 - player.getX(), 2) + Math.pow(z + 0.5 - player.getZ(), 2));
        if (distance > MAX_DISTANCE) {
            fail(player, "ability.lotmcraft.precise_weaponization.too_far");
            return;
        }
        int seq = BeyonderData.getSequence(player);
        float cost = strikeCost(seq);
        if (!player.hasInfiniteMaterials()) {
            if (BeyonderData.getSpirituality(player) < cost) {
                fail(player, "ability.lotmcraft.precise_weaponization.no_spirituality");
                return;
            }
            BeyonderData.reduceSpirituality(player, cost);
        }

        ItemStack thrown = player.hasInfiniteMaterials() ? held.copyWithCount(1) : held.split(1);
        BlockPos head = BlockPos.containing(player.getEyePosition());
        if (!level.canSeeSky(head)) {
            blowRoof(level, player, head);
            setCooldown(player, FAILED_COOLDOWN);
            return;
        }

        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.5f, 0.6f);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.2f, 0.5f);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 2, player.getZ(), 30, 0.2, 1.5, 0.2, 0.08);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        setCooldown(player, STRIKE_COOLDOWN);

        float damage = ability.baseDamage * ability.damageScale(player) * (float) BeyonderData.getMultiplier(player) * Payload.weight(thrown) * 1.5f;

        int flight = 30 + (int) (distance / 8);
        ServerScheduler.scheduleDelayed(flight, () -> strike(level, player, thrown, x, z, damage), level);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.precise_weaponization.launched", x, z, flight / 20).withColor(0xFFd9ae5b));
    }

    private static void strike(ServerLevel level, ServerPlayer player, ItemStack thrown, int x, int z, float damage) {
        level.getChunk(x >> 4, z >> 4);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        ThrownWeaponEntity projectile = new ThrownWeaponEntity(level, player, thrown, ThrownWeaponEntity.Mode.ARTILLERY, 1f, damage);
        projectile.setPos(x + 0.5, surface + 90, z + 0.5);
        projectile.setDeltaMovement(new Vec3(0, -3.5, 0));
        projectile.forceChunk(level);
        level.addFreshEntity(projectile);
        level.playSound(null, new BlockPos(x, surface, z), SoundEvents.PHANTOM_SWOOP, SoundSource.PLAYERS, 3f, 0.5f);
    }

    private static void blowRoof(ServerLevel level, ServerPlayer player, BlockPos head) {
        BlockPos roof = head.above();
        for (int i = 0; i < 64 && level.getBlockState(roof).getCollisionShape(level, roof).isEmpty(); i++) roof = roof.above();
        boolean griefing = BeyonderData.isGriefingEnabled(player);
        level.explode(player, roof.getX() + 0.5, roof.getY() + 0.5, roof.getZ() + 0.5, 3f,
                griefing ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        fail(player, "ability.lotmcraft.precise_weaponization.roof");
    }

    private static void setCooldown(ServerPlayer player, int ticks) {
        player.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(ID, ticks);
        AbilityCooldownComponent.syncToClient(player);
    }

    private static void fail(ServerPlayer player, String key) {
        AbilityUtil.sendActionBar(player, Component.translatable(key).withColor(0xFFff124d));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}
