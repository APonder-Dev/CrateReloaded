package com.hazebyte.crate.cratereloaded.model;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;
import org.bukkit.inventory.ItemStack;

@Data
@Builder(toBuilder = true)
@AllArgsConstructor
public class RewardV2 {
    @NonNull
    @Builder.Default
    Optional<ItemStack> displayItem = Optional.empty();

    @Builder.Default
    double chance = 0.0;

    @NonNull
    @Builder.Default
    List<ItemStack> items = Collections.emptyList();

    @NonNull
    @Builder.Default
    List<String> commands = Collections.emptyList();

    /** Excluded for a player who has any of these (legacy {@code permission:(node)}). */
    @NonNull
    @Builder.Default
    List<String> exclusivePermissions = Collections.emptyList();

    /** Only available to a player who has all of these. */
    @NonNull
    @Builder.Default
    List<String> inclusivePermissions = Collections.emptyList();

    /** Keys of the crate's effects to play when this reward is won ({@code win-effect}). */
    @NonNull
    @Builder.Default
    List<String> winEffects = Collections.emptyList();

    /** Tags that aren't built in, for plugins that register them (RewardTags, #565). */
    @NonNull
    @Builder.Default
    java.util.Map<String, List<String>> customTags = Collections.emptyMap();

    @NonNull
    @Builder.Default
    List<String> broadcastMessage = Collections.emptyList();

    @NonNull
    @Builder.Default
    List<String> openMessage = Collections.emptyList();

    @Builder.Default
    boolean constant = false;

    @Builder.Default
    boolean unique = false;
}
