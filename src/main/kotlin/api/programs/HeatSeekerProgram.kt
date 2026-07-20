package api.programs

import api.RobotApi
import api.RobotProgram
import observer.Observer

/**
 * Climbs the temperature gradient toward the hot spot by comparing successive readings
 * and periodically sampling neighboring headings.
 */
class HeatSeekerProgram : RobotProgram {

    override val name: String = "Heat Seeker"

    private var lastTemp: Double? = null
    private var pendingTemp: Double? = null
    private var colliding = false
    private var coolStreak = 0
    private var samplePhase = 0
    private var turnSign = 1

    private var tempObs: Observer<Double>? = null
    private var collisionObs: Observer<Boolean>? = null

    override fun startProgram(robot: RobotApi) {
        lastTemp = null
        pendingTemp = null
        coolStreak = 0
        samplePhase = 0
        turnSign = 1
        tempObs = Observer { temp ->
            pendingTemp = temp
        }
        collisionObs = Observer { value ->
            colliding = value
            val temp = pendingTemp ?: return@Observer
            react(robot, temp)
            lastTemp = temp
        }
        robot.sensors.temperature.subscribe(tempObs!!)
        robot.sensors.collision.subscribe(collisionObs!!)
    }

    override fun stopProgram(robot: RobotApi) {
        tempObs?.let { robot.sensors.temperature.unsubscribe(it) }
        collisionObs?.let { robot.sensors.collision.unsubscribe(it) }
        tempObs = null
        collisionObs = null
        lastTemp = null
        robot.stopRobot()
    }

    private fun react(robot: RobotApi, temp: Double) {
        val speed = 120.0
        val turn = 90.0
        val previous = lastTemp

        if (colliding) {
            // Spin left (matches ControlPanel ◄)
            robot.driveIfChanged(turn, -turn)
            coolStreak = 0
            return
        }

        if (temp >= 93.0) {
            robot.stopRobot()
            return
        }

        when {
            previous == null -> robot.driveIfChanged(speed, speed)
            temp > previous + 0.02 -> {
                coolStreak = 0
                samplePhase = (samplePhase + 1) % 40
                when {
                    samplePhase < 30 -> robot.driveIfChanged(speed, speed)
                    samplePhase < 35 -> robot.driveIfChanged(speed * 0.75, speed) // gentle right arc
                    else -> robot.driveIfChanged(speed, speed * 0.75) // gentle left arc
                }
            }
            coolStreak > 10 -> {
                coolStreak = 0
                turnSign = -turnSign
                robot.driveIfChanged(speed * 0.7, speed * 0.7)
            }
            else -> {
                coolStreak++
                val spin = turn * 0.85
                // Alternate scan direction: left = (+, −), right = (−, +)
                if (turnSign > 0) robot.driveIfChanged(spin, -spin)
                else robot.driveIfChanged(-spin, spin)
            }
        }
    }
}
