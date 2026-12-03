package com.hazebyte.crate.cratereloaded.crate;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.CrateType;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.model.CrateV2;
import com.hazebyte.crate.cratereloaded.model.mapper.CrateMapper;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #444: {@code open-permission} on a crate. */
class OpenPermissionTest extends BukkitTest {

    private static final String PERMISSION = "crates.open.foodkey";

    private CrateImpl crate;
    private PlayerMock player;

    @BeforeEach
    void setUpCrate() {
        crate = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKey");
        crate.setOpenPermission(PERMISSION);
        player = server.addPlayer();
    }

    @AfterEach
    void resetCrate() {
        crate.setOpenPermission(null);
    }

    private boolean toldNoPermission() {
        boolean found = false;
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            found |= message.contains("core.no_open_permission");
        }
        return found;
    }

    @Test
    void withoutThePermission_theCrateDoesNotOpen() {
        plugin.getCrateRegistrar().open(crate, player, player.getLocation());
        Assertions.assertTrue(toldNoPermission());

        plugin.getCrateRegistrar().openConfirmationPage(crate, player, player.getLocation());
        Assertions.assertTrue(toldNoPermission());
    }

    @Test
    void withThePermission_orForcedByAnAdmin_itIsNotRefused() {
        player.addAttachment(plugin, PERMISSION, true);
        plugin.getCrateRegistrar().open(crate, player, player.getLocation());
        Assertions.assertFalse(toldNoPermission());

        PlayerMock other = server.addPlayer();
        Map<String, Object> settings = new HashMap<>();
        settings.put("force", true);
        settings.put("shouldRemoveItem", false);
        plugin.getCrateRegistrar().open(crate, other, other.getLocation(), settings);
        String message = other.nextMessage();
        Assertions.assertTrue(message == null || !message.contains("core.no_open_permission"), message);
    }

    @Test
    void noPermissionSet_anyoneMayOpen() {
        crate.setOpenPermission("  ");
        Assertions.assertNull(crate.getOpenPermission());
        plugin.getCrateRegistrar().open(crate, player, player.getLocation());
        Assertions.assertFalse(toldNoPermission());
    }

    @Test
    void mapper_keepsThePermission() {
        CrateV2 v2 = CrateV2.builder()
                .crateName("Perm")
                .type(CrateType.KEY)
                .openPermission(PERMISSION)
                .build();
        CrateMapper mapper = Mappers.getMapper(CrateMapper.class);
        Assertions.assertEquals(PERMISSION, mapper.toImplementation(v2).getOpenPermission());
        Assertions.assertEquals(
                PERMISSION,
                mapper.fromImplementation(mapper.toImplementation(v2)).getOpenPermission());
    }
}
