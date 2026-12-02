package de.jakob.lotm.beyonders.abilities.error;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteRules;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteState;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ParasitismAbility extends SelectableAbility {

    public ParasitismAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeUsedWhileControlling = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("error", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        // charged by hand when parasitizing, so leaving a host never depends on spirituality
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.parasitism.enter",
                "ability.lotmcraft.parasitism.deepen",
                "ability.lotmcraft.parasitism.siphon",
                "ability.lotmcraft.parasitism.abandon"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        switch (abilityIndex) {
            case 0 -> enterOrLeave(player);
            case 1 -> ParasiteManager.startTransformation(player);
            case 2 -> ParasiteManager.siphon(player);
            case 3 -> {
                if (ParasiteApi.state(player).vessel) ParasiteManager.abandonVessel(player, false);
                else ParasiteManager.bar(player, "ability.lotmcraft.parasitism.no_vessel", ParasiteManager.WARN_COLOR);
            }
            default -> {
            }
        }
    }

    private void enterOrLeave(ServerPlayer player) {
        ParasiteState state = ParasiteApi.state(player);
        if (state.isHidden()) {
            ParasiteManager.leaveHost(player, "ability.lotmcraft.parasitism.left");
            return;
        }
        if (state.isSpectating()) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.return_first", ParasiteManager.WARN_COLOR);
            return;
        }

        LivingEntity target = AbilityUtil.getTargetEntity(player, (int) ParasiteRules.MAIN_RANGE, 1.5f);
        if (target == null && BeyonderData.getSequence(player) <= 2 && toggleArtifact(player)) return;
        if (target == null) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.no_target", ParasiteManager.WARN_COLOR);
            return;
        }

        float cost = ParasiteRules.MAIN_SPIRITUALITY * BeyonderData.getSpiritualityCostMultiplier();
        if (!player.hasInfiniteMaterials() && BeyonderData.getSpirituality(player) < cost) {
            ParasiteManager.bar(player, "ability.lotmcraft.parasitism.no_spirituality", ParasiteManager.WARN_COLOR);
            return;
        }
        if (!player.hasInfiniteMaterials()) BeyonderData.reduceSpirituality(player, cost);
        ParasiteManager.tryParasitize(player, target);
    }

    /** Sequence 2: worms move into (or out of) the sealed artifact in the off hand, dulling its negative effects. */
    private boolean toggleArtifact(ServerPlayer player) {
        ItemStack offhand = player.getOffhandItem();
        if (!(offhand.getItem() instanceof SealedArtifactItem)) return false;
        boolean already = ParasiteApi.isArtifactParasitizedBy(offhand, player);
        CustomData.update(DataComponents.CUSTOM_DATA, offhand, tag -> {
            if (already) tag.remove(ParasiteApi.ARTIFACT_TAG);
            else tag.putUUID(ParasiteApi.ARTIFACT_TAG, player.getUUID());
        });
        player.level().playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 0.8f, 0.7f);
        ParasiteManager.bar(player, already ? "ability.lotmcraft.parasitism.artifact_left" : "ability.lotmcraft.parasitism.artifact_entered",
                ParasiteManager.COLOR);
        return true;
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
