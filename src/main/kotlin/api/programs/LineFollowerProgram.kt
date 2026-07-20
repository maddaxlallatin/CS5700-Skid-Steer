package api.programs

import api.RobotApi
import api.RobotProgram
import observer.Observer

/**
 * Follows the winding floor line using the left / center / right line sensors.
 * Track polarity matches the manual controls: left spin = (+v, −v), right = (−v, +v).
 *
 * When the line disappears, creep forward briefly first (covers the goal past the painted
 * tip) before beginning an arc search.
 */
class LineFollowerProgram : RobotProgram {

    override val name: String = "Line Follower"

    private var leftOn = false
    private var centerOn = false
    private var rightOn = false
    private var lastDir = -1
    private var lostTicks = 0

    private var leftObs: Observer<Boolean>? = null
    private var centerObs: Observer<Boolean>? = null
    private var rightObs: Observer<Boolean>? = null

    override fun startProgram(robot: RobotApi) {
        leftObs = Observer { value ->
            leftOn = value
            if (value) lastDir = -1
        }
        centerObs = Observer { value -> centerOn = value }
        rightObs = Observer { value ->
            rightOn = value
            if (value) lastDir = 1
            react(robot)
        }
        robot.sensors.lineLeft.subscribe(leftObs!!)
        robot.sensors.lineCenter.subscribe(centerObs!!)
        robot.sensors.lineRight.subscribe(rightObs!!)
    }

    override fun stopProgram(robot: RobotApi) {
        leftObs?.let { robot.sensors.lineLeft.unsubscribe(it) }
        centerObs?.let { robot.sensors.lineCenter.unsubscribe(it) }
        rightObs?.let { robot.sensors.lineRight.unsubscribe(it) }
        leftObs = null
        centerObs = null
        rightObs = null
        robot.stopRobot()
    }

    private fun react(robot: RobotApi) {
        val speed = 105.0
        val anyOn = leftOn || centerOn || rightOn
        if (anyOn) lostTicks = 0 else lostTicks++

        if (!anyOn) {
            when {
                // End of the painted line: keep coasting straight into the goal zone.
                lostTicks < 50 -> robot.driveIfChanged(speed * 0.7, speed * 0.7)
                // Then arc-search; flip direction if it takes too long.
                else -> {
                    val crawl = 35.0
                    val hard = 90.0
                    if (lastDir <= 0) robot.driveIfChanged(crawl + hard * 0.55, crawl - hard * 0.85)
                    else robot.driveIfChanged(crawl - hard * 0.85, crawl + hard * 0.55)
                    if (lostTicks > 90) {
                        lastDir = -lastDir
                        lostTicks = 50
                    }
                }
            }
            return
        }

        val l = if (leftOn) 1.0 else 0.0
        val c = if (centerOn) 1.0 else 0.0
        val r = if (rightOn) 1.0 else 0.0

        if (leftOn && !centerOn && !rightOn) {
            robot.driveIfChanged(speed * 0.25, -speed * 0.85)
            return
        }
        if (rightOn && !centerOn && !leftOn) {
            robot.driveIfChanged(-speed * 0.85, speed * 0.25)
            return
        }

        val leftVel = speed * (0.45 + 0.55 * c + 0.60 * l - 0.40 * r)
        val rightVel = speed * (0.45 + 0.55 * c + 0.60 * r - 0.40 * l)
        robot.driveIfChanged(
            leftVel.coerceIn(-speed, speed),
            rightVel.coerceIn(-speed, speed),
        )
    }
}
