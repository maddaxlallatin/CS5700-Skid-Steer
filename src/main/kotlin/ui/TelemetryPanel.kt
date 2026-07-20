package ui

import javafx.geometry.Insets
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import model.Robot
import observer.Observer

/**
 * A live readout of the sensor values — the *consumer* side of the Observer pattern.
 *
 * The layout (labels) is provided. Making it live is your job: in [bindTo] you subscribe an
 * observer to each sensor so the matching label updates when the sensor reports a reading.
 */
class TelemetryPanel : VBox(6.0) {

    private val title = styledLabel("Telemetry", 15.0, bold = true)
    private val sonar = valueLabel()
    private val temperature = valueLabel()
    private val vision = valueLabel()
    private val line = valueLabel()
    private val collision = valueLabel()

    private var lineLeftOn = false
    private var lineCenterOn = false
    private var lineRightOn = false

    init {
        padding = Insets(12.0)
        prefWidth = 210.0
        style = "-fx-background-color: #14171c;"
        children.addAll(
            title,
            captioned("Sonar (distance)", sonar),
            captioned("Temperature", temperature),
            captioned("Vision (color)", vision),
            captioned("Line L / C / R", line),
            captioned("Collision", collision),
        )
    }

    /**
     * Subscribe observers to the given robot's sensors so the labels update live. Called whenever
     * the robot is (re)created — on startup, environment change, and reset.
     *
     * TODO(student): subscribe an observer to each sensor and update the matching label, e.g.:
     * You can change the text of one of the Labels above by modifying the `text` property,
     * e.g: `vision.text = "The new text to display"`
     *
     * The labels (`sonar`, `temperature`, `vision`, `line`, `collision`) are ready to write to.
     * Until you do this, they stay "—". (This depends on your Observer pattern working — see
     * AbstractSubject.)
     */
    fun bindTo(robot: Robot) {
        robot.sonar.subscribe(Observer { value ->
            sonar.text = "%.1f".format(value)
        })
        robot.temperature.subscribe(Observer { value ->
            temperature.text = "%.1f°".format(value)
        })
        robot.vision.subscribe(Observer { value ->
            vision.text = colorLabel(value)
        })
        robot.lineLeft.subscribe(Observer { value ->
            lineLeftOn = value
            refreshLineLabel()
        })
        robot.lineCenter.subscribe(Observer { value ->
            lineCenterOn = value
            refreshLineLabel()
        })
        robot.lineRight.subscribe(Observer { value ->
            lineRightOn = value
            refreshLineLabel()
        })
        robot.collision.subscribe(Observer { value ->
            collision.text = if (value) "YES" else "no"
        })
    }

    private fun refreshLineLabel() {
        fun bit(on: Boolean) = if (on) "ON" else "off"
        line.text = "${bit(lineLeftOn)} / ${bit(lineCenterOn)} / ${bit(lineRightOn)}"
    }

    private fun colorLabel(color: Color): String = when {
        isNearly(color, Color.web("#e5342b")) -> "RED (ball)"
        isNearly(color, Color.web("#4a4f57")) -> "obstacle"
        isNearly(color, Color.web("#6b5b4f")) -> "wall"
        isNearly(color, Color.web("#ffd23f")) -> "line"
        else -> "#%02X%02X%02X".format(
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt(),
        )
    }

    private fun isNearly(a: Color, b: Color, eps: Double = 0.05): Boolean =
        kotlin.math.abs(a.red - b.red) < eps &&
            kotlin.math.abs(a.green - b.green) < eps &&
            kotlin.math.abs(a.blue - b.blue) < eps

    private fun captioned(caption: String, value: Label): VBox =
        VBox(2.0, styledLabel(caption, 11.0, color = "#8b949e"), value)

    private fun valueLabel() = styledLabel("—", 18.0, bold = true)

    private fun styledLabel(text: String, size: Double, bold: Boolean = false, color: String = "#e6edf3"): Label =
        Label(text).apply {
            style = "-fx-font-size: ${size}px; -fx-text-fill: $color;" +
                if (bold) " -fx-font-weight: bold;" else ""
        }
}
