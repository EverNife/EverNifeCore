package br.com.finalcraft.evernifecore.hytale.region;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.player.state.HeldPlayerState;
import br.com.finalcraft.evernifecore.player.state.HoldOptions;
import br.com.finalcraft.evernifecore.player.state.StateHolder;
import br.com.finalcraft.evernifecore.testing.ECoreTestWorld;
import br.com.finalcraft.evernifecore.testing.Platforms;
import br.com.finalcraft.evernifecore.testing.Plugins;
import br.com.finalcraft.evernifecore.testing.TestFPlayerSender;
import com.hypixel.hytale.server.core.asset.type.gameplay.DeathConfig.ItemsLossMode;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** A death while the inventory is held drops nothing, or the release would hand the same items back a second time. */
class HyHeldInventoryDeathSystemTest {

    @TempDir
    Path tempDir;

    private ECoreTestWorld platform;
    private final TestFPlayerSender player = new TestFPlayerSender("duelist");
    private final StateHolder duel = StateHolder.of("theduel:battle");

    @BeforeEach
    void setUp() {
        platform = Platforms.lenient().playerState().install();
        Plugins.fakeCore(tempDir.resolve("core").toFile());
        platform.platform().getTestPlayerState().of(player).inventory = "own: sword";
    }

    @AfterEach
    void tearDown() {
        HeldPlayerState.forget(player.getUniqueId(), null);
        Plugins.forget(Plugins.CORE);
        platform.close();
    }

    /** The death as {@code DeathSystems.PlayerDropItemsConfig} leaves it on a world that drops everything. */
    private static DeathComponent dropAll() {
        DeathComponent death = new DeathComponent() {
        };
        death.setItemsLossMode(ItemsLossMode.ALL);
        return death;
    }

    @Test
    void aHeldInventoryLosesNoItemOnDeath() {
        HeldPlayerState.of(player.getUniqueId()).hold(HeldPlayerState.INVENTORY, duel, "kit: bow",
                p -> EverNifeCore.getPlatform().getPlayerState().setInventory(p, "kit: bow"), HoldOptions.memory(), player);
        DeathComponent death = dropAll();

        HyHeldInventoryDeathSystem.keepHeldInventory(player.getUniqueId(), death);

        assertEquals(ItemsLossMode.NONE, death.getItemsLossMode());
    }

    @Test
    void aFreeInventoryDropsAsTheWorldSays() {
        DeathComponent death = dropAll();

        HyHeldInventoryDeathSystem.keepHeldInventory(player.getUniqueId(), death);

        assertEquals(ItemsLossMode.ALL, death.getItemsLossMode());
        assertFalse(HeldPlayerState.isHeld(player.getUniqueId(), HeldPlayerState.INVENTORY), "asking left no state behind");
    }
}
