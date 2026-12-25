package cc.polyfrost.oneconfig.events

import cc.polyfrost.oneconfig.libs.eventbus.Subscribe
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EventManagerTest {
    private val calls = ArrayList<String>()

    @Test
    fun privateHandlersRunOnceByPriorityUntilUnregistered() {
        val handler = object {
            @Subscribe
            private fun normal(event: Message) {
                calls.add("normal " + event.text)
            }

            @Subscribe(priority = 1)
            private fun early(event: Message) {
                calls.add("early " + event.text)
            }
        }
        EventManager.INSTANCE.register(handler)
        EventManager.INSTANCE.register(handler)
        EventManager.INSTANCE.post(Message("hi"))
        EventManager.INSTANCE.unregister(handler)
        EventManager.INSTANCE.post(Message("bye"))
        assertEquals(listOf("early hi", "normal hi"), calls)
    }

    private class Message(val text: String)
}
