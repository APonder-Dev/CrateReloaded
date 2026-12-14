package com.hazebyte.crate.cratereloaded.update;

import com.hazebyte.crate.api.CrateAPI;
import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

/**
 * Tells the server owner when a newer CrateReloaded release is out ({@code update-check} in config.yml).
 *
 * <p>When the plugin starts and every 6 hours after, it reads the latest release from GitHub off the server
 * threads. Pre-releases and drafts are never "latest" there, so only full releases count. A newer version is
 * logged once in the console, and players with {@code cr.update} (ops by default) are told when they join. Nothing
 * is downloaded or installed, and nothing about the server is sent: the request is a plain GET with the plugin's
 * name and version as the User-Agent, which GitHub requires.
 */
public final class UpdateChecker implements Listener {

    public static final String PERMISSION = "cr.update";

    static final String LATEST_RELEASE_API = "https://api.github.com/repos/APonder-Dev/CrateReloaded/releases/latest";
    static final String RELEASES_PAGE = "https://github.com/APonder-Dev/CrateReloaded/releases/latest";

    private static final long CHECK_PERIOD_TICKS = 6L * 60L * 60L * 20L;
    private static final long JOIN_DELAY_TICKS = 40L;
    private static final int TIMEOUT_MILLIS = 5000;
    private static final int MAX_RESPONSE_BYTES = 1 << 20;

    private static final Pattern TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern HTML_URL =
            Pattern.compile("\"html_url\"\\s*:\\s*\"(https://github\\.com/[^\"]+/releases/tag/[^\"]+)\"");

    private final Plugin plugin;
    private final String currentVersion;

    /** The newer release, or null while there is none (or none found yet). */
    private volatile Release newer;

    private String lastLoggedVersion;

    public UpdateChecker(Plugin plugin) {
        this(plugin, plugin.getDescription().getVersion());
    }

    UpdateChecker(Plugin plugin, String currentVersion) {
        this.plugin = plugin;
        this.currentVersion = currentVersion;
    }

