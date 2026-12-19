package net.minecraftforge.event.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.common.eventhandler.Cancelable;

@Cancelable
public class EntityJoinWorldEvent extends EntityEvent {
    public final Level world;

    public EntityJoinWorldEvent(Entity entity, Level world) {
        super(entity);
        this.world = world;
    }
}
