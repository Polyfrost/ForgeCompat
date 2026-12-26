package cc.polyfrost.oneconfig.events;

import cc.polyfrost.oneconfig.events.event.CancellableEvent;
import cc.polyfrost.oneconfig.events.event.ChatReceiveEvent;
import cc.polyfrost.oneconfig.events.event.ChatSendEvent;
import cc.polyfrost.oneconfig.events.event.LocrawEvent;
import cc.polyfrost.oneconfig.events.event.ReceivePacketEvent;
import cc.polyfrost.oneconfig.events.event.ScreenOpenEvent;
import cc.polyfrost.oneconfig.events.event.SendPacketEvent;
import cc.polyfrost.oneconfig.events.event.Stage;
import cc.polyfrost.oneconfig.events.event.TickEvent;
import cc.polyfrost.oneconfig.events.event.WorldLoadEvent;
import cc.polyfrost.oneconfig.libs.eventbus.Subscribe;
import cc.polyfrost.oneconfig.utils.hypixel.HypixelUtils;
import cc.polyfrost.oneconfig.utils.hypixel.LocrawInfo;
import cc.polyfrost.oneconfig.utils.hypixel.LocrawUtil;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.packet.s2c.play.CustomPayloadS2CPacket;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import org.apache.logging.log4j.LogManager;
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent;
import org.polyfrost.oneconfig.api.event.v1.events.Event;
import org.polyfrost.oneconfig.api.event.v1.events.PacketEvent;

import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

public final class EventManager {
    public static final EventManager INSTANCE = new EventManager();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Set<Class<?>> forwarded = ConcurrentHashMap.newKeySet();
    private boolean hooked;
    private String lastLocation = "";
    private int ticks;

    private EventManager() {
    }

    @SuppressWarnings("ReferenceEquality") // listeners belong to one object instance
    public void register(Object target) {
        if (listeners.stream().anyMatch(listener -> listener.target == target)) return;
        if (!hooked) {
            hooked = true;
            MinecraftForge.EVENT_BUS.register(new Hook());
        }
        for (Method method : target.getClass().getDeclaredMethods()) {
            Subscribe subscribe = method.getAnnotation(Subscribe.class);
            if (subscribe != null && method.getParameterCount() == 1) {
                method.setAccessible(true);
                Class<?> type = method.getParameterTypes()[0];
                listeners.add(new Listener(target, method, type, subscribe.priority()));
                if (forwarded.add(type)) forward(type);
            }
        }
        listeners.sort(Comparator.comparingInt(Listener::priority).reversed());
    }

    // only once a mod listens, because packets are frequent
    private void forward(Class<?> type) {
        if (type == ReceivePacketEvent.class) org.polyfrost.oneconfig.api.event.v1.EventManager.register(PacketEvent.Receive.class, (Consumer<PacketEvent.Receive>) this::receivePacket);
        else if (type == SendPacketEvent.class) forward(PacketEvent.Send.class, event -> new SendPacketEvent(event.getPacket()));
        else if (type == ChatSendEvent.class) forward(ChatEvent.Send.class, event -> new ChatSendEvent(event.message));
    }

    private <E extends Event.Cancellable> void forward(Class<E> type, Function<E, CancellableEvent> legacy) {
        org.polyfrost.oneconfig.api.event.v1.EventManager.register(type, (Consumer<E>) event -> event.cancelled |= cancelled(legacy.apply(event)));
    }

    // the game and Fabric mods read the same payload buffer after the Forge mods
    private void receivePacket(PacketEvent.Receive event) {
        ByteBuf payload = event.getPacket() instanceof CustomPayloadS2CPacket packet ? packet.getData() : null;
        int position = payload == null ? 0 : payload.readerIndex();
        event.cancelled |= cancelled(new ReceivePacketEvent(event.getPacket()));
        if (payload != null) payload.readerIndex(position);
    }

    private boolean cancelled(CancellableEvent event) {
        post(event);
        return event.isCancelled;
    }

    @SuppressWarnings("ReferenceEquality") // listeners belong to one object instance
    public void unregister(Object target) {
        listeners.removeIf(listener -> listener.target == target);
    }

    public void post(Object event) {
        for (Listener listener : listeners) {
            if (listener.type != event.getClass()) continue;
            try {
                listener.method.invoke(listener.target, event);
            } catch (ReflectiveOperationException e) {
                LogManager.getLogger("ForgeCompat").error("OneConfig event handler {} failed", listener.method, e);
            }
        }
    }

    private record Listener(Object target, Method method, Class<?> type, int priority) {
    }

    public final class Hook {
        @SubscribeEvent
        public void onTick(ClientTickEvent event) {
            Stage stage = event.phase == Phase.START ? Stage.START : Stage.END;
            post(new TickEvent(stage));
            if (stage != Stage.END || ++ticks % 20 != 0 || !HypixelUtils.INSTANCE.isHypixel()) return;
            LocrawInfo info = LocrawUtil.INSTANCE.getLocrawInfo();
            String key = info.getServerId() + "|" + info.getGameMode() + "|" + info.getMapName();
            if (Objects.equals(key, lastLocation)) return;
            lastLocation = key;
            post(new LocrawEvent(info));
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onChat(ClientChatReceivedEvent event) {
            if (event.type != 0) return;
            ChatReceiveEvent legacy = new ChatReceiveEvent(event.message);
            if (cancelled(legacy)) event.setCanceled(true);
            event.message = legacy.message;
        }

        @SubscribeEvent
        public void onScreen(GuiOpenEvent event) {
            if (cancelled(new ScreenOpenEvent(event.gui))) event.setCanceled(true);
        }

        @SubscribeEvent
        public void onWorldLoad(WorldEvent.Load event) {
            post(new WorldLoadEvent());
        }
    }
}
