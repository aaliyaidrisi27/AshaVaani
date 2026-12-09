package com.example.ashavaani.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `codes round-trip`() {
        AppLanguage.entries.forEach { language ->
            assertEquals(language, AppLanguage.fromCode(language.code))
        }
    }

    @Test
    fun `unknown or null codes are ignored`() {
        assertNull(AppLanguage.fromCode(null))
        assertNull(AppLanguage.fromCode("ta"))
        assertNull(AppLanguage.fromCode(""))
    }

    @Test
    fun `device tag maps to supported language`() {
        assertEquals(AppLanguage.MR, AppLanguage.fromDeviceLanguage("mr"))
        assertEquals(AppLanguage.HI, AppLanguage.fromDeviceLanguage("hi"))
        assertEquals(AppLanguage.EN, AppLanguage.fromDeviceLanguage("en"))
    }

    @Test
    fun `device region suffix and case are handled`() {
        assertEquals(AppLanguage.MR, AppLanguage.fromDeviceLanguage("mr-IN"))
        assertEquals(AppLanguage.HI, AppLanguage.fromDeviceLanguage("HI-in"))
    }

    @Test
    fun `unsupported device language falls back to english`() {
        assertEquals(AppLanguage.EN, AppLanguage.fromDeviceLanguage("ta-IN"))
        assertEquals(AppLanguage.EN, AppLanguage.fromDeviceLanguage(null))
    }
}
