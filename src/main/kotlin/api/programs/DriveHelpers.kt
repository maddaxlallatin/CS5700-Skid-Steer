package api.programs

import api.RobotApi
import command.SetTrackVelocitiesCommand
import kotlin.math.abs

/** Issues a track-velocity command only when the targets differ from the actuator's current state. */
internal fun RobotApi.driveIfChanged(left: Double, right: Double, epsilon: Double = 0.5) {
    val actuator = this.actuator
    if (abs(actuator.leftTrackVelocity - left) < epsilon &&
        abs(actuator.rightTrackVelocity - right) < epsilon
    ) {
        return
    }
    perform(SetTrackVelocitiesCommand(actuator, left, right))
}

internal fun RobotApi.stopRobot() {
    driveIfChanged(0.0, 0.0)
}
