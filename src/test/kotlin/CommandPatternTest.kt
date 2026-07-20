package command

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SetTrackVelocitiesCommandTest {

    private class FakeActuator : RobotActuator {
        override var leftTrackVelocity: Double = 0.0
            private set
        override var rightTrackVelocity: Double = 0.0
            private set

        override fun setTrackVelocities(left: Double, right: Double) {
            leftTrackVelocity = left
            rightTrackVelocity = right
        }
    }

    @Test
    fun `execute sets track velocities`() {
        val actuator = FakeActuator()
        val command = SetTrackVelocitiesCommand(actuator, 120.0, 120.0)

        command.execute()

        assertEquals(120.0, actuator.leftTrackVelocity)
        assertEquals(120.0, actuator.rightTrackVelocity)
    }

    @Test
    fun `undo restores previous velocities`() {
        val actuator = FakeActuator()
        actuator.setTrackVelocities(30.0, -30.0)
        val command = SetTrackVelocitiesCommand(actuator, 100.0, 100.0)

        command.execute()
        command.undo()

        assertEquals(30.0, actuator.leftTrackVelocity)
        assertEquals(-30.0, actuator.rightTrackVelocity)
    }
}

class CommandInvokerTest {

    private class FakeActuator : RobotActuator {
        override var leftTrackVelocity: Double = 0.0
            private set
        override var rightTrackVelocity: Double = 0.0
            private set

        override fun setTrackVelocities(left: Double, right: Double) {
            leftTrackVelocity = left
            rightTrackVelocity = right
        }
    }

    @Test
    fun `run executes and enables undo`() {
        val actuator = FakeActuator()
        val invoker = CommandInvoker()

        invoker.run(SetTrackVelocitiesCommand(actuator, 50.0, 50.0))

        assertEquals(50.0, actuator.leftTrackVelocity)
        assertTrue(invoker.canUndo())
        assertFalse(invoker.canRedo())
    }

    @Test
    fun `undo reverses the last command and enables redo`() {
        val actuator = FakeActuator()
        val invoker = CommandInvoker()
        invoker.run(SetTrackVelocitiesCommand(actuator, 80.0, 80.0))

        invoker.undo()

        assertEquals(0.0, actuator.leftTrackVelocity)
        assertEquals(0.0, actuator.rightTrackVelocity)
        assertFalse(invoker.canUndo())
        assertTrue(invoker.canRedo())
    }

    @Test
    fun `redo re-applies the undone command`() {
        val actuator = FakeActuator()
        val invoker = CommandInvoker()
        invoker.run(SetTrackVelocitiesCommand(actuator, 90.0, -90.0))
        invoker.undo()

        invoker.redo()

        assertEquals(90.0, actuator.leftTrackVelocity)
        assertEquals(-90.0, actuator.rightTrackVelocity)
        assertTrue(invoker.canUndo())
        assertFalse(invoker.canRedo())
    }

    @Test
    fun `new run clears the redo stack`() {
        val actuator = FakeActuator()
        val invoker = CommandInvoker()
        invoker.run(SetTrackVelocitiesCommand(actuator, 10.0, 10.0))
        invoker.undo()
        assertTrue(invoker.canRedo())

        invoker.run(SetTrackVelocitiesCommand(actuator, 20.0, 20.0))

        assertFalse(invoker.canRedo())
        assertEquals(20.0, actuator.leftTrackVelocity)
    }

    @Test
    fun `undo and redo are no-ops on empty stacks`() {
        val invoker = CommandInvoker()
        invoker.undo()
        invoker.redo()
        assertFalse(invoker.canUndo())
        assertFalse(invoker.canRedo())
    }
}
