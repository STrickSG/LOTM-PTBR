package de.jakob.lotm.beyonders.abilities.fool;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.death.passives.AbsoluteDeathAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.justiciar.ImprisonAbility;
import de.jakob.lotm.beyonders.abilities.darkness.SwordOfDarknessAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.twilight_giant.TwilightSwordAbility;
import de.jakob.lotm.beyonders.acting.method.FightTracker;
import de.jakob.lotm.events.ProhibitionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.events.ProhibitionHandler;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class PaperFigurineSubstituteAbility extends Ability {

    private static final HashMap<UUID, Integer> figurineNumbers = new HashMap<>();

    public PaperFigurineSubstituteAbility(String id) {
        super(id, 10f);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 3, 4, 8, 8, 9, 10, 10));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(30000f, 12000f, 5000f, 2500f, 2275f, 1660f, 1400f, 1300f));

    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("fool", 7));
    }

    @Override
    public float getSpiritualityCost() {
        return 20;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide) {
            if(entity instanceof Player player)
                player.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1);
            return;
        }

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);

        int max = getMax(entitySeq);
        int stock = figurineNumbers.getOrDefault(entity.getUUID(), 0);
        if(!SubstitutionHelper.mayPrepare(getId(), entity, stock, max)) {
            AbilityUtil.sendActionBar(entity, Component.
                    translatable("ability.lotmcraft.paper_figure_substitute_ability.out_of_slots")
                    .withColor(getColorForPathway("fool")));
            return;
        }

        figurineNumbers.put(entity.getUUID(), stock + 1);
        SubstitutionHelper.recordPrepared(getId(), entity);

        if(entity instanceof Player player) {
            player.addItem(new ItemStack(ModItems.PAPER_FIGURINE_SUBSTITUTE.get()));
        }
    }

    private static int getMax(int seq){
        return switch (seq){
          case 7 -> 5;
          case 6 -> 6;
          case 5 -> 7;
          case 4 -> 10;
          case 3 -> 12;
          case 2 -> 15;
          case 1 -> 17;
          case 0 -> 20;
            default -> 0;
        };
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void takeDamage(LivingDamageEvent.Pre event) {
        if (!figurineNumbers.containsKey(event.getEntity().getUUID())) return;
        if (SubstitutionHelper.bypassed(event.getEntity())) return;

        if (event.getSource().is(ModDamageTypes.LOOSING_CONTROL)) {
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker && TwilightSwordAbility.holds(attacker) || SwordOfDarknessAbility.strikes(event.getSource())) return;

        LivingEntity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel sl && ProhibitionHandler.isInStandInsZone(entity.position(), sl, BeyonderData.getSequence(entity))) return;
        if (AbsoluteDeathAbility.isEffectedByAbsoluteDeath(entity)) return;
        if (MoonUtil.isMoon(entity) && MoonUtil.moonPowersSealed(entity)) return;

        int num = figurineNumbers.get(event.getEntity().getUUID());

        if (num <= 0) return;
        if (de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.substitutesForbidden(entity)) return;

        // skip damage canceling if the damage was lower than 10% of the player's max health, or if the attack was not fatal
        if (!(event.getNewDamage() / entity.getMaxHealth() >= 0.1)
                && !(entity.getHealth() - event.getOriginalDamage() <= 0)) return;

        figurineNumbers.put(event.getEntity().getUUID(), num - 1);
        event.setNewDamage(0);
        if (entity instanceof ServerPlayer serverPlayer) {
            FightTracker.dodged(serverPlayer, "paper_figurine", event.getSource().getEntity());
        }

        Vec3 pos = entity.position();
        Level level = entity.level();

        Random r = new Random();
        Vec3 newPos = pos.add(r.nextDouble(-7, 7), r.nextDouble(-1, 3), r.nextDouble(-7, 7));

        for (int i = 0; i < 65; i++) {
            if (level.getBlockState(BlockPos.containing(newPos.x, newPos.y, newPos.z)).isAir())
                break;

            newPos = pos.add(r.nextDouble(-7, 7), r.nextDouble(-1, 3), r.nextDouble(-7, 7));
        }

        entity.teleportTo(newPos.x, newPos.y, newPos.z);
        SubstitutionHelper.playSubstitution((ServerLevel) level, entity, "paper_substitute", pos, entity.position());

        if (entity instanceof Player player) {
            int index = player.getInventory().findSlotMatchingItem(new ItemStack(ModItems.PAPER_FIGURINE_SUBSTITUTE.get()));
            if (index != -1)
                player.getInventory().removeItem(index, 1);
        }

        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 2, .7f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, .6f, 1);
    }

    public static void setFigurineNumber(UUID uuid, int number) {
        figurineNumbers.put(uuid, number);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        return SubstitutionHelper.npcShouldPrepare(getId(), entity, figurineNumbers.getOrDefault(entity.getUUID(), 0), getMax(seq));
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return SubstitutionHelper.npcPreparePriority(figurineNumbers.getOrDefault(entity.getUUID(), 0));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if(!(event.getEntity() instanceof Player)) figurineNumbers.remove(event.getEntity().getUUID());
    }
}
