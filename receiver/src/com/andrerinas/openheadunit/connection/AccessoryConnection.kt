// Adapted by AetherSync Technology, 2026-12-31. See compliance/NOTICE and receiver/CHANGES.md.
package com.andrerinas.openheadunit.connection

interface AccessoryConnection {
    val isSingleMessage: Boolean
    fun sendBlocking(buf: ByteArray, length: Int, timeout: Int): Int
    fun recvBlocking(buf: ByteArray, length: Int, timeout: Int, readFully: Boolean): Int
    val isConnected: Boolean
    suspend fun connect(): Boolean
    fun disconnect()
}
