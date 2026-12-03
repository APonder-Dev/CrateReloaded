package com.hazebyte.crate.cratereloaded.cmd;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandHelp;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.Flags;
import co.aikar.commands.annotation.HelpCommand;
import co.aikar.commands.annotation.Optional;
import co.aikar.commands.annotation.Subcommand;
import co.aikar.commands.annotation.Syntax;
import com.google.common.base.Strings;
import com.hazebyte.crate.api.CrateAPI;
import com.hazebyte.crate.api.crate.BlockCrateRegistrar;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.util.Messages;
import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.compat.Chat;
import com.hazebyte.crate.cratereloaded.component.ClaimCrateComponent;
import com.hazebyte.crate.cratereloaded.component.GiveCrateComponent;
import com.hazebyte.crate.cratereloaded.util.Camera;
import com.hazebyte.crate.cratereloaded.util.CrateMessages;
import com.hazebyte.crate.cratereloaded.util.LocationUtil;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CommandAlias("crate|cr")
public class CrateCommand extends BaseCommand {

    private final CorePlugin plugin;

    public CrateCommand(CorePlugin plugin) {
        this.plugin = plugin;
    }

    @Subcommand("version")
    @Description("Tells you the plugin's attributes")
    public void onVersion(CommandSender sender) {
        TextComponent versionMessage = new TextComponent(
                "CrateReloaded Version " + plugin.getDescription().getVersion());
        TextComponent authorMessage = new TextComponent("by Will (bart7567), ToXiicalhebest, RebornIV and APonder");
        TextComponent supportLink = new TextComponent("[Support / Need Help]");
        TextComponent bugReportLink = new TextComponent("[Report an issue]");
        TextComponent wikiLink = new TextComponent("[Wiki]");

        versionMessage.setClickEvent(new ClickEvent(
                ClickEvent.Action.OPEN_URL, "https://github.com/APonder-Dev/CrateReloaded/releases/latest"));
        versionMessage.setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to open the latest release.").create()));

        supportLink.setClickEvent(new ClickEvent(
                ClickEvent.Action.OPEN_URL, "https://github.com/APonder-Dev/CrateReloaded/discussions/categories/q-a"));
        supportLink.setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to ask a question in Discussions.").create()));

        bugReportLink.setClickEvent(new ClickEvent(
                ClickEvent.Action.OPEN_URL, "https://github.com/APonder-Dev/CrateReloaded/issues/new/choose"));
        bugReportLink.setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to report an issue.").create()));

        wikiLink.setClickEvent(
                new ClickEvent(ClickEvent.Action.OPEN_URL, "https://github.com/APonder-Dev/CrateReloaded/wiki"));
        wikiLink.setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to find information.").create()));

        // Built with addExtra (all versions) rather than ComponentBuilder#append(BaseComponent) (not on 1.8).
        supportLink.setColor(ChatColor.GREEN);
        bugReportLink.setColor(ChatColor.RED);
        wikiLink.setColor(ChatColor.BLUE);

        TextComponent versionLine = new TextComponent("");
        versionLine.addExtra(versionMessage);
        versionLine.addExtra(" ");
        versionLine.addExtra(authorMessage);

        TextComponent linkLine = new TextComponent("");
        linkLine.addExtra(supportLink);
        linkLine.addExtra(" ");
        linkLine.addExtra(bugReportLink);
        linkLine.addExtra(" ");
        linkLine.addExtra(wikiLink);

        Chat.send(sender, versionLine);
        Chat.send(sender, linkLine);
    }

    @Subcommand("help")
    @HelpCommand
    @Description("Tells you the commands and help message")
    @CommandPermission("cr.base")
    public void onHelp(CommandSender sender, CommandHelp help) {
        help.showHelp();
    }

    @Subcommand("reload")
    @CommandPermission("cr.reload")
    @Description("Reloads the plugin")
    public void onReload(CommandSender sender) {
        plugin.reloadAll();
        Messenger.tell(sender, Messages.RELOAD);
    }

    @Subcommand("claim")
    public class ClaimCommand extends BaseCommand {

