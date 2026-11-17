package br.com.finalcraft.evernifecore.testing;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.player.state.HeldPlayerState;
import br.com.finalcraft.evernifecore.player.state.HoldOptions;
import br.com.finalcraft.evernifecore.player.state.IPlayerStateAccess;
import br.com.finalcraft.evernifecore.player.state.QuitPolicy;
import br.com.finalcraft.evernifecore.player.state.StateHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@link GroupWorld#quit} and {@link GroupWorld#login} carry the player, as the platform does, so a held slot behaves as on a server. */
class GroupWorldTest {

    private static final String OWN = "own: sword, 12 bread";
    private static final String KIT = "kit: bow, 64 arrows";

    @TempDir
    Path tempDir;

    private final StateHolder duel = StateHolder.of("fakeduel:battle");

    private ECoreTestWorld platform;
    private PlayerDataWorld data;
    private GroupWorld groups;
    private TestFPlayerSender player;
    private TestPlayerState.State state;

    @BeforeEach
    void setUp() {
        platform = Platforms.lenient().playerState().install();
        TestClock.acquire();
        Plugins.fakeCore(tempDir.resolve("core").toFile());
        data = PlayerDataWorld.with(Storages.memory()).boot(tempDir);
        groups = GroupWorld.open("FakeDuel", tempDir.resolve("duel"));
        player = groups.player("duelist");
        state = platform.platform().getTestPlayerState().of(player);
        state.inventory = OWN;
        groups.login(player);
    }

    @AfterEach
    void tearDown() {
        groups.close();
        data.close();
        Plugins.forget(Plugins.CORE);
        platform.close();
        TestClock.release();
    }

    private void hold(HoldOptions options) {
        IPlayerStateAccess access = EverNifeCore.getPlatform().getPlayerState();
        HeldPlayerState.of(player.getUniqueId()).hold(HeldPlayerState.INVENTORY, duel, KIT, p -> access.setInventory(p, KIT), options, player);
        access.setInventory(player, KIT);
    }

    @Test
    void aQuitGivesTheHeldInventoryBack() {
        hold(HoldOptions.persistent());

        groups.quit(player);

        assertEquals(OWN, state.inventory, "the default giveBack writes the own inventory while the player is still there");
    }

    @Test
    void keepForKeepsTheSlotAcrossAQuitAndALoginInsideTheWindow() {
        hold(HoldOptions.persistent().onQuit(QuitPolicy.keepFor(Duration.ofSeconds(10))));

        groups.quit(player);
        groups.advance(Duration.ofSeconds(5));
        groups.runDue();
        groups.login(player);

        assertEquals(KIT, state.inventory);
        assertEquals(Collections.singletonList(duel.getHolderId()),
                new ArrayList<>(HeldPlayerState.of(player.getUniqueId()).getHolders(HeldPlayerState.INVENTORY).keySet()));

        HeldPlayerState.of(player.getUniqueId()).release(HeldPlayerState.INVENTORY, duel, player);
        assertEquals(OWN, state.inventory, "the battle ends: the own comes back");
        //the held state's quit listener leaves the bus on the next quit, before the world closes
        groups.quit(player);
    }
}
