package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.darkness.SwordOfDarknessAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.AbsoluteDeathAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.beyonders.abilities.twilight_giant.TwilightSwordAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.events.ProhibitionHandler;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MirrorSubstituteAbility extends SelectableAbility {

    private static final double ALLY_RANGE = 30;
    private static final double MARK_RANGE = 120;

    private static final HashMap<UUID, Integer> figurineNumbers = new HashMap<>();
    private static final Map<UUID, List<GlobalPos>> MARKED_MIRRORS = new ConcurrentHashMap<>();
    private static final Map<UUID, List<UUID>> ALLY_SUBSTITUTES = new ConcurrentHashMap<>();

    public MirrorSubstituteAbility(String id) {
        super(id, 10f);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 3, 4, 8, 8, 10, 11, 12));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9000f, 3800f, 2000f, 800f, 780f, 500f, 400f, 390f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    public float getSpiritualityCost() {
        return 20;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.mirror_substitution.mark",
                "ability.lotmcraft.mirror_substitution.create",
                "ability.lotmcraft.mirror_substitution.ally"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player)) selectedAbility = 1;
        switch (selectedAbility) {
            case 0 -> markMirror(serverLevel, entity);
            case 1 -> createSubstitute(serverLevel, entity);
            case 2 -> substituteForAlly(serverLevel, entity);
        }
    }

    private static int getMax(int seq) {
        return switch (seq) {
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

    private static int maxMarks(int seq) {
        return Math.max(2, Math.min(8, 9 - seq));
    }

    private void markMirror(ServerLevel level, LivingEntity entity) {
        BlockPos mirror = DemonessUtil.lookedAtMirror(entity, 24);
        if (mirror == null) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_substitution.no_mirror");
            return;
        }
        List<GlobalPos> marks = MARKED_MIRRORS.computeIfAbsent(entity.getUUID(), k -> new ArrayList<>());
        GlobalPos mark = GlobalPos.of(level.dimension(), mirror);
        if (marks.contains(mark)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_substitution.already_marked");
            return;
        }
        int max = maxMarks(AbilityUtil.getSeqWithArt(entity, this));
        if (marks.size() >= max) marks.remove(0);
        marks.add(mark);
        if (entity instanceof ServerPlayer player) {
            level.sendParticles(player, ParticleTypes.END_ROD, true, mirror.getX() + 0.5, mirror.getY() + 0.5, mirror.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.02);
        }
        level.playSound(null, mirror, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.5f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_substitution.marked", marks.size(), max);
    }

    private void createSubstitute(ServerLevel level, LivingEntity entity) {
        int max = getMax(AbilityUtil.getSeqWithArt(entity, this));
        int stock = figurineNumbers.getOrDefault(entity.getUUID(), 0);
        if (!SubstitutionHelper.mayPrepare(getId(), entity, stock, max)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.paper_figure_substitute_ability.out_of_slots")
                    .withColor(getColorForPathway("demoness")));
            return;
        }
        figurineNumbers.put(entity.getUUID(), stock + 1);
        SubstitutionHelper.recordPrepared(getId(), entity);
        if (entity instanceof Player player) player.addItem(new ItemStack(ModItems.MIRROR.get()));
        level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 1.2f);
    }

    private void substituteForAlly(ServerLevel level, LivingEntity entity) {
        ItemStack blood = entity.getItemInHand(InteractionHand.OFF_HAND);
        String owner = blood.is(ModItems.BLOOD) ? blood.getOrDefault(ModDataComponents.BLOOD_OWNER, "") : "";
        if (owner.isEmpty()) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_substitution.no_ally_blood");
            return;
        }
        Entity found = level.getEntity(UUID.fromString(owner));
        if (!(found instanceof LivingEntity ally) || ally == entity || !AllyUtil.areAllies(entity, ally)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_substitution.not_ally");
            return;
        }
        List<UUID> bound = ALLY_SUBSTITUTES.computeIfAbsent(ally.getUUID(), k -> new ArrayList<>());
        if (bound.size() >= Math.max(1, getMax(AbilityUtil.getSeqWithArt(entity, this)) / 3)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_substitution.ally_full");
            return;
        }
        blood.shrink(1);
        bound.add(entity.getUUID());
        level.sendParticles(ParticleTypes.END_ROD, ally.getX(), ally.getY() + ally.getBbHeight() * 0.5, ally.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, ally.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.3f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_substitution.ally_bound", ally.getName(), bound.size());
        DemonessUtil.msg(ally, "ability.lotmcraft.mirror_substitution.ally_received", entity.getName());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void takeDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;
        UUID id = entity.getUUID();
        boolean hasAny = figurineNumbers.getOrDefault(id, 0) > 0 || !MARKED_MIRRORS.getOrDefault(id, List.of()).isEmpty()
                || !ALLY_SUBSTITUTES.getOrDefault(id, List.of()).isEmpty();
        if (!hasAny || SubstitutionHelper.bypassed(entity) || !mayEscape(entity, event, level)) return;

        Vec3 from = entity.position();
        if (escapeToMirror(level, entity)) {
            event.setNewDamage(0);
            SubstitutionHelper.playSubstitution(level, entity, "mirror_substitute", from, entity.position());
            level.playSound(null, from.x, from.y, from.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 2, 0.9f);
            return;
        }
        if (figurineNumbers.getOrDefault(id, 0) > 0) {
            figurineNumbers.put(id, figurineNumbers.get(id) - 1);
            if (entity instanceof Player player) {
                int index = player.getInventory().findSlotMatchingItem(new ItemStack(ModItems.MIRROR.get()));
                if (index != -1) player.getInventory().removeItem(index, 1);
            }
            event.setNewDamage(0);
            hop(level, entity, from);
            return;
        }
        List<UUID> bound = ALLY_SUBSTITUTES.get(id);
        if (bound == null) return;
        for (UUID casterId : new ArrayList<>(bound)) {
            Entity caster = level.getEntity(casterId);
            if (caster instanceof LivingEntity living && living.isAlive() && living.distanceTo(entity) <= ALLY_RANGE) {
                bound.remove(casterId);
                event.setNewDamage(0);
                hop(level, entity, from);
                DemonessUtil.msg(living, "ability.lotmcraft.mirror_substitution.ally_saved", entity.getName());
                return;
            }
        }
    }

    private static boolean mayEscape(LivingEntity entity, LivingDamageEvent.Pre event, ServerLevel level) {
        if (event.getSource().is(ModDamageTypes.LOOSING_CONTROL)) return false;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && TwilightSwordAbility.holds(attacker)) return false;
        if (SwordOfDarknessAbility.strikes(event.getSource())) return false;
        if (ProhibitionHandler.isInStandInsZone(entity.position(), level, BeyonderData.getSequence(entity))) return false;
        if (AbsoluteDeathAbility.isEffectedByAbsoluteDeath(entity)) return false;
        if (de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.substitutesForbidden(entity)) return false;
        return event.getNewDamage() / entity.getMaxHealth() >= 0.1 || entity.getHealth() - event.getOriginalDamage() <= 0;
    }

    private static boolean escapeToMirror(ServerLevel level, LivingEntity entity) {
        List<GlobalPos> marks = MARKED_MIRRORS.get(entity.getUUID());
        if (marks == null || marks.isEmpty()) return false;
        GlobalPos best = null;
        double bestDistance = MARK_RANGE * MARK_RANGE;
        for (GlobalPos mark : new ArrayList<>(marks)) {
            if (!mark.dimension().equals(level.dimension())) continue;
            if (level.isLoaded(mark.pos()) && !DemonessUtil.isMirror(level, mark.pos())) {
                marks.remove(mark);
                continue;
            }
            double distance = mark.pos().distToCenterSqr(entity.position());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = mark;
            }
        }
        if (best == null) return false;
        marks.remove(best);
        BlockPos mirror = best.pos();
        Vec3 spot = MirrorWorld.standNear(level, mirror, null);
        entity.teleportTo(spot.x, spot.y, spot.z);
        entity.resetFallDistance();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                mirror.getX() + 0.5, mirror.getY() + 0.5, mirror.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.15);
        level.playSound(null, mirror, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.6f, 0.8f);
        if (BeyonderData.isGriefingEnabled(entity)) level.destroyBlock(mirror, false);
        return true;
    }

    private static void hop(ServerLevel level, LivingEntity entity, Vec3 from) {
        Random r = new Random();
        Vec3 newPos = from.add(r.nextDouble(-7, 7), r.nextDouble(-1, 3), r.nextDouble(-7, 7));
        for (int i = 0; i < 65; i++) {
            if (level.getBlockState(BlockPos.containing(newPos)).isAir()) break;
            newPos = from.add(r.nextDouble(-7, 7), r.nextDouble(-1, 3), r.nextDouble(-7, 7));
        }
        entity.teleportTo(newPos.x, newPos.y, newPos.z);
        SubstitutionHelper.playSubstitution(level, entity, "mirror_substitute", from, entity.position());
        level.playSound(null, from.x, from.y, from.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 2, .9f);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, .6f, 1);
    }

    public static void setFigurineNumber(UUID uuid, int number) {
        figurineNumbers.put(uuid, number);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return shouldPrepare(entity) ? 1 : -1;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return shouldPrepare(entity);
    }

    private boolean shouldPrepare(LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        return SubstitutionHelper.npcShouldPrepare(getId(), entity, figurineNumbers.getOrDefault(entity.getUUID(), 0), getMax(seq));
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return SubstitutionHelper.npcPreparePriority(figurineNumbers.getOrDefault(entity.getUUID(), 0));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        UUID id = event.getEntity().getUUID();
        if (!(event.getEntity() instanceof Player)) figurineNumbers.remove(id);
        ALLY_SUBSTITUTES.remove(id);
    }
}