        @Default
        @Subcommand("menu")
        @CommandPermission("cr.claim")
        @Description("Claim rewards/crates that have been given to you")
        public void onClaim(Player player) {
            ClaimCrateComponent component = CorePlugin.getJavaPluginComponent().getClaimCrateComponent();
            component.openClaim(player);
        }

        @Subcommand("all")
        @CommandPermission("cr.claim.all")
        @CommandCompletion("all")
        @Description("Claim all rewards/crates that have been given to you")
        public void onClaimAll(Player player) {
            ClaimCrateComponent component = CorePlugin.getJavaPluginComponent().getClaimCrateComponent();
            component.claimAllRewards(player);
        }
    }

    @Subcommand("util")
    public class UtilCommand extends BaseCommand {
        @Subcommand("item")
        @CommandPermission("cr.util.item")
        @Description("Get the crate reloaded string of the item in hand")
        public void onItem(Player player) {
            CorePlugin.getJavaPluginComponent().getExportComponent().exportItem(player);
        }

        @Subcommand("export")
        @CommandCompletion("-sort")
        @CommandPermission("cr.util.export")
        @Description("Exports the CrateReloaded strings inside a container to a file")
        public void onExport(Player player, @Optional String fileName, @Optional String sort) {
            CorePlugin.getJavaPluginComponent().getExportComponent().exportCrate(player, fileName, sort);
        }
    }

    @Subcommand("preview")
    @CommandPermission("cr.preview")
    @CommandCompletion("@crates")
    @Syntax("<crate>")
    @Description("Previews a crate")
    public void onPreview(Player player, Crate crate) {
        plugin.getCrateRegistrar().preview(crate, player);
    }

    @Subcommand("list")
    @CommandPermission("cr.list")
    @Description("Returns the list of crates")
    public void onList(CommandSender sender) {
        String message = CrateAPI.getMessage("core.list_crates");
        Messenger.tell(sender, CustomFormat.format(message));
    }

    @Subcommand("info")
    @CommandPermission("cr.info")
    @CommandCompletion("@crates")
    @Syntax("<crate>")
    @Description("Returns information on the crate that you provided by name or by the block you are looking" + " at")
    public void onInfo(CommandSender sender, @Optional String crateName) {
        if (Strings.isNullOrEmpty(crateName)) {
            if (sender instanceof Player) {
                Player player = (Player) sender;
                List<String> crates = new ArrayList<>();
                List<Crate> locationCrates =
                        plugin.getBlockCrateRegistrar().getCrates(Camera.getTargetBlockLocation(player));
                if (locationCrates != null) {
                    locationCrates.forEach(crate -> crates.add(crate.getCrateName()));
                }
                if (crates.isEmpty()) {
                    Messenger.tell(sender, "There are no crates associated with that block.");
                } else {
                    Messenger.tell(sender, String.format("Crates found: %s", String.join(", ", crates)));
                }
            }
        } else {
            Crate crate = plugin.getCrateRegistrar().getCrate(crateName);
            if (crate != null) {
                Messenger.tell(
                        sender,
                        String.format(
                                "Crate: %s - $%.2f (%d rewards)",
                                crate.getCrateName(),
                                crate.getCost(),
                                crate.getRewards().size()));
                Messenger.tell(
                        sender,
                        String.format(
                                "Upon opening, yields %d to %d rewards.",
                                crate.getMinimumRewards(), crate.getMaximumRewards()));
            } else {
                Messenger.tell(sender, String.format("%s is not a valid crate name!", crateName));
            }
        }
    }

