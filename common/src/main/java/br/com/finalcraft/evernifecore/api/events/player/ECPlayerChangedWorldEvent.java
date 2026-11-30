package br.com.finalcraft.evernifecore.api.events.player;

import br.com.finalcraft.evernifecore.api.common.player.FPlayer;
import br.com.finalcraft.evernifecore.api.events.base.ECEvent;
import br.com.finalcraft.evernifecore.api.events.base.IECEvent;
import br.com.finalcraft.evernifecore.playerdata.PlayerData;

/**
 * Fired once a logged-in player has arrived in another world, on both platforms: the player is already
 * in {@link #getToWorld()} when a handler runs. The first world of a session is a login, not a change,
 * and fires nothing.
 */
public class ECPlayerChangedWorldEvent extends ECEvent implements IECEvent {

    /** Bukkit-only: this event's own native handler list - see {@link ECEvent#getHandlerListOf(Class)}. */
    public static Object getHandlerList() {
        return ECEvent.getHandlerListOf(ECPlayerChangedWorldEvent.class);
    }

    private final PlayerData playerData;
    private final String fromWorld;
    private final String toWorld;

    public ECPlayerChangedWorldEvent(PlayerData playerData, String fromWorld, String toWorld) {
        this.playerData = playerData;
        this.fromWorld = fromWorld;
        this.toWorld = toWorld;
    }

    public PlayerData getPlayerData() {
        return playerData;
    }

    public FPlayer getPlayer() {
        return playerData.getPlayer();
    }

    /** The name of the world the player left. */
    public String getFromWorld() {
        return fromWorld;
    }

    /** The name of the world the player is in now. */
    public String getToWorld() {
        return toWorld;
    }

}
