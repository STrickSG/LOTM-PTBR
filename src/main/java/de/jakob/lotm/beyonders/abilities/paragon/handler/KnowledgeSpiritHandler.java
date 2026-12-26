package de.jakob.lotm.beyonders.abilities.paragon.handler;

import net.minecraft.world.phys.Vec3;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingTeleportRequests;
import de.jakob.lotm.network.packets.handlers.TeleportUse;
import de.jakob.lotm.network.packets.toClient.OpenCoordinateScreenPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class KnowledgeSpiritHandler {
    public static final String KIND_PLAYER = "player";
    public static final String KIND_STRUCTURE = "structure";
    public static final String KIND_BIOME = "biome";
    private static final String INFECT_KEY = "lotm_knowledge_spirit";
    private static final float SANITY_DAMAGE = 0.2f;
    private static final int TARGET_RANGE = 20;
    private static final long FALSE_DURATION = 20L * 60 * 10;
    private static final int BYPASS_GAP = 2;

    private record FalseInfo(String kind, String key, UUID caster, int x, int z, int casterSequence, long expires) {}

    private record Pending(String kind, String key, int casterSequence) {}

    private static final List<FalseInfo> FALSE_INFO = new ArrayList<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private KnowledgeSpiritHandler() {
    }

    public static boolean isTome(ItemStack stack) {
        return stack.is(ItemTags.BOOKSHELF_BOOKS);
    }

    public static void plantTome(ServerPlayer caster, ItemStack book, String pathway) {
        book.set(ModDataComponents.KNOWLEDGE_SPIRIT, pathway + ";" + caster.getUUID());
        caster.level().playSound(null, caster.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 0.8f);
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.knowledge_spirit.tome_planted").withStyle(ChatFormatting.GOLD));
    }

    private static void strike(ServerPlayer victim, String pathway) {
        victim.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(SANITY_DAMAGE, victim);
        if (!victim.isCreative() && BeyonderData.isBeyonder(victim) && !CorruptionImmunity.hasImmunity(victim)
                && BeyonderData.implementedPathways.contains(pathway) && !CorruptionManager.get(victim).getTier(pathway).isAbove(CorruptionTier.MINOR)) {
            CorruptionManager.setPermanentTier(victim, pathway, CorruptionTier.NORMAL);
        }
        ServerLevel level = victim.serverLevel();
        level.sendParticles(ParticleTypes.SCULK_SOUL, victim.getX(), victim.getEyeY(), victim.getZ(), 20, 0.4, 0.4, 0.4, 0.02);
        level.playSound(null, victim.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.8f, 1.4f);
        AbilityUtil.sendActionBar(victim, Component.translatable("ability.lotmcraft.knowledge_spirit.struck").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer reader)) return;
        ItemStack stack = event.getItemStack();
        String data = stack.get(ModDataComponents.KNOWLEDGE_SPIRIT);
        if (data == null) return;
        String[] parts = data.split(";", 2);
        if (parts.length == 2 && parts[1].equals(reader.getUUID().toString())) return;
        stack.remove(ModDataComponents.KNOWLEDGE_SPIRIT);
        strike(reader, parts[0]);
    }

    public static void infect(ServerPlayer caster) {
        LivingEntity target = AbilityUtil.getTargetEntity(caster, TARGET_RANGE, 1.5f, true, true);
        if (target == null) target = caster;
        target.getPersistentData().putUUID(INFECT_KEY, caster.getUUID());
        ParagonVfx.hiddenFunnel(caster.serverLevel(), caster);
        caster.level().playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 1.2f);
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.knowledge_spirit.infected", target.getDisplayName()).withStyle(ChatFormatting.GOLD));
    }

    public static boolean onDivined(ServerPlayer diviner, LivingEntity target) {
        if (target == null || !target.getPersistentData().hasUUID(INFECT_KEY)) return false;
        if (target.getPersistentData().getUUID(INFECT_KEY).equals(diviner.getUUID())) return false;
        target.getPersistentData().remove(INFECT_KEY);
        strike(diviner, "paragon");
        AbilityUtil.sendActionBar(diviner, Component.translatableWithFallback("lotmcraft.text.divination_failed", "§cDivination failed"));
        return true;
    }

    public static void prepareFalseInformation(ServerPlayer caster) {
        ServerLevel level = caster.serverLevel();
        String kind = KIND_PLAYER;
        String key = caster.getUUID().toString();
        Component label = caster.getDisplayName();
        LivingEntity target = AbilityUtil.getTargetEntity(caster, TARGET_RANGE, 1.5f, true, true);
        if (target instanceof Player player) {
            key = player.getUUID().toString();
            label = player.getDisplayName();
        }
        else if (target == null) {
            BlockPos pos = AbilityUtil.getTargetBlock(caster, TARGET_RANGE);
            if (!level.getBlockState(pos).isAir()) {
                String structure = structureAt(level, pos);
                if (structure != null) {
                    kind = KIND_STRUCTURE;
                    key = structure;
                }
                else {
                    kind = KIND_BIOME;
                    key = level.getBiome(pos).unwrapKey().map(biome -> biome.location().toString()).orElse("minecraft:plains");
                }
                label = Component.literal(readable(key));
            }
        }
        BlockPos looked = AbilityUtil.getTargetBlock(caster, TARGET_RANGE);
        if (target != null) ParagonVfx.hiddenOnEntity(level, caster, target);
        else if (!level.getBlockState(looked).isAir()) ParagonVfx.hiddenOnBlock(level, caster, Vec3.atCenterOf(looked).add(0, 0.5, 0), new Vec3(0, 1, 0));
        else ParagonVfx.hiddenAbsorb(level, caster);
        int sequence = BeyonderData.isBeyonder(caster) ? BeyonderData.getSequence(caster, false, true) : 9;
        PENDING.put(caster.getUUID(), new Pending(kind, key, sequence));
        PendingTeleportRequests.arm(caster, TeleportUse.FALSE_INFORMATION, Double.POSITIVE_INFINITY, 20 * 60);
        PacketHandler.sendToPlayer(caster, new OpenCoordinateScreenPacket("false_information"));
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.knowledge_spirit.false_target", label).withStyle(ChatFormatting.GOLD));
    }

    private static String structureAt(ServerLevel level, BlockPos pos) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Structure structure : level.structureManager().getAllStructuresAt(pos).keySet()) {
            ResourceLocation id = registry.getKey(structure);
            if (id != null) return id.toString();
        }
        return null;
    }

    public static void submitFalseInformation(ServerPlayer caster, BlockPos pos) {
        Pending pending = PENDING.remove(caster.getUUID());
        if (pending == null) return;
        FALSE_INFO.removeIf(info -> info.kind().equals(pending.kind()) && info.key().equals(pending.key()));
        FALSE_INFO.add(new FalseInfo(pending.kind(), pending.key(), caster.getUUID(), pos.getX(), pos.getZ(), pending.casterSequence(),
                caster.serverLevel().getGameTime() + FALSE_DURATION));
        ParagonVfx.hiddenAbsorb(caster.serverLevel(), caster);
        caster.level().playSound(null, caster.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 0.7f);
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.knowledge_spirit.false_planted").withStyle(ChatFormatting.GOLD));
    }

    public static Component falseResult(ServerPlayer diviner, String kind, String key, String name) {
        long now = diviner.serverLevel().getGameTime();
        FALSE_INFO.removeIf(info -> info.expires() < now);
        int sequence = BeyonderData.isBeyonder(diviner) ? BeyonderData.getSequence(diviner, false, true) : 9;
        for (FalseInfo info : FALSE_INFO) {
            if (!info.kind().equals(kind) || !info.key().equals(key) || info.caster().equals(diviner.getUUID())) continue;
            if (sequence <= info.casterSequence() - BYPASS_GAP) return null;
            int dx = info.x() - diviner.blockPosition().getX();
            int dz = info.z() - diviner.blockPosition().getZ();
            int distance = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
            return Component.translatableWithFallback("lotmcraft.text.divination_sense_direction_distance", "§5You sense §d%s§5 to the §d%s§5, about §d%s blocks §5away...", name, de.jakob.lotm.util.LotmText.trc(direction(dx, dz)), String.valueOf(distance));
        }
        return null;
    }

    public static String readable(String id) {
        int colon = id.indexOf(':');
        return (colon == -1 ? id : id.substring(colon + 1)).replace('_', ' ');
    }

    private static String direction(int dx, int dz) {
        if (dx == 0 && dz == 0) return de.jakob.lotm.util.LotmText.reg("lotmcraft.text.direction.below_above", "directly below/above");
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        if (angle < 0) angle += 360;
        String[] directions = {"East", "South-East", "South", "South-West", "West", "North-West", "North", "North-East", "East"};
        return directions[(int) Math.floor((angle + 22.5) / 45)];
    }
}
