package com.hfr.command;

import com.hfr.chat.ChatFilter;
import com.hfr.server.ChatModeration;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

public final class CommandChatFilter {
    private CommandChatFilter() { }

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(Commands.literal("xchatfilter").requires(source -> source.hasPermission(3))
                .executes(context -> {
                    context.getSource().sendSuccess(new TranslationTextComponent("commands.hfr.chatfilter.usage"), false);
                    return 1;
                })
                .then(Commands.literal("add").then(Commands.argument("entry", StringArgumentType.greedyString())
                        .executes(context -> change(context.getSource(), StringArgumentType.getString(context, "entry"), true))))
                .then(Commands.literal("remove").then(Commands.argument("entry", StringArgumentType.greedyString())
                        .executes(context -> change(context.getSource(), StringArgumentType.getString(context, "entry"), false))))
                .then(Commands.literal("list").executes(context -> {
                    CommandSource source = context.getSource();
                    java.util.List<String> entries = ChatModeration.filterEntries().entries();
                    source.sendSuccess(new TranslationTextComponent("commands.hfr.chatfilter.list", entries.size()), false);
                    for (String entry : entries) source.sendSuccess(new StringTextComponent(entry), false);
                    return 1;
                }))
                .then(Commands.literal("reload").executes(context -> {
                    CommandSource source = context.getSource();
                    try {
                        ChatModeration.filterEntries().reload();
                        source.sendSuccess(new TranslationTextComponent("commands.hfr.chatfilter.reloaded"), false);
                        return 1;
                    } catch (IOException failure) {
                        return failed(source, failure);
                    }
                })));
    }

    private static int change(CommandSource source, String entry, boolean add) {
        try {
            ChatFilter filter = ChatModeration.filterEntries();
            filter.change(entry, add);
            source.sendSuccess(new TranslationTextComponent(
                    add ? "commands.hfr.chatfilter.added" : "commands.hfr.chatfilter.removed"), false);
            return 1;
        } catch (IOException | IllegalArgumentException failure) {
            return failed(source, failure);
        }
    }

    private static int failed(CommandSource source, Exception failure) {
        source.sendFailure(new TranslationTextComponent("commands.hfr.chatfilter.failed", failure.getMessage()));
        return 0;
    }
}
