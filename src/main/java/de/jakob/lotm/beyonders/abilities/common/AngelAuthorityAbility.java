package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.addons.astral.AstralWorld;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.dimension.spirit_world.SpiritWorldHandler;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;

import java.util.HashMap;
import java.util.Map;

public class AngelAuthorityAbility extends SelectableAbility {
    private AngelFlightAbility flightSkill;

    public AngelAuthorityAbility(String id) {
        super(id, 2.0f);
        this.canBeUsedByNPC = false;
        this.canBeCopied = false;
        this.cannotBeStolen = true;
        this.canBeReplicated = false;
        this.canBeUsedInArtifact = false;
        this.doesNotIncreaseDigestion = true;

        flightSkill = null;

        isHoldable(100,0);
    }

    protected float getSpiritualityCost() {
        return 500.0f;
    }

    public Map<String, Integer> getRequirements() {
        Map<String, Integer> reqs = new HashMap();

        for(String pathway : BeyonderData.pathways) {
            reqs.put(pathway, 2);
        }
        return reqs;
    }

    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.angel_authority.spirit_world_passage",
                "ability.lotmcraft.angel_authority.artifact_shattering",
                "ability.lotmcraft.angel_authority.flight",
                "ability.lotmcraft.angel_authority.astral_world_passage",
                "ability.lotmcraft.angel_authority.expel_characteristic"
        };
    }

    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            switch (abilityIndex) {
                case 0:
                    this.spiritWorldPassage(player);
                    break;

                case 1:
                    this.artifactShattering(player, level, player.getX(), player.getY(), player.getZ());
                    break;

                case 2:
                    flight(player, (ServerLevel) level);
                    break;

                case 3:
                    this.astralWorldPassage(player);
                    break;

                case 4:
                    // tira de si uma das características acumuladas (não deixa regredir de Sequência)
                    de.jakob.lotm.beyonders.abilities.error.StealCharacteristicAbility.get().openSelfMenu(player, false);
                    break;

            }
        }
    }

    public void flight(Player player, ServerLevel level){
        if(flightSkill == null)
            flightSkill = (AngelFlightAbility) LOTMCraft.abilityHandler.getById("angel_authority_flight");

        if(flightSkill == null) return;

        flightSkill.useAbility(level, player);
    }

    private static boolean isVoidCopy(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains("VoidSummonTime");
    }

    public void artifactShattering(Player player, Level level, double x, double y, double z){
        BeyonderCharacteristicItem selectedCharacteristic = null;
        ItemStack handStack = player.getInventory().offhand.getFirst();
        var item = handStack.getItem();

        if(item instanceof BeyonderPotion potion){
            if (isVoidCopy(handStack)) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.angel_authority.temporary_artifact").withStyle(ChatFormatting.RED));
                return;
            }
            selectedCharacteristic = BeyonderCharacteristicItemHandler.
                    selectCharacteristicOfPathwayAndSequence(potion.getPathway(), potion.getSequence());
        }
        else {
            SealedArtifactData data = player.getInventory().offhand.getFirst().get(ModDataComponents.SEALED_ARTIFACT_DATA);

            if (data == null) {
                data = player.getItemInHand(InteractionHand.MAIN_HAND).get(ModDataComponents.SEALED_ARTIFACT_DATA);
                handStack = player.getItemInHand(InteractionHand.MAIN_HAND);
                if (data == null) return;
            }
            if (handStack.has(ModDataComponents.MANUFACTURED_EXPIRES) || isVoidCopy(handStack)) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.angel_authority.temporary_artifact").withStyle(ChatFormatting.RED));
                return;
            }
            if (handStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean("DivineManufactured")) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.angel_authority.divine_artifact").withStyle(ChatFormatting.RED));
                return;
            }

            selectedCharacteristic = BeyonderCharacteristicItemHandler.
                    selectCharacteristicOfPathwayAndSequence(data.pathway(), data.sequence());
        }

        if (selectedCharacteristic == null) return;

        ItemStack characteristicToDrop = new ItemStack(selectedCharacteristic);
        CorruptedCharacteristics.copy(handStack, characteristicToDrop);
        level.addFreshEntity(new ItemEntity(level, x, y, z, characteristicToDrop));

        handStack.shrink(1);

        ParticleUtil.spawnParticles((ServerLevel)player.level(), ModParticles.STAR.get(), player.position(), 200, 2.0, 0.001);
        level.playSound(null, x, y, z, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    public void spiritWorldPassage(ServerPlayer player) {
        if (player.level().isClientSide) return;
        ServerLevel targetLevel;
        Vec3 targetPos;

        if (!player.level().dimension().equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY)) {
            ResourceKey spiritWorld = ResourceKey.create((ResourceKey) Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "spirit_world"));
            targetLevel = player.getServer().getLevel(spiritWorld);
            targetPos = SpiritWorldHandler.getCoordinatesInSpiritWorld(player.position(), targetLevel);
            BlockPos pos = BlockPos.containing(targetPos);

            while (!targetLevel.getBlockState(pos).isAir()) {
                pos = pos.above();
            }
            BlockPos below = pos.below();
            if (targetLevel.getBlockState(below).isAir()) {
                targetLevel.setBlockAndUpdate(below, Blocks.END_STONE.defaultBlockState());
            }
            player.teleportTo(targetLevel, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());

        } else {
            targetLevel = player.server.getLevel(Level.OVERWORLD);
            if(targetLevel == null) return;

            targetPos = SpiritWorldHandler.getCoordinatesInOverworld(player.position(), targetLevel);
            BlockPos pos = BlockPos.containing(targetPos);

            while (!targetLevel.getBlockState(pos).isAir()) {
                pos = pos.above();
            }
            BlockPos below = pos.below();
            if (targetLevel.getBlockState(below).isAir()) {
                targetLevel.setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
            }
            player.teleportTo(targetLevel, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        }
        ParticleUtil.spawnParticles((ServerLevel)player.level(), ParticleTypes.END_ROD, player.position(), 200, 2.0, 0.001);
        targetLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    private static final String ASTRAL_ORIGIN = "lotmcraft_astral_origin";

    /** Entra no Mundo Astral guardando de onde veio; usada lá dentro, volta para esse lugar */
    public void astralWorldPassage(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        ServerLevel targetLevel;
        BlockPos pos;

        if (!player.level().dimension().equals(AstralWorld.DIMENSION)) {
            targetLevel = player.server.getLevel(AstralWorld.DIMENSION);
            if (targetLevel == null) return;
            CompoundTag origin = new CompoundTag();
            origin.putString("dim", player.level().dimension().location().toString());
            origin.putDouble("x", player.getX());
            origin.putDouble("y", player.getY());
            origin.putDouble("z", player.getZ());
            data.put(ASTRAL_ORIGIN, origin);
            pos = BlockPos.containing(player.getX(), 100, player.getZ());
            if (targetLevel.getBlockState(pos.below()).isAir()) {
                targetLevel.setBlockAndUpdate(pos.below(), Blocks.END_STONE.defaultBlockState());
            }
        } else {
            CompoundTag origin = data.getCompound(ASTRAL_ORIGIN);
            ServerLevel back = null;
            ResourceLocation dim = ResourceLocation.tryParse(origin.getString("dim"));
            if (dim != null) back = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            if (back == null || !origin.contains("x")) {
                targetLevel = player.server.overworld();
                pos = targetLevel.getSharedSpawnPos();
            } else {
                targetLevel = back;
                pos = BlockPos.containing(origin.getDouble("x"), origin.getDouble("y"), origin.getDouble("z"));
            }
            while (!targetLevel.getBlockState(pos).isAir()) {
                pos = pos.above();
            }
            if (targetLevel.getBlockState(pos.below()).isAir()) {
                targetLevel.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            }
            data.remove(ASTRAL_ORIGIN);
        }
        player.teleportTo(targetLevel, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        ParticleUtil.spawnParticles((ServerLevel) player.level(), ModParticles.STAR.get(), player.position(), 200, 2.0, 0.001);
        targetLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 0.8f);
    }
}
