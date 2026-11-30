package br.com.finalcraft.evernifecore.hytale.listeners;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.api.common.player.FPlayer;
import br.com.finalcraft.evernifecore.api.events.player.ECPlayerChangedWorldEvent;
import br.com.finalcraft.evernifecore.api.events.player.ECPlayerFullyLoggedInEvent;
import br.com.finalcraft.evernifecore.api.events.player.ECPlayerQuitEvent;
import br.com.finalcraft.evernifecore.eventbus.ECEventBus;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.playerdata.PlayerData;
import br.com.finalcraft.evernifecore.hytale.loader.EverNifeCoreHytalePlugin;
import br.com.finalcraft.evernifecore.hytale.region.HyPlayerStateAccess;
import br.com.finalcraft.evernifecore.hytale.util.FCHytaleUtil;
import br.com.finalcraft.evernifecore.listeners.base.ECListener;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerSetupConnectEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerLoginListener implements ECListener {

    /** The world each online player was last ready in; Hytale has no world-change event of its own. */
    private static final Map<UUID, String> LAST_WORLD = new ConcurrentHashMap<>();

    @Override
    public void onRegister() {
        EverNifeCoreHytalePlugin.instance.getEventRegistry().registerGlobal(PlayerSetupConnectEvent.class, (event) -> {
            //Setup-connect runs synchronously on the connect thread - join() on the async login
            //pipeline, bounded by a timeout so a hung backend cannot hang the thread forever.
            try {
                PlayerController.handleLoginWithTimeout(event.getUuid(), event.getUsername()).join();
            } catch (Throwable loginFailure) {
                //Fail closed: deny the connect instead of letting a data-less session in, where a
                //fresh profile could overwrite the player's real data on the next save.
                //PlayerSetupConnectEvent is ICancellable, so this stops the login (the Hytale
                //counterpart of the Bukkit KICK_OTHER deny).
                EverNifeCore.getLog().severe(
                        "Failed to load PlayerData for " + event.getUsername() + " (storage down?): "
                                + loginFailure.getMessage());
                event.setReason(Message.raw("Could not load your player data (storage unavailable)."
                        + " Please try again shortly."));
                event.setCancelled(true);
            }
        });

        EverNifeCoreHytalePlugin.instance.getEventRegistry().registerGlobal(PlayerConnectEvent.class, (event) -> {
            var playerRef = event.getHolder().getComponent(PlayerRef.getComponentType());

            FPlayer fPlayer = FCHytaleUtil.adapt(playerRef);
            PlayerData playerData = PlayerController.getLoaded(fPlayer);

            if (playerData != null && PlayerController.hasLoginSectionsLoaded(fPlayer.getUniqueId())){
                //[Holding onto a Player.class instance] is bad practice, but on hytale, what isn't :D
                playerData.setPlayer(fPlayer);
                //connected AND the data is attached - that is what "fully logged in" means here
                ECEventBus.global().post(new ECPlayerFullyLoggedInEvent(playerData, false));
            } else {
                //Setup-connect fails closed now, so a connected player normally has data. Reaching
                //here without it is the odd case - a session that skipped setup-connect (an injected/
                //fake player) or a race - so retry the load defensively rather than leave it data-less.
                //A PlayerData cached by a lookup is no login: what the login sections keep, such as a
                //held inventory to give back, would be missed.
                EverNifeCore.getLog().warning("Player " + fPlayer.getName() + " connected WITHOUT"
                        + " his login's PlayerData - retrying the load now.");
                PlayerController.handleLogin(fPlayer.getUniqueId(), fPlayer.getName())
                        .whenComplete((loaded, retryError) -> {
                            if (loaded != null && fPlayer.isOnline()){
                                loaded.setPlayer(fPlayer);
                                ECEventBus.global().post(new ECPlayerFullyLoggedInEvent(loaded, false));
                            } else if (retryError != null){
                                EverNifeCore.getLog().severe("Retry-load of PlayerData for "
                                        + fPlayer.getName() + " failed too: " + retryError.getMessage());
                            }
                        });
            }
        });

        //A player is ready once per world they enter, the first one included
        EverNifeCoreHytalePlugin.instance.getEventRegistry().registerGlobal(PlayerReadyEvent.class, (event) ->
                worldReady(event.getPlayer().getPlayerRef().getUuid(),
                        event.getPlayerRef().getStore().getExternalData().getWorld().getName()));

        EverNifeCoreHytalePlugin.instance.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, (event) -> {
            var playerRef = event.getPlayerRef();
            LAST_WORLD.remove(playerRef.getUuid());

            HyPlayerStateAccess.runBeforeRemoval(playerRef, () -> {
                PlayerData playerData = PlayerController.getLoaded(FCHytaleUtil.adapt(playerRef));

                if (playerData != null){
                    //announced while the data is still attached, so a handler can read it and dirty it
                    ECEventBus.global().post(new ECPlayerQuitEvent(playerData));

                    //Detach + durably flush this player off the quit thread (bounded async; retried on
                    //a storage outage, never dropped). Working-set sections evict after a short grace.
                    PlayerController.handlePlayerQuit(playerData.getUniqueId());
                }
            });
        });
    }

    /** Fires {@link ECPlayerChangedWorldEvent} when {@code worldName} differs from the player's last world. */
    static void worldReady(UUID uuid, String worldName) {
        String previous = LAST_WORLD.put(uuid, worldName);
        if (previous == null || previous.equals(worldName)){
            return; //the session's first world is the login; a ready in the same world is a respawn
        }
        PlayerData playerData = PlayerController.getLoaded(uuid);
        if (playerData != null && playerData.getPlayer() != null){
            ECEventBus.global().post(new ECPlayerChangedWorldEvent(playerData, previous, worldName));
        }
    }

}
