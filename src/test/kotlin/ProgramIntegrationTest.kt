package api.programs

import api.DefaultRobotApi
import api.RobotProgram
import command.CommandInvoker
import environment.Environment
import environment.LineMazeEnvironment
import environment.ObstacleCourseEnvironment
import environment.TemperatureGradientEnvironment
import sim.Simulation
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Headless smoke tests: each program should reach its environment's success criterion
 * within a generous time budget when run through the real simulation loop.
 */
class ProgramIntegrationTest {

    @Test
    fun `line follower reaches the end of the line maze`() {
        assertProgramSucceeds(LineMazeEnvironment(), LineFollowerProgram(), steps = 25_000) { status ->
            status.contains("Reached")
        }
    }

    @Test
    fun `heat seeker reaches the hot spot`() {
        assertProgramSucceeds(TemperatureGradientEnvironment(), HeatSeekerProgram(), steps = 30_000) { status ->
            status.contains("hot spot")
        }
    }

    @Test
    fun `ball finder touches the red ball`() {
        assertProgramSucceeds(ObstacleCourseEnvironment(), BallFinderProgram(), steps = 80_000) { status ->
            status.contains("Ball reached")
        }
    }

    private fun assertProgramSucceeds(
        env: Environment,
        program: RobotProgram,
        steps: Int,
        succeeded: (String) -> Boolean,
    ) {
        val sim = Simulation(env)
        val api = DefaultRobotApi(
            invoker = CommandInvoker(),
            actuatorProvider = { sim.robot },
            sensorsProvider = { sim.robot },
        )
        program.startProgram(api)

        var won = false
        var lastStatus = ""
        var i = 0
        while (i < steps && !won) {
            sim.step(1.0 / 60.0)
            lastStatus = env.objectiveStatus(sim.robot.pose.position, sim.robot.radius)
            if (succeeded(lastStatus)) won = true
            i++
        }
        program.stopProgram(api)

        assertTrue(won, "never succeeded; last status=$lastStatus pose=${sim.robot.pose}")
    }
}
