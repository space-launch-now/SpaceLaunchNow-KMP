package me.calebjones.spacelaunchnow.services

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import me.calebjones.spacelaunchnow.data.model.V5NotificationPayload

class PushPayloadParserTest {

    // Same map as validV5Payload in V5NotificationPayloadTest.
    private val validV5Payload = mapOf(
        "notification_type" to "tenMinutes",
        "title" to "Launch in 10 minutes!",
        "body" to "SpaceX Falcon 9 launching Starlink satellites",
        "launch_uuid" to "550e8400-e29b-41d4-a716-446655440000",
        "launch_id" to "12345",
        "launch_name" to "Falcon 9 Block 5 | Starlink Group 6-22",
        "launch_image" to "https://example.com/image.jpg",
        "launch_net" to "2025-01-26T12:00:00Z",
        "launch_location" to "Kennedy Space Center, FL",
        "webcast" to "true",
        "webcast_live" to "false",
        "lsp_id" to "121",
        "location_id" to "27",
        "program_ids" to "1,2,3",
        "status_id" to "1",
        "orbit_id" to "8",
        "mission_type_id" to "10",
        "launcher_family_id" to "5",
    )

    private val validV5Json = """
        {"notification_type":"tenMinutes","title":"Launch in 10 minutes!",
         "body":"SpaceX Falcon 9 launching Starlink satellites",
         "launch_uuid":"550e8400-e29b-41d4-a716-446655440000","launch_id":"12345",
         "launch_name":"Falcon 9 Block 5 | Starlink Group 6-22",
         "launch_image":"https://example.com/image.jpg","launch_net":"2025-01-26T12:00:00Z",
         "launch_location":"Kennedy Space Center, FL","webcast":"true","webcast_live":"false",
         "lsp_id":"121","location_id":"27","program_ids":"1,2,3","status_id":"1","orbit_id":"8",
         "mission_type_id":"10","launcher_family_id":"5"}
    """.trimIndent()

    @Test
    fun parse_v5Json_equalsExpectedMap() {
        val parsed = PushPayloadParser.parseJsonPayload(validV5Json)
        assertEquals(validV5Payload, parsed)
        assertTrue(V5NotificationPayload.isV5Payload(parsed!!))
    }

    @Test
    fun parse_emulatorTenMinutesPayload() {
        val json = """{"notification_type":"tenMinutes","launch_uuid":"550e8400-e29b-41d4-a716-446655440000",""" +
            """"launch_id":"12345","launch_name":"Falcon 9 Block 5 | Starlink Group 6-22","lsp_id":"121",""" +
            """"location_id":"27","launch_net":"2025-01-26T12:00:00Z"}"""
        val parsed = PushPayloadParser.parseJsonPayload(json)!!
        assertEquals("tenMinutes", parsed["notification_type"])
        assertEquals("550e8400-e29b-41d4-a716-446655440000", parsed["launch_uuid"])
        assertEquals(7, parsed.size)
        assertTrue(V5NotificationPayload.isV5Payload(parsed))
    }

    @Test
    fun parse_coercesNumbersAndBooleans() {
        val parsed = PushPayloadParser.parseJsonPayload("""{"lsp_id":121,"webcast":true,"ratio":1.5,"x":"s"}""")
        assertEquals(mapOf("lsp_id" to "121", "webcast" to "true", "ratio" to "1.5", "x" to "s"), parsed)
        assertTrue(V5NotificationPayload.isV5Payload(parsed!!))
    }

    @Test
    fun parse_badInput_returnsNull() {
        assertNull(PushPayloadParser.parseJsonPayload(null))
        assertNull(PushPayloadParser.parseJsonPayload(""))
        assertNull(PushPayloadParser.parseJsonPayload("not json"))
        assertNull(PushPayloadParser.parseJsonPayload("{\"a\":\"b\""))
        assertNull(PushPayloadParser.parseJsonPayload("[\"a\",\"b\"]"))
        assertNull(PushPayloadParser.parseJsonPayload("{\"a\":{\"b\":\"c\"}}"))
        assertNull(PushPayloadParser.parseJsonPayload("{\"a\":null}"))
    }

    @Test
    fun buildData_putsEveryKey_withoutFcmKeys() {
        val data = PushPayloadParser.buildNotificationWorkData(validV5Payload, hasNotificationPayload = false)
        validV5Payload.forEach { (k, v) -> assertEquals(v, data.getString(k), k) }
        assertEquals(validV5Payload.size, data.keyValueMap.size)
        assertFalse(data.keyValueMap.containsKey("fcm_title"))
        assertFalse(data.keyValueMap.containsKey("fcm_body"))
    }

    @Test
    fun buildData_addsFcmTitleAndBody_whenNotificationPayloadExists() {
        val data = PushPayloadParser.buildNotificationWorkData(
            validV5Payload, hasNotificationPayload = true, fcmTitle = "T", fcmBody = "B",
        )
        assertEquals("T", data.getString("fcm_title"))
        assertEquals("B", data.getString("fcm_body"))
        assertEquals(validV5Payload.size + 2, data.keyValueMap.size)
    }
}
