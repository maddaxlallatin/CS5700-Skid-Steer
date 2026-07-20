package api.programs

import api.RobotApi
import api.RobotProgram
import javafx.scene.paint.Color
import observer.Observer
import kotlin.math.abs

/**
 * Finds and touches the red ball.
 *
 * Uses a right-hand wall-following explorer when the ball is not visible, and
 * charges straight at the ball when vision reports red. Sonar distances (not
 * vision wall/obstacle colors) drive the follow/avoid decisions.
 */
class BallFinderProgram : RobotProgram {

    override val name: String = "Ball Finder"

    private var seeingBall = false
    private var sonarDistance = Double.POSITIVE_INFINITY
    private var colliding = false
    private var bumpTicks = 0

    private var visionObs: Observer<Color>? = null
    private var sonarObs: Observer<Double>? = null
    private var collisionObs: Observer<Boolean>? = null

    override fun startProgram(robot: RobotApi) {
        bumpTicks = 0
        visionObs = Observer { color -> seeingBall = isNearly(color, BALL_COLOR) }
        sonarObs = Observer { distance -> sonarDistance = distance }
        collisionObs = Observer { value ->
            colliding = value
            react(robot)
        }
        robot.sensors.vision.subscribe(visionObs!!)
        robot.sensors.sonar.subscribe(sonarObs!!)
        robot.sensors.collision.subscribe(collisionObs!!)
    }

    override fun stopProgram(robot: RobotApi) {
        visionObs?.let { robot.sensors.vision.unsubscribe(it) }
        sonarObs?.let { robot.sensors.sonar.unsubscribe(it) }
        collisionObs?.let { robot.sensors.collision.unsubscribe(it) }
        visionObs = null
        sonarObs = null
        collisionObs = null
        robot.stopRobot()
    }

    private fun react(robot: RobotApi) {
        val speed = 130.0
        val turn = 100.0

        if (seeingBall) {
            bumpTicks = 0
            robot.driveIfChanged(speed, speed)
            return
        }

        if (colliding) {
            bumpTicks = 50
        }

        if (bumpTicks > 0) {
            bumpTicks--
            // Back-left then swing: two-phase bump recovery.
            if (bumpTicks > 25) {
                robot.driveIfChanged(-speed, -speed * 0.3)
            } else {
                robot.driveIfChanged(turn, -turn) // spin left away from the hit
            }
            return
        }

        when {
            // Too close ahead — pivot left (right-hand rule: turn away, leave wall on right).
            sonarDistance < 70.0 -> robot.driveIfChanged(turn * 0.9, -turn * 0.9)

            // Comfortably near a surface — hug it on the right with a forward-right bias.
            sonarDistance < 160.0 -> robot.driveIfChanged(speed, speed * 0.55)

            // Wide open — drive; slight left lean so we eventually find a wall to follow.
            else -> robot.driveIfChanged(speed * 0.85, speed)
        }
    }

    private fun isNearly(a: Color, b: Color, eps: Double = 0.08): Boolean =
        abs(a.red - b.red) < eps &&
            abs(a.green - b.green) < eps &&
            abs(a.blue - b.blue) < eps

    companion object {
        private val BALL_COLOR: Color = Color.web("#e5342b")
    }
}
