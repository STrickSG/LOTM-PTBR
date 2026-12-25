package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.KingdomModelsPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Start;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class FalseLawHeaven {
   public static final int RADIUS = 48;
   public static final int DURATION = 1200;
   private static final int COLUMNS_PER_TICK = 100;
   private static final int RESTORE_PER_TICK = 1000;
   private static final float ABILITY_ROLL = 0.8F;
   private static final float HIT_ROLL = 0.5F;
   private static final float PROJECTILE_ROLL = 0.6F;
   private static final float EMPEROR_GRACE = 0.25F;
   private static final float MOVE_ROLL = 0.3F;
   private static final float PLACE_ROLL = 0.3F;
   private static final float BREAK_ROLL = 0.3F;
   private static final float USE_ROLL = 0.4F;
   private static final List<Holder<Attribute>> POOL = List.of(
      Attributes.ATTACK_DAMAGE,
      Attributes.MOVEMENT_SPEED,
      Attributes.MAX_HEALTH,
      Attributes.ARMOR,
      Attributes.ATTACK_SPEED,
      Attributes.ARMOR_TOUGHNESS,
      Attributes.KNOCKBACK_RESISTANCE,
      Attributes.JUMP_STRENGTH
   );
   private static final List<Block> OTHER_BLOCKS = List.of(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.COBWEB, Blocks.SOUL_SAND, Blocks.OBSIDIAN);
   private static final ResourceLocation ROLL_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "false_law_heaven_roll");
   private static final Map<UUID, FalseLawHeaven.Field> FIELDS = new ConcurrentHashMap<>();
   private static final List<FalseLawHeaven.Restore> RESTORES = new ArrayList<>();
   private static final ThreadLocal<Boolean> ROLLING = ThreadLocal.withInitial(() -> false);

   private FalseLawHeaven() {
   }

   public static void cast(Level level, LivingEntity entity, Ability ability) {
      if (level.isClientSide()) {
         return;
      }
      if (!(level instanceof ServerLevel serverLevel)) {
         return;
      }
      if (!(entity instanceof ServerPlayer player)) {
         return;
      }
      if (FIELDS.containsKey(player.getUUID())) {
         AuthoritySupport.bar(player, "lotm.black_emperor.false_law_heaven.your_nation_already_stands_one");
         AbilityUtil.refund(player, ability, true, true);
         return;
      }
      FalseLawHeaven.Field field = new FalseLawHeaven.Field(serverLevel, player.position(), serverLevel.getGameTime() + 1200L);
      plan(field);
      FIELDS.put(player.getUUID(), field);
      FxHandler.playWide(serverLevel, "false_heaven_rise", field.center, 1.0, 200.0);
      FxHandler.holdWide(serverLevel, "false_heaven_hold", field.center, 1.0, 200.0, 60, 1200, () -> FIELDS.get(player.getUUID()) == field);
      serverLevel.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 2.0F, 0.4F);
      serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4F, 0.5F);
      AuthoritySupport.bar(player, "lotm.black_emperor.false_law_heaven.false_law_heaven_nothing_inside");
   }

   public static boolean covers(LivingEntity body) {
      return body != null && body.level() instanceof ServerLevel level && ownerAt(level, body.position()) != null;
   }

   public static UUID ownerAt(ServerLevel level, Vec3 pos) {
      for (Entry<UUID, FalseLawHeaven.Field> entry : FIELDS.entrySet()) {
         FalseLawHeaven.Field field = entry.getValue();
         if (field.level != level) {
            continue;
         }
         if (field.center.distanceToSqr(pos) > 2304.0) {
            continue;
         }
         return entry.getKey();
      }

      return null;
   }

   private static FalseLawHeaven.Field fieldOf(LivingEntity body) {
      if (!(body.level() instanceof ServerLevel level)) {
         return null;
      }
      UUID owner = ownerAt(level, body.position());
      return owner == null ? null : FIELDS.get(owner);
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      restoreSlices();
      if (FIELDS.isEmpty()) {
         return;
      }
      for (Entry<UUID, FalseLawHeaven.Field> entry : Map.copyOf(FIELDS).entrySet()) {
         FalseLawHeaven.Field field = entry.getValue();
         if (field.level.getServer() == null) {
            continue;
         }
         long now = field.level.getGameTime();
         if (now >= field.end || !ownerAlive(field, entry.getKey())) {
            end(entry.getKey(), field);
            continue;
         }
         spread(field);
         if (now % 5L == 0L) {
            track(field);
         }

         if (now % 4L == 0L) {
            bendProjectiles(field);
         }
      }
   }

   private static boolean ownerAlive(FalseLawHeaven.Field field, UUID ownerId) {
      ServerPlayer owner = field.level.getServer().getPlayerList().getPlayer(ownerId);
      return owner != null && owner.level() == field.level && owner.isAlive();
   }

   private static void track(FalseLawHeaven.Field field) {
      Set<UUID> present = new HashSet<>();
      List<LivingEntity> bodies = inside(field);

      for (LivingEntity body : bodies) {
         present.add(body.getUUID());
         if (!field.inside.add(body.getUUID())) {
            continue;
         }
         rollAttribute(body);
         AuthoritySupport.bar(body, "lotm.black_emperor.false_law_heaven.the_nation_takes_your_order");
         FxHandler.playAtFeet(field.level, "false_heaven_entry", body);
      }

      for (UUID gone : List.copyOf(field.inside)) {
         if (present.contains(gone)) {
            continue;
         }
         field.inside.remove(gone);
         field.cooldowns.remove(gone);
         dropAttribute(field, gone);
         clearModels(gone);
         LivingEntity living = findBody(field, gone);
         if (living != null) {
            AuthoritySupport.bar(living, "lotm.black_emperor.false_law_heaven.the_nation_lets_you_go");
         }
      }

      syncModels(field, bodies);
   }

   private static List<LivingEntity> inside(FalseLawHeaven.Field field) {
      AABB box = AABB.ofSize(field.center, 96.0, 96.0, 96.0);
      List<LivingEntity> found = new ArrayList<>();

      for (LivingEntity body : field.level.getEntitiesOfClass(LivingEntity.class, box)) {
         if (body.position().distanceToSqr(field.center) > 2304.0) {
            continue;
         }
         found.add(body);
      }

      return found;
   }

   private static void syncModels(FalseLawHeaven.Field field, List<LivingEntity> bodies) {
      List<ServerPlayer> players = new ArrayList<>();

      for (LivingEntity body : bodies) {
         if (body instanceof ServerPlayer player) {
            players.add(player);
         }
      }

      players.sort((a, b) -> a.getUUID().compareTo(b.getUUID()));
      List<UUID> roster = new ArrayList<>();

      for (ServerPlayer player : players) {
         roster.add(player.getUUID());
      }

      if (roster.equals(field.roster)) {
         return;
      }
      for (UUID old : field.roster) {
         if (!roster.contains(old)) {
            clearModels(old);
         }
      }

      field.roster = roster;

      for (int viewer = 0; viewer < players.size(); viewer++) {
         ServerPlayer player = players.get(viewer);
         CompoundTag tag = new CompoundTag();
         tag.putBoolean("nation", true);
         List<ServerPlayer> others = new ArrayList<>(players);
         others.remove(player);
         if (others.size() < 2) {
            tag.putBoolean("clear", true);
         } else {
            tag.putBoolean("clear", false);

            for (int i = 0; i < others.size(); i++) {
               ServerPlayer body = others.get(i);
               ServerPlayer worn = others.get((i + 1 + viewer) % others.size());
               tag.putString(body.getUUID().toString(), worn.getUUID().toString());
            }
         }

         PacketHandler.sendToPlayer(player, new KingdomModelsPacket(tag));
         AuthoritySupport.bar(player, "lotm.black_emperor.false_law_heaven.your_eyes_take_another_body");
      }
   }

   private static void clearModels(UUID playerId) {
      MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
      if (server == null) {
         return;
      }
      ServerPlayer player = server.getPlayerList().getPlayer(playerId);
      if (player == null) {
         return;
      }
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("clear", true);
      PacketHandler.sendToPlayer(player, new KingdomModelsPacket(tag));
   }

   @SubscribeEvent(
      priority = EventPriority.NORMAL
   )
   public static void onCast(AbilityUseEvent event) {
      LivingEntity body = event.getEntity();
      if (body.level().isClientSide()) {
         return;
      }
      if (event.isCanceled()) {
         return;
      }
      if (ROLLING.get()) {
         return;
      }
      if (!covers(body)) {
         return;
      }
      if (body.getRandom().nextFloat() >= 0.8F * grip(body)) {
         return;
      }
      Ability cast = event.getAbility();
      String pathway = BeyonderData.getPathway(body);
      if (cast == null || pathway == null) {
         return;
      }
      Ability other = LOTMCraft.abilityHandler
         .getRandomAbility(pathway, cast.getRequirements().getOrDefault(pathway, 0), new Random(), true, new ArrayList<>(List.of(cast)));
      if (other == null) {
         return;
      }
      event.setCanceled(true);
      ROLLING.set(true);

      try {
         other.useAbility((ServerLevel)body.level(), body, false, true, true, false);
      } catch (RuntimeException e) {
      } finally {
         ROLLING.set(false);
      }

      AuthoritySupport.bar(body, "lotm.black_emperor.false_law_heaven.the_nation_rolls_the_cast");
   }

   @SubscribeEvent
   public static void onJump(LivingJumpEvent event) {
      LivingEntity body = event.getEntity();
      if (body.level().isClientSide()) {
         return;
      }
      if (!covers(body)) {
         return;
      }
      if (emperor(body) && body.getRandom().nextFloat() < 0.75F) {
         return;
      }
      Vec3 motion = body.getDeltaMovement();
      if (body.getRandom().nextBoolean()) {
         body.setDeltaMovement(motion.x, motion.y * 2.2, motion.z);
         AuthoritySupport.bar(body, "lotm.black_emperor.false_law_heaven.the_nation_throws_you_high");
      } else {
         body.setDeltaMovement(motion.x * 0.2, -0.9, motion.z * 0.2);
         body.invulnerableTime = 0;
         body.hurt(body.damageSources().magic(), 1.0F + 4.0F * grip(body));
         AuthoritySupport.bar(body, "lotm.black_emperor.false_law_heaven.the_ground_pulls_you_down");
      }

      body.hurtMarked = true;
      body.fallDistance = 0.0F;
   }

   @SubscribeEvent
   public static void onMove(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      if (!(player.level() instanceof ServerLevel)) {
         return;
      }
      if (player.isSpectator() || player.isPassenger()) {
         return;
      }
      if (!covers(player)) {
         return;
      }
      if (player.getRandom().nextFloat() >= 0.3F * grip(player)) {
         return;
      }
      Vec3 motion = player.getDeltaMovement();
      double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
      double push = 0.1 + 0.2 * player.getRandom().nextDouble() * grip(player);
      player.setDeltaMovement(motion.x + Math.cos(angle) * push, motion.y, motion.z + Math.sin(angle) * push);
      player.hurtMarked = true;
   }

   @SubscribeEvent
   public static void onPlace(RightClickBlock event) {
      if (event.getLevel().isClientSide) {
         return;
      }
      if (event.getHand() != InteractionHand.MAIN_HAND) {
         return;
      }
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      if (!(player.level() instanceof ServerLevel level)) {
         return;
      }
      if (player.isSpectator()) {
         return;
      }
      if (event.isCanceled()) {
         return;
      }
      ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
      if (!(stack.getItem() instanceof BlockItem block)) {
         return;
      }
      if (stack.has(DataComponents.BLOCK_ENTITY_DATA)
         || stack.has(DataComponents.CONTAINER)
         || stack.has(DataComponents.BEES)
         || stack.has(DataComponents.BANNER_PATTERNS)) {
         return;
      }
      if (block.getBlock().defaultBlockState().hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
         || block.getBlock().defaultBlockState().hasProperty(BlockStateProperties.BED_PART)) {
         return;
      }
      if (!covers(player)) {
         return;
      }
      if (keepAsIs(level, event.getPos())) {
         return;
      }
      if (!level.mayInteract(player, event.getPos())) {
         return;
      }
      if (player.getRandom().nextFloat() >= 0.3F * grip(player)) {
         return;
      }
      BlockPos target = straySpot(level, event.getPos(), player.getRandom(), true);
      if (target == null) {
         return;
      }
      if (!level.mayInteract(player, target)) {
         return;
      }
      BlockState state = block.getBlock().defaultBlockState();
      if (player.getRandom().nextFloat() < 0.25F * grip(player)) {
         state = OTHER_BLOCKS.get(player.getRandom().nextInt(OTHER_BLOCKS.size())).defaultBlockState();
      }

      if (!state.canSurvive(level, target)) {
         return;
      }
      event.setCanceled(true);
      event.setCancellationResult(InteractionResult.SUCCESS);
      level.setBlock(target, state, 3);
      level.playSound(null, target, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
      if (!player.getAbilities().instabuild) {
         stack.shrink(1);
      }

      AuthoritySupport.bar(player, "lotm.black_emperor.false_law_heaven.the_nation_moves_your_hand");
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent event) {
      if (event.isCanceled()) {
         return;
      }
      if (!(event.getPlayer() instanceof ServerPlayer player)) {
         return;
      }
      if (!(player.level() instanceof ServerLevel level)) {
         return;
      }
      if (!covers(player)) {
         return;
      }
      if (keepAsIs(level, event.getPos())) {
         return;
      }
      if (player.getRandom().nextFloat() >= 0.3F * grip(player)) {
         return;
      }
      BlockPos target = straySpot(level, event.getPos(), player.getRandom(), false);
      if (target == null) {
         return;
      }
      if (!level.mayInteract(player, target)) {
         return;
      }
      BlockState shifted = level.getBlockState(target);
      if (shifted.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(shifted)) {
         return;
      }
      event.setCanceled(true);
      level.destroyBlock(target, true, player);
      AuthoritySupport.bar(player, "lotm.black_emperor.false_law_heaven.the_nation_moves_your_tool");
   }

   @SubscribeEvent
   public static void onUseItem(Start event) {
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      if (!(player.level() instanceof ServerLevel level)) {
         return;
      }
      ItemStack stack = event.getItem();
      if (stack.isEmpty()) {
         return;
      }
      if (!covers(player)) {
         return;
      }
      if (player.getRandom().nextFloat() >= 0.4F * grip(player)) {
         return;
      }
      event.setCanceled(true);
      ItemStack thrown = stack.split(1);
      ItemEntity item = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3, player.getZ(), thrown);
      item.setDeltaMovement(player.getLookAngle().scale(0.7).add(0.0, 0.12, 0.0));
      item.setPickUpDelay(40);
      item.setThrower(player);
      level.addFreshEntity(item);
      player.swing(InteractionHand.MAIN_HAND, true);
      AuthoritySupport.bar(player, "lotm.black_emperor.false_law_heaven.the_nation_turns_your_use");
   }

   private static BlockPos straySpot(ServerLevel level, BlockPos around, RandomSource random, boolean empty) {
      for (int attempt = 0; attempt < 10; attempt++) {
         BlockPos pos = around.offset(random.nextInt(7) - 3, random.nextInt(5) - 2, random.nextInt(7) - 3);
         if (keepAsIs(level, pos)) {
            continue;
         }
         if (empty) {
            if (level.getBlockState(pos).canBeReplaced()) {
               return pos;
            }
         } else {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F) {
               return pos;
            }
         }
      }

      return null;
   }

   @SubscribeEvent
   public static void onHit(LivingIncomingDamageEvent event) {
      if (event.isCanceled()) {
         return;
      }
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
         return;
      }
      if (attacker.level().isClientSide()) {
         return;
      }
      if (event.getSource().getDirectEntity() != attacker) {
         return;
      }
      if (ROLLING.get()) {
         return;
      }
      if (!covers(attacker)) {
         return;
      }
      if (attacker.getRandom().nextFloat() >= 0.5F * grip(attacker)) {
         return;
      }
      LivingEntity other = pickOther(attacker, event.getEntity());
      if (other != null && emperor(other) && attacker.getRandom().nextFloat() < 0.75F) {
         return;
      }
      LivingEntity victim = other == null ? attacker : other;
      if (victim == event.getEntity()) {
         return;
      }
      event.setCanceled(true);
      ROLLING.set(true);

      try {
         victim.invulnerableTime = 0;
         victim.hurt(event.getSource(), event.getAmount());
      } finally {
         ROLLING.set(false);
      }

      AuthoritySupport.bar(attacker, "lotm.black_emperor.false_law_heaven.the_blow_lands_somewhere_else");
   }

   private static LivingEntity pickOther(LivingEntity attacker, LivingEntity current) {
      AABB box = attacker.getBoundingBox().inflate(8.0);

      for (LivingEntity body : attacker.level().getEntitiesOfClass(LivingEntity.class, box)) {
         if (body == attacker || body == current) {
            continue;
         }
         if (!body.isAlive()) {
            continue;
         }
         return body;
      }

      return null;
   }

   private static void bendProjectiles(FalseLawHeaven.Field field) {
      AABB box = AABB.ofSize(field.center, 96.0, 96.0, 96.0);

      for (Projectile projectile : field.level.getEntitiesOfClass(Projectile.class, box)) {
         if (projectile.position().distanceToSqr(field.center) > 2304.0) {
            continue;
         }
         float chance = 0.6F;
         if (projectile.getOwner() instanceof LivingEntity shooter) {
            chance *= grip(shooter);
         }

         if (projectile.getRandom().nextFloat() >= chance) {
            continue;
         }
         Vec3 motion = projectile.getDeltaMovement();
         double speed = motion.length();
         if (speed < 0.01) {
            continue;
         }
         double yaw = (projectile.getRandom().nextDouble() - 0.5) * Math.PI;
         projectile.setDeltaMovement(motion.yRot((float)yaw).normalize().scale(speed));
         projectile.hurtMarked = true;
         if (projectile.getOwner() instanceof LivingEntity owner && owner.getRandom().nextFloat() < 0.25F * grip(owner)) {
            LivingEntity next = pickOther(owner, owner);
            if (next != null) {
               projectile.setOwner(next);
               AuthoritySupport.bar(owner, "lotm.black_emperor.false_law_heaven.the_nation_gives_your_shot");
            }
         }
      }
   }

   @SubscribeEvent
   public static void onUsed(AbilityUsedEvent event) {
      LivingEntity body = event.getEntity();
      if (body.level().isClientSide()) {
         return;
      }
      Ability ability = event.getAbility();
      if (ability == null) {
         return;
      }
      FalseLawHeaven.Field field = fieldOf(body);
      if (field == null) {
         return;
      }
      AbilityCooldownComponent component = (AbilityCooldownComponent)body.getData(ModAttachments.COOLDOWN_COMPONENT);
      int left = component.getRemainingCooldown(ability.getId());
      if (left <= 0) {
         return;
      }
      Map<String, Float> rolls = field.cooldowns.computeIfAbsent(body.getUUID(), id -> new HashMap<>());
      float factor = rolls.computeIfAbsent(ability.getId(), id -> {
         float swing = 0.75F * grip(body);
         return 1.0F + (body.getRandom().nextFloat() * 2.0F - 1.0F) * swing;
      });
      component.setCooldown(ability.getId(), Math.max(1, Math.round(left * factor)));
      AbilityCooldownComponent.syncToClient(body);
      if (factor > 1.25F) {
         AuthoritySupport.bar(body, "lotm.black_emperor.false_law_heaven.the_nation_stretches_the_cooldown");
      } else if (factor < 0.75F) {
         AuthoritySupport.bar(body, "lotm.black_emperor.false_law_heaven.the_nation_cuts_the_cooldown");
      }
   }

   public static float grip(LivingEntity body) {
      if (!BeyonderData.isBeyonder(body)) {
         return emperor(body) ? 0.25F : 1.0F;
      } else {
         int sequence = Mth.clamp(BeyonderData.getSequence(body), 0, 9);
         float grip = 1.0F - 0.06F * (9 - sequence);
         return emperor(body) ? grip * 0.25F : grip;
      }
   }

   public static boolean emperor(LivingEntity body) {
      return FIELDS.containsKey(body.getUUID());
   }

   private static void rollAttribute(LivingEntity body) {
      List<Holder<Attribute>> pool = new ArrayList<>(POOL);

      for (int roll = 0; roll < 2 && !pool.isEmpty(); roll++) {
         AttributeInstance attribute = body.getAttribute(pool.remove(body.getRandom().nextInt(pool.size())));
         if (attribute == null) {
            continue;
         }
         float swing = (0.25F + 0.5F * body.getRandom().nextFloat()) * grip(body);
         float amount = body.getRandom().nextBoolean() ? swing : -swing;
         attribute.removeModifier(ROLL_ID);
         attribute.addTransientModifier(new AttributeModifier(ROLL_ID, amount, Operation.ADD_MULTIPLIED_BASE));
      }

      body.setHealth(Mth.clamp(body.getHealth(), 1.0F, body.getMaxHealth()));
   }

   private static LivingEntity findBody(FalseLawHeaven.Field field, UUID id) {
      Entity entity = field.level.getEntity(id);
      if (entity instanceof LivingEntity living) {
         return living;
      }
      MinecraftServer server = field.level.getServer();
      if (server == null) {
         return null;
      }
      for (ServerLevel other : server.getAllLevels()) {
         if (other == field.level) {
            continue;
         }
         Entity check = other.getEntity(id);
         if (check instanceof LivingEntity living) {
            return living;
         }
      }

      return null;
   }

   private static void dropAttribute(FalseLawHeaven.Field field, UUID id) {
      LivingEntity body = findBody(field, id);
      if (body == null) {
         return;
      }
      for (Holder<Attribute> key : POOL) {
         AttributeInstance attribute = body.getAttribute(key);
         if (attribute != null) {
            attribute.removeModifier(ROLL_ID);
         }
      }

      body.setHealth(Mth.clamp(body.getHealth(), 1.0F, body.getMaxHealth()));
   }

   private static void plan(FalseLawHeaven.Field field) {
      int cx = Mth.floor(field.center.x);
      int cz = Mth.floor(field.center.z);

      for (int x = -48; x <= 48; x++) {
         for (int z = -48; z <= 48; z++) {
            if (x * x + z * z > 2304) {
               continue;
            }
            field.columns.add(new int[]{cx + x, cz + z});
         }
      }
   }

   private static void spread(FalseLawHeaven.Field field) {
      int done = 0;

      while (field.painted < field.columns.size() && done < 100) {
         int[] column = field.columns.get(field.painted++);
         done++;
         paintColumn(field.level, column[0], column[1], field.saved);
      }
   }

   public static boolean keepAsIs(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.hasBlockEntity()) {
         return true;
      }
      if (state.getMenuProvider(level, pos) != null) {
         return true;
      }
      Block block = state.getBlock();
      if (block instanceof DoorBlock
         || block instanceof TrapDoorBlock
         || block instanceof FenceGateBlock
         || block instanceof ButtonBlock
         || block instanceof LeverBlock
         || block instanceof BedBlock) {
         return true;
      }
      return state.is(Blocks.CRAFTING_TABLE)
         || state.is(Blocks.ENCHANTING_TABLE)
         || state.is(Blocks.ANVIL)
         || state.is(Blocks.CHIPPED_ANVIL)
         || state.is(Blocks.DAMAGED_ANVIL)
         || state.is(Blocks.GRINDSTONE)
         || state.is(Blocks.STONECUTTER)
         || state.is(Blocks.SMITHING_TABLE)
         || state.is(Blocks.LOOM)
         || state.is(Blocks.CARTOGRAPHY_TABLE);
   }

   private static void paintColumn(ServerLevel level, int px, int pz, List<FalseLawHeaven.Saved> saved) {
      int top = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, px, pz) - 1;
      if (top <= level.getMinBuildHeight()) {
         return;
      }
      int lowest = top;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int other = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, px + dx, pz + dz) - 1;
            if (other < lowest) {
               lowest = other;
            }
         }
      }

      for (int y = lowest; y <= top; y++) {
         BlockPos pos = new BlockPos(px, y, pz);
         BlockState old = level.getBlockState(pos);
         if (old.isAir() || !old.isSolid()) {
            continue;
         }
         if (keepAsIs(level, pos)) {
            continue;
         }
         saved.add(new FalseLawHeaven.Saved(pos, old));
         level.setBlock(pos, y == top ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState(), 2);
      }

      BlockPos below = new BlockPos(px, lowest - 1, pz);
      BlockState oldBelow = level.getBlockState(below);
      if (oldBelow.isAir() || !oldBelow.isSolid()) {
         return;
      }
      if (keepAsIs(level, below)) {
         return;
      }
      saved.add(new FalseLawHeaven.Saved(below, oldBelow));
      level.setBlock(below, Blocks.BLACKSTONE.defaultBlockState(), 2);
   }

   private static void restore(ServerLevel level, FalseLawHeaven.Saved saved) {
      BlockState now = level.getBlockState(saved.pos);
      if (!now.is(Blocks.BLACKSTONE) && !now.is(Blocks.BLACK_CONCRETE)) {
         return;
      }
      level.setBlock(saved.pos, saved.state, 2);
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent event) {
      for (Entry<UUID, FalseLawHeaven.Field> entry : Map.copyOf(FIELDS).entrySet()) {
         end(entry.getKey(), entry.getValue());
      }

      for (FalseLawHeaven.Restore job : RESTORES) {
         while (job.cursor < job.blocks.size()) {
            restore(job.level, job.blocks.get(job.cursor++));
         }
      }

      clearServerState();
   }

   public static void clearServerState() {
      FIELDS.clear();
      RESTORES.clear();
   }

   private static void restoreSlices() {
      if (RESTORES.isEmpty()) {
         return;
      }
      Iterator<FalseLawHeaven.Restore> iterator = RESTORES.iterator();

      while (iterator.hasNext()) {
         FalseLawHeaven.Restore job = iterator.next();

         for (int done = 0; job.cursor < job.blocks.size() && done < 1000; done++) {
            FalseLawHeaven.Saved saved = job.blocks.get(job.cursor++);
            restore(job.level, saved);
         }

         if (job.cursor >= job.blocks.size()) {
            iterator.remove();
         }
      }
   }

   private static void end(UUID ownerId, FalseLawHeaven.Field field) {
      FIELDS.remove(ownerId, field);
      RESTORES.add(new FalseLawHeaven.Restore(field.level, new ArrayList<>(field.saved)));
      field.saved.clear();

      for (UUID id : List.copyOf(field.inside)) {
         dropAttribute(field, id);
         clearModels(id);
         LivingEntity living = findBody(field, id);
         if (living != null) {
            AuthoritySupport.bar(living, "lotm.black_emperor.false_law_heaven.the_nation_falls_order_returns");
         }
      }

      field.inside.clear();
      field.cooldowns.clear();
      field.roster = List.of();
      field.level.playSound(null, BlockPos.containing(field.center), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.4F, 0.6F);
   }

   private static final class Field {
      final ServerLevel level;
      final Vec3 center;
      final long end;
      final List<int[]> columns = new ArrayList<>();
      final List<FalseLawHeaven.Saved> saved = new ArrayList<>();
      final Set<UUID> inside = new HashSet<>();
      final Map<UUID, Map<String, Float>> cooldowns = new HashMap<>();
      List<UUID> roster = List.of();
      int painted;

      Field(ServerLevel level, Vec3 center, long end) {
         this.level = level;
         this.center = center;
         this.end = end;
      }
   }

   private static final class Restore {
      final ServerLevel level;
      final List<FalseLawHeaven.Saved> blocks;
      int cursor;

      Restore(ServerLevel level, List<FalseLawHeaven.Saved> blocks) {
         this.level = level;
         this.blocks = blocks;
      }
   }

   private static final class Saved {
      final BlockPos pos;
      final BlockState state;

      Saved(BlockPos pos, BlockState state) {
         this.pos = pos;
         this.state = state;
      }
   }
}
