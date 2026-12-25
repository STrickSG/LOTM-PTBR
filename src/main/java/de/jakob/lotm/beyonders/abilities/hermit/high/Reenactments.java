package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AllyComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.common.MythicalCreatureFormAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitControl;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.spells.SceneMemory;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.SpiritBarrierEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarDomeEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class Reenactments {
   private static final Random RANDOM = new Random();
   private static final ResourceLocation SLOW_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_chess_slow");
   private static final ResourceLocation ATTACK_SLOW_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_chess_attack");
   public static final ResourceKey<Level> REALM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_realm"));
   private static final Map<UUID, Long> BETRAYED = new ConcurrentHashMap<>();
   private static final Map<UUID, Reenactments.ReturnPoint> AVALON_RETURN = new ConcurrentHashMap<>();
   private static final Map<UUID, HermitFieldEntity> AVALON_GATES = new ConcurrentHashMap<>();
   private static final Map<UUID, Set<UUID>> CODED = new ConcurrentHashMap<>();
   private static final String RETURN_TAG = "lotm_avalon_return";
   private static final Map<String, TagKey<Structure>> STRUCTURE_NAMES = Map.ofEntries(
      Map.entry("village", StructureTags.VILLAGE),
      Map.entry("mineshaft", StructureTags.MINESHAFT),
      Map.entry("shipwreck", StructureTags.SHIPWRECK),
      Map.entry("ruined portal", StructureTags.RUINED_PORTAL),
      Map.entry("ocean ruin", StructureTags.OCEAN_RUIN),
      Map.entry("monument", StructureTags.ON_OCEAN_EXPLORER_MAPS),
      Map.entry("mansion", StructureTags.ON_WOODLAND_EXPLORER_MAPS),
      Map.entry("treasure", StructureTags.ON_TREASURE_MAPS),
      Map.entry("trial", StructureTags.ON_TRIAL_CHAMBERS_MAPS),
      Map.entry("eye", StructureTags.EYE_OF_ENDER_LOCATED),
      Map.entry("stronghold", StructureTags.EYE_OF_ENDER_LOCATED)
   );

   private Reenactments() {
   }

   public static boolean cast(ServerLevel level, LivingEntity caster, Reenactment r, float power, LivingEntity target) {
      return switch (r) {
         case FEAST_OF_BETRAYAL -> feast(level, caster, target);
         case CHESS_GAME_OF_TIME -> chess(level, caster);
         case AVALON -> avalon(level, caster);
         case SPEAR_OF_LONGINUS -> spear(level, caster, power, target);
         case UGLY_DUCKLING -> duckling(level, caster);
         case SNOW_WHITE -> snowWhite(level, caster);
         case EMPERORS_NEW_CLOTHES -> emperor(level, caster);
         case ARIADNES_THREAD -> ariadne(level, caster);
         case JACK_AND_THE_BEANSTALK -> beanstalk(level, caster);
         case LITTLE_MERMAID -> mermaid(level, caster);
         case PEACH_BLOSSOMS_SOURCE -> peach(level, caster);
         case SLEEPING_BEAUTY -> sleepingBeauty(level, caster, target);
         case BOYS_MAGIC_HORN -> horn(level, caster, power, target);
         case HADES_HELMET -> hades(level, caster);
         case LITTLE_MATCH_GIRL -> match(level, caster);
         case CINDERELLA -> cinderella(level, caster, target);
         case NINE_SUNS -> nineSuns(level, caster, power, target);
         case SUN_AND_SHADOW -> sunAndShadow(level, caster, power, target);
         case LOSS_OF_CONTROL_GAZE -> gaze(level, caster, power, target);
         case HIDDEN_REVIVAL -> false;
      };
   }

   private static LivingEntity pick(LivingEntity caster, LivingEntity given, int range) {
      return given != null && given.isAlive() ? given : AbilityUtil.getTargetEntity(caster, range, 1.5F);
   }

   private static boolean enemy(LivingEntity caster, LivingEntity e) {
      return e != caster && e.isAlive() && AbilityUtil.mayDamage(caster, e);
   }

   private static boolean evil(LivingEntity e) {
      if (AbilityUtil.isUndeadOrEvil(e)) {
         return true;
      } else {
         String p = BeyonderData.isBeyonder(e) ? BeyonderData.getPathway(e) : "";
         return "abyss".equals(p) || "mother".equals(p) || "darkness".equals(p);
      }
   }

   private static void hit(ServerLevel level, LivingEntity caster, LivingEntity e, ResourceKey<DamageType> type, float amount) {
      e.invulnerableTime = 0;
      e.hurt(ModDamageTypes.source(level, type, caster), amount);
   }

   private static boolean feast(ServerLevel level, LivingEntity caster, LivingEntity given) {
      LivingEntity target = pick(caster, given, 24);
      if (target == null) {
         return false;
      } else {
         FxHandler.play(level, "hermit_sigil_gold", target.position().add(0.0, target.getBbHeight() + 0.5, 0.0), 1.2);
         FxHandler.playOnBody(level, "hermit_colorless_flame", target);
         level.playSound(null, target.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.6F);
         if (target instanceof ServerPlayer p) {
            PacketHandler.sendToPlayer(p, HermitHighPacket.vision(-860322293, 1.5F, "lotm.hermit.vision.feast"));
         }

         if (caster instanceof ServerPlayer p) {
            PacketHandler.sendToPlayer(p, HermitHighPacket.vision(-2001172981, 1.0F, "lotm.hermit.vision.feast"));
         }

         BETRAYED.put(target.getUUID(), level.getGameTime() + 120L);
         if (target instanceof Player player) {
            List<Integer> slots = new ArrayList<>();

            for (int i = 0; i < 9; i++) {
               if (!player.getInventory().getItem(i).isEmpty()) {
                  slots.add(i);
               }
            }

            Collections.shuffle(slots, RANDOM);
            int drops = Math.min(slots.size(), 1 + RANDOM.nextInt(2));

            for (int ix = 0; ix < drops; ix++) {
               ItemStack stack = player.getInventory().removeItemNoUpdate(slots.get(ix));
               player.drop(stack, true, false);
            }
         } else if (target instanceof Mob mob) {
            Map<EquipmentSlot, ItemStack> stored = new HashMap<>();

            for (EquipmentSlot slot : EquipmentSlot.values()) {
               ItemStack s = mob.getItemBySlot(slot);
               if (!s.isEmpty()) {
                  stored.put(slot, s.copy());
                  mob.setItemSlot(slot, ItemStack.EMPTY);
               }
            }

            ServerScheduler.scheduleDelayed(120, () -> {
               if (mob.isAlive()) {
                  stored.forEach((slotx, sx) -> {
                     if (mob.getItemBySlot(slotx).isEmpty()) {
                        mob.setItemSlot(slotx, sx);
                     }
                  });
               }
            }, level);
         }

         return true;
      }
   }

   private static boolean betrayed(LivingEntity e) {
      Long until = BETRAYED.get(e.getUUID());
      if (until == null) {
         return false;
      } else if (e.level().getGameTime() >= until) {
         BETRAYED.remove(e.getUUID());
         return false;
      } else {
         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onDamage(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (target.level().isClientSide) return;
      Entity attacker = event.getSource().getEntity();
      if (attacker instanceof LivingEntity a && betrayed(a) && event.getSource().getDirectEntity() == a) {
         event.setCanceled(true);
         a.invulnerableTime = 0;
         a.hurt(a.damageSources().magic(), event.getAmount());
         return;
      }

      if (betrayed(target)) {
         float armor = target.getArmorValue();
         if (armor > 0.0F) event.setAmount(event.getAmount() / Math.max(0.2F, 1.0F - Math.min(20.0F, armor) / 25.0F));
      }
   }

   private static boolean chess(ServerLevel level, LivingEntity caster) {
      Set<UUID> slowed = new HashSet<>();
      Set<Integer> slowedShots = new HashSet<>();
      level.playSound(null, caster.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.5F, 0.5F);
      HermitFieldEntity.spawn(level, 0, caster.position(), 8.0F, 160).owner(caster).tick(f -> {
         for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, f.getBoundingBox().inflate(10.0))) {
            boolean in = e != caster && f.inside(e.position()) && !isAlly(caster, e);
            if (in && slowed.add(e.getUUID())) {
               timeSlow(e, true);
            } else if (!in && slowed.remove(e.getUUID())) {
               timeSlow(e, false);
            }
         }

         for (Projectile p : level.getEntitiesOfClass(Projectile.class, f.getBoundingBox().inflate(9.0))) {
            if (p.getOwner() != caster && f.inside(p.position()) && slowedShots.add(p.getId())) {
               p.setDeltaMovement(p.getDeltaMovement().scale(0.5));
               p.hurtMarked = true;
            }
         }
      }).end(f -> {
         for (UUID id : slowed) {
            if (level.getEntity(id) instanceof LivingEntity living) {
               timeSlow(living, false);
            }
         }
      });
      return true;
   }

   private static void timeSlow(LivingEntity e, boolean on) {
      modifier(e, Attributes.MOVEMENT_SPEED, SLOW_ID, on ? -0.5 : 0.0);
      modifier(e, Attributes.ATTACK_SPEED, ATTACK_SLOW_ID, on ? -0.5 : 0.0);
      modifier(e, Attributes.FLYING_SPEED, SLOW_ID, on ? -0.5 : 0.0);
   }

   private static void modifier(LivingEntity e, Holder<Attribute> attribute, ResourceLocation id, double amount) {
      AttributeInstance instance = e.getAttribute(attribute);
      if (instance != null) {
         instance.removeModifier(id);
         if (amount != 0.0) {
            instance.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_MULTIPLIED_TOTAL));
         }
      }
   }

   static boolean isAlly(LivingEntity caster, LivingEntity e) {
      return ((AllyComponent)caster.getData(ModAttachments.ALLY_COMPONENT.get())).isAlly(e.getUUID());
   }

   public static String realmCode(UUID owner) {
      return String.format("%06d", Math.floorMod(owner.getLeastSignificantBits() ^ owner.getMostSignificantBits(), 1000000L));
   }

   private static BlockPos plot(UUID owner) {
      int index = Math.floorMod(owner.hashCode(), 4096);
      return new BlockPos(index % 64 * 512 - 16384, 100, index / 64 * 512 - 16384);
   }

   private static boolean avalon(ServerLevel level, LivingEntity caster) {
      if (caster instanceof ServerPlayer player) {
         ServerLevel realm = level.getServer().getLevel(REALM);
         if (realm == null) {
            return false;
         } else if (level == realm) {
            leaveAvalon(player);
            return true;
         } else {
            HermitFieldEntity old = AVALON_GATES.remove(player.getUUID());
            if (old != null) {
               old.discard();
            }

            Vec3 at = caster.position().add(caster.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.0));
            HermitFieldEntity gate = HermitFieldEntity.spawn(level, 2, at, 1.4F, 400).owner(caster).data((int)(caster.getYRot() + 90.0F));
            AVALON_GATES.put(player.getUUID(), gate);
            gate.tick(f -> {
               if (f.tickCount % 5 == 0) {
                  for (ServerPlayer visitor : level.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(1.2, 3.0, 1.2))) {
                     if (visitor == player || isAlly(player, visitor) || allowed(player.getUUID(), visitor.getUUID())) {
                        enterAvalon(visitor, player.getUUID(), realm);
                     }
                  }
               }
            }).end(f -> AVALON_GATES.remove(player.getUUID(), f));
            level.playSound(null, at.x, at.y, at.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.6F, 1.6F);
            player.displayClientMessage(Component.translatable("lotm.hermit.avalon.code", new Object[]{realmCode(player.getUUID())}).withColor(16770984), false);
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean allowed(UUID owner, UUID visitor) {
      return CODED.getOrDefault(owner, Set.of()).contains(visitor);
   }

   private static void enterAvalon(ServerPlayer visitor, UUID owner, ServerLevel realm) {
      if (visitor.level() != realm) {
         setReturn(visitor, new Reenactments.ReturnPoint(visitor.level().dimension(), visitor.position(), owner));
         BlockPos plot = plot(owner);
         buildIsle(realm, plot);
         FxHandler.play((ServerLevel)visitor.level(), "hermit_fade", visitor.position(), 1.0);
         visitor.teleportTo(
            realm,
            plot.getX() + 0.5 + RANDOM.nextInt(5) - 2.0,
            plot.getY() + 1,
            plot.getZ() + 0.5 + RANDOM.nextInt(5) - 2.0,
            visitor.getYRot(),
            visitor.getXRot()
         );
         FxHandler.play(realm, "hermit_summon", visitor.position(), 1.0);
         visitor.displayClientMessage(Component.translatable("lotm.hermit.avalon.entered").withColor(16770984), true);
      }
   }

   private static void leaveAvalon(ServerPlayer visitor) {
      Reenactments.ReturnPoint back = AVALON_RETURN.remove(visitor.getUUID());
      visitor.getPersistentData().remove("lotm_avalon_return");
      if (back == null) {
         back = loadReturn(visitor);
      }

      ServerLevel to = back == null ? null : visitor.server.getLevel(back.dimension);
      Vec3 pos;
      if (to != null && to.dimension() != REALM) {
         pos = back.pos;
      } else {
         to = visitor.server.getLevel(visitor.getRespawnDimension());
         BlockPos spawn = visitor.getRespawnPosition();
         if (to == null || spawn == null) {
            to = visitor.server.overworld();
            spawn = to.getSharedSpawnPos();
         }

         BlockPos top = to.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, spawn);
         pos = Vec3.atBottomCenterOf(spawn.getY() > top.getY() ? spawn : top);
      }

      visitor.teleportTo(to, pos.x, pos.y, pos.z, visitor.getYRot(), visitor.getXRot());
      FxHandler.play(to, "hermit_summon", visitor.position(), 1.0);
   }

   private static void setReturn(ServerPlayer visitor, Reenactments.ReturnPoint point) {
      AVALON_RETURN.put(visitor.getUUID(), point);
      CompoundTag tag = new CompoundTag();
      tag.putString("dim", point.dimension.location().toString());
      tag.putDouble("x", point.pos.x);
      tag.putDouble("y", point.pos.y);
      tag.putDouble("z", point.pos.z);
      tag.putUUID("owner", point.owner);
      visitor.getPersistentData().put("lotm_avalon_return", tag);
   }

   private static Reenactments.ReturnPoint loadReturn(ServerPlayer player) {
      if (!player.getPersistentData().contains("lotm_avalon_return")) {
         return null;
      } else {
         CompoundTag tag = player.getPersistentData().getCompound("lotm_avalon_return");
         ResourceLocation dim = ResourceLocation.tryParse(tag.getString("dim"));
         return dim != null && tag.hasUUID("owner")
            ? new Reenactments.ReturnPoint(
               ResourceKey.create(Registries.DIMENSION, dim), new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")), tag.getUUID("owner")
            )
            : null;
      }
   }

   private static void buildIsle(ServerLevel realm, BlockPos c) {
      if (realm.getBlockState(c).isAir()) {
         for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
               double d = Math.sqrt(dx * dx + dz * dz);
               if (!(d > 12.0)) {
                  int depth = (int)((12.0 - d) * 0.6) + 1;

                  for (int dy = 0; dy < depth; dy++) {
                     BlockState s = dy == 0
                        ? Blocks.MOSS_BLOCK.defaultBlockState()
                        : (dy < 3 ? Blocks.DIRT.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
                     realm.setBlock(c.offset(dx, -dy, dz), s, 2);
                  }

                  if (d < 11.0 && RANDOM.nextFloat() < 0.08F) {
                     realm.setBlock(c.offset(dx, 1, dz), Blocks.PINK_PETALS.defaultBlockState(), 2);
                  }
               }
            }
         }

         int[][] trees = new int[][]{{5, 3}, {-6, 2}, {2, -6}, {-3, -5}, {7, -2}};

         for (int[] t : trees) {
            BlockPos base = c.offset(t[0], 1, t[1]);

            for (int y = 0; y < 4; y++) {
               realm.setBlock(base.above(y), Blocks.CHERRY_LOG.defaultBlockState(), 2);
            }

            for (int dx = -2; dx <= 2; dx++) {
               for (int dzx = -2; dzx <= 2; dzx++) {
                  for (int dy = 3; dy <= 5; dy++) {
                     if (Math.abs(dx) + Math.abs(dzx) + Math.abs(dy - 4) <= 4) {
                        BlockPos p = base.offset(dx, dy, dzx);
                        if (realm.getBlockState(p).isAir()) {
                           realm.setBlock(p, (BlockState)Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
                        }
                     }
                  }
               }
            }
         }

         realm.setBlock(c.above(), Blocks.LANTERN.defaultBlockState(), 2);
      }
   }

   @SubscribeEvent
   public static void onChat(ServerChatEvent event) {
      String text = event.getRawText().trim();
      if (text.matches("\\d{6}")) {
         ServerPlayer sender = event.getPlayer();

         for (Entry<UUID, HermitFieldEntity> e : AVALON_GATES.entrySet()) {
            HermitFieldEntity gate = e.getValue();
            if (gate.level() == sender.level() && !(gate.distanceToSqr(sender) > 64.0) && realmCode(e.getKey()).equals(text)) {
               CODED.computeIfAbsent(e.getKey(), k -> ConcurrentHashMap.newKeySet()).add(sender.getUUID());
               event.setCanceled(true);
               sender.displayClientMessage(Component.translatable("lotm.hermit.avalon.code_accepted").withColor(16770984), true);
               return;
            }
         }
      }
   }

   private static void closeAvalon(UUID owner, MinecraftServer server) {
      HermitFieldEntity gate = AVALON_GATES.remove(owner);
      if (gate != null) {
         gate.discard();
      }

      CODED.remove(owner);

      for (Entry<UUID, Reenactments.ReturnPoint> e : new ArrayList<>(AVALON_RETURN.entrySet())) {
         if (e.getValue().owner.equals(owner)) {
            ServerPlayer visitor = server.getPlayerList().getPlayer(e.getKey());
            if (visitor != null && visitor.level().dimension() == REALM) {
               leaveAvalon(visitor);
               visitor.displayClientMessage(Component.translatable("lotm.hermit.avalon.closed").withStyle(ChatFormatting.GRAY), true);
            } else {
               AVALON_RETURN.remove(e.getKey());
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDeath(LivingDeathEvent event) {
      if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
         closeAvalon(player.getUUID(), player.server);
         if (player.level().dimension() == REALM) {
            AVALON_RETURN.remove(player.getUUID());
            player.getPersistentData().remove("lotm_avalon_return");
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         Reenactments.ReturnPoint var3 = AVALON_RETURN.remove(player.getUUID());
         closeAvalon(player.getUUID(), player.server);
         if (var3 != null && player.level().dimension() == REALM) {
            setReturn(player, var3);
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         Reenactments.ReturnPoint var3 = loadReturn(player);
         if (player.level().dimension() != REALM) {
            player.getPersistentData().remove("lotm_avalon_return");
         } else if (var3 != null && var3.owner.equals(player.getUUID())) {
            AVALON_RETURN.put(player.getUUID(), var3);
         } else {
            ServerScheduler.scheduleDelayed(1, () -> {
               if (!player.isRemoved() && player.level().dimension() == REALM) {
                  leaveAvalon(player);
                  player.displayClientMessage(Component.translatable("lotm.hermit.avalon.closed").withStyle(ChatFormatting.GRAY), true);
               }
            }, player.serverLevel());
         }
      }
   }

   private static boolean spear(ServerLevel level, LivingEntity caster, float power, LivingEntity given) {
      LivingEntity target = pick(caster, given, 64);
      if (target == null) {
         return false;
      } else {
         Vec3 start = caster.getEyePosition().add(caster.getLookAngle().scale(1.2));
         float damage = 40.0F * power;
         double[] speed = new double[]{0.9};
         int[] jumps = new int[]{0};
         Vec3[] last = new Vec3[]{target.position()};
         level.playSound(null, caster.blockPosition(), (SoundEvent)SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 1.5F, 0.6F);
         HermitFieldEntity spear = HermitFieldEntity.spawn(level, 3, start, 1.0F, 200).owner(caster).target(target);
         spear.setDest(caster.getLookAngle());
         spear.tick(f -> {
            if (!target.isAlive()) {
               f.discard();
            } else if (target.level() != level) {
               f.discard();
            } else if (target.position().distanceToSqr(last[0]) > 64.0 && ++jumps[0] >= 5 && !target.hasLineOfSight(f)) {
               FxHandler.play(level, "hermit_star_fade", f.position(), 1.0);
               f.discard();
            } else {
               last[0] = target.position();
               Vec3 aim = target.getBoundingBox().getCenter().subtract(f.position());
               double dist = aim.length();
               speed[0] = Math.min(2.6, speed[0] + 0.06);
               Vec3 dir = aim.normalize();
               Vec3 heading = new Vec3(f.dest().x, f.dest().y, f.dest().z);
               if (heading.lengthSqr() < 1.0E-4) {
                  heading = dir;
               }

               heading = heading.normalize().lerp(dir, 0.35).normalize();
               f.setDest(heading);
               f.setPos(f.position().add(heading.scale(Math.min(dist, speed[0]))));
               if (dist < 1.4) {
                  hit(level, caster, target, ModDamageTypes.LIGHT, damage);
                  target.knockback(1.2, -heading.x, -heading.z);
                  FxHandler.play(level, "hermit_stellar_shatter", target.getBoundingBox().getCenter(), 1.2);
                  level.playSound(null, target.blockPosition(), (SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.2F, 1.4F);
                  f.discard();
               }
            }
         });
         return true;
      }
   }

   private static boolean duckling(ServerLevel level, LivingEntity caster) {
      if (LOTMCraft.abilityHandler.getById("mythical_creature_form_ability") instanceof MythicalCreatureFormAbility form) {
         HermitHigh.set(caster, HermitHigh.State.SAFE_FORM, 200);
         if (!form.isActiveForEntity(caster)) {
            form.onAbilityUse(level, caster);
         }

         if (!form.isActiveForEntity(caster)) {
            HermitHigh.clear(caster, HermitHigh.State.SAFE_FORM);
            return false;
         } else {
            HermitFieldEntity.spawn(level, 26, caster.position(), 2.0F, 200).owner(caster).follow(caster, 0.0);
            ServerScheduler.scheduleDelayed(200, () -> {
               HermitHigh.clear(caster, HermitHigh.State.SAFE_FORM);
               if (caster.isAlive() && form.isActiveForEntity(caster)) {
                  form.forceCancel(level, caster);
               }
            }, level);
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean snowWhite(ServerLevel level, LivingEntity caster) {
      HermitHigh.set(caster, HermitHigh.State.SNOW_WHITE, 6000);
      SceneMemory.wipe(level, caster.position(), 32.0, caster.getId());
      HermitFieldEntity.spawn(level, 4, caster.position(), 1.0F, 6000).owner(caster).follow(caster, 0.0).tick(f -> {
         if (f.tickCount % 100 == 0) {
            SceneMemory.wipe(level, caster.position(), 32.0, caster.getId());
         }

         if (!HermitHigh.has(caster, HermitHigh.State.SNOW_WHITE)) {
            f.discard();
         }
      });
      level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 0.6F);
      return true;
   }

   private static boolean emperor(ServerLevel level, LivingEntity caster) {
      HermitHigh.set(caster, HermitHigh.State.GHOST, 200);
      FxHandler.playOnBody(level, "hermit_fade", caster);
      level.playSound(null, caster.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.PLAYERS, 1.0F, 1.3F);
      return true;
   }

   private static boolean ariadne(ServerLevel level, LivingEntity caster) {
      if (caster instanceof ServerPlayer player) {
         boolean mentor = HermitUtil.atLeast(player, 0);
         ItemStack held = player.getOffhandItem().isEmpty() ? player.getMainHandItem() : player.getOffhandItem();
         if (held.has(DataComponents.CUSTOM_NAME) && !held.has(ModDataComponents.PORTRAIT_TARGET)) {
            String name = held.getHoverName().getString().toLowerCase(Locale.ROOT).trim();
            TagKey<Structure> tag = null;

            for (Entry<String, TagKey<Structure>> e : STRUCTURE_NAMES.entrySet()) {
               if (name.contains(e.getKey())) {
                  tag = e.getValue();
               }
            }

            if (tag == null) {
               HermitUtil.warn(player, "lotm.hermit.ariadne.unknown_structure", name);
               return false;
            } else {
               BlockPos found = level.findNearestMapStructure(tag, player.blockPosition(), 64, false);
               if (found == null) {
                  HermitUtil.warn(player, "lotm.hermit.ariadne.none");
                  return false;
               } else {
                  HermitFieldEntity.spawn(level, 5, player.position(), 1.0F, 400).owner(player).follow(player, 0.0).setDest(Vec3.atCenterOf(found));
                  int dist = (int)Math.sqrt(found.distSqr(player.blockPosition()));
                  HermitUtil.message(player, "lotm.hermit.ariadne.points", held.getHoverName(), dist);
                  return true;
               }
            }
         } else {
            Vec3 dest = null;
            if (held.has(ModDataComponents.PORTRAIT_TARGET)) {
               UUID id = (UUID)held.get(ModDataComponents.PORTRAIT_TARGET);
               Entity subject = level.getServer().getPlayerList().getPlayer(id);
               if (subject == null) {
                  subject = level.getEntity(id);
               }

               if (subject instanceof LivingEntity living && HermitHigh.undivinable(player, living)) {
                  subject = null;
               }

               if (subject != null && subject.level() == level) {
                  dest = subject.position();
               }
            } else if (held.has(DataComponents.LODESTONE_TRACKER)) {
               LodestoneTracker tracker = (LodestoneTracker)held.get(DataComponents.LODESTONE_TRACKER);
               if (tracker != null && tracker.target().isPresent()) {
                  GlobalPos gp = (GlobalPos)tracker.target().get();
                  if (gp.dimension() == level.dimension()) {
                     dest = Vec3.atBottomCenterOf(gp.pos().above());
                  }
               }
            }

            if (dest == null && player.getRespawnPosition() != null && player.getRespawnDimension() == level.dimension()) {
               dest = Vec3.atBottomCenterOf(player.getRespawnPosition().above());
            }

            if (dest == null) {
               HermitUtil.warn(player, "lotm.hermit.ariadne.no_waypoint");
               return false;
            } else {
               double distance = dest.distanceTo(player.position());
               if (distance > 2000.0 && !mentor) {
                  HermitUtil.warn(player, "lotm.hermit.ariadne.too_far", (int)distance);
                  return false;
               } else {
                  Vec3 from = player.position();
                  Vec3 to = dest;
                  HermitFieldEntity thread = HermitFieldEntity.spawn(level, 5, from, 1.0F, 220).owner(player).follow(player, 0.0);
                  thread.setDest(to);
                  FxHandler.play(level, "hermit_fade", from, 1.0);
                  level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1.0F, 0.6F);
                  HermitUtil.message(player, "lotm.hermit.ariadne.walking", (int)distance);
                  ServerScheduler.scheduleForDuration(20, 1, 200, () -> {
                     if (player.isAlive() && player.level() == level) {
                        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 5, 0, false, false));
                        HermitHigh.set(player, HermitHigh.State.VANISHED, 5);
                        player.fallDistance = 0.0F;
                     }
                  }, () -> {
                     if (player.isAlive() && player.level() == level) {
                        BlockPos land = BlockPos.containing(to);
                        level.getChunk(land);
                        player.teleportTo(to.x, to.y, to.z);
                        player.fallDistance = 0.0F;
                        FxHandler.play(level, "hermit_summon", to, 1.2);
                        level.playSound(null, land, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.6F);
                     }
                  }, level);
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private static boolean beanstalk(final ServerLevel level, LivingEntity caster) {
      BlockPos center = caster.blockPosition();
      final Map<BlockPos, BlockState> placed = new HashMap<>();
      Map<UUID, Long> rootedAt = new HashMap<>();
      int stalks = 7;

      for (int i = 0; i < stalks; i++) {
         final double a = (Math.PI * 2) * i / stalks + RANDOM.nextDouble() * 0.5;
         double d = 3.0 + RANDOM.nextDouble() * 8.0;
         final BlockPos base = ground(level, center.offset((int)(Math.cos(a) * d), 4, (int)(Math.sin(a) * d)));
         if (base != null) {
            int height = 12 + RANDOM.nextInt(9);
            int delay = i * 3;
            ServerScheduler.scheduleForDuration(
               delay,
               1,
               height,
               new Runnable() {
                  int y = 0;

                  @Override
                  public void run() {
                     double sway = Math.sin(this.y * 0.35 + a) * 1.2;
                     BlockPos p = base.offset((int)Math.round(sway), this.y, (int)Math.round(Math.cos(this.y * 0.3 + a) * 0.8));
                     Reenactments.put(level, p, (BlockState)Blocks.BAMBOO_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y), placed);

                     for (Direction dir : Plane.HORIZONTAL) {
                        if (Reenactments.RANDOM.nextFloat() < 0.55F) {
                           BlockPos v = p.relative(dir);
                           Reenactments.put(
                              level, v, (BlockState)Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(dir.getOpposite()), true), placed
                           );
                        }
                     }

                     if (this.y > 4 && this.y % 4 == 0) {
                        for (int dx = -2; dx <= 2; dx++) {
                           for (int dz = -2; dz <= 2; dz++) {
                              if (Math.abs(dx) + Math.abs(dz) <= 3 && !(Reenactments.RANDOM.nextFloat() < 0.25F)) {
                                 Reenactments.put(
                                    level,
                                    p.offset(dx, 1, dz),
                                    (BlockState)Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true),
                                    placed
                                 );
                              }
                           }
                        }
                     }

                     if (this.y % 3 == 0) {
                        level.playSound(null, p, SoundEvents.BIG_DRIPLEAF_TILT_UP, SoundSource.BLOCKS, 0.8F, 0.6F);
                     }

                     this.y++;
                  }
               },
               null,
               level
            );
         }
      }

      HermitFieldEntity.spawn(level, 25, Vec3.atBottomCenterOf(center), 12.0F, 1200).owner(caster).tick(f -> {
         if (f.tickCount % 5 == 0) {
            long now = level.getGameTime();

            for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, f.position(), 14.0)) {
               if (enemy(caster, e) && !isAlly(caster, e) && now - rootedAt.getOrDefault(e.getUUID(), -1000L) >= 60L && touching(level, e, placed)) {
                  rootedAt.put(e.getUUID(), now);
                  HermitControl.hold(caster, e, HermitControl.Kind.ROOT, 40, 0.0F);
                  FxHandler.playOnBody(level, "hermit_ropes", e);
               }
            }
         }
      }).end(f -> placed.forEach((p, s) -> {
         if (level.getBlockState(p).is(s.getBlock())) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
         }
      }));
      level.playSound(null, center, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 1.5F, 0.5F);
      return true;
   }

   private static BlockPos ground(ServerLevel level, BlockPos from) {
      BlockPos p = from;

      for (int i = 0; i < 12; i++) {
         if (!level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) {
            return p.above();
         }

         p = p.below();
      }

      return null;
   }

   private static void put(ServerLevel level, BlockPos p, BlockState state, Map<BlockPos, BlockState> placed) {
      if (!level.getBlockState(p).isAir() || placed.containsKey(p)) return;
      if (state.getBlock() instanceof VineBlock && !state.canSurvive(level, p)) return;
      level.setBlock(p, state, 3);
      placed.put(p.immutable(), state);
   }

   private static boolean touching(ServerLevel level, LivingEntity e, Map<BlockPos, BlockState> placed) {
      AABB box = e.getBoundingBox().inflate(0.3);

      for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
         BlockState s = placed.get(p);
         if (s != null && (s.is(Blocks.VINE) || s.is(Blocks.BAMBOO_BLOCK))) {
            return true;
         }
      }

      return false;
   }

   private static boolean mermaid(ServerLevel level, LivingEntity caster) {
      HermitHigh.set(caster, HermitHigh.State.MERMAID, 600);
      caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 600, 0, false, false, true));
      caster.setSilent(true);
      PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, caster.getId(), 600));
      FxHandler.playOnBody(level, "hermit_fade", caster);
      level.playSound(null, caster.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.PLAYERS, 1.0F, 1.4F);
      ServerScheduler.scheduleDelayed(600, () -> endMermaid(caster), level);
      return true;
   }

   public static void endMermaid(LivingEntity e) {
      boolean was = HermitHigh.has(e, HermitHigh.State.MERMAID);
      HermitHigh.clear(e, HermitHigh.State.MERMAID);
      e.setSilent(false);
      if (was) {
         e.removeEffect(MobEffects.INVISIBILITY);
         PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, e.getId(), 0));
      }
   }

   private static boolean peach(ServerLevel level, LivingEntity caster) {
      Map<Integer, Boolean> sides = new HashMap<>();
      level.playSound(null, caster.blockPosition(), SoundEvents.CHERRY_LEAVES_PLACE, SoundSource.PLAYERS, 2.0F, 0.6F);
      HermitFieldEntity.spawn(level, 1, caster.position(), 10.0F, 1200).owner(caster).tick(f -> {
         for (Projectile p : level.getEntitiesOfClass(Projectile.class, f.getBoundingBox().inflate(14.0))) {
            boolean in = f.inside(p.position());
            Boolean was = sides.put(p.getId(), in);
            if (was != null && was != in) {
               FxHandler.play(level, "hermit_barrier_ripple", p.position(), 0.6);
               p.discard();
            }
         }
      });
      return true;
   }

   private static boolean sleepingBeauty(ServerLevel level, LivingEntity caster, LivingEntity given) {
      LivingEntity target = pick(caster, given, 24);
      if (target == null) {
         return false;
      } else {
         boolean mob = !(target instanceof Player);
         target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
         target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 2));
         FxHandler.playOnBody(level, "hermit_sigil_scarlet", target);
         level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.6F);
         int sleep = mob ? 200 : 80;
         ServerScheduler.scheduleDelayed(30, () -> {
            if (target.isAlive()) {
               HermitFieldEntity zz = HermitFieldEntity.spawn(level, 28, target.position(), 1.0F, sleep).owner(caster).target(target).follow(target, 0.0);
               HermitControl.hold(caster, target, HermitControl.Kind.PARALYSIS, sleep, 0.01F, 1.0F, t -> zz.discard());
               AbilityUtil.sealAllTargetAbilities(caster, target, "sleeping_beauty", sleep);
               target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, sleep, 0, false, false));
            }
         }, level);
         return true;
      }
   }

   private static boolean horn(ServerLevel level, LivingEntity caster, float power, LivingEntity given) {
      Vec3 look = given != null ? given.getBoundingBox().getCenter().subtract(caster.getEyePosition()).normalize() : caster.getLookAngle();
      HermitFieldEntity horn = HermitFieldEntity.spawn(level, 7, caster.position(), 20.0F, 50).owner(caster).follow(caster, 0.0);
      horn.setDest(look);
      ServerScheduler.scheduleDelayed(
         14,
         () -> {
            if (caster.isAlive()) {
               horn.setData(horn.tickCount);
               Vec3 origin = caster.getEyePosition();
               Vec3 dir = caster.getLookAngle();
               horn.setDest(dir);
               level.playSound(
                  null, caster.blockPosition(), (SoundEvent)((Reference)SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2)).value(), SoundSource.PLAYERS, 4.0F, 0.5F
               );
               level.playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5F, 0.6F);

               for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, origin, 21.0)) {
                  if (enemy(caster, e) && inCone(origin, dir, e.getBoundingBox().getCenter(), 20.0, 0.6)) {
                     hit(level, caster, e, ModDamageTypes.IMPACT, 25.0F * power);
                     Vec3 push = e.position().subtract(caster.position()).normalize();
                     e.setDeltaMovement(e.getDeltaMovement().add(push.x * 2.4, 0.6, push.z * 2.4));
                     e.hurtMarked = true;
                  }
               }

               for (Entity ex : level.getEntities((Entity)null, caster.getBoundingBox().inflate(32.0))) {
                  boolean barrier = ex instanceof SpiritBarrierEntity
                     || ex instanceof StarDomeEntity
                     || ex instanceof HermitFieldEntity f && (f.kind() == 1 || f.kind() == 13);
                  if (barrier) {
                     float radius = ex instanceof HermitFieldEntity fx ? fx.radius() : 6.0F;
                     Vec3 closest = closestOnCone(origin, dir, ex.position(), 20.0);
                     if (!(closest.distanceTo(ex.position()) > radius + 2.0F)) {
                        FxHandler.play(level, "hermit_stellar_shatter", ex.position(), Math.max(1.0F, radius / 4.0F));
                        ex.discard();
                     }
                  }
               }
            }
         },
         level
      );
      return true;
   }

   private static boolean inCone(Vec3 origin, Vec3 dir, Vec3 point, double length, double cos) {
      Vec3 to = point.subtract(origin);
      double d = to.length();
      return !(d > length) && !(d < 0.01) ? to.normalize().dot(dir) >= cos : d < 0.01;
   }

   private static Vec3 closestOnCone(Vec3 origin, Vec3 dir, Vec3 point, double length) {
      double t = Math.max(0.0, Math.min(length, point.subtract(origin).dot(dir)));
      return origin.add(dir.scale(t));
   }

   private static boolean hades(ServerLevel level, LivingEntity caster) {
      HermitHigh.set(caster, HermitHigh.State.HADES, 200);
      caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false, true));
      PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, caster.getId(), 200));

      for (Mob mob : level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(48.0))) {
         if (mob.getTarget() == caster) {
            mob.setTarget(null);
         }
      }

      FxHandler.playOnBody(level, "hermit_fade", caster);
      level.playSound(null, caster.blockPosition(), (SoundEvent)SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5F, 0.5F);
      ServerScheduler.scheduleDelayed(200, () -> {
         caster.removeEffect(MobEffects.INVISIBILITY);
         PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, caster.getId(), 0));
      }, level);
      return true;
   }

   private static boolean match(ServerLevel level, LivingEntity caster) {
      Vec3 at = caster.position().add(caster.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(1.2));
      Set<UUID> seen = new HashSet<>();
      level.playSound(null, caster.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
      HermitFieldEntity.spawn(level, 6, at, 16.0F, 100).owner(caster).tick(f -> {
         if (f.tickCount % 5 == 0) {
            Vec3 flame = f.position().add(0.0, 1.7, 0.0);

            for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, flame, 16.0)) {
               if (enemy(caster, e) && !isAlly(caster, e) && !seen.contains(e.getUUID())) {
                  Vec3 toFlame = flame.subtract(e.getEyePosition()).normalize();
                  if (!(e.getLookAngle().dot(toFlame) < 0.4) && e.hasLineOfSight(f)) {
                     seen.add(e.getUUID());
                     int ticks = BeyonderData.isBeyonder(e) && "door".equals(BeyonderData.getPathway(e)) && BeyonderData.getSequence(e) <= 4 ? 20 : 100;
                     e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks + 40, 0, false, false));
                     if (e instanceof ServerPlayer p) {
                        PacketHandler.sendToPlayer(p, HermitHighPacket.entity((byte)7, p.getId(), ticks));
                     } else if (e instanceof Mob mob) {
                        mob.setTarget(null);
                        mob.getNavigation().moveTo(e.getX() + RANDOM.nextInt(9) - 4.0, e.getY(), e.getZ() + RANDOM.nextInt(9) - 4.0, 1.2);
                     }
                  }
               }
            }
         }
      });
      return true;
   }

   private static boolean cinderella(ServerLevel level, LivingEntity caster, LivingEntity given) {
      if (caster instanceof ServerPlayer player) {
         LivingEntity look = given != null ? given : AbilityUtil.getTargetEntity(player, 64, 2.0F, false, true);
         if (!(look instanceof Player) && !(look instanceof Villager)) {
            HermitUtil.warn(player, "lotm.hermit.cinderella.no_target");
            return false;
         } else {
            ShapeShiftingUtil.shapeShift(player, look, false);
            HermitHigh.set(player, HermitHigh.State.CINDERELLA, 12000);
            FxHandler.playOnBody(level, "hermit_sigil_blue", player);
            level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0F, 1.2F);
            ServerScheduler.scheduleDelayed(12000, () -> endCinderella(player), level);
            return true;
         }
      } else {
         return false;
      }
   }

   public static void endCinderella(LivingEntity e) {
      if (HermitHigh.has(e, HermitHigh.State.CINDERELLA)) {
         HermitHigh.clear(e, HermitHigh.State.CINDERELLA);
         if (e instanceof ServerPlayer p) {
            ShapeShiftingUtil.resetShape(p);
            FxHandler.playOnBody(p.serverLevel(), "hermit_fade", p);
         }
      }
   }

   private static boolean nineSuns(ServerLevel level, LivingEntity caster, float power, LivingEntity given) {
      Vec3 at = given != null ? given.position() : AbilityUtil.getTargetLocation(caster, 32, 1.5F);
      boolean grief = BeyonderData.isGriefingEnabled(caster);
      level.playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 3.0F, 0.4F);
      HermitFieldEntity.spawn(level, 8, at, 14.0F, 160).owner(caster).tick(f -> {
         if (f.tickCount >= 15) {
            if (f.tickCount % 20 == 0) {
               for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, f.position(), 15.0)) {
                  if (enemy(caster, e) && f.inside(e.position())) {
                     hit(level, caster, e, ModDamageTypes.LIGHT, 6.0F * power * (evil(e) ? 2 : 1));
                     e.igniteForSeconds(2.0F);
                  }
               }

               for (AreaEffectCloud cloud : level.getEntitiesOfClass(AreaEffectCloud.class, f.getBoundingBox().inflate(14.0))) {
                  if (f.inside(cloud.position())) {
                     cloud.discard();
                  }
               }
            }

            if (grief && f.tickCount % 10 == 0) {
               evaporate(level, f);
            }
         }
      });
      return true;
   }

   private static void evaporate(ServerLevel level, HermitFieldEntity f) {
      BlockPos c = f.blockPosition();
      int r = (int)f.radius();
      int done = 0;

      for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -4, -r), c.offset(r, 6, r))) {
         if (done > 64) {
            return;
         }

         if (!(p.distSqr(c) > r * r)) {
            FluidState fluid = level.getFluidState(p);
            if (!fluid.isEmpty()) {
               BlockState s = level.getBlockState(p);
               if (fluid.is(FluidTags.LAVA)) {
                  level.setBlock(p, Blocks.OBSIDIAN.defaultBlockState(), 3);
               } else {
                  if (!s.is(Blocks.WATER)) {
                     continue;
                  }

                  level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
               }

               if (done % 8 == 0) {
                  level.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.02);
               }

               done++;
            }
         }
      }
   }

   private static boolean sunAndShadow(ServerLevel level, LivingEntity caster, float power, LivingEntity given) {
      LivingEntity target = pick(caster, given, 32);
      if (target == null) {
         return false;
      } else {
         level.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.5F);
         HermitFieldEntity.spawn(level, 9, caster.position(), 20.0F, 120).owner(caster).target(target).tick(f -> {
            float r = 20.0F * Math.min(1.0F, f.tickCount / 30.0F);
            if (target.isAlive()) {
               target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3, false, false));
               HermitHigh.set(target, HermitHigh.State.PINNED, 25);
            }

            if (f.tickCount % 20 == 0) {
               for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, f.position(), r)) {
                  if (enemy(caster, e)) {
                     hit(level, caster, e, ModDamageTypes.PURIFICATION, 8.0F * power * (evil(e) ? 2 : 1));
                  }
               }
            }
         });
         return true;
      }
   }

   private static boolean gaze(ServerLevel level, LivingEntity caster, float power, LivingEntity given) {
      Vec3 at = given != null ? given.position() : caster.position().add(caster.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(4.0));
      level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 1.5F, 0.6F);
      HermitFieldEntity.spawn(level, 10, at, 16.0F, 120).owner(caster).tick(f -> {
         if (f.tickCount >= 15 && f.tickCount % 10 == 0) {
            for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, f.position(), 16.0)) {
               if (enemy(caster, e) && !isAlly(caster, e)) {
                  SanityComponent sanity = (SanityComponent)e.getData(ModAttachments.SANITY_COMPONENT);
                  float s = sanity.getSanity();
                  sanity.decreaseSanityAndSync(0.015F * power * (1.5F - s), e);
                  if (RANDOM.nextFloat() < 0.6F - s * 0.5F) {
                     int amp = s < 0.25F ? 3 : (s < 0.5F ? 2 : 1);
                     e.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 60, amp, false, true));
                  }

                  if (!(e instanceof Player)) {
                     hit(level, caster, e, ModDamageTypes.MIND_BASED, 3.0F * power);
                  }
               }
            }
         }
      });
      return true;
   }

   private record ReturnPoint(ResourceKey<Level> dimension, Vec3 pos, UUID owner) {
   }
}
