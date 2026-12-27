package com.wakit.app.folder

import com.wakit.app.share.WhatsApp
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaFolderTest {
    private val new = "primary:Android/media/com.whatsapp/WhatsApp/Media"

    @Test
    fun `the folder, the one above and the one inside are all right`() {
        listOf(
            "primary:Android/media/com.whatsapp/WhatsApp",
            "primary:Android/media/com.whatsapp",
            "primary:Android/media",
            new,
        ).forEach { assertEquals(it, listOf(new), mediaFolders(it, WhatsApp.REGULAR)) }
        assertEquals(listOf("primary:WhatsApp/Media"), mediaFolders("primary:WhatsApp", WhatsApp.REGULAR))
    }

    @Test
    fun `another folder is never touched`() {
        listOf(
            "primary:Pictures",
            "primary:DCIM/WhatsApp",
            "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
            "primary:Android/media/com.whatsapp.w4b/WhatsApp Business",
            "primary:Android/media/com.what",
            "primary:WhatsApp Business",
        ).forEach { assertEquals(it, emptyList<String>(), mediaFolders(it, WhatsApp.REGULAR)) }
    }

    @Test
    fun `the picker opens right at the folder`() {
        assertEquals("primary:Android/media/com.whatsapp/WhatsApp", firstPlaceOf(WhatsApp.REGULAR))
        val business = firstPlaceOf(WhatsApp.BUSINESS)
        assertEquals(listOf("$business/Media"), mediaFolders(business, WhatsApp.BUSINESS))
    }
}
