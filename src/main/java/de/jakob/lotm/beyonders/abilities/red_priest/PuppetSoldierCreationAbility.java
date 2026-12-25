package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.GolemHandler;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.item.custom.MetallicFigurineItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PuppetSoldierCreationAbility extends SelectableAbility {

    public static final int DOLLS = 0, SOYBEANS = 1;
    private static final ResourceLocation FRAIL = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "soybean_frailty");

    public PuppetSoldierCreationAbility(String id) {
        super(id, 60);
        hasOptimalDistance = false;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(40, 60));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(14000f, 8000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.puppet_soldier_creation.dolls",
                "ability.lotmcraft.puppet_soldier_creation.soybeans"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 48, 2);
        if (target == null && entity instanceof net.minecraft.world.entity.Mob mob) target = mob.getTarget();

        if (selected == DOLLS) castDolls(serverLevel, entity, seq, target);
        else castSoybeans(serverLevel, entity, seq, target);
    }

    private void castDolls(ServerLevel level, LivingEntity caster, int seq, @Nullable LivingEntity target) {
        ItemStack figurines = caster.getOffhandItem();
        boolean free = !(caster instanceof Player player) || player.hasInfiniteMaterials();
        if (!(figurines.getItem() instanceof MetallicFigurineItem)) {
            if (caster instanceof Player player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.puppet_soldier_creation.needs_figurine").withColor(0xFFff124d));
                AbilityUtil.refund(player, this);
                return;
            }
            figurines = new ItemStack(de.jakob.lotm.item.ModItems.METALLIC_FIGURINE.get(), 4);
            free = true;
        }

        MetallicFigurineItem.Infusion infusion = MetallicFigurineItem.infusion(figurines);
        int count = Math.min(figurines.getCount(), seq <= 0 ? 6 : 4);
        String pathway = infusion == null ? "red_priest" : infusion.pathway();
        int dollSeq = infusion == null ? Math.min(9, seq + 2) : Math.max(seq + 1, infusion.sequence());

        for (int i = 0; i < count; i++) {
            BeyonderNPCEntity doll = soldier(level, caster, "doll_soldier", pathway, dollSeq, 20 * 60 * 3, 1.25f);
            launch(level, caster, doll, target, i, count);
            FxHandler.play(level, "doll_soldier_cast", doll.position(), 1);
        }
        if (!free) figurines.shrink(count);
        level.playSound(null, caster.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.2f, 0.7f);
        level.playSound(null, caster.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1f, 1.4f);
    }

    private void castSoybeans(ServerLevel level, LivingEntity caster, int seq, @Nullable LivingEntity target) {
        int count = seq <= 0 ? 8 : 6;
        int beanSeq = Math.max(3, seq + 3);
        for (int i = 0; i < count; i++) {
            BeyonderNPCEntity bean = soldier(level, caster, "soybean_soldier", "red_priest", beanSeq, 20 * 90, 0.8f);
            AttributeInstance health = bean.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                health.addPermanentModifier(new AttributeModifier(FRAIL, -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                bean.setHealth(bean.getMaxHealth());
            }
            launch(level, caster, bean, target, i, count);
            FxHandler.play(level, "soybean_sprout", bean.position(), 1);
        }
        level.playSound(null, caster.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.2f, 0.7f);
        level.playSound(null, caster.blockPosition(), SoundEvents.CROP_PLANTED, SoundSource.PLAYERS, 1.2f, 0.8f);
    }

    private static LivingEntity leader(ServerLevel level, LivingEntity caster) {
        if (caster instanceof IronGolem golem) {
            UUID owner = GolemHandler.owner(golem);
            ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
            if (player != null) return player;
        }
        return caster;
    }

    private BeyonderNPCEntity soldier(ServerLevel level, LivingEntity caster, String skin, String pathway, int sequence, int lifetime, float power) {
        BeyonderNPCEntity soldier = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, false, skin, pathway, sequence, false, false);
        soldier.setPuppetWarrior(true);
        soldier.setMaxLifetimeIfPuppet(lifetime);
        soldier.getPersistentData().putBoolean("PuppetSummoned", true);
        soldier.getPersistentData().putUUID("PuppetSummonOwner", leader(level, caster).getUUID());
        SubordinateComponent component = soldier.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        component.setShouldAttack(true);
        BeyonderData.addModifier(soldier, "puppet_soldier", power);
        return soldier;
    }

    private void launch(ServerLevel level, LivingEntity caster, BeyonderNPCEntity soldier, @Nullable LivingEntity target, int index, int count) {
        Vec3 look = new Vec3(caster.getLookAngle().x, 0, caster.getLookAngle().z);
        if (look.lengthSqr() < 1.0e-4) look = new Vec3(0, 0, 1);
        look = look.normalize();
        double spread = Math.toRadians(140);
        double angle = count <= 1 ? 0 : -spread / 2 + spread * index / (count - 1);
        Vec3 dir = new Vec3(look.x * Math.cos(angle) - look.z * Math.sin(angle), 0, look.x * Math.sin(angle) + look.z * Math.cos(angle));
        Vec3 spot = caster.position().add(dir.scale(1.8 + random.nextDouble() * 1.6)).add(0, 0.6 + random.nextDouble() * 0.8, 0);
        if (!level.getBlockState(BlockPos.containing(spot)).getCollisionShape(level, BlockPos.containing(spot)).isEmpty()) {
            spot = caster.position().add(0, 0.2, 0);
        }
        soldier.setPos(spot.x, spot.y, spot.z);
        soldier.setYRot(caster.getYRot());
        level.addFreshEntity(soldier);
        SubordinateUtils.turnEntityIntoSubordinate(soldier, leader(level, caster));


        Vec3 toward = target != null ? target.position().subtract(spot) : dir.scale(6);
        Vec3 leap = new Vec3(toward.x, 0, toward.z);
        leap = leap.lengthSqr() < 1.0e-4 ? dir : leap.normalize();
        soldier.setDeltaMovement(leap.scale(0.7).add(0, 0.35, 0));
        soldier.hurtMarked = true;
        if (target != null && AbilityUtil.mayDamage(caster, target)) soldier.setTarget(target);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.hasTarget(entity) ? SOYBEANS : -1;
    }
}
