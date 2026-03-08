package by.sapphirus.entropy_ice_dragon.command;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyCommand {
  // 自定义异常信息
  private static final SimpleCommandExceptionType NOT_DRAGON_EXCEPTION =
      new SimpleCommandExceptionType(Component.literal("目标玩家不是龙或不是熵冰龙"));

  // 注册指令
  @SubscribeEvent
  public static void onRegisterCommands(RegisterCommandsEvent event) {
    CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

    dispatcher.register(
        Commands.literal("entropy")
            .requires(source -> source.hasPermission(2))
            .then(
                Commands.literal("add")
                    .then(
                        Commands.argument("amount", DoubleArgumentType.doubleArg())
                            .executes(
                                context ->
                                    addSelfEntropy(
                                        context,
                                        DoubleArgumentType.getDouble(context, "amount"))))));
  }

  // 改变自己熵值  *这里的整数返回值是命令执行的结果代码，0表示失败，1表示成功，正数表示受影响的对象数量
  private static int addSelfEntropy(CommandContext<CommandSourceStack> context, double amount)
      throws CommandSyntaxException {
    ServerPlayer player = context.getSource().getPlayerOrException();
    return addEntropyInternal(context, player, amount, player);
  }

  // 改变熵值逻辑
  private static int addEntropyInternal(
      CommandContext<CommandSourceStack> context,
      ServerPlayer target,
      double amount,
      ServerPlayer source)
      throws CommandSyntaxException {
    // 如果不满足熵冰龙判断逻辑则抛出异常
    if (PlayerUtil.playerIsNotEntropyIceDragon(target)) {
      throw NOT_DRAGON_EXCEPTION.create();
    }

    double oldValue = EntropyAttachmentHandler.getEntropy(target);
    EntropyAttachmentHandler.addEntropy(target, amount);
    double newValue = EntropyAttachmentHandler.getEntropy(target);

    String amountStr;
    if (amount >= 0) {
      amountStr = "+" + amount;
    } else {
      amountStr = String.valueOf(amount);
    }

    // 反馈（可删）
    context
        .getSource()
        .sendSuccess(
            () ->
                Component.literal(
                    "§b[熵值系统] §f"
                        + target.getName().getString()
                        + " 熵值 "
                        + amountStr
                        + " §f(§7"
                        + String.format("%.2f", oldValue)
                        + " §f→ §e"
                        + String.format("%.2f", newValue)
                        + "§f)"),
            false);

    return 1;
  }
}
