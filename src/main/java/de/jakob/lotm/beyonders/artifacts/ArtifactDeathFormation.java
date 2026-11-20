package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import de.jakob.lotm.data.ModDataComponents;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactDeathFormation {
    private ArtifactDeathFormation() {
    }

    private static ArtifactGenerator.Method methodOf(DamageSource source) {
        if (source.is(ModDamageTypes.CORRUPTION)) return ArtifactGenerator.Method.CORRUPTION;
        if (source.is(ModDamageTypes.LOOSING_CONTROL)) return ArtifactGenerator.Method.LOSING_CONTROL;
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        ArtifactGenerator.Method method = methodOf(event.getSource());
        if (method == null) return;

        ItemEntity baseEntity = null;
        for (ItemEntity drop : event.getDrops()) {
            if (!(drop.getItem().getItem() instanceof BeyonderCharacteristicItem) || ArtifactInfluenceHandler.isSealed(drop.getItem())) continue;
            if (baseEntity == null || ((BeyonderCharacteristicItem) drop.getItem().getItem()).getSequence()
                    < ((BeyonderCharacteristicItem) baseEntity.getItem().getItem()).getSequence()) baseEntity = drop;
        }
        if (baseEntity == null) return;

        ItemStack baseStack = baseEntity.getItem();
        ArtifactGenerator.Source base = ArtifactFormationHandler.sourceOf(baseStack);
        List<ItemStack> consumed = new ArrayList<>();
        consumed.add(baseStack.copyWithCount(1));
        baseStack.shrink(1);

        List<ArtifactGenerator.Source> additional = new ArrayList<>();
        List<ItemEntity> bondCandidates = new ArrayList<>();
        Iterator<ItemEntity> iterator = event.getDrops().iterator();
        while (iterator.hasNext()) {
            ItemEntity drop = iterator.next();
            ItemStack stack = drop.getItem();
            if (stack.isEmpty()) {
                iterator.remove();
                continue;
            }
            ArtifactGenerator.Source source = ArtifactFormationHandler.sourceOf(stack);
            if (source != null && source.sequence() >= base.sequence() && ArtifactGenerator.absorbable(base, source)) {
                for (int count = 0; count < stack.getCount(); count++) additional.add(source);
                consumed.add(stack.copy());
                iterator.remove();
                continue;
            }
            if (ArtifactFormationHandler.isCatalyst(stack)) bondCandidates.add(drop);
        }

        Random random = new Random(level.random.nextLong());
        ItemStack bonded = ItemStack.EMPTY;
        ItemEntity chosen = null;
        if (!bondCandidates.isEmpty()) {
            chosen = bondCandidates.get(random.nextInt(bondCandidates.size()));
            bonded = chosen.getItem().copyWithCount(1);
        }

        ItemStack artifact = ArtifactFormationHandler.createArtifact(base, additional, method, bonded, consumed, random);
        if (chosen != null && artifact.has(ModDataComponents.SEALED_ARTIFACT_BONDED)) {
            chosen.getItem().shrink(1);
            if (chosen.getItem().isEmpty()) event.getDrops().remove(chosen);
        }
        event.getDrops().add(new ItemEntity(level, player.getX(), player.getY(), player.getZ(), artifact));
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.6, 0.4, 0.03);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 1f, 0.5f);
    }
}
