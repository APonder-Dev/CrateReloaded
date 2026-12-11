package com.hazebyte.crate.cratereloaded.component;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.TimeZone;
import java.util.logging.Level;
import org.bukkit.inventory.ItemStack;

public interface PluginSettingComponent {

    Integer getCrateComparisonLevel();

    Double getCrateInteractionCooldown();

    String getPluginMessagePrefix();

    TimeZone getServerTimeZone();

    SimpleDateFormat getDateFormat();

    Level getLogLevel();

    ItemStack getCrateAnimationShuffleDisplay();

    boolean allowsInventoryExiting();

    int getCSGOAnimationLength();

    int getRouletteAnimationLength();

    int getWheelAnimationLength();

    ItemStack getCSGOAnimationTopRowItem();

    ItemStack getCSGOAnimationBottomRowItem();

    boolean isMenuInteractionEnabled();

    String getPreviewMenuName();

    String getConfirmationMenuName();

    String getClaimMenuName();

    int getClaimLimit();

    boolean isHandlingClaims();

    boolean getClaimMessageJoinToggle();

    List<String> getClaimItemFormat();

    String getClaimSuccessMessage();

    ItemStack getClaimAcceptButton();

    ItemStack getClaimDeclineButton();

    ItemStack getPreviewCloseButton();

    ItemStack getPreviewBackButton();

    ItemStack getPreviewNextButton();

    boolean isCreativeControlEnabled();

    boolean isCraftingCratesEnabled();

    boolean isItemFrameInteractionEnabled();

    boolean isHotbarInteractionEnabled();

    boolean isShulkerInteractionEnabled();

    /** {@code crate.private-sounds}: crate sounds are heard only by the player opening the crate (#597). */
    boolean isPrivateCrateSounds();

    /** {@code message-cooldown}: seconds before the same "no key" / "inventory full" message is sent again (#518). */
    double getMessageCooldown();

    /** {@code crate.lag-compensation}: below 20 TPS, animation frames come sooner so animations keep their pace. */
    boolean isAnimationLagCompensation();

    /** {@code crate.hologram.animation-speed}: ticks between colour steps of animated hologram lines; 0 = off. */
    long getHologramAnimationSpeed();

    /** {@code give-console-output}: what {@code /crate give} tells the console: all, failures or none (#464). */
    String getGiveConsoleOutput();

    /** {@code update-check}: look for a newer release on GitHub at startup and every 6 hours. On if missing. */
    boolean isUpdateCheckEnabled();

    boolean isPushbackInteractionEnabled();

    double getPushbackXModifier();

    double getPushbackYModifier();

    double getPushbackZModifier();

    double getHolographicXModifier();

    double getHolographicYModifier();

    double getHolographicZModifier();

    String getDecimalFormat();

    String getHologramPluginPreference();

    /**
     * Clears the settings cache, forcing values to be re-read from disk.
     * Should be called when the configuration is reloaded.
     */
    void clearCache();
}
