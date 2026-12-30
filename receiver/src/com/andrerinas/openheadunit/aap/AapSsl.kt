// Adapted by AetherSync Technology, 2026-12-31. See compliance/NOTICE and receiver/CHANGES.md.
package com.andrerinas.openheadunit.aap

import com.andrerinas.openheadunit.connection.AccessoryConnection

interface AapSsl {
    fun decrypt(start: Int, length: Int, buffer: ByteArray): ByteArrayWithLimit?
    fun encrypt(offset: Int, length: Int, buffer: ByteArray): ByteArrayWithLimit?
    fun postHandshakeReset()
    fun performHandshake(connection: AccessoryConnection): Boolean
    fun release()
}
