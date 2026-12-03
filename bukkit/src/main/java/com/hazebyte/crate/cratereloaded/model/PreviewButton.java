package com.hazebyte.crate.cratereloaded.model;

import java.util.Collections;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bukkit.inventory.ItemStack;

/**
 * A button of a crate's {@code preview.buttons} (#528), shown in the preview's bottom row on every page.
 *
 * <p>Each command is {@code player: <command>} (run by the player who clicks), {@code console: <command>} or
 * {@code message: <text>}; a line without a prefix runs as the player. {@code {player}} is replaced.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreviewButton {

    /** Position in the bottom row: 0-2 or 6-8 (3-5 hold back, close and next). */
    private int slot;

    private ItemStack item;

    @Builder.Default
    private List<String> commands = Collections.emptyList();

    /** Close the preview after the click. */
    private boolean close;
}
