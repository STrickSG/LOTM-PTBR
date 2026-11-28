package de.jakob.lotm.effect;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.EffectCure;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public class GestationEffect extends MobEffect {
    public static final String STRAIN = LOTMCraft.MOD_ID + "_gestation_strain";
    public static final int EXPEL_TICKS = 60;

    public GestationEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }

    @Override
    public void fillEffectCures(@NotNull Set<EffectCure> cures, @NotNull MobEffectInstance instance) {
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) return true;

        if (entity.tickCount % 40 == 0) {
            level.playSound(null, entity.blockPosition(), SoundEvents.SNIFFER_EGG_CRACK, SoundSource.HOSTILE, 0.35f, 0.5f);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()),
                    entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
        }

        if (!(entity instanceof ServerPlayer player)) return true;

        var data = player.getPersistentData();
        int strain = data.getInt(STRAIN);
        strain = player.isShiftKeyDown() && player.onGround() ? strain + 1 : Math.max(0, strain - 2);
        data.putInt(STRAIN, strain);

        if (strain >= EXPEL_TICKS) {
            data.remove(STRAIN);
            player.hurt(player.damageSources().generic(), player.getMaxHealth() * 0.25f);
            level.playSound(null, player.blockPosition(), SoundEvents.SNIFFER_EGG_HATCH, SoundSource.PLAYERS, 1f, 0.6f);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 12, 0.3, 0.3, 0.3, 0.1);
            player.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable("effect.lotmcraft.gestation.expelled").withColor(0x8abd93)));
            return false;
        }

        MobEffectInstance self = player.getEffect(ModEffects.GESTATION);
        int seconds = self == null ? 0 : self.getDuration() / 20;
        Component text = strain > 0
                ? Component.translatable("effect.lotmcraft.gestation.straining", strain * 100 / EXPEL_TICKS)
                : Component.translatable("effect.lotmcraft.gestation.hint", seconds);
        if (player.tickCount % 5 == 0)
            player.connection.send(new ClientboundSetActionBarTextPacket(text.copy().withColor(0xd9826b)));
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
