package de.jakob.lotm.beyonders.rituals;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.RitualisticMagicExpertAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.RitualisticMagicMasterAbility;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.sound.ModSounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.BookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RitualManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final Gson GSON = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();

    private static Map<ResourceLocation, RitualRecipe> rituals = new HashMap<>();

    private static final String FAILURE_RITUAL_ID = "nature_of_degeneracy";

    public RitualManager() {
        super(GSON, "rituals");
    }

    @Override
    protected void apply(Map<ResourceLocation, com.google.gson.JsonElement> jsonMap,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, RitualRecipe> newRituals = new HashMap<>();
        for (var entry : jsonMap.entrySet()) {
            try {
                RitualRecipe ritual = GSON.fromJson(entry.getValue(), RitualRecipe.class);
                // rituais de outros mods (ex.: cartuchos do Immersive) só valem com o mod no modpack
                if (!itemsExist(ritual)) continue;
                newRituals.put(entry.getKey(), ritual);
            } catch (Exception e) {
                LOGGER.error("Failed to parse ritual recipe {}", entry.getKey(), e);
            }
        }
        rituals = newRituals;
        LOGGER.info("Loaded {} ritual recipes", rituals.size());
    }

    private static boolean itemsExist(RitualRecipe ritual) {
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(ritual.candle()))) return false;
        for (RitualRecipe.Sacrifice sacrifice : ritual.sacrifices()) {
            if ("lotmcraft:beyonder_characteristic".equals(sacrifice.item())) continue;
            if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(sacrifice.item()))) return false;
        }
        return true;
    }

    @Nullable
    public static RitualRecipe getRitualByRecipe(
            ItemStack candles,
            List<ItemStack> sacrifices,
            int sequence,
            List<String> honorificLines
    ) {
        for (RitualRecipe ritual : rituals.values()) {
            if (ritual.matches(candles, sacrifices, sequence, honorificLines)) {
                return ritual;
            }
        }
        return null;
    }

    @Nullable
    public static Map.Entry<ResourceLocation, RitualRecipe> findRitual(
            ItemStack candle,
            List<ItemStack> sacrifices,
            List<String> honorificLines
    ) {
        for (Map.Entry<ResourceLocation, RitualRecipe> entry : rituals.entrySet()) {
            if (entry.getValue().matchesIgnoringSequence(candle, sacrifices, honorificLines)) {
                return entry;
            }
        }
        return null;
    }

    public static void attemptRitual(@Nullable Map.Entry<ResourceLocation, RitualRecipe> entry, ServerPlayer player, BlockPos tablePos, List<ItemStack> sacrifices) {
        if (entry == null) {
            performRitual(null, player, tablePos, sacrifices);
            return;
        }
        ResourceLocation id = entry.getKey();
        RitualRecipe ritual = entry.getValue();
        // ritual exclusivo de um Caminho: para os outros é como se a receita não existisse
        if (!ritual.allowsPathway(BeyonderData.isBeyonder(player) ? BeyonderData.getPathway(player) : null)) {
            performRitual(null, player, tablePos, sacrifices);
            return;
        }

        int sequence = BeyonderData.getSequence(player);
        int required = ritual.conditions().minSequence() + RitualisticMagicMasterAbility.leeway(player);
        if (sequence > required) {
            playRitualVisuals(ritual, player, tablePos);
            int gap = sequence - required;
            ServerScheduler.scheduleDelayed(30, () -> RitualBacklash.apply(ritual, id, player, tablePos, RitualBacklash.Cause.SEQUENCE_TOO_LOW, gap - 1));
            return;
        }

        float failureChance = de.jakob.lotm.beyonders.abilities.hermit.passives.QuickRitualsAbility.failureChance(player, ritual.failureChance());
        failureChance = RitualisticMagicExpertAbility.failureChance(player, failureChance);
        if (failureChance > 0 && player.getRandom().nextFloat() < failureChance) {
            playRitualVisuals(ritual, player, tablePos);
            ServerScheduler.scheduleDelayed(30, () -> RitualBacklash.apply(ritual, id, player, tablePos, RitualBacklash.Cause.FAILURE_CHANCE, 0));
            return;
        }

        performRitual(ritual, player, tablePos, sacrifices);
        if (!ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, FAILURE_RITUAL_ID).equals(id)) {
            RitualMemory.memorize(player, id);
            de.jakob.lotm.beyonders.abilities.hermit.passives.QuickRitualsAbility.onRitualCompleted(player);
            WhiteTowerUtil.witnessRitual(player, tablePos, id);
            if (RitualisticMagicMasterAbility.echoes(player)) {
                ServerScheduler.scheduleDelayed(40, () -> performRitual(ritual, player, tablePos, sacrifices));
            }
        }
    }

    public static ItemStack getRandomRitualBook() {
        List<ResourceLocation> ids = rituals.keySet().stream()
                .filter(id -> !id.getPath().equals(FAILURE_RITUAL_ID))
                .toList();
        if (ids.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return RitualBookItem.create(ids.get((int) (ids.size() * Math.random())));
    }

    private static Vec3 rotateForFacing(Direction facing, Vec3 local) {
        double dx = local.x - 0.5;
        double dz = local.z - 0.5;
        double y = local.y;

        return switch (facing) {
            case EAST  -> new Vec3(0.5 - dz, y, 0.5 + dx);
            case SOUTH -> new Vec3(0.5 - dx, y, 0.5 - dz);
            case WEST  -> new Vec3(0.5 + dz, y, 0.5 - dx);
            default    -> local; // NORTH, no rotation
        };
    }

    private static Vec3 toWorldPos(BlockPos blockPos, Direction facing, Vec3 local) {
        Vec3 rotated = rotateForFacing(facing, local);
        return new Vec3(
                blockPos.getX() + rotated.x,
                blockPos.getY() + rotated.y,
                blockPos.getZ() + rotated.z
        );
    }

    public static void performRitual(@Nullable RitualRecipe ritual, ServerPlayer player, BlockPos tablePos, List<ItemStack> sacrifices) {
        if (ritual == null) {
            ritual = rituals.get(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, FAILURE_RITUAL_ID));
            if(ritual == null) {
                return;
            }
        }
        RitualRecipe.Result result = ritual.result();

        RitualResultHandler handler = RitualResultRegistry.get(result.type());
        if (handler == null) {
            return;
        }

        playRitualVisuals(ritual, player, tablePos);
        handler.perform(result.params(), player, tablePos, sacrifices);
        if ("summon_entity".equals(result.type())) {
            MoonActing.summoningRitual(player);
        }
    }

    private static void playRitualVisuals(RitualRecipe ritual, ServerPlayer player, BlockPos tablePos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(tablePos);
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;

        level.playSound(null, tablePos, ModSounds.MIDNIGHT_POEM.get(), player.getSoundSource(), 1.0F, 1.0F);

        DustParticleOptions dust = new DustParticleOptions(
                new Vector3f(
                        ritual.particleColor().r(),
                        ritual.particleColor().g(),
                        ritual.particleColor().b()
                ),
                1.0F
        );

        Vec3 effectPos = toWorldPos(tablePos, facing, new Vec3(0.5, 1.2, 0.5));

        ServerScheduler.scheduleForDuration(0, 10, 30, () -> {
            ParticleUtil.spawnCircleParticles(level, dust, player.position(), 1D, 50);
            ParticleUtil.spawnCircleParticles(level, dust, player.position(), 1.5D, 60);
            ParticleUtil.spawnCircleParticles(level, dust, player.position(), 1.75D, 80);
            ParticleUtil.spawnCircleParticles(level, dust, player.position(), 2.5D, 90);
        });

        EffectManager.playEffect(
                EffectIds.RITUAL,
                effectPos.x(), effectPos.y(), effectPos.z(),
                player.serverLevel(),
                EffectParams.ofParams(
                        ritual.particleColor().r(),
                        ritual.particleColor().g(),
                        ritual.particleColor().b()
                )
        );
    }

    public static Map<ResourceLocation, RitualRecipe> getRituals() {
        return rituals;
    }
}