package com.vknxworks.tapoctrl.tapo

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/** One quarter of an hour in a sensor's record: when it started, and what the sensor measured. */
data class ClimatePoint(val atEpochSec: Long, val temperature: Double, val humidity: Int)

/**
 * A T310/T315's own record of the last 24 hours, one value per quarter of an hour, oldest first.
 *
 * The reply to get_temp_humidity_records (through control_child), as the tapo crate reads it
 * (`TemperatureHumidityRecordsRaw`): `{"local_time":1685371944, "past24h_temp":[196,195,…],
 * "past24h_humidity":[49,50,…], "past24h_temp_exception":[…], "past24h_humidity_exception":[…],
 * "temp_unit":"celsius"}`. Temperatures are tenths of a degree, the last value is the quarter of an hour that is
 * running now, and -1000 marks a quarter without a measurement.
 */
data class ClimateHistory(val points: List<ClimatePoint>, val fahrenheit: Boolean) {
    val hasData: Boolean get() = points.isNotEmpty()

    companion object {
        const val STEP_SEC = 900L
        const val MAX_POINTS = 96
        private const val MISSING = -1000

        /**
         * [nowEpochSec] is the phone's clock: the record ends "now", and the device's local_time can't say more than
         * that (some firmware counts it in local time), so the quarters are laid out on the phone's clock.
         */
        fun parse(reply: JsonElement, nowEpochSec: Long): ClimateHistory {
            ChildReply.check(reply)
            val outer = reply as? JsonObject ?: throw TapoException.DeviceError(-1)
            val r = (outer["responseData"] as? JsonObject)?.get("result") as? JsonObject ?: outer
            fun ints(key: String): List<Int?> = (r[key] as? JsonArray)?.map { (it as? JsonPrimitive)?.intOrNull } ?: emptyList()
            val temp = ints("past24h_temp").takeLast(MAX_POINTS)
            val hum = ints("past24h_humidity").takeLast(MAX_POINTS)
            if (r["past24h_temp"] == null || r["past24h_humidity"] == null) throw TapoException.DeviceError(-1)
            val n = minOf(temp.size, hum.size)
            val last = nowEpochSec / STEP_SEC * STEP_SEC
            val points = ArrayList<ClimatePoint>(n)
            for (i in 0 until n) {
                val t = temp[temp.size - n + i]
                val h = hum[hum.size - n + i]
                if (t == null || h == null || t == MISSING || h == MISSING || h !in 0..100 || t !in -900..1500) continue
                points += ClimatePoint(last - (n - 1 - i) * STEP_SEC, t / 10.0, h)
            }
            val unit = (r["temp_unit"] as? JsonPrimitive)?.content ?: ""
            return ClimateHistory(points, unit.equals("fahrenheit", ignoreCase = true))
        }
    }
}
