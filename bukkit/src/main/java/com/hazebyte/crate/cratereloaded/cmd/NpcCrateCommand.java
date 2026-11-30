package com.hazebyte.crate.cratereloaded.cmd;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandHelp;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.HelpCommand;
import co.aikar.commands.annotation.Optional;
import co.aikar.commands.annotation.Subcommand;
import co.aikar.commands.annotation.Syntax;
import org.bukkit.command.CommandSender;

/**
 * {@code /cnpc}: the NPC crate commands of the old CrateReloadedNPC add-on, now built in. Find an NPC's id with
 * Citizens' {@code /npc list}.
 */
@CommandAlias("cnpc|cratenpc")
public class NpcCrateCommand extends BaseCommand {

    private final NpcCrateCommands commands;

    public NpcCrateCommand(NpcCrateCommands commands) {
        this.commands = commands;
    }

    @HelpCommand
    @CommandPermission("cr.npc.set")
    public void onHelp(CommandSender sender, CommandHelp help) {
        help.showHelp();
    }

    @Subcommand("set")
    @CommandPermission("cr.npc.set")
    @CommandCompletion("@npcs @keys")
    @Syntax("<id>[,<id>...] <crate>[,<crate>...]")
    @Description("Sets crates on NPCs: right-click with the key opens, left-click previews")
    public void onSet(CommandSender sender, String npcIds, String crateNames) {
        commands.set(sender, npcIds, crateNames);
    }

    @Subcommand("remove")
    @CommandPermission("cr.npc.remove")
    @CommandCompletion("@npcs @keys")
    @Syntax("<id>[,<id>...] <crate>[,<crate>...]")
    @Description("Removes crates from NPCs")
    public void onRemove(CommandSender sender, String npcIds, String crateNames) {
        commands.remove(sender, npcIds, crateNames);
    }

    @Subcommand("list")
    @CommandPermission("cr.npc.list")
    @CommandCompletion("@npcs")
    @Syntax("[<id>[,<id>...]]")
    @Description("Lists the crates set on NPCs")
    public void onList(CommandSender sender, @Optional String npcIds) {
        commands.list(sender, npcIds);
    }
}
