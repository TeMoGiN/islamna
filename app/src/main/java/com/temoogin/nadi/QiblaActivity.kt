package com.temoogin.nadi

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * القبلة: the direction to the Kaaba from the city he picked, read from the
 * phone's own compass.
 *
 * The city is the one already stored for the prayer times, so nothing new is
 * asked of him and no location is taken here. When the compass is uncalibrated
 * the screen says so in words and tells him how to fix it, instead of showing a
 * needle that looks confident and is wrong.
 */
class QiblaActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var rose: QiblaView
    private lateinit var tvDegrees: TextView
    private lateinit var tvCity: TextView
    private lateinit var tvState: TextView
    private var qibla = 0f
    private var manager: SensorManager? = null
    private var sensor: Sensor? = null
    private var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qibla)
        styleBand()

        rose = findViewById(R.id.qiblaRose)
        tvDegrees = findViewById(R.id.tvQiblaDegrees)
        tvCity = findViewById(R.id.tvQiblaCity)
        tvState = findViewById(R.id.tvQiblaState)

        val city = Prefs(this).city()
        qibla = Qibla.bearing(city.latitude, city.longitude).toFloat()
        rose.qibla = qibla
        tvCity.text = getString(R.string.qibla_city, city.name)
        tvDegrees.text = getString(
            R.string.qibla_degrees, TimeFormat.arabic(qibla.toInt())
        )

        manager = getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        sensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            rose.hasSensor = false
            tvState.visibility = View.VISIBLE
            tvState.text = getString(R.string.qibla_no_sensor)
        }
    }

    override fun onResume() {
        super.onResume()
        val m = manager ?: return
        sensor?.let { m.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        super.onPause()
        manager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
        val rotation = FloatArray(9)
        SensorManager.getRotationMatrixFromVector(rotation, event.values)
        val orientation = FloatArray(3)
        SensorManager.getOrientation(rotation, orientation)
        var heading = Math.toDegrees(orientation[0].toDouble()).toFloat()
        if (heading < 0f) heading += 360f
        rose.azimuth = heading
        tvState.visibility = when {
            accuracy <= SensorManager.SENSOR_STATUS_UNRELIABLE ->
                View.VISIBLE.also { tvState.text = getString(R.string.qibla_calibrate) }
            Qibla.onQibla(heading, qibla) ->
                View.VISIBLE.also { tvState.text = getString(R.string.qibla_on) }
            else -> View.GONE
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, newAccuracy: Int) {
        accuracy = newAccuracy
        if (newAccuracy <= SensorManager.SENSOR_STATUS_UNRELIABLE) {
            tvState.visibility = View.VISIBLE
            tvState.text = getString(R.string.qibla_calibrate)
        }
    }

    /** The drawn band keeps its proportions and its title fits inside it. */
    private fun styleBand() {
        val box = findViewById<View>(R.id.boxQiblaBand)
        val title = findViewById<TextView>(R.id.tvQiblaTitle)
        box.post {
            val width = (box.parent as? View)?.width ?: box.width
            if (width <= 0) return@post
            val params = box.layoutParams
            params.height = (width * 0.15f).toInt()
            box.layoutParams = params
            val probe = android.text.TextPaint(title.paint)
            var size = width * 0.052f
            val maxWidth = width * 0.72f
            while (size > 8f) {
                probe.textSize = size
                if (probe.measureText(title.text.toString()) <= maxWidth) break
                size -= 0.5f
            }
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
        }
    }
}
