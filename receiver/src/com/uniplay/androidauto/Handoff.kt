package com.uniplay.androidauto

import com.andrerinas.openheadunit.aap.protocol.proto.Wireless
import java.io.DataInputStream
import java.io.InputStream
import java.nio.ByteBuffer

/** WPP length counts payload bytes only, unlike the projection channel header. */
internal object Handoff {
    fun packet(type: Int, data: ByteArray): ByteArray {
        require(type in 1..65535 && data.size <= 65535)
        return ByteBuffer.allocate(data.size+4).putShort(data.size.toShort())
            .putShort(type.toShort()).put(data).array()
    }

    fun requested(input: InputStream): Boolean {
        val stream = DataInputStream(input)
        val size = stream.readUnsignedShort()
        val type = stream.readUnsignedShort()
        if (type != 2 || size > 1024) return false
        val body = ByteArray(size)
        stream.readFully(body)
        return Wireless.WifiInfoRequest.parseFrom(body).isInitialized
    }
}
