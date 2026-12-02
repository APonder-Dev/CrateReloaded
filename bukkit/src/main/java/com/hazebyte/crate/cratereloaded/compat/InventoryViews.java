package com.hazebyte.crate.cratereloaded.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;

/**
 * {@link InventoryView} is a class up to Minecraft 1.20.6 and an interface from 1.21. Code compiled against one
 * calls it the wrong way on the other ({@code IncompatibleClassChangeError}), so the universal jar calls it through
 * a method handle, which works with both.
 */
public final class InventoryViews {

    private static final MethodHandle GET_TOP_INVENTORY;

    static {
        try {
            GET_TOP_INVENTORY = MethodHandles.publicLookup()
                    .findVirtual(InventoryView.class, "getTopInventory", MethodType.methodType(Inventory.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private InventoryViews() {}

    /** {@code view.getTopInventory()}, or null when there is no view. */
    public static Inventory getTopInventory(InventoryView view) {
        if (view == null) {
            return null;
        }
        try {
            return (Inventory) GET_TOP_INVENTORY.invoke(view);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
