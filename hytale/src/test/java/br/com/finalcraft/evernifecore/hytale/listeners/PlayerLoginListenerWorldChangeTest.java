package br.com.finalcraft.evernifecore.hytale.listeners;

import br.com.finalcraft.evernifecore.api.events.player.ECPlayerChangedWorldEvent;
import br.com.finalcraft.evernifecore.eventbus.ECEventBus;
import br.com.finalcraft.evernifecore.eventbus.ECEventSubscription;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.playerdata.PlayerData;
import br.com.finalcraft.evernifecore.testing.ECoreTestWorld;
import br.com.finalcraft.evernifecore.testing.PlayerDataWorld;
import br.com.finalcraft.evernifecore.testing.Platforms;
import br.com.finalcraft.evernifecore.testing.Senders;
import br.com.finalcraft.evernifecore.testing.Storages;
import br.com.finalcraft.evernifecore.testing.TempDirNobodyCleans;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hytale readies a player once per world entered; only a ready in a different world is a change. */
class PlayerLoginListenerWorldChangeTest {

    @TempDirNobodyCleans
    Path tempDir;

    private ECoreTestWorld server;
    private ECEventSubscription<ECPlayerChangedWorldEvent> subscription;
    private final List<ECPlayerChangedWorldEvent> heard = new ArrayList<>();

    @BeforeEach
    void boot() {
        server = Platforms.lenient().install();
        PlayerController.initialize(Storages.memory().writeTo(tempDir));
        subscription = ECEventBus.global().subscribe(ECPlayerChangedWorldEvent.class, heard::add);
    }

    @AfterEach
    void teardown() {
        subscription.unsubscribe();
        PlayerDataWorld.tearDown();
        server.close();
    }

    @Test
    void aReadyInAnotherWorldIsAChange() {
        PlayerData playerData = loggedInPlayer("Traveler");

        PlayerLoginListener.worldReady(playerData.getUniqueId(), "default");
        assertTrue(heard.isEmpty(), "the first world of the session is the login");

        PlayerLoginListener.worldReady(playerData.getUniqueId(), "default");
        assertTrue(heard.isEmpty(), "a ready in the same world (a respawn) is no change");

        PlayerLoginListener.worldReady(playerData.getUniqueId(), "dungeon");
        assertEquals(1, heard.size());
        assertEquals(playerData, heard.get(0).getPlayerData());
        assertEquals("default", heard.get(0).getFromWorld());
        assertEquals("dungeon", heard.get(0).getToWorld());
    }

    @Test
    void aPlayerWithoutDataAnnouncesNothing() {
        UUID stranger = UUID.randomUUID();
        PlayerLoginListener.worldReady(stranger, "default");
        PlayerLoginListener.worldReady(stranger, "dungeon");

        assertTrue(heard.isEmpty(), "there is no PlayerData to hand a handler");
    }

    private static PlayerData loggedInPlayer(String name) {
        PlayerData playerData = PlayerController.handleLogin(UUID.randomUUID(), name).join();
        playerData.setPlayer(Senders.player(name, playerData.getUniqueId()));
        return playerData;
    }
}
