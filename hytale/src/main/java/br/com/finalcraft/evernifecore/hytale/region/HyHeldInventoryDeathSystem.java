package br.com.finalcraft.evernifecore.hytale.region;

import br.com.finalcraft.evernifecore.player.state.HeldPlayerState;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.asset.type.gameplay.DeathConfig;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathSystems;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A player whose {@link HeldPlayerState#INVENTORY} is held loses no item on death: the server copies the world's
 * {@link DeathConfig} onto the {@link DeathComponent} ({@link DeathSystems.PlayerDropItemsConfig}) and drops by it
 * ({@link DeathSystems.DropPlayerDeathItems}); this runs between the two and turns the loss off.
 */
public final class HyHeldInventoryDeathSystem extends DeathSystems.OnDeathSystem {

    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        Set<Dependency<EntityStore>> order = new HashSet<>();
        order.add(new SystemDependency<>(Order.AFTER, DeathSystems.PlayerDropItemsConfig.class));
        order.add(new SystemDependency<>(Order.BEFORE, DeathSystems.DropPlayerDeathItems.class));
        return order;
    }

    @Override
    public void onComponentAdded(Ref<EntityStore> ref, DeathComponent death, Store<EntityStore> store, CommandBuffer<EntityStore> buffer) {
        PlayerRef player = store.getComponent(ref, PlayerRef.getComponentType());
        if (player != null) {
            keepHeldInventory(player.getUuid(), death);
        }
    }

    /** Turns off the item loss of {@code death} when {@code player}'s inventory is held; the durability loss stays, release undoes it. */
    static void keepHeldInventory(UUID player, DeathComponent death) {
        if (HeldPlayerState.isHeld(player, HeldPlayerState.INVENTORY)) {
            death.setItemsLossMode(DeathConfig.ItemsLossMode.NONE);
        }
    }
}
