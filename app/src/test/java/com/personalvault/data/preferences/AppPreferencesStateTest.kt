package com.personalvault.data.preferences

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppPreferencesStateTest {

    @Test
    fun appPreferencesState_defaultNotificationSoundUriIsNull() {
        val state = AppPreferencesState()
        assertNull(state.notificationSoundUri)
    }

    @Test
    fun appPreferencesState_customNotificationSoundUri() {
        val uri = "content://media/internal/audio/media/42"
        val state = AppPreferencesState(notificationSoundUri = uri)
        assertEquals(uri, state.notificationSoundUri)
    }
}

