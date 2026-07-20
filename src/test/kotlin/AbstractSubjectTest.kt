package observer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AbstractSubjectTest {

    private class TestSubject : AbstractSubject<Int>()

    @Test
    fun `subscribe delivers updates to the observer`() {
        val subject = TestSubject()
        val received = mutableListOf<Int>()
        val observer = Observer<Int> { received.add(it) }

        subject.subscribe(observer)
        subject.notifyObservers(42)

        assertEquals(listOf(42), received)
    }

    @Test
    fun `subscribe does not add the same observer twice`() {
        val subject = TestSubject()
        var count = 0
        val observer = Observer<Int> { count++ }

        subject.subscribe(observer)
        subject.subscribe(observer)
        subject.notifyObservers(1)

        assertEquals(1, count)
    }

    @Test
    fun `unsubscribe stops delivery`() {
        val subject = TestSubject()
        var called = false
        val observer = Observer<Int> { called = true }

        subject.subscribe(observer)
        subject.unsubscribe(observer)
        subject.notifyObservers(1)

        assertFalse(called)
    }

    @Test
    fun `notifyObservers delivers to every subscriber`() {
        val subject = TestSubject()
        val a = mutableListOf<Int>()
        val b = mutableListOf<Int>()
        subject.subscribe(Observer { a.add(it) })
        subject.subscribe(Observer { b.add(it) })

        subject.notifyObservers(7)

        assertEquals(listOf(7), a)
        assertEquals(listOf(7), b)
    }

    @Test
    fun `observer may unsubscribe during notification`() {
        val subject = TestSubject()
        lateinit var self: Observer<Int>
        var calls = 0
        self = Observer {
            calls++
            subject.unsubscribe(self)
        }
        subject.subscribe(self)
        subject.notifyObservers(1)
        subject.notifyObservers(2)

        assertEquals(1, calls)
        assertTrue(true) // still reaches here without ConcurrentModificationException
    }
}
