package by.sapphirus.entropy_ice_dragon.command;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler.ChangeResult;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyCommand {
  private static final SimpleCommandExceptionType NOT_ENTROPY_ICE_DRAGON =
      new SimpleCommandExceptionType(
          Component.translatable("commands.entropy_ice_dragon.not_entropy_ice_dragon"));

  @SubscribeEvent
  public static void onRegisterCommands(RegisterCommandsEvent event) {
    CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

    dispatcher.register(
        Commands.literal("entropy")
            .requires(source -> source.hasPermission(2))
            .then(
                Commands.literal("get")
                    .executes(
                        context ->
                            queryEntropy(
                                context.getSource().getPlayerOrException(), context.getSource()))
                    .then(
                        Commands.argument("player", EntityArgument.player())
                            .executes(
                                context ->
                                    queryEntropy(
                                        EntityArgument.getPlayer(context, "player"),
                                        context.getSource()))))
            .then(
                Commands.literal("set")
                    .then(
                        Commands.argument("value", DoubleArgumentType.doubleArg())
                            .executes(
                                context ->
                                    modifyEntropy(
                                        context.getSource().getPlayerOrException(),
                                        DoubleArgumentType.getDouble(context, "value"),
                                        true,
                                        context.getSource()))
                            .then(
                                Commands.argument("player", EntityArgument.player())
                                    .executes(
                                        context ->
                                            modifyEntropy(
                                                EntityArgument.getPlayer(context, "player"),
                                                DoubleArgumentType.getDouble(context, "value"),
                                                true,
                                                context.getSource())))))
            .then(
                Commands.literal("add")
                    .then(
                        Commands.argument("value", DoubleArgumentType.doubleArg())
                            .executes(
                                context ->
                                    modifyEntropy(
                                        context.getSource().getPlayerOrException(),
                                        DoubleArgumentType.getDouble(context, "value"),
                                        false,
                                        context.getSource()))
                            .then(
                                Commands.argument("player", EntityArgument.player())
                                    .executes(
                                        context ->
                                            modifyEntropy(
                                                EntityArgument.getPlayer(context, "player"),
                                                DoubleArgumentType.getDouble(context, "value"),
                                                false,
                                                context.getSource())))))
            .then(
                Commands.literal("stacks")
                    .executes(
                        context ->
                            queryEntropyIceStacks(
                                context.getSource().getPlayerOrException(), context.getSource()))
                    .then(
                        Commands.argument("player", EntityArgument.player())
                            .executes(
                                context ->
                                    queryEntropyIceStacks(
                                        EntityArgument.getPlayer(context, "player"),
                                        context.getSource())))));
  }

  private static int queryEntropy(ServerPlayer target, CommandSourceStack source) {
    double entropy = EntropyAttachmentHandler.getEntropy(target);
    double threshold = EntropyAttachmentHandler.getCoreThreshold(target);
    source.sendSuccess(
        () ->
            Component.translatable(
                "commands.entropy_ice_dragon.query_entropy",
                target.getName(),
                format(entropy),
                format(threshold)),
        false);
    return 1;
  }

  private static int queryEntropyIceStacks(ServerPlayer target, CommandSourceStack source) {
    int stacks = EntropyIceStackService.getStacks(target);
    source.sendSuccess(
        () ->
            Component.translatable(
                "commands.entropy_ice_dragon.query_stacks", target.getName(), stacks),
        false);
    return 1;
  }

  private static int modifyEntropy(
      ServerPlayer target, double value, boolean set, CommandSourceStack source)
      throws CommandSyntaxException {
    if (PlayerUtil.playerIsNotEntropyIceDragon(target)) {
      throw NOT_ENTROPY_ICE_DRAGON.create();
    }

    ChangeResult result =
        set
            ? EntropyAttachmentHandler.setEntropy(target, value)
            : EntropyAttachmentHandler.addEntropy(target, value);
    source.sendSuccess(
        () ->
            Component.translatable(
                "commands.entropy_ice_dragon.modify_entropy",
                target.getName(),
                format(result.oldValue()),
                format(result.newValue()),
                format(result.requestedDelta()),
                format(result.actualDelta()),
                Component.translatable(
                    result.wasClamped()
                        ? "commands.entropy_ice_dragon.clamped"
                        : "commands.entropy_ice_dragon.not_clamped")),
        false);
    return result.wasApplied() ? 1 : 0;
  }

  private static String format(double value) {
    return Double.isFinite(value)
        ? String.format(Locale.ROOT, "%.2f", value)
        : Double.toString(value);
  }
}
