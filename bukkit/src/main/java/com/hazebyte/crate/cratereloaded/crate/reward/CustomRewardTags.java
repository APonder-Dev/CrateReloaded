package com.hazebyte.crate.cratereloaded.crate.reward;

import com.hazebyte.crate.api.crate.reward.Reward;
import com.hazebyte.crate.api.crate.reward.RewardTagHandler;
import com.hazebyte.crate.api.crate.reward.RewardTags;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;

/** Runs the {@link RewardTags} handlers of a won reward (#565), and drops a plugin's tags when it is disabled. */
public final class CustomRewardTags implements Listener {

    public static void run(Player player, Reward reward, Map<String, List<String>> tags) {
        if (tags == null || tags.isEmpty()) {
            return;
        }
        for (Map.Entry<String, List<String>> tag : tags.entrySet()) {
            RewardTagHandler handler = RewardTags.getHandler(tag.getKey());
            if (handler == null) {
                continue;
            }
            try {
                handler.onWin(player, reward, tag.getValue());
            } catch (RuntimeException | LinkageError e) {
                CorePlugin.getPlugin()
                        .getLogger()
                        .log(Level.WARNING, "Reward tag " + tag.getKey() + " failed for " + player.getName(), e);
            }
        }
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        RewardTags.unregisterAll(event.getPlugin());
    }
}
