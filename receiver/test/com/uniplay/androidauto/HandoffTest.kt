package com.uniplay.androidauto

import org.junit.Assert.*
import org.junit.Test

class HandoffTest {
    @Test fun highByte() {
        assertArrayEquals(byteArrayOf(1,1,0,3), Handoff.packet(3, ByteArray(257)).copyOf(4))
    }
    @Test fun emptyRequest() {
        assertTrue(Handoff.requested(byteArrayOf(0,0,0,2).inputStream()))
    }
    @Test fun noUnsolicitedCredentials() {
        for (type in listOf(1,3,5,6,7))
            assertFalse(Handoff.requested(Handoff.packet(type,ByteArray(0)).inputStream()))
    }
    @Test fun oversizeRejected() {
        assertFalse(Handoff.requested(byteArrayOf(5,0,0,2).inputStream()))
    }
    @Test(expected=java.io.EOFException::class) fun truncatedRequest() {
        Handoff.requested(byteArrayOf(0,4,0,2).inputStream())
    }
    @Test(expected=IllegalArgumentException::class) fun outboundOverflow() {
        Handoff.packet(1, ByteArray(65536))
    }
    @Test fun serviceDeclaration() {
        val basic=AapServiceDiscovery.buildResponse()
        assertFalse(basic.servicesList.any { it.id==7 })
        assertTrue(AapServiceDiscovery.buildResponse(microphone=true).servicesList.any { it.id==7 })
        assertTrue(basic.servicesList.any { it.id==2 })
    }
}
