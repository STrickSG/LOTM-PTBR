package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.MemorizedRitualsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.beyonders.rituals.RitualMemory;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RitualisticMagicAbility extends PassiveAbility {

    public static final List<ResourceLocation> RITUALS = List.of(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "white_candle_vigil"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "offering_to_the_true_kin"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "listening_beyond_the_veil"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "pact_of_the_lurking_shadow"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "rose_communion")
    );

    public RitualisticMagicAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 9));
    }

    @Override
    public void onPassiveAbilityGained(LivingEntity entity, ServerLevel serverLevel) {
        teach(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || entity.tickCount % 100 >= 5) return;
        teach(entity);
    }

    private static void teach(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !HangedManUtil.PATHWAY.equals(BeyonderData.getPathway(player))) return;
        int sequence = BeyonderData.getSequence(player);
        MemorizedRitualsComponent memorized = player.getData(ModAttachments.MEMORIZED_RITUALS);
        for (ResourceLocation id : RITUALS) {
            if (memorized.hasMemorized(id)) continue;
            RitualRecipe ritual = RitualMemory.lookup(id);
            if (ritual != null && ritual.conditions().minSequence() >= sequence) {
                RitualMemory.memorize(player, id);
            }
        }
    }
}
