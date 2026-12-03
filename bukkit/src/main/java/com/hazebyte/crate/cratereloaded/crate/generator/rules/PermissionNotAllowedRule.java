package com.hazebyte.crate.cratereloaded.crate.generator.rules;

import com.hazebyte.crate.api.crate.reward.Reward;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

public class PermissionNotAllowedRule implements Predicate<Reward> {

    private Player player;

    public PermissionNotAllowedRule(Player player) {
        this.player = player;
    }

    @Override
    public boolean test(Reward reward) {
        // No player (an offline open or /crate simulate from the console): permissions can't be checked.
        return player == null || !reward.hasPermission(player);
    }
}
