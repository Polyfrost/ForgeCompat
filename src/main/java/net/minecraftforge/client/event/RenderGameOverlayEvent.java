package net.minecraftforge.client.event;

import net.minecraft.client.render.Window;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.ArrayList;

@Cancelable
public class RenderGameOverlayEvent extends Event {
    public final float partialTicks;
    public final Window resolution;
    public final ElementType type;

    public RenderGameOverlayEvent(float partialTicks, Window resolution) {
        this(partialTicks, resolution, null);
    }

    public RenderGameOverlayEvent(float partialTicks, Window resolution, ElementType type) {
        this.partialTicks = partialTicks;
        this.resolution = resolution;
        this.type = type;
    }

    public enum ElementType {
        ALL, HELMET, PORTAL, CROSSHAIRS, BOSSHEALTH, ARMOR, HEALTH, FOOD, AIR, HOTBAR, EXPERIENCE, TEXT, HEALTHMOUNT, JUMPBAR, CHAT, PLAYER_LIST, DEBUG
    }

    @Cancelable
    public static class Pre extends RenderGameOverlayEvent {
        public Pre(float partialTicks, Window resolution, ElementType type) {
            super(partialTicks, resolution, type);
        }

        public Pre(RenderGameOverlayEvent parent, ElementType type) {
            super(parent.partialTicks, parent.resolution, type);
        }
    }

    public static class Post extends RenderGameOverlayEvent {
        public Post(float partialTicks, Window resolution, ElementType type) {
            super(partialTicks, resolution, type);
        }

        public Post(RenderGameOverlayEvent parent, ElementType type) {
            super(parent.partialTicks, parent.resolution, type);
        }

        @Override
        public boolean isCancelable() {
            return false;
        }
    }

    public static class Text extends Pre {
        public final ArrayList<String> left;
        public final ArrayList<String> right;

        @SuppressWarnings("NonApiType") // Forge API signature that Forge mods link against
        public Text(float partialTicks, Window resolution, ArrayList<String> left, ArrayList<String> right) {
            super(partialTicks, resolution, ElementType.TEXT);
            this.left = left;
            this.right = right;
        }

        @SuppressWarnings("NonApiType") // Forge API signature that Forge mods link against
        public Text(RenderGameOverlayEvent parent, ArrayList<String> left, ArrayList<String> right) {
            this(parent.partialTicks, parent.resolution, left, right);
        }
    }

    public static class Chat extends Pre {
        public int posX;
        public int posY;

        public Chat(float partialTicks, Window resolution, int posX, int posY) {
            super(partialTicks, resolution, ElementType.CHAT);
            this.posX = posX;
            this.posY = posY;
        }

        public Chat(RenderGameOverlayEvent parent, int posX, int posY) {
            this(parent.partialTicks, parent.resolution, posX, posY);
        }
    }
}
