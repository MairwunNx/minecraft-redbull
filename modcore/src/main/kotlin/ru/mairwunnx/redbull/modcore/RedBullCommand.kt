package ru.mairwunnx.redbull.modcore

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.context.CommandContext
import net.minecraft.commands.CommandPermissionLevels
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.commands.arguments.IntegerArgument
import net.minecraft.commands.arguments.StringArgument
import net.minecraft.commands.suggestions.SuggestLiteralString
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.Prediction
import net.minecraft.world.item.ItemStack
import java.util.Locale

/**
 * `/redbull` opens the collection for every player. `/redbull give <item> [player] [amount]` hands out any of
 * our items, and `/redbull caffeine [player]` shows a player's caffeine and stage; both need operator rights.
 */
object RedBullCommand {
  fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
    val admin = Commands.hasPermission<CommandSourceStack>(CommandPermissionLevels.LEVEL_GAMEMASTERS)
    dispatcher.register(
      Commands.literal("redbull")
        .executes { Menu.open(it.source.playerOrException); 1 }
        .then(
          Commands.literal("give").requires(admin).then(
            Commands.argument("item", StringArgument.word())
              .suggests(SuggestLiteralString.suggestLiteral(*RedBullItems.all.mapNotNull(RedBullItems::idOf).toTypedArray()))
              .executes { give(it, it.source.playerOrException, 1) }
              .then(
                Commands.argument("player", EntityArgument.player())
                  .executes { give(it, EntityArgument.getPlayer(it, "player"), 1) }
                  .then(
                    Commands.argument("amount", IntegerArgument.integer(1, 64))
                      .executes { give(it, EntityArgument.getPlayer(it, "player"), IntegerArgument.getInteger(it, "amount")) },
                  ),
              ),
          ),
        )
        .then(
          Commands.literal("caffeine").requires(admin)
            .executes { caffeine(it, it.source.playerOrException) }
            .then(Commands.argument("player", EntityArgument.player()).executes { caffeine(it, EntityArgument.getPlayer(it, "player")) }),
        ),
    )
  }

  /** An item handed to a player outside the game's own ways joins their collection; what doesn't fit drops. */
  fun hand(player: ServerPlayer, item: ItemStack) {
    Collected.record(player, listOf(item))
    val stack = item.copy()
    player.inventory.add(stack)
    if (!stack.isEmpty) player.drop(stack, false, Prediction.SERVER_ONLY)
  }

  private fun give(context: CommandContext<CommandSourceStack>, target: ServerPlayer, amount: Int): Int {
    val id = StringArgument.getString(context, "item")
    val item = RedBullItems.create(id)
    if (item == null) {
      context.source.sendFailure(Component.translatable("redbull.command.unknown", id))
      return 0
    }
    repeat(amount) { hand(target, item.copy()) }
    context.source.sendSuccess({ Component.translatable("redbull.command.given", amount, item.hoverName, target.displayName) }, true)
    return amount
  }

  private fun caffeine(context: CommandContext<CommandSourceStack>, target: ServerPlayer): Int {
    val caffeine = Caffeines.now(target)
    val stage = caffeine.stage(Caffeines.rules).name.lowercase(Locale.ROOT).let { if (it == "overdose") "crash" else it }
    context.source.sendSuccess({
      Component.translatable(
        "redbull.command.caffeine",
        target.displayName,
        String.format(Locale.ROOT, "%.1f", caffeine.level),
        Caffeines.rules.limit.toInt(),
        Component.translatable("redbull.stage.$stage"),
      )
    }, false)
    return caffeine.level.toInt()
  }
}
