package org.polyfrost.oneconfig.api.event.v1.events;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Experimental
public class AttackEntityEvent extends Event.Cancellable {
    private final Object player;
    private final Object target;

    public AttackEntityEvent(Object player, Object target) {
        this.player = player;
        this.target = target;
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public <T> T getPlayer() {
        return (T) player;
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public <T> T getTarget() {
        return (T) target;
    }
}
