package com.vknxworks.tapoctrl.tapo

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** A hub sensor's 24-hour record: read as the tapo crate reads it, and only ever through the read-only path. */
class ClimateTest {
    private fun reply(result: String) = Json.parseToJsonElement("""{"responseData":{"error_code":0,"result":$result}}""")

    /** The values of the tapo crate's own test (t31x_result.rs, test_temperature_humidity_records_parse). */
    @Test fun parsesTheRecordOldestFirst() {
        val now = 1685371944L
        val h = ClimateHistory.parse(
            reply("""{"local_time":1685371944,"past24h_humidity_exception":[0,0,0,0,0,0],"past24h_humidity":[49,50,50,55,53,52],
                "past24h_temp_exception":[0,0,0,0,0,0],"past24h_temp":[196,195,194,162,164,165],"temp_unit":"celsius"}"""),
            now,
        )
        assertFalse(h.fahrenheit)
        assertEquals(6, h.points.size)
        // The last value is the running quarter of an hour (14:45 UTC for 14:52:24), the others go back by 15 minutes.
        assertEquals(1685371500L, h.points.last().atEpochSec)
        assertEquals(1685371500L - 5 * 900, h.points.first().atEpochSec)
        assertEquals(listOf(19.6, 19.5, 19.4, 16.2, 16.4, 16.5), h.points.map { it.temperature })
        assertEquals(listOf(49, 50, 50, 55, 53, 52), h.points.map { it.humidity })
    }

    @Test fun quartersWithoutAMeasurementAreLeftOutAndKeepTheirPlace() {
        val h = ClimateHistory.parse(
            reply("""{"local_time":0,"past24h_humidity":[40,-1000,42,43],"past24h_temp":[200,-1000,-1000,215],"temp_unit":"fahrenheit"}"""),
            9000L,
        )
        assertTrue(h.fahrenheit)
        assertEquals(listOf(9000L - 3 * 900, 9000L), h.points.map { it.atEpochSec })
        assertEquals(listOf(20.0, 21.5), h.points.map { it.temperature })
        // Nothing recorded at all is an empty record, not an error.
        val empty = ClimateHistory.parse(reply("""{"past24h_humidity":[-1000,-1000],"past24h_temp":[-1000,-1000]}"""), 9000L)
        assertFalse(empty.hasData)
    }

    @Test fun anAnswerThatIsNotARecordIsAnErrorNotACrash() {
        for (bad in listOf("""{"responseData":{"error_code":-1}}""", """{"responseData":{"error_code":0,"result":{}}}""", """{}""", """[1]""", """{"responseData":{"error_code":0,"result":{"past24h_temp":"x","past24h_humidity":[1]}}}""")) {
            try {
                val h = ClimateHistory.parse(Json.parseToJsonElement(bad), 0)
                assertFalse(bad, h.hasData)
            } catch (e: TapoException.DeviceError) {
                // refused
            }
        }
        // More than a day of values: only the last 96 are used.
        val temps = (1..200).joinToString(",") { "200" }
        val humidities = (1..200).joinToString(",") { "50" }
        assertEquals(96, ClimateHistory.parse(reply("""{"past24h_humidity":[$humidities],"past24h_temp":[$temps]}"""), 900_000L).points.size)
        // A value no sensor can report is dropped like a missing one.
        assertFalse(ClimateHistory.parse(reply("""{"past24h_humidity":[200],"past24h_temp":[200]}"""), 900L).hasData)
    }

    @Test fun onlyAParameterlessChildReadPassesTheReadOnlyPath() {
        val sent = ArrayList<Pair<String, JsonObject?>>()
        val device = TapoCaller { m, p -> sent += m to p; reply("""{"past24h_humidity":[40],"past24h_temp":[200]}""") }
        runBlocking {
            assertEquals(1, DeviceReads.climateHistory(device, "sensor1", 900L).points.size)
        }
        assertEquals(1, sent.size)
        assertEquals("control_child", sent[0].first)
        assertEquals("""{"device_id":"sensor1","requestData":{"method":"get_temp_humidity_records"}}""", sent[0].second.toString())

        fun wrap(inner: String) = Json.parseToJsonElement("""{"device_id":"sensor1","requestData":$inner}""").jsonObject
        assertTrue(TapoMethods.isChildRead(wrap("""{"method":"get_temp_humidity_records"}""")))
        assertTrue(TapoMethods.isChildRead(wrap("""{"method":"get_temp_humidity_records","params":{}}""")))
        val refused = listOf(
            wrap("""{"method":"set_device_info","params":{"device_on":true}}"""),
            wrap("""{"method":"get_temp_humidity_records","params":{"device_on":true}}"""),
            wrap("""{"method":"get_temp_humidity_records","extra":1}"""),
            wrap("""{"method":"multipleRequest","params":{"requests":[{"method":"set_device_info"}]}}"""),
            wrap("""{"method":"get_device_info"}"""),
            wrap("""{"method":7}"""),
            buildJsonObject { put("device_id", "sensor1") },
        )
        for (p in refused) {
            assertFalse(p.toString(), TapoMethods.isChildRead(p))
            try {
                runBlocking { device.readOnly().call(TapoMethods.CONTROL_CHILD, p) }
                fail("$p got through")
            } catch (_: WriteRefused) {
            }
        }
        try {
            runBlocking { device.readOnly().call(TapoMethods.CONTROL_CHILD, null) }
            fail("control_child without parameters got through")
        } catch (_: WriteRefused) {
        }
        assertEquals(1, sent.size)
        // control_child itself stays a write for every other purpose (never repeated after a broken connection).
        assertFalse(TapoMethods.isRead(TapoMethods.CONTROL_CHILD))
        assertFalse(KlapClient.retriesAfterBrokenConnection(TapoMethods.CONTROL_CHILD))
        try {
            TapoMethods.childRead("sensor1", TapoMethods.SET_DEVICE_INFO)
            fail("a write was wrapped as a read")
        } catch (_: IllegalArgumentException) {
        }
    }
}
