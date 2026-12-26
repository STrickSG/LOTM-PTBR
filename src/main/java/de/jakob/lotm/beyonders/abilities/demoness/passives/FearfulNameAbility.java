package de.jakob.lotm.beyonders.abilities.demoness.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FearfulNameAbility extends PassiveAbility {

    public static final String ID = "fearful_name_ability";

    public FearfulNameAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 2));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        String message = event.getRawText().toLowerCase(Locale.ROOT);
        speaker.server.execute(() -> {
            PassiveAbility passive = PassiveAbilityHandler.getById(ID);
            if (passive == null) return;
            for (ServerPlayer named : speaker.server.getPlayerList().getPlayers()) {
                if (named == speaker || !passive.shouldApplyTo(named) || AllyUtil.areAllies(named, speaker)) continue;
                String name = named.getGameProfile().getName().toLowerCase(Locale.ROOT);
                if (!Pattern.compile("(?<![a-z0-9_])" + Pattern.quote(name) + "(?![a-z0-9_])").matcher(message).find()) continue;
                strike(named, speaker);
            }
        });
    }

    private static void strike(ServerPlayer demoness, ServerPlayer speaker) {
        int demonessSeq = BeyonderData.getSequence(demoness);
        int speakerSeq = DemonessUtil.sequenceOf(speaker);
        if (speakerSeq < demonessSeq) return;
        double resistance = AbilityUtil.getSequenceResistanceFactor(demonessSeq, speakerSeq);
        int ticks = (int) (20 * 20 * (1 - resistance));
        int amplifier = speakerSeq >= 5 ? 2 : speakerSeq >= 3 ? 1 : 0;
        speaker.addEffect(FearResistanceAbility.weaken(speaker, new MobEffectInstance(ModEffects.FEAR, Math.max(60, ticks), amplifier, false, true, true)));
        speaker.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(0.04f * FearResistanceAbility.factor(speaker), speaker, demonessSeq, speakerSeq);
        speaker.playNotifySound(SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.HOSTILE, 1f, 0.6f);
        Catastrophe.mark(speaker);
        DemonessUtil.msg(speaker, "ability.lotmcraft.fearful_name.feared", demoness.getName());
        DemonessUtil.msg(demoness, "ability.lotmcraft.fearful_name.spoken", speaker.getName());
    }
}
