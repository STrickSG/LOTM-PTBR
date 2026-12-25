package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HangedSacrificeAbility extends SelectableAbility {

    private static final long REAL_DAY = 24L * 60 * 60 * 1000;
    private static final long DEATH = 5L * 60 * 1000;
    private static final double RANGE = 64;

    public HangedSacrificeAbility(String id) {
        super(id, 5f, "sacrifice");
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.hanged_sacrifice.restoration", "ability.lotmcraft.hanged_sacrifice.guardianship"};
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }

    public static boolean isSacrificed(LivingEntity entity) {
        return HangedManUtil.data(entity).getSacrificeReturn() != null;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player) || isSacrificed(player)) return;
        HangedManComponent data = HangedManUtil.data(player);
        long now = System.currentTimeMillis();
        long wait = data.getLastSacrifice() + REAL_DAY - now;
        if (wait > 0) {
            long hours = wait / 3_600_000L, minutes = (wait / 60_000L) % 60;
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.hanged_sacrifice.exhausted", hours, minutes).withColor(0xC8243A));
            return;
        }

        LivingEntity chosen = null;
        if (selectedAbility == 1) {
            chosen = AbilityUtil.getTargetEntity(player, (int) RANGE, 2f, false, true);
            if (chosen == null || !HangedManUtil.isFollower(player, chosen)) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.hanged_sacrifice.no_ally").withColor(0xC8243A));
                return;
            }
        }

        data.setLastSacrifice(now);
        FxHandler.play(serverLevel, "sacrifice", player.position(), 1);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 1.5f, 0.4f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2f, 0.5f);
        serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("ability.lotmcraft.hanged_sacrifice.broadcast", player.getDisplayName()).withColor(0x8A1A2A), false);

        if (chosen != null) {
            HangedManComponent ward = HangedManUtil.data(chosen);
            ward.setWarded(true);
            FxHandler.play(serverLevel, "sacrifice_bless", chosen.position(), FxHandler.bodyScale(chosen));
            if (chosen instanceof Player ally) {
                AbilityUtil.sendActionBar(ally, Component.translatable("ability.lotmcraft.hanged_sacrifice.warded", player.getDisplayName()).withColor(0xE6D6FF));
            }
        } else {
            for (LivingEntity ally : serverLevel.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
                    other -> other.isAlive() && HangedManUtil.isFollower(player, other))) {
                restore(serverLevel, ally);
            }
        }
        die(serverLevel, player);
    }

    public static void restore(ServerLevel level, LivingEntity entity) {
        entity.setHealth(entity.getMaxHealth());
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance effect : entity.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) harmful.add(effect);
        }
        harmful.forEach(effect -> entity.removeEffect(effect.getEffect()));
        entity.clearFire();
        entity.setAirSupply(entity.getMaxAirSupply());
        HangedManCurses.end(entity.getUUID());
        HangedManComponent data = HangedManUtil.data(entity);
        data.setDepravity(0f, level.getGameTime());
        data.setMutation(0, 0);
        data.sync(entity);
        DegenerateNatureAbility.cleanse(level, entity);
        SeedOfFilthAbility.cleanse(level, entity);
        if (entity instanceof Player player) {
            player.getData(ModAttachments.SANITY_COMPONENT).setSanityAndSync(1f, player);
            player.getFoodData().eat(20, 20f);
        }
        FxHandler.play(level, "sacrifice_bless", entity.position(), FxHandler.bodyScale(entity));
    }

    public static boolean tryWard(ServerLevel level, LivingEntity entity) {
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.isWarded()) return false;
        data.setWarded(false);
        restore(level, entity);
        level.playSound(null, entity.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.2f, 0.6f);
        if (entity instanceof Player player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.hanged_sacrifice.ward_used").withColor(0xE6D6FF));
        }
        return true;
    }

    private static void die(ServerLevel level, ServerPlayer player) {
        ToggleAbility.cleanUp(level, player);
        CompoundTag back = new CompoundTag();
        back.putLong("at", System.currentTimeMillis() + DEATH);
        back.putString("dim", level.dimension().location().toString());
        back.putDouble("x", player.getX());
        back.putDouble("y", player.getY());
        back.putDouble("z", player.getZ());
        back.putInt("mode", player.gameMode.getGameModeForPlayer().getId());
        HangedManComponent data = HangedManUtil.data(player);
        data.setSacrificeReturn(back);
        FxHandler.play(level, "blood_melt", player.position(), FxHandler.bodyScale(player));
        player.setGameMode(GameType.SPECTATOR);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.hanged_sacrifice.dead").withColor(0x8A1A2A));
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 20 != 0) return;
        HangedManComponent data = HangedManUtil.data(player);
        CompoundTag back = data.getSacrificeReturn();
        if (back == null) return;
        long left = back.getLong("at") - System.currentTimeMillis();
        if (left > 0) {
            if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) player.setGameMode(GameType.SPECTATOR);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.hanged_sacrifice.returning", left / 60_000L, (left / 1000L) % 60)
                    .withColor(0x8A1A2A));
            return;
        }
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(back.getString("dim")));
        ServerLevel target = player.server.getLevel(dim);
        if (target == null) target = player.server.overworld();
        Vec3 pos = new Vec3(back.getDouble("x"), back.getDouble("y"), back.getDouble("z"));
        data.setSacrificeReturn(null);
        player.teleportTo(target, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
        GameType mode = GameType.byId(back.getInt("mode"));
        player.setGameMode(mode == GameType.SPECTATOR ? GameType.SURVIVAL : mode);
        player.setHealth(player.getMaxHealth());
        FxHandler.play(target, "sacrifice_return", pos, FxHandler.bodyScale(player));
        target.playSound(null, player.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 1.5f, 0.6f);
        target.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.5f, 0.4f);
    }
}
