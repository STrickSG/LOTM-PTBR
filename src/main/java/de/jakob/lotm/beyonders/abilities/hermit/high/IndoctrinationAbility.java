package de.jakob.lotm.beyonders.abilities.hermit.high;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class IndoctrinationAbility extends Ability {
   public static final byte TEST = 0;
   public static final byte GIFT = 1;
   public static final byte PUNISH = 2;
   private static final String[] MODES = new String[]{"test", "gift", "punish"};

   public IndoctrinationAbility(String id) {
      super(id, 2.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeImitated = false;
      this.doesNotIncreaseDigestion = true;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   public static byte modeFor(LivingEntity player) {
      if (player instanceof ServerPlayer sp) {
         for (ServerPlayer hermit : sp.server.getPlayerList().getPlayers()) {
            if (hermit != sp && HermitUtil.atLeast(hermit, 0)) {
               Byte mode = HermitUtil.data(hermit).indoctrination().get(sp.getUUID());
               if (mode != null && mode != 0) {
                  return mode;
               }
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public static double advancementModifier(LivingEntity entity, String pathway, int sequence) {
      if (!"hermit".equals(pathway)) {
         return 0.0;
      } else {
         double mod = 0.0;
         byte mode = modeFor(entity);
         if (mode == 1) {
            mod -= 0.15;
         }

         if (mode == 2) {
            mod += 0.15;
         }

         if (sequence == 3
            && BeyonderData.isBeyonder(entity)
            && "hermit".equals(BeyonderData.getPathway(entity))
            && "mercury".equals(HermitUtil.data(entity).bloodSpell())) {
            mod -= 0.1;
         }

         return mod;
      }
   }

   public static void deathScream(ServerLevel level, ServerPlayer hermit) {
      for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
         if (p != hermit && HermitUtil.isHermit(p)) {
            p.displayClientMessage(
               Component.translatable("lotm.hermit.indoctrination.scream").withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC}),
               false
            );
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, false, false, true));
            p.playNotifySound(SoundEvents.WARDEN_DEATH, SoundSource.PLAYERS, 1.0F, 0.5F);
         }
      }
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (entity instanceof ServerPlayer hermit) {
         List<ServerPlayer> believers = hermit.server.getPlayerList().getPlayers().stream().filter(px -> px != hermit && HermitUtil.isHermit(px)).toList();
         if (believers.isEmpty()) {
            HermitUtil.warn(hermit, "lotm.hermit.indoctrination.none");
            AbilityUtil.refund(hermit, this);
         } else {
            hermit.sendSystemMessage(Component.translatable("lotm.hermit.indoctrination.title").withColor(16770984));

            for (ServerPlayer p : believers) {
               byte mode = HermitUtil.data(hermit).indoctrination().getOrDefault(p.getUUID(), (byte)0);
               MutableComponent line = Component.literal(" • ")
                  .append(p.getDisplayName())
                  .append(Component.literal(" (" + HermitUtil.sequence(p) + ") ").withStyle(ChatFormatting.GRAY));

               for (byte m = 0; m < 3; m++) {
                  boolean current = m == mode;
                  String cmd = "/lotmindoctrinate " + p.getGameProfile().getName() + " " + MODES[m];
                  line.append(
                     Component.literal("[")
                        .append(Component.translatable("lotm.hermit.indoctrination." + MODES[m]))
                        .append("] ")
                        .withStyle(
                           Style.EMPTY
                              .withColor(current ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY)
                              .withBold(current)
                              .withClickEvent(new ClickEvent(Action.RUN_COMMAND, cmd))
                              .withHoverEvent(
                                 new HoverEvent(
                                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                    Component.translatable("lotm.hermit.indoctrination." + MODES[m] + ".desc")
                                 )
                              )
                        )
                  );
               }

               hermit.sendSystemMessage(line);
            }
         }
      }
   }

   private static int set(ServerPlayer hermit, ServerPlayer target, String mode) {
      if (!HermitUtil.atLeast(hermit, 0)) {
         hermit.sendSystemMessage(Component.translatable("lotm.hermit.indoctrination.not_hermit").withStyle(ChatFormatting.RED));
         return 0;
      } else {
         byte m = switch (mode) {
            case "gift" -> 1;
            case "punish" -> 2;
            default -> 0;
         };
         if (m == 0) {
            HermitUtil.data(hermit).indoctrination().remove(target.getUUID());
         } else {
            HermitUtil.data(hermit).indoctrination().put(target.getUUID(), m);
         }

         HermitUtil.sync(hermit);
         hermit.level().playSound(null, hermit.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.6F);
         HermitUtil.message(hermit, "lotm.hermit.indoctrination.set", target.getDisplayName(), Component.translatable("lotm.hermit.indoctrination." + MODES[m]));
         return 1;
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("lotmindoctrinate")
               .then(
                  Commands.argument("player", EntityArgument.player())
                     .then(
                        Commands.argument("mode", StringArgumentType.word())
                           .suggests((ctx, b) -> {
                              for (String s : MODES) {
                                 b.suggest(s);
                              }

                              return b.buildFuture();
                           })
                           .executes(
                              ctx -> set(
                                 ((CommandSourceStack)ctx.getSource()).getPlayerOrException(),
                                 EntityArgument.getPlayer(ctx, "player"),
                                 StringArgumentType.getString(ctx, "mode")
                              )
                           )
                     )
               )
         );
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return entity instanceof Player && super.shouldUseAbility(entity);
   }
}
