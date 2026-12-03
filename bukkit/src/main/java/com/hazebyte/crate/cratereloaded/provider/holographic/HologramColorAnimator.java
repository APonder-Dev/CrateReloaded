package com.hazebyte.crate.cratereloaded.provider.holographic;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.cratereloaded.compat.MiniMessageText;
import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.plugin.Plugin;

/**
 * Colours in motion (#584): hologram lines with a MiniMessage {@code <rainbow>} or {@code <gradient:...>} shift their
 * colours every {@code crate.hologram.animation-speed} ticks. Needs a server with MiniMessage (Paper 1.18.2+).
 */
public final class HologramColorAnimator {

    private static final Pattern RAINBOW = Pattern.compile("<rainbow(:!?)?(:-?\\d+)?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern GRADIENT = Pattern.compile("<gradient((?::[^:>]+)+)>", Pattern.CASE_INSENSITIVE);

    private static final Map<HologramWrapper, Animated> HOLOGRAMS = new ConcurrentHashMap<>();
    private static Scheduler.Task task;
    private static int step;

    private HologramColorAnimator() {}

    private static final class Animated {
        private final Crate crate;
        private final List<String> lines;

        private Animated(Crate crate, List<String> lines) {
            this.crate = crate;
            this.lines = lines;
        }
    }

    /** Whether a raw hologram line has colours that can move. */
    public static boolean isAnimated(String line) {
        if (line == null) {
            return false;
        }
        String lower = line.toLowerCase(Locale.ROOT);
        return lower.contains("<rainbow") || lower.contains("<gradient");
    }

    /** Animates the hologram's lines if any of them can move (and the server can). */
    public static void track(HologramWrapper hologram, Crate crate, List<String> rawLines) {
        if (hologram == null || !MiniMessageText.isAvailable()) {
            return;
        }
        for (String line : rawLines) {
            if (isAnimated(line)) {
                HOLOGRAMS.put(hologram, new Animated(crate, new ArrayList<>(rawLines)));
                return;
            }
        }
    }

    /** Starts the animation task; {@code period} 0 or less turns animation off. */
    public static synchronized void start(Plugin plugin, long period) {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (period <= 0 || !MiniMessageText.isAvailable()) {
            return;
        }
        task = Scheduler.runTimer(plugin, () -> tick(plugin), period, period);
    }

    public static synchronized void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        HOLOGRAMS.clear();
    }

    private static void tick(Plugin plugin) {
        step++;
        Iterator<Map.Entry<HologramWrapper, Animated>> it = HOLOGRAMS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<HologramWrapper, Animated> entry = it.next();
            HologramWrapper hologram = entry.getKey();
            if (hologram.isDeleted()) {
                it.remove();
                continue;
            }
            Animated animated = entry.getValue();
            try {
                for (int i = 0; i < animated.lines.size() && i < hologram.size(); i++) {
                    String raw = animated.lines.get(i);
                    if (isAnimated(raw)) {
                        hologram.setTextLine(i, CustomFormat.format(atStep(raw, step), animated.crate));
                    }
                }
            } catch (RuntimeException | LinkageError e) {
                it.remove();
                plugin.getLogger().log(Level.FINE, "Stopped animating a hologram", e);
            }
        }
    }

    /** The line with its rainbow and gradient phases set for this step. */
    static String atStep(String line, int step) {
        Matcher rainbow = RAINBOW.matcher(line);
        StringBuffer out = new StringBuffer();
        while (rainbow.find()) {
            String reverse = rainbow.group(1) != null && rainbow.group(1).contains("!") ? "!" : "";
            rainbow.appendReplacement(out, Matcher.quoteReplacement("<rainbow:" + reverse + (step % 1000) + ">"));
        }
        rainbow.appendTail(out);

        Matcher gradient = GRADIENT.matcher(out.toString());
        StringBuffer result = new StringBuffer();
        // Phase goes from -1 to 1 and back, so the colours sweep through the text.
        double phase = ((step % 40) / 20.0) - 1.0;
        while (gradient.find()) {
            List<String> args = new ArrayList<>();
            for (String arg : gradient.group(1).substring(1).split(":")) {
                args.add(arg);
            }
            if (!args.isEmpty() && args.get(args.size() - 1).matches("-?\\d*\\.?\\d+")) {
                args.remove(args.size() - 1); // a phase written in the config is replaced
            }
            String replacement =
                    "<gradient:" + String.join(":", args) + ":" + String.format(Locale.ROOT, "%.2f", phase) + ">";
            gradient.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        gradient.appendTail(result);
        return result.toString();
    }

    static int tracked() {
        return HOLOGRAMS.size();
    }
}
