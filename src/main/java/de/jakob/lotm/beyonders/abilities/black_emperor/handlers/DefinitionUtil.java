package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenDefinitionScreenPacket;
import de.jakob.lotm.network.packets.toClient.SyncHitboxScalePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemAttributeModifiers.Builder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.ChorusFruit;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderPearl;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.TeleportCommand;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.StopTracking;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class DefinitionUtil {
   public static final int MODE_INDIVIDUAL = 0;
   public static final int MODE_WIDE = 1;
   public static final int MODE_LIMITED = 2;
   public static final int MODE_ATTRIBUTE = 3;
   public static final int MODE_WORLD_ATTRIBUTE = 4;
   public static final int MODE_TOOL = 5;
   private static final String TOOL_MODIFIER = "definition_tool_";
   public static final int SWITCH = 98;
   public static final int CLEAR = 99;
   public static final int MAX_STEPS = 2;
   public static final float STEP_COST_PERCENT = 0.02F;
   public static final float STEP_COST_FLOOR = 400.0F;
   public static final int SEQUENCE_TICKS = 300;
   public static final float LAW_COST_PERCENT = 0.06F;
   public static final float LAW_COST_FLOOR = 1200.0F;
   public static final float WORLD_UPKEEP_PER_CHANGE = 300.0F;
   public static final float INDIVIDUAL_UPKEEP_PER_CHANGE = 1200.0F;
   public static final double LIMITED_RADIUS = 30.0;
   private static final Set<String> PLAIN_ONLY = Set.of("minecraft:max_health", "minecraft:attack_damage", "minecraft:armor");
   private static final Set<String> WORLD_SKIP = Set.of("minecraft:max_health", "minecraft:armor");
   public static final float MEASURED_DAMAGE = 4.0F;
   public static final float VIOLENCE_BOOST = 1.5F;
   public static final float RETURN_SHARE = 0.5F;
   public static final float FORBIDDEN_COST = 3.0F;
   public static final float UNBOUND_COST = 0.5F;
   public static final float ENDS_AT_HALF = 0.5F;
   public static final double ATTRIBUTE_STEP = 0.2;
   public static final String HITBOX = "lotmcraft:hitbox";
   public static final float HITBOX_STEP = 0.25F;
   private static final String NAME = "lotmcraft_definition_ledger";
   private static final int SWEEP = 40;
   private static final Map<String, ResourceLocation> MODIFIER_IDS = new ConcurrentHashMap<>();
   private static final int UPKEEP_TICKS = 20;
   private static final int REGEN_REFRESH = 200;
   private static final Set<Integer> APPLYING = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Map<DefinitionUtil.Aspect, Integer>> INDIVIDUAL = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<String, Integer>> ATTRIBUTES = new ConcurrentHashMap<>();
   private static final Map<UUID, UUID> DEFINED_BY = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> SEQUENCE_UNTIL = new ConcurrentHashMap<>();
   private static final Map<UUID, DefinitionUtil.Wide> WIDE = new ConcurrentHashMap<>();
   private static final Map<UUID, DefinitionUtil.Limited> LIMITED = new ConcurrentHashMap<>();
   private static final Set<Integer> FLOATING = ConcurrentHashMap.newKeySet();
   private static final Map<Integer, Float> CLIENT_HITBOX = new ConcurrentHashMap<>();
   private static DefinitionUtil.Storage storage;

   private DefinitionUtil() {
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent event) {
      INDIVIDUAL.clear();
      ATTRIBUTES.clear();
      DEFINED_BY.clear();
      SEQUENCE_UNTIL.clear();
      WIDE.clear();
      LIMITED.clear();
      storage = (DefinitionUtil.Storage)event.getServer()
         .overworld()
         .getDataStorage()
         .computeIfAbsent(new Factory<DefinitionUtil.Storage>(DefinitionUtil.Storage::new, DefinitionUtil.Storage::load, null), "lotmcraft_definition_ledger");
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      storage = null;
      INDIVIDUAL.clear();
      ATTRIBUTES.clear();
      DEFINED_BY.clear();
      SEQUENCE_UNTIL.clear();
      WIDE.clear();
      LIMITED.clear();
      FLOATING.clear();
   }

   private static void write(CompoundTag tag) {
      ListTag individuals = new ListTag();
      INDIVIDUAL.forEach((target, aspects) -> aspects.forEach((aspect, steps) -> {
         if (steps != 0) {
            CompoundTag entryx = new CompoundTag();
            entryx.putUUID("target", target);
            entryx.putString("aspect", aspect.id);
            entryx.putInt("steps", steps);
            UUID owner = DEFINED_BY.get(target);
            if (owner != null) {
               entryx.putUUID("owner", owner);
            }

            individuals.add(entryx);
         }
      }));
      tag.put("individual", individuals);
      ListTag attributes = new ListTag();
      ATTRIBUTES.forEach((target, map) -> map.forEach((id, steps) -> {
         if (steps != 0) {
            CompoundTag entryx = new CompoundTag();
            entryx.putUUID("target", target);
            entryx.putString("attribute", id);
            entryx.putInt("steps", steps);
            UUID owner = DEFINED_BY.get(target);
            if (owner != null) {
               entryx.putUUID("owner", owner);
            }

            attributes.add(entryx);
         }
      }));
      tag.put("attributes", attributes);
      ListTag wides = new ListTag();

      for (DefinitionUtil.Wide wide : WIDE.values()) {
         CompoundTag entry = new CompoundTag();
         entry.putUUID("owner", wide.owner);
         entry.putString("dimension", wide.dim.location().toString());
         entry.putDouble("x", wide.center.x);
         entry.putDouble("y", wide.center.y);
         entry.putDouble("z", wide.center.z);
         ListTag laws = new ListTag();
         wide.laws.forEach((law, state) -> {
            if (state != 0) {
               CompoundTag lawTag = new CompoundTag();
               lawTag.putString("law", law.id);
               lawTag.putInt("state", state);
               laws.add(lawTag);
            }
         });
         entry.put("laws", laws);
         ListTag wideAttributes = new ListTag();
         wide.attributes.forEach((id, steps) -> {
            if (steps != 0) {
               CompoundTag attributeTag = new CompoundTag();
               attributeTag.putString("attribute", id);
               attributeTag.putInt("steps", steps);
               wideAttributes.add(attributeTag);
            }
         });
         entry.put("attributes", wideAttributes);
         wides.add(entry);
      }

      tag.put("wide", wides);
      ListTag limiteds = new ListTag();

      for (DefinitionUtil.Limited limited : LIMITED.values()) {
         CompoundTag entry = new CompoundTag();
         entry.putUUID("owner", limited.owner);
         entry.putString("dimension", limited.dim.location().toString());
         ListTag toggles = new ListTag();

         for (DefinitionUtil.Toggle toggle : limited.toggles) {
            CompoundTag toggleTag = new CompoundTag();
            toggleTag.putString("toggle", toggle.id);
            toggles.add(toggleTag);
         }

         entry.put("toggles", toggles);
         limiteds.add(entry);
      }

      tag.put("limited", limiteds);
   }

   private static void read(CompoundTag tag) {
      for (Tag raw : tag.getList("individual", 10)) {
         CompoundTag entry = (CompoundTag)raw;
         DefinitionUtil.Aspect aspect = DefinitionUtil.Aspect.byId(entry.getString("aspect"));
         if (aspect != null && entry.getInt("steps") != 0) {
            UUID target = entry.getUUID("target");
            INDIVIDUAL.computeIfAbsent(target, idx -> new EnumMap<>(DefinitionUtil.Aspect.class)).put(aspect, entry.getInt("steps"));
            if (entry.contains("owner")) {
               DEFINED_BY.put(target, entry.getUUID("owner"));
            }
         }
      }

      for (Tag rawx : tag.getList("attributes", 10)) {
         CompoundTag entry = (CompoundTag)rawx;
         String id = entry.getString("attribute");
         if (!id.isEmpty() && entry.getInt("steps") != 0) {
            UUID target = entry.getUUID("target");
            ATTRIBUTES.computeIfAbsent(target, key -> new ConcurrentHashMap<>()).put(id, entry.getInt("steps"));
            if (entry.contains("owner")) {
               DEFINED_BY.put(target, entry.getUUID("owner"));
            }
         }
      }

      for (Tag rawxx : tag.getList("wide", 10)) {
         CompoundTag entry = (CompoundTag)rawxx;
         ResourceKey<Level> dim = dimension(entry.getString("dimension"));
         if (dim != null) {
            UUID owner = entry.getUUID("owner");
            DefinitionUtil.Wide wide = new DefinitionUtil.Wide(owner, dim, new Vec3(entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z")));

            for (Tag lawRaw : entry.getList("laws", 10)) {
               CompoundTag lawTag = (CompoundTag)lawRaw;
               DefinitionUtil.Law law = DefinitionUtil.Law.byId(lawTag.getString("law"));
               if (law != null && lawTag.getInt("state") != 0) {
                  wide.laws.put(law, lawTag.getInt("state"));
               }
            }

            for (Tag attributeRaw : entry.getList("attributes", 10)) {
               CompoundTag attributeTag = (CompoundTag)attributeRaw;
               String id = attributeTag.getString("attribute");
               if (!id.isEmpty() && attributeTag.getInt("steps") != 0) {
                  wide.attributes.put(id, attributeTag.getInt("steps"));
               }
            }

            if (!wide.laws.isEmpty() || !wide.attributes.isEmpty()) {
               WIDE.put(owner, wide);
            }
         }
      }

      for (Tag rawxxx : tag.getList("limited", 10)) {
         CompoundTag entry = (CompoundTag)rawxxx;
         ResourceKey<Level> dim = dimension(entry.getString("dimension"));
         if (dim != null) {
            UUID owner = entry.getUUID("owner");
            DefinitionUtil.Limited limited = new DefinitionUtil.Limited(owner, dim);

            for (Tag toggleRaw : entry.getList("toggles", 10)) {
               DefinitionUtil.Toggle toggle = DefinitionUtil.Toggle.byId(((CompoundTag)toggleRaw).getString("toggle"));
               if (toggle != null) {
                  limited.toggles.add(toggle);
               }
            }

            if (!limited.toggles.isEmpty()) {
               LIMITED.put(owner, limited);
            }
         }
      }
   }

   private static ResourceKey<Level> dimension(String name) {
      try {
         return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(name));
      } catch (RuntimeException var2) {
         return null;
      }
   }

   private static void dirty() {
      if (storage != null) {
         storage.setDirty();
      }
   }

   public static CompoundTag view(ServerPlayer viewer, int mode, LivingEntity target) {
      CompoundTag data = new CompoundTag();
      data.putInt("mode", mode);
      data.putUUID("target", target.getUUID());
      data.putString("name", target.getDisplayName().getString());
      Object[] noteParts = note(viewer, mode, target);
      data.putString("note", (String)noteParts[0]);
      ListTag noteArgs = new ListTag();

      for (int na = 1; na < noteParts.length; na++) {
         noteArgs.add(StringTag.valueOf(String.valueOf(noteParts[na])));
      }

      data.put("note_args", noteArgs);
      ListTag rows = new ListTag();
      switch (mode) {
         case 1:
            for (DefinitionUtil.Law law : DefinitionUtil.Law.values()) {
               rows.add(row(law.id, lawState(viewer, law), -1, 1, ""));
            }
            break;
         case 2:
            for (DefinitionUtil.Toggle toggle : DefinitionUtil.Toggle.values()) {
               rows.add(row(toggle.id, toggleState(viewer, toggle), 0, 1, ""));
            }
            break;
         case 3:
            CompoundTag box = row("lotmcraft:hitbox", attrSteps(target.getUUID(), "lotmcraft:hitbox"), -2, 2, "x" + number(hitboxScale(target.getUUID())));
            box.putString("name", "gui.lotmcraft.definition.hitbox");
            rows.add(box);

            for (Holder<Attribute> holderx : allAttributes()) {
               String id = attributeId(holderx);
               if (!PLAIN_ONLY.contains(id)) {
                  rows.add(attributeRow(holderx, attrSteps(target.getUUID(), id), describeAttribute(target, holderx)));
               }
            }
            break;
         case 4:
            DefinitionUtil.Wide wide = WIDE.get(viewer.getUUID());

            for (Holder<Attribute> holder : allAttributes()) {
               String id = attributeId(holder);
               if (!WORLD_SKIP.contains(id)) {
                  int steps = wide == null ? 0 : wide.attributes.getOrDefault(id, 0);
                  rows.add(attributeRow(holder, steps, describeAttribute(viewer, holder)));
               }
            }
            break;
         case 5:
            ItemStack stack = viewer.getOffhandItem();
            if (stack.isEmpty()) {
               data.putString("note", "lotm.black_emperor.definition_authority.no_offhand_item");
               data.put("note_args", new ListTag());
            } else {
               data.putString("name", stack.getHoverName().getString());

               for (Holder<Attribute> holderx : allAttributes()) {
                  String id = attributeId(holderx);
                  rows.add(attributeRow(holderx, toolSteps(stack, id), toolDescribe(stack, id)));
               }
            }
            break;
         default:
            for (DefinitionUtil.Aspect aspect : DefinitionUtil.Aspect.values()) {
               if (BeyonderData.getSequence(target) > BeyonderData.getSequence(viewer) || aspect != DefinitionUtil.Aspect.SEQUENCE) {
                  int steps = aspect == DefinitionUtil.Aspect.SEQUENCE
                     ? (SEQUENCE_UNTIL.containsKey(target.getUUID()) ? -1 : 0)
                     : steps(target.getUUID(), aspect);
                  int min = aspect == DefinitionUtil.Aspect.SEQUENCE ? -1 : -2;
                  int max = aspect == DefinitionUtil.Aspect.SEQUENCE ? 0 : 2;
                  rows.add(row(aspect.id, steps, min, max, describe(target, aspect, steps)));
               }
            }
      }

      data.put("rows", rows);
      return data;
   }

   private static CompoundTag row(String id, int steps, int min, int max, String value) {
      CompoundTag row = new CompoundTag();
      row.putString("id", id);
      row.putInt("steps", steps);
      row.putInt("min", min);
      row.putInt("max", max);
      row.putString("value", value);
      return row;
   }

   private static CompoundTag attributeRow(Holder<Attribute> holder, int steps, String value) {
      CompoundTag row = row(attributeId(holder), steps, -2, 2, value);
      row.putString("name", ((Attribute)holder.value()).getDescriptionId());
      return row;
   }

   private static List<Holder<Attribute>> allAttributes() {
      List<Holder<Attribute>> holders = new ArrayList<>();

      for (Holder<Attribute> holder : BuiltInRegistries.ATTRIBUTE.asHolderIdMap()) {
         holders.add(holder);
      }

      return holders;
   }

   private static Holder<Attribute> attributeHolder(String id) {
      if (id != null && !id.isEmpty()) {
         ResourceLocation key = ResourceLocation.tryParse(id);
         return key == null ? null : (Holder)BuiltInRegistries.ATTRIBUTE.getHolder(ResourceKey.create(Registries.ATTRIBUTE, key)).orElse(null);
      } else {
         return null;
      }
   }

   private static String attributeId(Holder<Attribute> holder) {
      return holder.unwrapKey().map(key -> key.location().toString()).orElse("");
   }

   private static Component attributeName(Holder<Attribute> holder) {
      String english = holder.unwrapKey().map(key -> key.location().getPath().replace('_', ' ')).orElse("attribute");
      return Component.translatableWithFallback(((Attribute)holder.value()).getDescriptionId(), english);
   }

   private static String describeAttribute(LivingEntity body, Holder<Attribute> holder) {
      AttributeInstance instance = body.getAttribute(holder);
      return instance == null ? "-" : number(instance.getValue());
   }

   private static int attrSteps(UUID target, String id) {
      Map<String, Integer> attributes = ATTRIBUTES.get(target);
      return attributes == null ? 0 : attributes.getOrDefault(id, 0);
   }

   public static float hitboxScale(UUID target) {
      Map<String, Integer> attributes = ATTRIBUTES.get(target);
      if (attributes == null) {
         return 1.0F;
      } else {
         Integer steps = attributes.get("lotmcraft:hitbox");
         return steps == null ? 1.0F : 1.0F + steps.intValue() * 0.25F;
      }
   }

   public static float hitboxScale(LivingEntity entity) {
      return entity.level().isClientSide() ? CLIENT_HITBOX.getOrDefault(entity.getId(), 1.0F) : hitboxScale(entity.getUUID());
   }

   public static void setClientHitbox(int entityId, float scale) {
      if (scale == 1.0F) {
         CLIENT_HITBOX.remove(entityId);
      } else {
         CLIENT_HITBOX.put(entityId, scale);
      }
   }

   private static void syncHitbox(LivingEntity target) {
      PacketHandler.sendToTrackingAndSelf(target, new SyncHitboxScalePacket(target.getId(), hitboxScale(target.getUUID())));
   }

   private static Object[] note(ServerPlayer viewer, int mode, LivingEntity target) {
      return switch (mode) {
         case 1 -> new Object[]{"lotm.black_emperor.definition_util.note_wide", Math.round(300.0F)};
         case 2 -> new Object[]{"lotm.black_emperor.definition_util.note_limited", Math.round(300.0F), Math.round(30.0)};
         case 3 -> new Object[]{"lotm.black_emperor.definition_util.note_attribute", Math.round(stepCost(viewer))};
         case 4 -> new Object[]{"lotm.black_emperor.definition_util.note_world_attribute", Math.round(lawCost(viewer))};
         case 5 -> new Object[]{"lotm.black_emperor.definition_util.note_attribute", Math.round(stepCost(viewer))};
         default -> new Object[]{"lotm.black_emperor.definition_util.note_individual", Math.round(stepCost(viewer)), Math.round(1200.0F)};
      };
   }

   private static String describe(LivingEntity target, DefinitionUtil.Aspect aspect, int steps) {
      if (aspect == DefinitionUtil.Aspect.SEQUENCE) {
         int sequence = BeyonderData.getSequence(target, false, true);
         long left = SEQUENCE_UNTIL.getOrDefault(target.getUUID(), 0L) - target.level().getGameTime();
         return left > 0L ? de.jakob.lotm.util.LotmText.k("lotmcraft.text.definition_sequence_timed", "Sequence %s (%ss)", sequence, left / 20L) : de.jakob.lotm.util.LotmText.k("lotmcraft.text.definition_sequence", "Sequence %s", sequence);
      } else if (aspect == DefinitionUtil.Aspect.SPIRIT) {
         float max = BeyonderData.getMaxSpirituality(BeyonderData.getPathway(target, true), BeyonderData.getSequence(target, false, true));
         return Math.round(BeyonderData.getSpirituality(target)) + " / " + Math.round(max);
      } else if (aspect == DefinitionUtil.Aspect.REGEN) {
         return "x" + number(1.0 + aspect.perStep * steps);
      } else if (!aspect.isAttribute()) {
         return "";
      } else {
         AttributeInstance instance = target.getAttribute(aspect.attribute);
         return instance == null ? "-" : number(instance.getValue());
      }
   }

   private static String number(double value) {
      return String.format(Locale.ROOT, "%.2f", value);
   }

   public static int steps(UUID target, DefinitionUtil.Aspect aspect) {
      Map<DefinitionUtil.Aspect, Integer> aspects = INDIVIDUAL.get(target);
      return aspects == null ? 0 : aspects.getOrDefault(aspect, 0);
   }

   private static int lawState(ServerPlayer owner, DefinitionUtil.Law law) {
      DefinitionUtil.Wide wide = WIDE.get(owner.getUUID());
      return wide == null ? 0 : wide.laws.getOrDefault(law, 0);
   }

   private static int toggleState(ServerPlayer owner, DefinitionUtil.Toggle toggle) {
      DefinitionUtil.Limited limited = LIMITED.get(owner.getUUID());
      return limited != null && limited.toggles.contains(toggle) ? 1 : 0;
   }

   private static boolean owns(ServerPlayer player, String abilityId) {
      Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
      return ability != null && ability.hasAbility(player, false);
   }

   private static boolean allowed(ServerPlayer player, int mode) {
      return switch (mode) {
         case 1, 2, 4 -> owns(player, "definition_world_ability");
         default -> owns(player, "definition_authority_ability") || owns(player, "definition_authority_individual_ability");
         case 5 -> owns(player, "definition_authority_ability");
      };
   }

   public static void handleAction(ServerPlayer player, int mode, UUID target, String id, int action) {
      if (allowed(player, mode)) {
         if (action == 99) {
            reverseAll(player, mode, target);
         } else if (action == 98) {
            int next = switch (mode) {
               case 0 -> 3;
               case 1 -> 4;
               default -> mode;
               case 3 -> 0;
               case 4 -> 1;
            };
            LivingEntity other = (LivingEntity)(next != 0 && next != 3 ? player : find(player.server, target));
            if (other != null) {
               sendView(player, next, other);
            }
         } else {
            int direction = Integer.signum(action);
            if (direction != 0) {
               switch (mode) {
                  case 1:
                     DefinitionUtil.Law law = DefinitionUtil.Law.byId(id);
                     if (law == null) {
                        return;
                     }

                     writeLaw(player, law, direction);
                     break;
                  case 2:
                     DefinitionUtil.Toggle toggle = DefinitionUtil.Toggle.byId(id);
                     if (toggle == null) {
                        return;
                     }

                     toggleLimited(player, toggle, direction);
                     break;
                  case 3: {
                     LivingEntity body = writableBody(player, target);
                     if (body == null) {
                        return;
                     }

                     if ("lotmcraft:hitbox".equals(id)) {
                        hitboxStep(player, body, direction);
                     } else {
                        if (attributeHolder(id) == null) {
                           return;
                        }

                        attributeStep(player, body, id, direction);
                     }
                     break;
                  }
                  case 4:
                     if (attributeHolder(id) == null) {
                        return;
                     }

                     worldAttribute(player, id, direction);
                     break;
                  case 5:
                     toolStep(player, id, direction);
                     break;
                  default: {
                     DefinitionUtil.Aspect aspect = DefinitionUtil.Aspect.byId(id);
                     if (aspect == null) {
                        return;
                     }

                     LivingEntity body = writableBody(player, target);
                     if (body == null) {
                        return;
                     }

                     step(player, body, aspect, direction);
                  }
               }

               LivingEntity bodyx = (LivingEntity)(mode != 0 && mode != 3 ? player : find(player.server, target));
               if (bodyx != null) {
                  sendView(player, mode, bodyx);
               }
            }
         }
      }
   }

   private static LivingEntity writableBody(ServerPlayer player, UUID target) {
      LivingEntity body = find(player.server, target);
      if (body == null || !body.isAlive()) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.there_is_no_one_left");
         return null;
      } else if (body == player) {
         return body;
      } else if (player.distanceTo(body) > 40.0F) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.they_are_out_of_reach");
         return null;
      } else if (AuthoritySupport.resists(player, body)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.their_definition_was_written_before");
         return null;
      } else {
         return body;
      }
   }

   private static void sendView(ServerPlayer player, int mode, LivingEntity target) {
      PacketHandler.sendToPlayer(player, new OpenDefinitionScreenPacket(view(player, mode, target)));
   }

   private static void step(ServerPlayer player, LivingEntity target, DefinitionUtil.Aspect aspect, int direction) {
      if (aspect == DefinitionUtil.Aspect.SEQUENCE) {
         defineSequence(player, target, direction);
         return;
      }
      int current = steps(target.getUUID(), aspect);
      int next = Math.max(-2, Math.min(2, current + direction));
      if (next == current) {
         return;
      }
      if (!charge(player, stepCost(player))) {
         return;
      }
      Map<DefinitionUtil.Aspect, Integer> aspects = INDIVIDUAL.computeIfAbsent(target.getUUID(), id -> new EnumMap<>(DefinitionUtil.Aspect.class));
      if (next == 0) {
         aspects.remove(aspect);
      } else {
         aspects.put(aspect, next);
      }

      if (aspects.isEmpty() && !SEQUENCE_UNTIL.containsKey(target.getUUID())) {
         INDIVIDUAL.remove(target.getUUID());
         DEFINED_BY.remove(target.getUUID());
      }

      if (aspect == DefinitionUtil.Aspect.SPIRIT) {
         shiftSpirit(target, aspect, next - current);
      }

      applyAspect(target, aspect, next);
      DEFINED_BY.put(target.getUUID(), player.getUUID());
      mark(target);
      dirty();
   }

   private static void defineSequence(ServerPlayer player, LivingEntity target, int direction) {
      if (direction > 0) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.a_definition_may_unmake_a");
      } else if (SEQUENCE_UNTIL.containsKey(target.getUUID())) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.their_standing_is_already_defined");
      } else {
         int current = BeyonderData.getSequence(target, false, true);
         if (current >= 9) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.they_already_stand_at_the");
         } else if (charge(player, stepCost(player))) {
            DefinitionRules.defineSequence(target, current + 1, 300);
            SEQUENCE_UNTIL.put(target.getUUID(), target.level().getGameTime() + 300L);
            DEFINED_BY.put(target.getUUID(), player.getUUID());
            mark(target);
            dirty();
         }
      }
   }

   private static void shiftSpirit(LivingEntity target, DefinitionUtil.Aspect aspect, int delta) {
      float max = BeyonderData.getMaxSpirituality(BeyonderData.getPathway(target, true), BeyonderData.getSequence(target, false, true));
      float amount = (float)(max * aspect.perStep * delta);
      if (amount >= 0.0F) {
         BeyonderData.incrementSpirituality(target, amount, true);
      } else {
         BeyonderData.reduceSpirituality(target, -amount);
      }
   }

   private static void writeLaw(ServerPlayer player, DefinitionUtil.Law law, int direction) {
      DefinitionUtil.Wide wide = claimWide(player, direction);
      if (wide == null) {
         return;
      }
      int current = wide.laws.getOrDefault(law, 0);
      int next = Math.max(-1, Math.min(1, current + direction));
      if (next == current) {
         return;
      }
      if (!charge(player, lawCost(player))) {
         return;
      }
      if (next == 0) {
         wide.laws.remove(law);
      } else {
         wide.laws.put(law, next);
      }

      dirty();
      AuthoritySupport.bar(
         player,
         next == 0
            ? "lotm.black_emperor.definition_util.definition_lifted"
            : (next > 0 ? "lotm.black_emperor.definition_util.definition_written" : "lotm.black_emperor.definition_util.definition_reversed")
      );
   }

   private static DefinitionUtil.Wide claimWide(ServerPlayer player, int direction) {
      DefinitionUtil.Wide wide = WIDE.get(player.getUUID());
      if (wide != null && wide.dim.equals(player.level().dimension())) {
         return wide;
      } else {
         if (wide != null) {
            dropWideAttributes(player.server, wide);
            WIDE.remove(player.getUUID());
         }

         if (direction < 0) {
            return null;
         } else {
            DefinitionUtil.Wide rival = rivalAt(player);
            if (rival != null) {
               ServerPlayer other = player.server.getPlayerList().getPlayer(rival.owner);
               if (other != null && !AuthoritySupport.atCrown(player) && AuthoritySupport.resists(player, other)) {
                  AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.another_definition_already_holds_thi");
                  return null;
               }

               dropWideAttributes(player.server, rival);
               WIDE.remove(rival.owner);
            }

            wide = new DefinitionUtil.Wide(player.getUUID(), player.level().dimension(), player.position());
            WIDE.put(player.getUUID(), wide);
            return wide;
         }
      }
   }

   private static void worldAttribute(ServerPlayer player, String id, int direction) {
      Holder<Attribute> holder = attributeHolder(id);
      if (holder == null) {
         return;
      }
      if (WORLD_SKIP.contains(id)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.health_and_armor_are_not");
         return;
      }
      DefinitionUtil.Wide wide = claimWide(player, direction);
      if (wide == null) {
         return;
      }
      int current = wide.attributes.getOrDefault(id, 0);
      int next = Math.max(-2, Math.min(2, current + direction));
      if (next == current) {
         return;
      }
      if (!charge(player, lawCost(player))) {
         return;
      }
      if (next == 0) {
         wide.attributes.remove(id);
      } else {
         wide.attributes.put(id, next);
      }

      dirty();
      sweepWideAttributes(player.server);
      Component name = attributeName(holder);
      if (next == 0) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.attribute_lifted", name);
      } else if (next > 0) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.attribute_raised", name);
      } else {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.attribute_lowered", name);
      }
   }

   private static void dropWideAttributes(MinecraftServer server, DefinitionUtil.Wide wide) {
      if (wide.attributes.isEmpty()) {
         return;
      }
      ServerLevel level = server.getLevel(wide.dim);
      if (level != null) {
         Map<String, Holder<Attribute>> holders = new HashMap<>();

         for (String id : wide.attributes.keySet()) {
            Holder<Attribute> holder = attributeHolder(id);
            if (holder != null) {
               holders.put(id, holder);
            }
         }

         if (!holders.isEmpty()) {
            for (Entity entity : level.getAllEntities()) {
               if (entity instanceof LivingEntity body) {
                  holders.forEach((id, holder) -> applyAttribute(body, id, holder, 0));
               }
            }
         }

         for (Entry<String, Set<Integer>> entry : wide.applied.entrySet()) {
            Holder<Attribute> holder = attributeHolder(entry.getKey());
            if (holder != null) {
               for (Integer entityId : entry.getValue()) {
                  if (level.getEntity(entityId) instanceof LivingEntity body) {
                     applyAttribute(body, entry.getKey(), holder, 0);
                  }
               }
            }
         }
      }

      wide.applied.clear();
      wide.attributes.clear();
   }

   private static void sweepWideAttributes(MinecraftServer server) {
      for (DefinitionUtil.Wide wide : WIDE.values()) {
         if (!wide.attributes.isEmpty()) {
            ServerLevel level = server.getLevel(wide.dim);
            if (level != null) {
               Map<String, Set<Integer>> current = new ConcurrentHashMap<>();
               wide.attributes.keySet().forEach(id -> current.put(id, new HashSet<>()));
               Map<String, Holder<Attribute>> holders = new HashMap<>();
               wide.attributes.keySet().forEach(id -> {
                  Holder<Attribute> holder = attributeHolder(id);
                  if (holder != null) {
                     holders.put(id, holder);
                  }
               });

               for (Entity entity : level.getAllEntities()) {
                  if (entity instanceof LivingEntity body && body.isAlive()) {
                     wide.attributes.forEach((id, steps) -> {
                        Holder<Attribute> holder = holders.get(id);
                        if (holder != null && body.getAttribute(holder) != null) {
                           applyAttribute(body, id, holder, steps);
                           current.get(id).add(body.getId());
                        }
                     });
                  }
               }

               wide.applied.forEach((id, ids) -> {
                  Set<Integer> still = current.get(id);
                  Holder<Attribute> holder = attributeHolder(id);
                  if (holder != null) {
                     for (Integer entityId : ids) {
                        if ((still == null || !still.contains(entityId)) && level.getEntity(entityId) instanceof LivingEntity bodyx) {
                           applyAttribute(bodyx, id, holder, 0);
                        }
                     }
                  }
               });
               wide.applied.clear();
               wide.applied.putAll(current);
            }
         }
      }
   }

   private static DefinitionUtil.Wide rivalAt(ServerPlayer player) {
      for (DefinitionUtil.Wide wide : WIDE.values()) {
         if (!wide.owner.equals(player.getUUID()) && wide.dim.equals(player.level().dimension())) {
            return wide;
         }
      }

      return null;
   }

   private static void toggleLimited(ServerPlayer player, DefinitionUtil.Toggle toggle, int direction) {
      DefinitionUtil.Limited limited = LIMITED.get(player.getUUID());
      if (limited == null || !limited.dim.equals(player.level().dimension())) {
         if (direction < 0) {
            return;
         }

         limited = new DefinitionUtil.Limited(player.getUUID(), player.level().dimension());
         LIMITED.put(player.getUUID(), limited);
      }

      if (direction > 0) {
         if (limited.toggles.contains(toggle)) {
            return;
         }

         if (!charge(player, lawCost(player))) {
            return;
         }

         limited.toggles.add(toggle);
      } else if (!limited.toggles.remove(toggle)) {
         return;
      }

      if (limited.toggles.isEmpty()) {
         LIMITED.remove(player.getUUID());
      }

      dirty();
   }

   private static ItemAttributeModifiers toolModifiers(ItemStack stack) {
      return (ItemAttributeModifiers)stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
   }

   private static String operationLabel(Operation operation) {
      return switch (operation) {
         case ADD_VALUE -> "add";
         case ADD_MULTIPLIED_BASE -> "xbase";
         case ADD_MULTIPLIED_TOTAL -> "xtotal";
         default -> throw new MatchException(null, null);
      };
   }

   private static ResourceLocation toolModifier(String id) {
      return ResourceLocation.fromNamespaceAndPath("lotmcraft", "definition_tool_" + id.replace(':', '_').replace('/', '_').replace('.', '_'));
   }

   private static boolean isToolModifier(ResourceLocation id) {
      return id.getNamespace().equals("lotmcraft") && id.getPath().startsWith("definition_tool_");
   }

   private static int toolSteps(ItemStack stack, String id) {
      ResourceLocation modifier = toolModifier(id);

      for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry : toolModifiers(stack).modifiers()) {
         if (entry.modifier().id().equals(modifier)) {
            return (int)Math.round(entry.modifier().amount());
         }
      }

      return 0;
   }

   private static String toolDescribe(ItemStack stack, String id) {
      ResourceLocation modifier = toolModifier(id);
      StringBuilder text = new StringBuilder();

      for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry : toolModifiers(stack).modifiers()) {
         if (attributeId(entry.attribute()).equals(id) && !entry.modifier().id().equals(modifier)) {
            if (text.length() > 0) {
               text.append(", ");
            }

            text.append(number(entry.modifier().amount())).append(' ').append(operationLabel(entry.modifier().operation()));
         }
      }

      return text.length() == 0 ? "-" : text.toString();
   }

   private static void toolStep(ServerPlayer player, String id, int direction) {
      ItemStack stack = player.getOffhandItem();
      if (stack.isEmpty()) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.no_offhand_item");
         return;
      }
      Holder<Attribute> holder = attributeHolder(id);
      if (holder == null) {
         return;
      }
      int current = toolSteps(stack, id);
      int next = Math.max(-2, Math.min(2, current + direction));
      if (next == current) {
         return;
      }
      if (!charge(player, stepCost(player))) {
         return;
      }
      ResourceLocation modifier = toolModifier(id);
      List<net.minecraft.world.item.component.ItemAttributeModifiers.Entry> entries = new ArrayList<>();

      for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry : toolModifiers(stack).modifiers()) {
         if (!entry.modifier().id().equals(modifier)) {
            entries.add(entry);
         }
      }

      if (next != 0) {
         entries.add(
            new net.minecraft.world.item.component.ItemAttributeModifiers.Entry(
               holder, new AttributeModifier(modifier, next, Operation.ADD_VALUE), EquipmentSlotGroup.ANY
            )
         );
      }

      Builder builder = ItemAttributeModifiers.builder();

      for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entryx : entries) {
         builder.add(entryx.attribute(), entryx.modifier(), entryx.slot());
      }

      stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
      player.containerMenu.broadcastChanges();
   }

   private static void restoreTool(ServerPlayer player) {
      ItemStack stack = player.getOffhandItem();
      if (stack.isEmpty()) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.no_offhand_item");
      } else {
         ItemAttributeModifiers base = toolModifiers(stack);
         Builder builder = ItemAttributeModifiers.builder();
         boolean had = false;

         for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry : base.modifiers()) {
            if (isToolModifier(entry.modifier().id())) {
               had = true;
            } else {
               builder.add(entry.attribute(), entry.modifier(), entry.slot());
            }
         }

         if (!had) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.tool_untouched");
         } else {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
            player.containerMenu.broadcastChanges();
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.tool_restored");
         }
      }
   }

   private static void reverseAll(ServerPlayer player, int mode, UUID target) {
      if (mode == 5) {
         restoreTool(player);
         sendView(player, mode, player);
      } else if (mode == 4) {
         DefinitionUtil.Wide wide = WIDE.get(player.getUUID());
         if (wide != null) {
            dropWideAttributes(player.server, wide);
            if (wide.laws.isEmpty()) {
               WIDE.remove(player.getUUID());
            }

            dirty();
         }

         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.the_world_s_attributes_are");
         sendView(player, mode, player);
      } else if (mode == 3) {
         LivingEntity body = find(player.server, target);
         if (body != null) {
            clearAttributes(body);
         } else {
            ATTRIBUTES.remove(target);
         }

         dirty();
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.what_was_defined_of_that");
         if (body != null) {
            sendView(player, mode, body);
         }
      } else if (mode == 1) {
         if (WIDE.remove(player.getUUID()) != null) {
            dirty();
         }

         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.the_world_s_definition_is");
         sendView(player, mode, player);
      } else if (mode == 2) {
         if (LIMITED.remove(player.getUUID()) != null) {
            dirty();
         }

         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.the_place_s_definition_is");
         sendView(player, mode, player);
      } else {
         LivingEntity bodyx = find(player.server, target);
         if (bodyx == null) {
            INDIVIDUAL.remove(target);
            SEQUENCE_UNTIL.remove(target);
            DEFINED_BY.remove(target);
            dirty();
         } else {
            clearIndividual(bodyx);
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.what_was_defined_is_undone");
            sendView(player, mode, bodyx);
         }
      }
   }

   private static void applyAspect(LivingEntity target, DefinitionUtil.Aspect aspect, int steps) {
      if (aspect.isAttribute()) {
         AttributeInstance instance = target.getAttribute(aspect.attribute);
         if (instance == null) {
            return;
         }

         AttributeModifier existing = instance.getModifier(aspect.modifier());
         if (steps == 0) {
            if (existing == null) {
               return;
            }

            instance.removeModifier(aspect.modifier());
            if (aspect == DefinitionUtil.Aspect.HEALTH) {
               clampHealth(target);
            }

            return;
         }

         double amount = steps * aspect.perStep;
         if (existing != null && existing.amount() == amount && existing.operation() == aspect.operation) {
            return;
         }

         instance.addOrUpdateTransientModifier(new AttributeModifier(aspect.modifier(), amount, aspect.operation));
         if (aspect == DefinitionUtil.Aspect.HEALTH) {
            clampHealth(target);
         }
      } else if (aspect == DefinitionUtil.Aspect.REGEN) {
         DefinitionRules.defineRegen(target, (float)(1.0 + aspect.perStep * steps), 200);
      }
   }

   private static void applyAttribute(LivingEntity target, String id, Holder<Attribute> holder, int steps) {
      AttributeInstance instance = target.getAttribute(holder);
      if (instance != null) {
         ResourceLocation modifier = attributeModifier(id);
         AttributeModifier existing = instance.getModifier(modifier);
         if (steps == 0) {
            if (existing != null) {
               instance.removeModifier(modifier);
               clampHealth(target);
            }
         } else {
            double amount = steps * 0.2;
            if (existing == null || existing.amount() != amount || existing.operation() != Operation.ADD_MULTIPLIED_TOTAL) {
               instance.addOrUpdateTransientModifier(new AttributeModifier(modifier, amount, Operation.ADD_MULTIPLIED_TOTAL));
               clampHealth(target);
            }
         }
      }
   }

   private static ResourceLocation attributeModifier(String id) {
      return MODIFIER_IDS.computeIfAbsent(
         id, key -> ResourceLocation.fromNamespaceAndPath("lotmcraft", "definition_attr_" + key.replace(':', '_').replace('/', '_').replace('.', '_'))
      );
   }

   private static void attributeStep(ServerPlayer player, LivingEntity target, String id, int direction) {
      Holder<Attribute> holder = attributeHolder(id);
      if (holder == null) {
         return;
      }
      if (PLAIN_ONLY.contains(id)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.health_attack_damage_and_armor");
         return;
      }
      if (target.getAttribute(holder) == null) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.that_body_carries_no_such");
         return;
      }
      int current = attrSteps(target.getUUID(), id);
      int next = Math.max(-2, Math.min(2, current + direction));
      if (next == current) {
         return;
      }
      if (!charge(player, stepCost(player))) {
         return;
      }
      Map<String, Integer> attributes = ATTRIBUTES.computeIfAbsent(target.getUUID(), key -> new ConcurrentHashMap<>());
      if (next == 0) {
         attributes.remove(id);
      } else {
         attributes.put(id, next);
      }

      if (attributes.isEmpty()) {
         ATTRIBUTES.remove(target.getUUID());
      }

      applyAttribute(target, id, holder, next);
      DEFINED_BY.put(target.getUUID(), player.getUUID());
      mark(target);
      dirty();
   }

   private static void hitboxStep(ServerPlayer player, LivingEntity target, int direction) {
      int current = attrSteps(target.getUUID(), "lotmcraft:hitbox");
      int next = Math.max(-2, Math.min(2, current + direction));
      if (next == current) {
         return;
      }
      if (!charge(player, stepCost(player))) {
         return;
      }
      Map<String, Integer> attributes = ATTRIBUTES.computeIfAbsent(target.getUUID(), key -> new ConcurrentHashMap<>());
      if (next == 0) {
         attributes.remove("lotmcraft:hitbox");
      } else {
         attributes.put("lotmcraft:hitbox", next);
      }

      if (attributes.isEmpty()) {
         ATTRIBUTES.remove(target.getUUID());
      }

      target.refreshDimensions();
      syncHitbox(target);
      DEFINED_BY.put(target.getUUID(), player.getUUID());
      mark(target);
      dirty();
   }

   private static void clearAttributes(LivingEntity target) {
      Map<String, Integer> attributes = ATTRIBUTES.remove(target.getUUID());
      if (attributes != null) {
         attributes.forEach((id, steps) -> {
            Holder<Attribute> holder = attributeHolder(id);
            if (holder != null) {
               applyAttribute(target, id, holder, 0);
            }
         });
         target.refreshDimensions();
         syncHitbox(target);
      }
   }

   private static void clampHealth(LivingEntity target) {
      target.setHealth(Math.max(1.0F, Math.min(target.getHealth(), target.getMaxHealth())));
   }

   private static void mark(LivingEntity target) {
      if (target.level() instanceof ServerLevel level) {
         FxHandler.playAtFeet(level, "definition_mark", target);
      }
   }

   private static void clearIndividual(LivingEntity target) {
      Map<DefinitionUtil.Aspect, Integer> aspects = INDIVIDUAL.remove(target.getUUID());
      if (aspects != null) {
         aspects.keySet().forEach(aspect -> applyAspect(target, aspect, 0));
      }

      clearAttributes(target);
      SEQUENCE_UNTIL.remove(target.getUUID());
      DEFINED_BY.remove(target.getUUID());
      DefinitionRules.clearDefinitions(target);
      dirty();
   }

   public static float stepCost(ServerPlayer player) {
      float cost = Math.max(400.0F, BeyonderData.getMaxSpirituality(player) * 0.02F);
      return BeyonderData.getSequence(player) <= 0 ? cost * 0.5F : cost;
   }

   public static float lawCost(ServerPlayer player) {
      float cost = Math.max(1200.0F, BeyonderData.getMaxSpirituality(player) * 0.06F);
      return BeyonderData.getSequence(player) <= 0 ? cost * 0.5F : cost;
   }

   private static boolean charge(ServerPlayer player, float amount) {
      if (player.hasInfiniteMaterials()) {
         return true;
      } else if (BeyonderData.getSpirituality(player) < amount) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.the_definition_has_nothing_left");
         return false;
      } else {
         BeyonderData.reduceSpirituality(player, amount);
         return true;
      }
   }

   private static boolean keep(ServerPlayer player, float amount) {
      if (player == null || !player.isAlive()) {
         return false;
      } else if (player.hasInfiniteMaterials()) {
         return true;
      } else if (BeyonderData.getSpirituality(player) < amount) {
         return false;
      } else {
         BeyonderData.reduceSpirituality(player, amount);
         return true;
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 20 == 0) {
         upkeep(server);
      }

      if (server.getTickCount() % 40 == 0) {
         long now = server.overworld().getGameTime();
         SEQUENCE_UNTIL.entrySet().removeIf(entry -> now >= entry.getValue());
         INDIVIDUAL.forEach((id, aspects) -> {
            LivingEntity body = find(server, id);
            if (body != null) {
               aspects.forEach((aspect, steps) -> {
                  if (aspect != DefinitionUtil.Aspect.SPIRIT && aspect != DefinitionUtil.Aspect.SEQUENCE) {
                     applyAspect(body, aspect, steps);
                  }
               });
            }
         });
         INDIVIDUAL.entrySet().removeIf(entry -> entry.getValue().isEmpty());
         ATTRIBUTES.forEach((id, attributes) -> {
            LivingEntity body = find(server, id);
            if (body != null) {
               attributes.forEach((attribute, steps) -> {
                  if ("lotmcraft:hitbox".equals(attribute)) {
                     body.refreshDimensions();
                  } else {
                     Holder<Attribute> holder = attributeHolder(attribute);
                     if (holder != null) {
                        applyAttribute(body, attribute, holder, steps);
                     }
                  }
               });
            }
         });
         sweepWideAttributes(server);
         sweepLimited(server);
      }
   }

   private static void upkeep(MinecraftServer server) {
      Iterator<Entry<UUID, DefinitionUtil.Wide>> wides = WIDE.entrySet().iterator();

      while (wides.hasNext()) {
         DefinitionUtil.Wide wide = wides.next().getValue();
         ServerPlayer owner = server.getPlayerList().getPlayer(wide.owner);
         if (owner != null && (!wide.laws.isEmpty() || !wide.attributes.isEmpty()) && owner.level().dimension().equals(wide.dim)) {
            float wideCost = 300.0F * wide.laws.size();
            if (wideCost > 0.0F && !keep(owner, wideCost)) {
               dropWideAttributes(server, wide);
               wides.remove();
               dirty();
               AuthoritySupport.bar(owner, "lotm.black_emperor.definition_util.the_definition_lapses_nothing_is");
            }
         } else {
            dropWideAttributes(server, wide);
            wides.remove();
            dirty();
            if (owner != null) {
               AuthoritySupport.bar(owner, "lotm.black_emperor.definition_util.the_world_s_definition_lapses");
            }
         }
      }

      Set<UUID> defined = new HashSet<>(INDIVIDUAL.keySet());
      defined.addAll(ATTRIBUTES.keySet());

      for (UUID target : defined) {
         UUID writer = DEFINED_BY.get(target);
         ServerPlayer owner = writer == null ? null : server.getPlayerList().getPlayer(writer);
         int count = changes(target);
         if (count <= 0) {
            INDIVIDUAL.remove(target);
            ATTRIBUTES.remove(target);
            SEQUENCE_UNTIL.remove(target);
            DEFINED_BY.remove(target);
            dirty();
         } else if (owner == null) {
            lapseIndividual(server, target, null);
         } else {
            int held = count - attributeCount(target);
            if (held > 0 && !keep(owner, 1200.0F * held)) {
               lapseIndividual(server, target, owner);
            }
         }
      }

      Iterator<Entry<UUID, DefinitionUtil.Limited>> limiteds = LIMITED.entrySet().iterator();

      while (limiteds.hasNext()) {
         DefinitionUtil.Limited limited = limiteds.next().getValue();
         ServerPlayer owner = server.getPlayerList().getPlayer(limited.owner);
         if (owner == null || limited.toggles.isEmpty() || !owner.level().dimension().equals(limited.dim)) {
            limiteds.remove();
            dirty();
            if (owner != null) {
               AuthoritySupport.bar(owner, "lotm.black_emperor.definition_util.the_place_s_definition_lapses");
            }
         } else if (!keep(owner, 300.0F * limited.toggles.size())) {
            limiteds.remove();
            dirty();
            AuthoritySupport.bar(owner, "lotm.black_emperor.definition_util.the_definition_lapses_nothing_is");
         }
      }
   }

   private static int attributeCount(UUID target) {
      Map<String, Integer> attributes = ATTRIBUTES.get(target);
      return attributes == null ? 0 : attributes.size();
   }

   private static int changes(UUID target) {
      int count = SEQUENCE_UNTIL.containsKey(target) ? 1 : 0;
      Map<DefinitionUtil.Aspect, Integer> aspects = INDIVIDUAL.get(target);
      if (aspects != null) {
         for (int steps : aspects.values()) {
            if (steps != 0) {
               count++;
            }
         }
      }

      Map<String, Integer> attributes = ATTRIBUTES.get(target);
      if (attributes != null) {
         count += attributes.size();
      }

      return count;
   }

   private static void lapseIndividual(MinecraftServer server, UUID target, ServerPlayer owner) {
      LivingEntity body = find(server, target);
      if (body != null) {
         clearIndividual(body);
      } else {
         INDIVIDUAL.remove(target);
         ATTRIBUTES.remove(target);
         SEQUENCE_UNTIL.remove(target);
         DEFINED_BY.remove(target);
         dirty();
      }

      if (owner != null) {
         AuthoritySupport.bar(owner, "lotm.black_emperor.definition_util.the_definition_lapses_nothing_is");
      }
   }

   private static void sweepLimited(MinecraftServer server) {
      Set<Integer> floating = new HashSet<>();

      for (DefinitionUtil.Limited limited : LIMITED.values()) {
         ServerPlayer owner = server.getPlayerList().getPlayer(limited.owner);
         if (owner != null && owner.level() instanceof ServerLevel level) {
            Vec3 center = owner.position();
            List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(30.0));

            for (LivingEntity body : inside) {
               if (body.isAlive() && !body.getUUID().equals(limited.owner)) {
                  if (limited.toggles.contains(DefinitionUtil.Toggle.LIGHT_IS_DARK)) {
                     body.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, false));
                  }

                  if (limited.toggles.contains(DefinitionUtil.Toggle.GROUND_IS_VOID)) {
                     body.setNoGravity(true);
                     floating.add(body.getId());
                  }

                  if (limited.toggles.contains(DefinitionUtil.Toggle.FRIEND_IS_FOE) && body instanceof Mob mob) {
                     LivingEntity foe = nearestOther(mob, inside, limited.owner);
                     if (foe != null) {
                        mob.setTarget(foe);
                     }
                  }
               }
            }
         }
      }

      for (Integer id : List.copyOf(FLOATING)) {
         if (!floating.contains(id)) {
            Entity entity = findEntity(server, id);
            if (entity != null) {
               entity.setNoGravity(false);
            }
         }
      }

      FLOATING.clear();
      FLOATING.addAll(floating);
   }

   private static LivingEntity nearestOther(LivingEntity body, List<LivingEntity> inside, UUID owner) {
      LivingEntity nearest = null;
      double best = Double.MAX_VALUE;

      for (LivingEntity other : inside) {
         if (other != body && other.isAlive() && !other.getUUID().equals(owner)) {
            double distance = body.distanceToSqr(other);
            if (distance < best) {
               best = distance;
               nearest = other;
            }
         }
      }

      return nearest;
   }

   private static LivingEntity find(MinecraftServer server, UUID id) {
      ServerPlayer online = server.getPlayerList().getPlayer(id);
      if (online != null) {
         return online;
      } else {
         for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LivingEntity living) {
               return living;
            }
         }

         return null;
      }
   }

   private static Entity findEntity(MinecraftServer server, int id) {
      for (ServerLevel level : server.getAllLevels()) {
         Entity entity = level.getEntity(id);
         if (entity != null) {
            return entity;
         }
      }

      return null;
   }

   private static DefinitionUtil.Wide wideAt(LivingEntity entity) {
      if (!WIDE.isEmpty() && entity.level() instanceof ServerLevel level) {
         for (DefinitionUtil.Wide wide : WIDE.values()) {
            if (wide.dim.equals(level.dimension())) {
               return wide;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Map<DefinitionUtil.Law, Integer> lawsAt(LivingEntity entity) {
      DefinitionUtil.Wide wide = wideAt(entity);
      return wide == null ? Map.of() : wide.laws;
   }

   private static boolean inLimitedField(LivingEntity entity, DefinitionUtil.Toggle toggle) {
      if (!LIMITED.isEmpty() && entity.level() instanceof ServerLevel level) {
         for (DefinitionUtil.Limited limited : LIMITED.values()) {
            if (limited.toggles.contains(toggle) && limited.dim.equals(level.dimension()) && !limited.owner.equals(entity.getUUID())) {
               ServerPlayer owner = level.getServer().getPlayerList().getPlayer(limited.owner);
               if (owner != null && !(owner.position().distanceToSqr(entity.position()) > 900.0)) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static float costFactor(LivingEntity entity) {
      if (entity != null && !entity.level().isClientSide()) {
         Integer state = lawsAt(entity).get(DefinitionUtil.Law.SUPERNATURAL_FORBIDDEN);
         if (state == null) {
            return 1.0F;
         } else {
            return state > 0 ? 3.0F : 0.5F;
         }
      } else {
         return 1.0F;
      }
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity body = event.getEntity();
      if (!body.level().isClientSide()) {
         if (inLimitedField(body, DefinitionUtil.Toggle.WOUNDS_ARE_WHOLE)) {
            event.setCanceled(true);
            AuthoritySupport.negationBurst(body);
         } else {
            Map<DefinitionUtil.Law, Integer> laws = lawsAt(body);
            if (!laws.isEmpty()) {
               Integer measured = laws.get(DefinitionUtil.Law.VIOLENCE_MEASURED);
               if (measured != null) {
                  if (measured > 0) {
                     event.setAmount(4.0F);
                  } else if (measured < 0) {
                     event.setAmount(event.getAmount() * 1.5F);
                  }
               }

               Integer dies = laws.get(DefinitionUtil.Law.NOTHING_DIES);
               if (dies != null) {
                  if (dies > 0 && event.getAmount() >= body.getHealth()) {
                     event.setAmount(Math.max(0.0F, body.getHealth() - 1.0F));
                  } else if (dies < 0 && body.getHealth() - event.getAmount() < body.getMaxHealth() * 0.5F) {
                     event.setAmount(body.getHealth() + 100.0F);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDamagePost(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
      LivingEntity body = event.getEntity();
      if (body.level() instanceof ServerLevel level) {
         Integer state = lawsAt(body).get(DefinitionUtil.Law.WOUNDS_RETURN);
         if (state != null && state != 0) {
            float dealt = event.getNewDamage();
            if (!(dealt <= 0.0F)) {
               LivingEntity receiver = state > 0 ? (event.getSource().getEntity() instanceof LivingEntity attacker ? attacker : null) : body;
               if (receiver != null && (receiver != body || state <= 0)) {
                  float share = dealt * 0.5F;
                  if (APPLYING.add(receiver.getId())) {
                     try {
                        receiver.invulnerableTime = 0;
                        receiver.hurt(level.damageSources().magic(), share);
                     } finally {
                        APPLYING.remove(receiver.getId());
                     }

                     AuthoritySupport.negationBurst(receiver);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onHeal(LivingHealEvent event) {
      LivingEntity body = event.getEntity();
      if (body.level().isClientSide() || event.getAmount() <= 0.0F) {
         return;
      }
      if (!inLimitedField(body, DefinitionUtil.Toggle.HEAL_IS_HARM)) {
         return;
      }
      if (!(body.level() instanceof ServerLevel level)) {
         return;
      }
      event.setCanceled(true);
      if (APPLYING.add(body.getId())) {
         try {
            body.invulnerableTime = 0;
            body.hurt(level.damageSources().magic(), event.getAmount());
         } finally {
            APPLYING.remove(body.getId());
         }

         AuthoritySupport.negationBurst(body);
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         clearIndividual(event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         Map<DefinitionUtil.Aspect, Integer> aspects = INDIVIDUAL.get(player.getUUID());
         if (aspects != null) {
            aspects.forEach((aspect, steps) -> applyAspect(player, aspect, steps));
         }

         Map<String, Integer> attributes = ATTRIBUTES.get(player.getUUID());
         if (attributes != null) {
            attributes.forEach((attribute, steps) -> {
               Holder<Attribute> holder = attributeHolder(attribute);
               if (holder != null) {
                  applyAttribute(player, attribute, holder, steps);
               }
            });
         }

         if (attrSteps(player.getUUID(), "lotmcraft:hitbox") != 0) {
            player.refreshDimensions();
            syncHitbox(player);
         }
      }
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)) {
         return;
      }
      float scale = hitboxScale(target.getUUID());
      if (scale != 1.0F) {
         PacketHandler.sendToPlayer(player, new SyncHitboxScalePacket(target.getId(), scale));
      }
   }

   @SubscribeEvent
   public static void onStopTracking(StopTracking event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)) {
         return;
      }
      if (hitboxScale(target.getUUID()) != 1.0F) {
         PacketHandler.sendToPlayer(player, new SyncHitboxScalePacket(target.getId(), 1.0F));
      }
   }

   @SubscribeEvent
   public static void onTeleport(TeleportCommand event) {
      if (blocked(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onPearl(EnderPearl event) {
      if (blocked(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onChorus(ChorusFruit event) {
      if (blocked(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTravel(EntityTravelToDimensionEvent event) {
      if (blocked(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static boolean blocked(Entity entity) {
      if (!entity.level().isClientSide() && entity instanceof LivingEntity body) {
         DefinitionUtil.Wide wide = wideAt(body);
         if (wide != null && !wide.owner.equals(body.getUUID())) {
            Integer state = wide.laws.get(DefinitionUtil.Law.NO_ONE_LEAVES);
            if (state != null && state > 0) {
               if (body instanceof ServerPlayer player) {
                  AuthoritySupport.bar(player, "lotm.black_emperor.definition_util.no_one_may_leave_here");
               }

               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void clearServerState() {
      INDIVIDUAL.clear();
      ATTRIBUTES.clear();
      DEFINED_BY.clear();
      SEQUENCE_UNTIL.clear();
      WIDE.clear();
      LIMITED.clear();
      FLOATING.clear();
   }

   public static enum Aspect {
      HEALTH("health", Attributes.MAX_HEALTH, 0.2, Operation.ADD_MULTIPLIED_TOTAL),
      MIGHT("might", Attributes.ATTACK_DAMAGE, 0.15, Operation.ADD_MULTIPLIED_TOTAL),
      ENDURANCE("endurance", Attributes.ARMOR, 0.2, Operation.ADD_MULTIPLIED_TOTAL),
      SPEED("speed", Attributes.MOVEMENT_SPEED, 0.1, Operation.ADD_MULTIPLIED_TOTAL),
      SIZE("size", Attributes.SCALE, 0.15, Operation.ADD_MULTIPLIED_TOTAL),
      STRIDE("stride", Attributes.STEP_HEIGHT, 0.5, Operation.ADD_VALUE),
      REACH("reach", Attributes.ENTITY_INTERACTION_RANGE, 0.15, Operation.ADD_MULTIPLIED_TOTAL),
      LUCK("luck", Attributes.LUCK, 1.0, Operation.ADD_VALUE),
      REGEN("regen", null, 0.3, null),
      SPIRIT("spirit", null, 0.25, null),
      SEQUENCE("sequence", null, 0.0, null);

      public final String id;
      public final Holder<Attribute> attribute;
      public final double perStep;
      public final Operation operation;

      private Aspect(String id, Holder<Attribute> attribute, double perStep, Operation operation) {
         this.id = id;
         this.attribute = attribute;
         this.perStep = perStep;
         this.operation = operation;
      }

      public boolean isAttribute() {
         return this.attribute != null;
      }

      public ResourceLocation modifier() {
         return ResourceLocation.fromNamespaceAndPath("lotmcraft", "definition_" + this.id);
      }

      public static DefinitionUtil.Aspect byId(String id) {
         for (DefinitionUtil.Aspect aspect : values()) {
            if (aspect.id.equals(id)) {
               return aspect;
            }
         }

         return null;
      }
   }

   public static enum Law {
      NOTHING_DIES("nothing_dies"),
      VIOLENCE_MEASURED("violence_measured"),
      WOUNDS_RETURN("wounds_return"),
      SUPERNATURAL_FORBIDDEN("supernatural_forbidden"),
      NO_ONE_LEAVES("no_one_leaves");

      public final String id;

      private Law(String id) {
         this.id = id;
      }

      public static DefinitionUtil.Law byId(String id) {
         for (DefinitionUtil.Law law : values()) {
            if (law.id.equals(id)) {
               return law;
            }
         }

         return null;
      }
   }

   private static final class Limited {
      final UUID owner;
      final ResourceKey<Level> dim;
      final Set<DefinitionUtil.Toggle> toggles = new HashSet<>();

      Limited(UUID owner, ResourceKey<Level> dim) {
         this.owner = owner;
         this.dim = dim;
      }
   }

   public static final class Storage extends SavedData {
      private static DefinitionUtil.Storage load(CompoundTag tag, Provider provider) {
         DefinitionUtil.read(tag);
         return new DefinitionUtil.Storage();
      }

      @NotNull
      public CompoundTag save(@NotNull CompoundTag tag, @NotNull Provider provider) {
         DefinitionUtil.write(tag);
         return tag;
      }
   }

   public static enum Toggle {
      LIGHT_IS_DARK("light_is_dark"),
      HEAL_IS_HARM("heal_is_harm"),
      FRIEND_IS_FOE("friend_is_foe"),
      GROUND_IS_VOID("ground_is_void"),
      WOUNDS_ARE_WHOLE("wounds_are_whole");

      public final String id;

      private Toggle(String id) {
         this.id = id;
      }

      public static DefinitionUtil.Toggle byId(String id) {
         for (DefinitionUtil.Toggle toggle : values()) {
            if (toggle.id.equals(id)) {
               return toggle;
            }
         }

         return null;
      }
   }

   private static final class Wide {
      final UUID owner;
      final ResourceKey<Level> dim;
      final Vec3 center;
      final Map<DefinitionUtil.Law, Integer> laws = new EnumMap<>(DefinitionUtil.Law.class);
      final Map<String, Integer> attributes = new ConcurrentHashMap<>();
      final Map<String, Set<Integer>> applied = new ConcurrentHashMap<>();

      Wide(UUID owner, ResourceKey<Level> dim, Vec3 center) {
         this.owner = owner;
         this.dim = dim;
         this.center = center;
      }
   }
}
