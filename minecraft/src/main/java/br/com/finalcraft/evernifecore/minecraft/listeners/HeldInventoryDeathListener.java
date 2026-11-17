package br.com.finalcraft.evernifecore.minecraft.listeners;

import br.com.finalcraft.evernifecore.listeners.base.ECListener;
import br.com.finalcraft.evernifecore.player.state.HeldPlayerState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PlayerDeathEvent;

/** A player whose {@link HeldPlayerState#INVENTORY} is held drops nothing on death: release gives the inventory back. */
public class HeldInventoryDeathListener implements ECListener {

    //LOWEST: a grave or death-chest plugin listening later already sees no drop to keep
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        if (HeldPlayerState.isHeld(event.getEntity().getUniqueId(), HeldPlayerState.INVENTORY)) {
            event.getDrops().clear();
        }
    }
}
