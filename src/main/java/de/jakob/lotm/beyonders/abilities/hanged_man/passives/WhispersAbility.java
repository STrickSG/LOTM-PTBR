package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WhispersAbility extends PassiveAbility {

    private static final int WHISPER_LINES = 10;
    private static final Map<UUID, Long> NEXT_WHISPER = new ConcurrentHashMap<>();

    public WhispersAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 8));
    }

    public static boolean isHearing(LivingEntity entity) {
        if (!HangedManUtil.isHangedMan(entity, 8)) return false;
        if (BeyonderData.getSequence(entity) == 8) return true;
        return isActivelyListening(entity);
    }

    public static boolean isActivelyListening(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById("listening_ability") instanceof ToggleAbility listening && listening.isActiveForEntity(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (!isHearing(player)) return;

        long now = serverLevel.getGameTime();
        Long next = NEXT_WHISPER.get(player.getUUID());
        if (next == null) {
            NEXT_WHISPER.put(player.getUUID(), now + interval(serverLevel, player));
            return;
        }
        if (now < next) return;
        NEXT_WHISPER.put(player.getUUID(), now + interval(serverLevel, player));
        whisper(serverLevel, player);
    }

    private int interval(ServerLevel level, ServerPlayer player) {
        int base = 20 * (120 + random.nextInt(180));
        if (strongSourceNearby(level, player)) base /= 2;
        if (isActivelyListening(player)) base /= 2;
        if (HangedManUtil.isInShadow(player, 3)) base = (int) (base * 0.8f);
        return Math.max(20 * 20, base);
    }

    private static boolean strongSourceNearby(ServerLevel level, ServerPlayer player) {
        if (level.dimension().location().getPath().contains("forsaken")) return true;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(player, level, player.position(), 32)) {
            if (BeyonderData.isBeyonder(other) && BeyonderData.getSequence(other) <= 4) return true;
        }
        return false;
    }

    private void whisper(ServerLevel level, ServerPlayer player) {
        boolean strong = strongSourceNearby(level, player);
        SoundEvent sound = switch (random.nextInt(3)) {
            case 0 -> SoundEvents.SOUL_ESCAPE.value();
            case 1 -> SoundEvents.AMBIENT_CAVE.value();
            default -> SoundEvents.WARDEN_NEARBY_CLOSE;
        };
        player.playNotifySound(sound, SoundSource.AMBIENT, 0.9f, 0.45f + random.nextFloat() * 0.2f);
        player.playNotifySound(SoundEvents.SCULK_CLICKING, SoundSource.AMBIENT, 0.4f, 0.5f);

        MutableComponent line = Component.translatable("ability.lotmcraft.whispers.line_" + random.nextInt(WHISPER_LINES));
        MutableComponent text = Component.empty()
                .append(Component.literal("~ ").withStyle(ChatFormatting.DARK_PURPLE))
                .append(line.withStyle(ChatFormatting.ITALIC).withColor(0x9E86C8))
                .append(Component.literal(" ").withStyle(ChatFormatting.DARK_PURPLE))
                .append(Component.literal("xxxxxx").withStyle(ChatFormatting.OBFUSCATED, ChatFormatting.DARK_PURPLE));
        player.displayClientMessage(text, false);

        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        float cost = (strong ? 0.03f : 0.012f) * (isActivelyListening(player) ? 1.5f : 1f);
        sanity.decreaseSanityAndSync(cost, player);
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false));

        if (random.nextFloat() < (strong ? 0.15f : 0.08f)) {
            grantGift(player);
        }
    }

    private void grantGift(ServerPlayer player) {
        int duration = 20 * 60;
        switch (random.nextInt(5)) {
            case 0 -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1));
            case 1 -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 0));
            case 2 -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 0));
            case 3 -> player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, duration * 3, 0));
            default -> BeyonderData.incrementSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.3f);
        }
        player.displayClientMessage(Component.translatable("ability.lotmcraft.whispers.gift").withColor(0xC9A8FF), true);
    }

    @Override
    public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
        NEXT_WHISPER.remove(entity.getUUID());
    }
}
