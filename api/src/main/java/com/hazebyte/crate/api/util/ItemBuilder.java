package com.hazebyte.crate.api.util;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.hazebyte.crate.api.ServerVersion;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ItemBuilder {

  private static final Logger LOGGER = Logger.getLogger(ItemBuilder.class.getName());

  private static final Map<String, Method> methodCache = new HashMap<>();

  static {
    if (ServerVersion.getVersion().gte(ServerVersion.v1_14_R1)) {
      try {
        methodCache.put("setCustomModelData", ItemMeta.class.getMethod("setCustomModelData", Integer.class));
        methodCache.put("getCustomModelData", ItemMeta.class.getMethod("getCustomModelData"));
        methodCache.put("hasCustomModelData", ItemMeta.class.getMethod("hasCustomModelData"));
      } catch (NoSuchMethodException e) { /* ignored */ }
    }
  }

  private final ItemStack itemStack;

  public ItemBuilder(Material type) {
    itemStack = new ItemStack(type);
  }

  public ItemBuilder(Material type, int amount) {
    itemStack = new ItemStack(type, amount);
  }

  public ItemBuilder(Material type, int amount, short durability) {
    itemStack = new ItemStack(type, amount, durability);
  }

  public ItemBuilder(Material type, int amount, short durability, String displayName) {
    itemStack = new ItemStack(type, amount, durability);
    this.displayName(displayName);
  }

  public ItemBuilder(ItemStack itemStack) {
    this.itemStack = itemStack;
  }

  public static ItemBuilder clone(ItemStack itemStack) {
    return of(itemStack.clone());
  }

  public static ItemBuilder of(ItemStack itemStack) {
    Optional<ItemStack> optional = Optional.ofNullable(itemStack);

    return optional.map(ItemBuilder::new).orElse(null);
  }

  public ItemBuilder type(Material type) {
    this.itemStack.setType(type);
    return this;
  }

  public ItemBuilder amount(int amount) {
    this.itemStack.setAmount(amount);
    return this;
  }

  public ItemBuilder durability(short durability) {
    this.itemStack.setDurability(durability);
    return this;
  }

  public ItemBuilder displayName(String displayName) {
    ItemMeta meta = this.itemStack.getItemMeta();
    meta.setDisplayName(Replacer.replace(displayName));
    itemStack.setItemMeta(meta);
    return this;
  }

  public ItemBuilder lore(String... lines) {
    this.lore(Arrays.asList(lines));
    return this;
  }

  public ItemBuilder lore(List<String> lore) {
    ItemMeta meta = this.itemStack.getItemMeta();
    meta.setLore(Replacer.replace(lore).stream().map(s -> s == null ? "" : s).collect(Collectors.toList()));
    itemStack.setItemMeta(meta);
    return this;
  }

  public ItemBuilder append(String... lines) {
    return append(Arrays.asList(lines));
  }

  public ItemBuilder append(List<String> lines) {
    ItemMeta meta = this.itemStack.getItemMeta();
    Optional<List<String>> optional = Optional.ofNullable(meta.getLore());

    List<String> lore = optional.orElse(new ArrayList<>());
    lore.addAll(lines);
    lore(lore);
    return this;
  }

  public ItemBuilder enchants(Map<Enchantment, Integer> enchants) {
    ItemMeta meta = itemStack.getItemMeta();
    for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
      meta.addEnchant(entry.getKey(), entry.getValue(), true);
    }
    itemStack.setItemMeta(meta);
    return this;
  }

  public ItemBuilder unsafeEnchants(Map<Enchantment, Integer> enchants) {
    for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
      itemStack.addUnsafeEnchantment(entry.getKey(), entry.getValue());
    }
    return this;
  }

  public ItemBuilder enchant(Enchantment enchantment, int level) {
    ItemMeta meta = itemStack.getItemMeta();
    meta.addEnchant(enchantment, level, false);
    itemStack.setItemMeta(meta);
    return this;
  }

  public ItemBuilder unsafeEnchant(Enchantment enchantment, int level) {
    itemStack.addUnsafeEnchantment(enchantment, level);
    return this;
  }

  public ItemBuilder removeEnchants() {
    ItemMeta meta = itemStack.getItemMeta();
    Map<Enchantment, Integer> enchantments = meta.getEnchants();
    enchantments.keySet().forEach(enchantments::remove);
    this.itemStack.setItemMeta(meta);
    return this;
  }

  public ItemBuilder flags(ItemFlag... flags) {
    ItemMeta meta = itemStack.getItemMeta();
    meta.addItemFlags(flags);
    this.itemStack.setItemMeta(meta);
    return this;
  }

  public ItemBuilder flag(ItemFlag flag) {
    this.flags(flag);
    return this;
  }

  /**
   * Makes the item unbreakable. Uses {@code ItemMeta#setUnbreakable} (1.11+) or, before that,
   * {@code ItemMeta#spigot().setUnbreakable} (Spigot 1.8 - 1.10). Both are looked up at runtime, so this works on
   * every version; on a server with neither it does nothing.
   */
  public ItemBuilder unbreakable(boolean unbreakable) {
    ItemMeta meta = itemStack.getItemMeta();
    setUnbreakable(meta, unbreakable);
    this.itemStack.setItemMeta(meta);
    return this;
  }

  private static void setUnbreakable(ItemMeta meta, boolean unbreakable) {
    try {
      ItemMeta.class.getMethod("setUnbreakable", boolean.class).invoke(meta, unbreakable);
      return;
    } catch (ReflectiveOperationException ignored) {
      // Before 1.11: try the Spigot meta below.
    }
    try {
      Object spigot = ItemMeta.class.getMethod("spigot").invoke(meta);
      // Looked up on the public API type: the server's implementation class may not be public.
      Class.forName("org.bukkit.inventory.meta.ItemMeta$Spigot")
          .getMethod("setUnbreakable", boolean.class)
          .invoke(spigot, unbreakable);
    } catch (ReflectiveOperationException ignored) {
      // Not supported on this server.
    }
  }

  /**
   * Adds every {@link ItemFlag} the running server knows ({@code hide:true} in item strings).
   *
   * <p>This used to name {@code ItemFlag.HIDE_POTION_EFFECTS}, which no longer exists on 26.x. Since this
   * module compiles against an old API, the build didn't catch it, and any item with {@code hide:true} threw
   * {@code NoSuchFieldError} at runtime. It also ignored {@code hide}, so {@code hide:false} hid everything.
   *
   * @param hide whether to hide; {@code false} leaves the item unchanged
   * @return this builder
   */
  public ItemBuilder hideAll(boolean hide) {
    if (!hide) {
      return this;
    }
    return flags(ItemFlag.values());
  }

  public Integer getCustomModelData() {
    String key = "getCustomModelData";
    ItemMeta meta = itemStack.getItemMeta();
    if (meta != null && methodCache.containsKey(key)) {
      Method method = methodCache.get(key);
      try {
        Object returnObj = method.invoke(meta);
        if (!(returnObj instanceof Integer)) {
          throw new Exception("Expected an integer return");
        }

        return (Integer) returnObj;
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Failed to get custom model data", e);
      }
    }
    return 0;
  }

  public ItemBuilder setCustomModelData(Integer data) {
    String key = "setCustomModelData";
    ItemMeta meta = itemStack.getItemMeta();
    if (meta != null && methodCache.containsKey(key)) {
      Method method = methodCache.get(key);
      try {
        method.invoke(meta, data);
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Failed to set custom model data", e);
      }
      this.itemStack.setItemMeta(meta);
    }
    return this;
  }

  public Boolean hasCustomModelData() {
    String key = "hasCustomModelData";
    if (itemStack.hasItemMeta() && methodCache.containsKey(key)) {
      ItemMeta meta = itemStack.getItemMeta();
      Method method = methodCache.get(key);
      try {
        Object returnObj = method.invoke(meta);
        if (!(returnObj instanceof Boolean)) {
          throw new Exception("Expected a boolean return");
        }

        return (Boolean) returnObj;
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Failed to check if custom model data exists", e);
      }
    }
    return false;
  }

  public ItemBuilder setGlowing(boolean glowing) {
    if (glowing) {
      unsafeEnchant(
          itemStack.getType() != Material.FISHING_ROD ? Enchantment.LURE : Enchantment.SILK_TOUCH, 10);
      flag(ItemFlag.HIDE_ENCHANTS);
    }
    return this;
  }

  public ItemStack asItemStack() {
    return this.itemStack;
  }

  public enum DataType {
    FLOAT, DOUBLE, STRING, BYTEARRAY, INTARRAY, BOOLEAN
  }

}