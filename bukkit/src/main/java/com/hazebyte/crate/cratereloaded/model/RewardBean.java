package com.hazebyte.crate.cratereloaded.model;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.bukkit.inventory.ItemStack;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class RewardBean {
    private int slot;

    private double chance;

    @NonNull
    private ItemStack displayItem;

    @NonNull
    private List<ItemStack> items = new ArrayList<>();

    @NonNull
    private List<String> commands = new ArrayList<>();

    @NonNull
    private List<String> permissions = new ArrayList<>();

    /** require-permission: a player must have all of these to win the reward. */
    @NonNull
    private List<String> requiredPermissions = new ArrayList<>();

    /** win-effect: keys of the crate's effects to play when this reward is won. */
    @NonNull
    private List<String> winEffects = new ArrayList<>();

    /** Tags that aren't built in, for plugins that register them (RewardTags, #565). */
    @NonNull
    private java.util.Map<String, List<String>> customTags = new java.util.LinkedHashMap<>();

    private boolean isUnique;

    private boolean isAlways;

    @NonNull
    private List<String> openMessage = new ArrayList<>();

    @NonNull
    private List<String> broadcastMessage = new ArrayList<>();
}