    /** Registers the join notice and checks now and every 6 hours. */
    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        Scheduler.runAsync(plugin, this::check);
        Scheduler.runTimer(
                plugin, () -> Scheduler.runAsync(plugin, this::check), CHECK_PERIOD_TICKS, CHECK_PERIOD_TICKS);
    }

    /** Reads the latest release from GitHub. Runs off the server threads; failures are logged at FINE only. */
    void check() {
        String json;
        try {
            json = fetch(LATEST_RELEASE_API);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.FINE, "Update check failed: " + e, e);
            return;
        }
        accept(parseRelease(json));
    }

    /** Records the result of a check and logs a newer release the first time it is seen. */
    synchronized void accept(Release latest) {
        if (latest == null || !isNewer(latest.version, currentVersion)) {
            newer = null;
            return;
        }
        newer = latest;
        if (!latest.version.equals(lastLoggedVersion)) {
            lastLoggedVersion = latest.version;
            plugin.getLogger()
                    .warning("CrateReloaded " + latest.version + " is available (this server runs " + currentVersion
                            + "). Download: " + latest.url);
        }
    }

    /** The newer release found by the last check, or null. */
    public Release getNewerRelease() {
        return newer;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (newer == null || !player.hasPermission(PERMISSION)) {
            return;
        }
        // A moment after joining, so the notice isn't buried under the join messages of other plugins.
        Scheduler.runLater(plugin, player, () -> notify(player), JOIN_DELAY_TICKS);
    }

    void notify(Player player) {
        Release release = newer;
        if (release == null || !player.isOnline()) {
            return;
        }
        TextComponent notice = buildNotice(release, player);
        if (notice != null) {
            Messenger.tell((org.bukkit.command.CommandSender) player, notice);
        }
    }

    /**
     * The chat notice: clicking anywhere on it opens the release page, and hovering over it says so. Built with the
     * Spigot chat API that {@code /cr version} already uses, which every supported server has.
     */
    TextComponent buildNotice(Release release, Player player) {
        String message = fill(CrateAPI.getMessage("core.update_available"), release);
        if (message == null) {
            return null;
        }
        TextComponent notice = new TextComponent(CustomFormat.format(message, player));
        notice.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, release.url));
        String hover = fill(CrateAPI.getMessage("core.update_available_hover"), release);
        if (hover != null) {
            notice.setHoverEvent(new HoverEvent(
                    HoverEvent.Action.SHOW_TEXT,
                    TextComponent.fromLegacyText(ChatColor.translateAlternateColorCodes('&', hover))));
        }
        return notice;
    }

    private String fill(String message, Release release) {
        if (message == null) {
            return null;
        }
        return message.replace("{version}", release.version)
                .replace("{current}", currentVersion)
                .replace("{url}", release.url);
    }

    private String fetch(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "CrateReloaded/" + currentVersion);
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + status);
            }
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    if (out.size() + read > MAX_RESPONSE_BYTES) {
                        throw new IOException("Response too large");
                    }
                    out.write(buffer, 0, read);
                }
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    /** The release in a GitHub "latest release" response, or null if it has no usable tag. */
    static Release parseRelease(String json) {
        if (json == null) {
            return null;
        }
        Matcher tag = TAG.matcher(json);
        if (!tag.find()) {
            return null;
        }
        String version = stripPrefix(tag.group(1).trim());
        if (parse(version) == null) {
            return null;
        }
        Matcher url = HTML_URL.matcher(json);
        return new Release(version, url.find() ? url.group(1) : RELEASES_PAGE);
    }

    /**
     * Whether {@code latest} is a higher version than {@code current}, comparing the numbers (2.4.10 > 2.4.9). A
     * pre-release such as 2.4.4-alpha.1 is older than the 2.4.4 release; a development build (2.4.4-SNAPSHOT) is not
     * told about the release with its own numbers.
     */
    static boolean isNewer(String latest, String current) {
        String latestVersion = stripPrefix(latest);
        String currentVersion = stripPrefix(current);
        int[] a = parse(latestVersion);
        int[] b = parse(currentVersion);
        if (a == null || b == null) {
            return false;
        }
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) {
                return x > y;
            }
        }
        return isPreRelease(currentVersion) && suffix(latestVersion).isEmpty();
    }

    /** Whether the version has a pre-release label such as -alpha.1, -beta or -rc.2 (but not -SNAPSHOT). */
    private static boolean isPreRelease(String version) {
        String suffix = suffix(version);
        return !suffix.isEmpty() && !suffix.toUpperCase(java.util.Locale.ROOT).contains("SNAPSHOT");
    }

    /** What follows the numbers: "alpha.1" for 2.4.4-alpha.1, "" for 2.4.4 or 2.4.4+build.5. */
    private static String suffix(String version) {
        int dash = version.indexOf('-');
        if (dash < 0) {
            return "";
        }
        int plus = version.indexOf('+', dash);
        return version.substring(dash + 1, plus < 0 ? version.length() : plus);
    }

    private static String stripPrefix(String version) {
        if (version == null) {
            return null;
        }
        return version.startsWith("v") || version.startsWith("V") ? version.substring(1) : version;
    }

    /** The numbers of "2.4.3" (anything after a '-' or '+', as in 2.4.3-SNAPSHOT, is ignored), or null. */
    private static int[] parse(String version) {
        if (version == null) {
            return null;
        }
        String core = version.split("[-+]", 2)[0];
        String[] parts = core.split("\\.");
        if (parts.length == 0 || parts.length > 4) {
            return null;
        }
        int[] numbers = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].matches("\\d{1,6}")) {
                return null;
            }
            numbers[i] = Integer.parseInt(parts[i]);
        }
        return numbers;
    }

    /** A published release: its version without the leading "v", and its page. */
    public static final class Release {
        public final String version;
        public final String url;

        Release(String version, String url) {
            this.version = version;
            this.url = url;
        }
    }
}
