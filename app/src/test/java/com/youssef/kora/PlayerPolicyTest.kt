package com.youssef.kora

import com.youssef.kora.ui.player.PlayerPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPolicyTest {

    @Test
    fun `the player page's own hosts may navigate`() {
        assertTrue(PlayerPolicy.isPlayerHost("ondemand.st"))
        assertTrue(PlayerPolicy.isPlayerHost("messi.damitv.st"))
        assertTrue(PlayerPolicy.isPlayerHost("www.90minutes.pro"))
    }

    @Test
    fun `anything else is refused, so nothing leaves the app`() {
        assertFalse(PlayerPolicy.isPlayerHost("google.com"))
        assertFalse(PlayerPolicy.isPlayerHost("notdamitv.st"))
        assertFalse(PlayerPolicy.isPlayerHost("damitv.st.evil.test"))
    }

    @Test
    fun `known ad hosts are blocked`() {
        assertTrue(PlayerPolicy.isAdHost("pagead2.googlesyndication.com"))
        assertTrue(PlayerPolicy.isAdHost("cdn.popads.net"))
        assertFalse(PlayerPolicy.isAdHost("ondemand.st"))
    }

    @Test
    fun `media is never treated as an ad`() {
        assertTrue(PlayerPolicy.isMedia("https://messi.damitv.st/c/abc.m3u8?x=1"))
        assertTrue(PlayerPolicy.isMedia("https://cdn.test/seg/1.ts"))
        assertFalse(PlayerPolicy.isMedia("https://cdn.test/banner.js"))
    }
}
