package br.com.finalcraft.evernifecore.minecraft.listeners;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.player.state.HeldPlayerState;
import br.com.finalcraft.evernifecore.player.state.HoldOptions;
import br.com.finalcraft.evernifecore.player.state.StateHolder;
import br.com.finalcraft.evernifecore.testing.ECoreTestWorld;
import br.com.finalcraft.evernifecore.testing.Platforms;
import br.com.finalcraft.evernifecore.testing.Plugins;
import br.com.finalcraft.evernifecore.testing.TestFPlayerSender;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A death while the inventory is held drops nothing, or the release would hand the same items back a second time. */
class HeldInventoryDeathListenerTest {

    @TempDir
    Path tempDir;

    private ECoreTestWorld platform;
    private final TestFPlayerSender player = new TestFPlayerSender("duelist");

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

    private PlayerDeathEvent death() {
        Player bukkit = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> "getUniqueId".equals(method.getName()) ? player.getUniqueId() : null);
        return new PlayerDeathEvent(bukkit, null, new ArrayList<>(Collections.singletonList(new ItemStack(Material.DIAMOND))), 0, null);
    }

    @Test
    void aHeldInventoryDropsNothing() {
        HeldPlayerState.of(player.getUniqueId()).hold(HeldPlayerState.INVENTORY, StateHolder.of("theduel:battle"), "kit: bow",
                p -> EverNifeCore.getPlatform().getPlayerState().setInventory(p, "kit: bow"), HoldOptions.memory(), player);
        PlayerDeathEvent event = death();

        new HeldInventoryDeathListener().onDeath(event);

        assertTrue(event.getDrops().isEmpty());
    }

    @Test
    void aFreeInventoryKeepsItsDrops() {
        PlayerDeathEvent event = death();

        new HeldInventoryDeathListener().onDeath(event);

        assertEquals(1, event.getDrops().size());
    }
}
