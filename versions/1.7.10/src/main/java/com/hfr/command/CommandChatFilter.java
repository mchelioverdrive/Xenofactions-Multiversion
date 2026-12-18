package com.hfr.command;

import com.hfr.main.MainRegistry;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;

public final class CommandChatFilter extends CommandBase {
    @Override public String getCommandName() { return "xchatfilter"; }
    @Override public int getRequiredPermissionLevel() { return 3; }
    @Override public String getCommandUsage(ICommandSender sender) { return "commands.hfr.chatfilter.usage"; }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!canCommandSenderUseCommand(sender)) throw new CommandException("commands.generic.permission");
        if (args.length == 0) throw new WrongUsageException(getCommandUsage(sender));
        try {
            switch (args[0]) {
                case "add":
                case "remove":
                    if (args.length < 2) throw new WrongUsageException(getCommandUsage(sender));
                    boolean add = "add".equals(args[0]);
                    MainRegistry.playerChatFilter.change(String.join(" ", Arrays.copyOfRange(args, 1, args.length)), add);
                    sender.addChatMessage(new ChatComponentTranslation(
                            add ? "commands.hfr.chatfilter.added" : "commands.hfr.chatfilter.removed"));
                    return;
                case "list":
                    if (args.length != 1) throw new WrongUsageException(getCommandUsage(sender));
                    List<String> entries = MainRegistry.playerChatFilter.entries();
                    sender.addChatMessage(new ChatComponentTranslation("commands.hfr.chatfilter.list", entries.size()));
                    for (String entry : entries) sender.addChatMessage(new ChatComponentText(entry));
                    return;
                case "reload":
                    if (args.length != 1) throw new WrongUsageException(getCommandUsage(sender));
                    MainRegistry.playerChatFilter.reload();
                    sender.addChatMessage(new ChatComponentTranslation("commands.hfr.chatfilter.reloaded"));
                    return;
                default:
                    throw new WrongUsageException(getCommandUsage(sender));
            }
        } catch (IOException | IllegalArgumentException failure) {
            throw new CommandException("commands.hfr.chatfilter.failed", failure.getMessage());
        }
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, "add", "remove", "list", "reload");
        return null;
    }
}
