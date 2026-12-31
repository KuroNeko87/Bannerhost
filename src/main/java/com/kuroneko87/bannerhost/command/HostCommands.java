// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.command;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

import java.util.*;
import java.util.function.BiConsumer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

@net.neoforged.fml.common.EventBusSubscriber(modid = Bannerhost.ID)
public final class HostCommands {
    private HostCommands() {}

    private record Handover(UUID from, UUID soldier, long until) {}
    private static final Map<UUID, Handover> OFFERS = new HashMap<>();

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(literal("bannerhost")
                .then(literal("list").executes(HostCommands::list))
                .then(literal("order").then(literal("follow").executes(c -> all(c, true))).then(literal("guard").executes(c -> all(c, false))))
                .then(literal("commander")
                        .then(literal("add").then(argument("player", EntityArgument.player()).executes(c -> commander(c, (e2, u) -> e2.standing.commanders.add(u)))))
                        .then(literal("remove").then(argument("player", EntityArgument.player()).executes(c -> commander(c, (e2, u) -> e2.standing.commanders.remove(u))))))
                .then(literal("give").then(argument("soldier", EntityArgument.entity()).then(argument("player", EntityArgument.player()).executes(HostCommands::give))))
                .then(literal("accept").executes(HostCommands::accept))
                .then(literal("why").requires(s -> s.hasPermission(2)).then(argument("from", EntityArgument.entity()).then(argument("to", EntityArgument.entity()).executes(c -> { var l = com.kuroneko87.bannerhost.allegiance.Allegiance.why(EntityArgument.getEntity(c, "from"), EntityArgument.getEntity(c, "to")); l.forEach(x -> c.getSource().sendSuccess(() -> x, false)); return l.size(); }))))
                .then(literal("faction").requires(s -> s.hasPermission(2)).then(argument("player", EntityArgument.player())
                        .then(literal("none").executes(c -> faction(c, null)))
                        .then(literal("set").then(argument("name", StringArgumentType.word()).executes(c -> faction(c, StringArgumentType.getString(c, "name")))))))
                .then(literal("diplomacy").requires(s -> s.hasPermission(2)).then(argument("a", StringArgumentType.string()).then(argument("b", StringArgumentType.string())
                        .then(literal("ally").executes(c -> diplomacy(c, Stance.ALLY))).then(literal("neutral").executes(c -> diplomacy(c, Stance.NEUTRAL))).then(literal("enemy").executes(c -> diplomacy(c, Stance.ENEMY)))))));
    }

    private static int say(CommandContext<CommandSourceStack> c, String key, Object... args) { c.getSource().sendSuccess(() -> Component.translatable("bannerhost.command." + key, args), false); return 1; }

    private static List<RosterEntry> mine(ServerPlayer p) {
        var host = HostStore.get();
        return host == null ? List.of() : host.roster().stream().filter(e -> e.alive() && p.getUUID().equals(e.standing.owner)).toList();
    }

    private static int list(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var all = mine(c.getSource().getPlayerOrException());
        say(c, "count", all.size());
        for (var e : all.subList(0, Math.min(20, all.size()))) say(c, "entry", e.name, com.kuroneko87.bannerhost.military.Rank.title(ResourceLocation.parse(e.type), e.service), Math.round(e.health), Math.round(e.maxHealth), e.experience,
                Component.translatable("bannerhost.state." + e.state.name().toLowerCase(Locale.ROOT)), e.pos.toShortString());
        return all.size();
    }

    private static int all(CommandContext<CommandSourceStack> c, boolean follow) throws CommandSyntaxException {
        var p = c.getSource().getPlayerOrException(); var all = mine(p); var host = HostStore.get();
        for (var e : all) { var s = host.live(e.id); host.order(e, follow ? Order.follow(p.getUUID()) : s == null ? Order.guard(e.dimension, e.pos) : Order.guard(s.level().dimension().location().toString(), s.blockPosition())); }
        return say(c, "ordered", all.size());
    }

    private static int commander(CommandContext<CommandSourceStack> c, BiConsumer<RosterEntry, UUID> change) throws CommandSyntaxException {
        var who = EntityArgument.getPlayer(c, "player"); var all = mine(c.getSource().getPlayerOrException());
        for (var e : all) change.accept(e, who.getUUID());
        HostStore.touch();
        return say(c, "commander", all.size());
    }

    private static int give(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var p = c.getSource().getPlayerOrException(); var to = EntityArgument.getPlayer(c, "player");
        if (!(EntityArgument.getEntity(c, "soldier") instanceof Soldier s) || !p.getUUID().equals(s.standing.owner)) { c.getSource().sendFailure(Component.translatable("bannerhost.refused.owner")); return 0; }
        OFFERS.put(to.getUUID(), new Handover(p.getUUID(), s.soldierId, p.serverLevel().getGameTime() + 1200));
        to.sendSystemMessage(Component.translatable("bannerhost.command.offered", p.getName(), s.getName()));
        return say(c, "offer_sent", s.getName(), to.getName());
    }

    private static int accept(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var p = c.getSource().getPlayerOrException(); var o = OFFERS.remove(p.getUUID()); var host = HostStore.get();
        var e = o == null || host == null ? null : host.entry(o.soldier);
        // The giver must still own the soldier, and the receiver must have room.
        if (e == null || !e.alive() || p.serverLevel().getGameTime() > o.until || !o.from.equals(e.standing.owner) || host.owned(p.getUUID()) >= com.kuroneko87.bannerhost.Config.MAX_SOLDIERS.get()) { c.getSource().sendFailure(Component.translatable("bannerhost.refused.unknown")); return 0; }
        // Whom he followed was his old owner, or somebody that owner had lent him to. He waits here for the new one.
        if (e.order.kind() == Order.Kind.FOLLOW) { var s = host.live(e.id); if (s != null) s.guardHere(); else host.order(e, Order.guard(e.dimension, e.pos)); }
        e.standing.owner = p.getUUID();
        e.standing.commanders.clear();
        e.squad = 0;
        host.changed();
        return say(c, "accepted", e.name);
    }

    private static int faction(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException { Allegiance.setPlayerFaction(EntityArgument.getPlayer(c, "player").getUUID(), name); return say(c, "done"); }
    private static int diplomacy(CommandContext<CommandSourceStack> c, Stance s) { Allegiance.setDiplomacy(StringArgumentType.getString(c, "a"), StringArgumentType.getString(c, "b"), s); return say(c, "done"); }
}