    @Subcommand("toggle")
    @CommandPermission("cr.toggle")
    @CommandCompletion("on|off")
    @Syntax("[on|off]")
    @Description("Turns crate broadcasts off or on for you")
    public void onToggle(Player player, @Optional String state) {
        boolean hide;
        if (state == null) {
            hide = !CrateMessages.isHidden(player.getUniqueId());
        } else if (state.equalsIgnoreCase("off")) {
            hide = true;
        } else if (state.equalsIgnoreCase("on")) {
            hide = false;
        } else {
            throw new co.aikar.commands.InvalidCommandArgument("Use on or off.");
        }
        CrateMessages.setHidden(player.getUniqueId(), hide);
        String key = hide ? "core.broadcasts_off" : "core.broadcasts_on";
        Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage(key), player));
    }

    @Subcommand("buy")
    @CommandPermission("cr.buy")
    @CommandCompletion("@crates @range:64")
    @Syntax("<crate> <number>")
    @Description("Purchase a crate for money")
    public void onBuy(Player player, Crate crate, @Default("1") Integer amount) {
        if (amount > 64) {
            Messenger.tell(player, "You can only purchase a maximum of 64 crates.");
            return;
        }

        if (!(crate.isBuyable())) {
            String message = CrateAPI.getMessage("core.player_crate_is_not_for_sale");
            Messenger.tell(player, CustomFormat.format(message, crate));
            return;
        }

        boolean success = plugin.getCrateRegistrar().purchase(crate, player, amount);
        if (success) {
            String message = CrateAPI.getMessage("core.player_successful_transaction");
            Messenger.tell(player, CustomFormat.format(message, crate));
        } else {
            String message = CrateAPI.getMessage("core.player_insufficient_balance");
            Messenger.tell(player, CustomFormat.format(message, crate));
        }
    }

    @Subcommand("open")
    @CommandPermission("cr.open")
    @CommandCompletion("@players @crates")
    @Syntax("<player> <crate>")
    @Description("Force opens a crate for a player; an offline player gets the rewards in /crate claim")
    public void onForceOpenCommand(CommandSender sender, @Flags("uuid") OfflinePlayer target, Crate crate) {
        Player player = target.getPlayer();
        if (player == null) {
            openForOfflinePlayer(sender, target, crate);
            return;
        }
        Map<String, Object> settings = new HashMap<String, Object>() {
            {
                put("shouldRemoveItem", false);
                put("force", true); // an admin's forced open skips the crate's open-permission
            }
        };
        plugin.getCrateRegistrar().open(crate, player, player.getLocation(), settings);
    }

    /** #587: rolls the crate's rewards for an offline player and keeps them as a claim. */
    private void openForOfflinePlayer(CommandSender sender, OfflinePlayer target, Crate crate) {
        if (!plugin.getSettings().isHandlingClaims()) {
            Messenger.tell(sender, CustomFormat.format(CrateAPI.getMessage("core.open_offline_no_claims"), target));
            return;
        }
        List<com.hazebyte.crate.api.crate.reward.Reward> rewards =
                plugin.getCrateRegistrar().generateCrateRewards(crate, null);
        plugin.getClaimRegistrar().addClaim(target, rewards);
        Messenger.tell(
                sender,
                CustomFormat.format(CrateAPI.getMessage("core.open_offline"), crate, target)
                        .replace("{number}", String.valueOf(rewards.size())));
    }

    /** Simulations up to this many openings run at once; larger ones are spread over ticks. */
    private static final int SIMULATE_NOW = 1000;

    @Subcommand("simulate")
    @CommandPermission("cr.simulate")
    @CommandCompletion("@crates @range:1000")
    @Syntax("<crate> [openings]")
    @Description("Opens a crate many times without giving anything and shows how often each reward was won")
    public void onSimulate(CommandSender sender, Crate crate, @Default("1000") Integer openings) {
        int runs = Math.max(1, Math.min(openings, CrateSimulation.MAX_OPENINGS));
        Player as = sender instanceof Player ? (Player) sender : null;
        if (runs > SIMULATE_NOW) {
            Messenger.tell(sender, String.format("&7Simulating %d openings of %s...", runs, crate.getCrateName()));
        }
        java.util.function.Consumer<CrateSimulation> report = simulation -> {
            for (String line : simulation.summary()) {
                Messenger.tell(sender, line);
            }
            java.io.File file = simulation.writeCsv(new java.io.File(plugin.getDataFolder(), "simulations"));
            if (file != null) {
                Messenger.tell(sender, "&7Saved to plugins/" + plugin.getName() + "/simulations/" + file.getName());
            }
        };
        if (runs <= SIMULATE_NOW) {
            report.accept(CrateSimulation.run(plugin.getCrateRegistrar(), crate, as, runs));
        } else {
            // Spread over ticks: a large simulation in one go would freeze the server for seconds.
            CrateSimulation.start(plugin, plugin.getCrateRegistrar(), crate, as, runs, report);
        }
    }

    @Subcommand("give to")
    @CommandPermission("cr.give.to")
    @CommandCompletion("@players @crates @range:64 @status")
    @Syntax("<player> <crate> [number] [online/offline]")
    @Description("Give a certain number of crates to a player")
    public void onGive(
            CommandSender sender,
            @Flags("uuid") OfflinePlayer offlinePlayer,
            Crate crate,
            @Default("1") Integer amount,
            @Default("online") Boolean isOnline) {
        GiveCrateComponent component = CorePlugin.getJavaPluginComponent().getGiveCrateComponent();
        boolean sendToClaim = !isOnline;
        component.giveCrate(sender, offlinePlayer, crate, amount, sendToClaim);
    }

    @Subcommand("give all")
    @CommandPermission("cr.give.all")
    @CommandCompletion("@crates @range:64 @status")
    @Syntax("<crate> [number] [online/offline]")
    @Description("Give a specific number of crates to all online players (offline: into their /cr claim)")
    public void onAll(
            CommandSender sender, Crate crate, @Default("1") Integer amount, @Default("online") Boolean isOnline) {
        GiveCrateComponent component = CorePlugin.getJavaPluginComponent().getGiveCrateComponent();
        component.giveCrateToAllOnlinePlayers(sender, crate, amount, !isOnline);
    }

    @Subcommand("set npc")
    @CommandPermission("cr.npc.set")
    @CommandCompletion("@keys @npcs")
    @Syntax("<crate>[,<crate>...] [<id>[,<id>...]]")
    @Description("Sets crates on NPCs (the NPC selected with /npc select if no id is given)")
    public void onSetNpc(CommandSender sender, String crateNames, @Optional String npcIds) {
        new NpcCrateCommands(plugin).set(sender, npcIds, crateNames);
    }

    @Subcommand("remove npc")
    @CommandPermission("cr.npc.remove")
    @CommandCompletion("@keys @npcs")
    @Syntax("<crate>[,<crate>...] [<id>[,<id>...]]")
    @Description("Removes crates from NPCs (the NPC selected with /npc select if no id is given)")
    public void onRemoveNpc(CommandSender sender, String crateNames, @Optional String npcIds) {
        new NpcCrateCommands(plugin).remove(sender, npcIds, crateNames);
    }

    @Subcommand("set")
    @CommandPermission("cr.block.set")
    @CommandCompletion("@keys")
    @Syntax("<crate> [world:x,y,z]")
    @Description("Sets a block to register crate actions")
    public void onSetBlock(Player player, Crate crate, @Optional Location location) {
        if (location == null) {
            location = Camera.getTargetBlockLocation(player);
        }

        if (location != null && plugin.getBlockCrateRegistrar().hasCrate(location, crate)) {
            // Was reported as "Was not able to set", which reads like an error.
            Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.block_already_set"), crate, player));
            return;
        }

        boolean success = plugin.getBlockCrateRegistrar().setCrate(location, crate);
        String message = CrateAPI.getMessage(success ? "core.successful_block_set" : "core.invalid_block_set");
        Messenger.tell(player, CustomFormat.format(message, crate, player));

        if (LocationUtil.isInSpawnRegion(location)) {
            Messenger.tell(
                    player,
                    String.format(
                            Messages.WARNING_S,
                            "You have set a crate inside a region "
                                    + "with spawn protection! Crates may not work properly within here."));
        }
    }

    @Subcommand("remove all|unset all")
    @CommandPermission("cr.remove.block.all")
    @CommandCompletion("@target:x @target:y @target:z @worlds")
    @Description("Removes a block so it doesn't register crate actions")
    public void onRemoveAllBlock(Player player, @Optional Location location) {
        if (location == null) {
            location = Camera.getTargetBlockLocation(player);
        }

        BlockCrateRegistrar registrar = plugin.getBlockCrateRegistrar();

        List<Crate> crates =
                java.util.Optional.ofNullable(registrar.getCrates(location)).orElse(Collections.emptyList());

        if (!crates.isEmpty()) {
            for (Crate c : crates) {
                boolean success = registrar.removeCrate(location, c);
                String message =
                        CrateAPI.getMessage(success ? "core.successful_block_remove" : "core.invalid_block_remove");
                Messenger.tell(player, CustomFormat.format(message, c, player));
            }
        } else {
            Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.invalid_block_location")));
        }
    }

    @Subcommand("remove|unset")
    @CommandPermission("cr.remove.block")
    @CommandCompletion("@AvailableCrateAtLocation @target:x @target:y @target:z @worlds")
    @Syntax("[crate] [world:x,y,z]")
    @Description("Removes a crate from a block. Without a crate name, removes the block's only crate")
    public void onRemoveBlock(Player player, @Optional String crateName, @Optional Location location) {
        Crate crate = crateName == null ? null : plugin.getCrateRegistrar().getCrate(crateName);
        if (crateName != null && crate == null) {
            Location parsed = location == null ? parseLocation(crateName) : null;
            if (parsed == null) {
                Messenger.tell(
                        player,
                        CustomFormat.format(CrateAPI.getMessage("core.invalid_crate_name"))
                                .replace("{name}", crateName));
                return;
            }
            location = parsed; // "/crate remove world:x,y,z": the block's only crate
        }
        if (location == null) {
            location = Camera.getTargetBlockLocation(player);
        }
        BlockCrateRegistrar registrar = plugin.getBlockCrateRegistrar();

        if (crate == null) {
            List<Crate> crates =
                    java.util.Optional.ofNullable(registrar.getCrates(location)).orElse(Collections.emptyList());
            if (crates.isEmpty()) {
                Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.invalid_block_location")));
                return;
            }
            if (crates.size() > 1) {
                tellCratesToRemove(player, crates, location);
                return;
            }
            crate = crates.get(0);
        }

        boolean success = registrar.removeCrate(location, crate);
        String message = CrateAPI.getMessage(success ? "core.successful_block_remove" : "core.invalid_block_remove");
        Messenger.tell(player, CustomFormat.format(message, crate, player));
    }

    /** A block with several crates: list them, each clickable to remove it. */
    private static void tellCratesToRemove(Player player, List<Crate> crates, Location location) {
        String target = String.format(
                "%s:%d,%d,%d",
                location.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
        Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.block_choose_crate")));
        TextComponent line = new TextComponent("");
        for (int i = 0; i < crates.size(); i++) {
            String name = crates.get(i).getCrateName();
            TextComponent button = new TextComponent("[" + name + "]");
            button.setColor(ChatColor.YELLOW);
            button.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/crate remove " + name + " " + target));
            button.setHoverEvent(new HoverEvent(
                    HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to remove " + name).create()));
            if (i > 0) {
                line.addExtra(" ");
            }
            line.addExtra(button);
        }
        Chat.send(player, line);
    }

    /** {@code world:x,y,z}, as ACF's location argument takes it; null if it isn't one. */
    static Location parseLocation(String text) {
        int colon = text.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        org.bukkit.World world = org.bukkit.Bukkit.getWorld(text.substring(0, colon));
        String[] xyz = text.substring(colon + 1).split(",");
        if (world == null || xyz.length != 3) {
            return null;
        }
        try {
            return new Location(
                    world, Double.parseDouble(xyz[0]), Double.parseDouble(xyz[1]), Double.parseDouble(xyz[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Subcommand("edit")
    @CommandPermission("cr.edit")
    @CommandCompletion("@crates")
    @Syntax("<crate>")
    @Description("Edit a crate's rewards and their chances in a menu")
    public void onEdit(Player player, Crate crate) {
        com.hazebyte.crate.cratereloaded.editor.RewardEditor.open(plugin, player, crate);
    }

    @Subcommand("admin")
    public class AdminCommand extends BaseCommand {

        @Subcommand("menu")
        @CommandPermission("cr.admin.menu")
        @Description("Open the admin menu for crates")
        public void onAdminMenu(Player player) {
            CorePlugin.getJavaPluginComponent().provideOpenCrateAdminMenu().openListCrateAdminMenu(player);
        }
    }
}
