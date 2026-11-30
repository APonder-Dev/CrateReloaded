package com.hazebyte.crate.api.event;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateAction;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Called when a player clicks an NPC that has crates bound to it, before anything opens or previews. Cancelling it
 * stops CrateReloaded from handling the click.
 *
 * @since 2.4.0
 */
public class CrateNpcInteractEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();

    private final Player player;
    private final UUID npc;
    private final Location location;
    private final List<Crate> crates;
    private final Crate heldCrate;
    private final CrateAction action;
    private boolean cancelled;

    public CrateNpcInteractEvent(
            Player player, UUID npc, Location location, List<Crate> crates, Crate heldCrate, CrateAction action) {
        this.player = player;
        this.npc = npc;
        this.location = location;
        this.crates = Collections.unmodifiableList(crates);
        this.heldCrate = heldCrate;
        this.action = action;
    }

    /** @return the player who clicked the NPC */
    public Player getPlayer() {
        return player;
    }

    /** @return the unique id of the clicked NPC */
    public UUID getNpc() {
        return npc;
    }

    /** @return where the NPC is, used for effects and pushback */
    public Location getLocation() {
        return location;
    }

    /** @return the crates bound to the NPC */
    public List<Crate> getCrates() {
        return crates;
    }

    /** @return the crate of the item in the player's main hand, or null if it isn't a crate */
    public Crate getHeldCrate() {
        return heldCrate;
    }

    /** @return {@link CrateAction#OPEN} for a right-click, {@link CrateAction#PREVIEW} for a left-click */
    public CrateAction getAction() {
        return action;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
