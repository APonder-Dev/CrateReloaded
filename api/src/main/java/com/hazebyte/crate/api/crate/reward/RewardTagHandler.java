package com.hazebyte.crate.api.crate.reward;

import java.util.List;
import org.bukkit.entity.Player;

/**
 * Runs a custom reward tag registered with {@link RewardTags#register} when a reward that has it is won.
 *
 * <p>Example: with {@code RewardTags.register(plugin, "points", handler)}, the reward
 * {@code cmd:(say hi), points:(25)} calls {@code handler.onWin(player, reward, ["25"])}.
 */
@FunctionalInterface
public interface RewardTagHandler {

    /**
     * Called on the main thread when the player receives the reward (opening it, or claiming it later).
     *
     * @param player the player who receives the reward
     * @param reward the reward
     * @param values the tag's values, e.g. {@code ["25"]} for {@code points:(25)}; one entry per value, split on commas
     */
    void onWin(Player player, Reward reward, List<String> values);
}
