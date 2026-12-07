// SPDX-License-Identifier: AGPL-3.0-only
//
// Derived from Chiaki (lib/src/takion.c), AGPL-3.0, Copyright (C) Florian Märkl and contributors.
// Values below were checked against chiaki-ng lib/src/takion.c @ a5647fc.
package com.jsoft.controllerbridge.transport.lan

import java.nio.ByteBuffer

/** Base type of a Takion datagram: low nibble of byte 0. */
object TakionPacketType {
    const val CONTROL = 0
    const val FEEDBACK_HISTORY = 1
    const val VIDEO = 2
    const val AUDIO = 3
    const val HANDSHAKE = 4
    const val CONGESTION = 5
    const val FEEDBACK_STATE = 6
    const val CLIENT_INFO = 8
    const val PAD_INFO_EVENT = 9
    const val PAD_ADAPTIVE_TRIGGERS = 11
    const val BASE_TYPE_MASK = 0xf

    /** Offset of the 4-byte GMAC inside a packet of [type], or -1 if unknown. */
    fun macOffset(type: Int): Int = when (type) {
        CONTROL -> 5
        VIDEO, AUDIO -> 0xa
        CONGESTION -> 7
        else -> -1
    }

    /** Offset of the 4-byte (low 32 bits of) key position, or -1 if unknown. */
    fun keyPosOffset(type: Int): Int = when (type) {
        CONTROL -> 0x9
        VIDEO, AUDIO -> 0xe
        CONGESTION -> 0xb
        else -> -1
    }
}

/** SCTP-like chunk types used inside CONTROL packets. */
object TakionChunkType {
    const val DATA = 0
    const val INIT = 1
    const val INIT_ACK = 2
    const val DATA_ACK = 3
    const val COOKIE = 0xa
    const val COOKIE_ACK = 0xb
}

object TakionParams {
    const val A_RWND = 0x19000
    const val OUTBOUND_STREAMS = 0x64
    const val INBOUND_STREAMS = 0x64
    const val MESSAGE_HEADER_SIZE = 0x10
    const val COOKIE_SIZE = 0x20
    const val SEND_BUFFER_SIZE = 16
    const val EXPECT_TIMEOUT_MS = 5_000L
    /** Takion protocol versions the reference client understands. */
    val SUPPORTED_VERSIONS = intArrayOf(7, 9, 12)
    /** Feedback packets (types 1 and 6) carry a 0xC-byte header before the payload. */
    const val FEEDBACK_HEADER_SIZE = 0xc
}

/**
 * Packet framing only. Encryption (key stream) and the 4-byte GMAC are applied afterwards by the
 * crypto layer, which writes into the zeroed MAC slot at [TakionPacketType.macOffset].
 *
 * Message header layout (16 bytes, big-endian), starting at packet offset 1:
 *   0  u32 tag        4  u32 gmac (zero until signed)   8  u32 keyPos (low 32 bits)
 *  12  u8 chunkType  13  u8 chunkFlags                 14  u16 payloadSize
 */
object TakionPacketBuilder {

    private fun writeMessageHeader(
        b: ByteBuffer, tag: Int, keyPos: Long, chunkType: Int, chunkFlags: Int, payloadSize: Int,
    ) {
        b.putInt(tag)
        b.putInt(0)
        b.putInt(keyPos.toInt())
        b.put(chunkType.toByte())
        b.put(chunkFlags.toByte())
        b.putShort(payloadSize.toShort())
    }

    /** DATA chunk: payload header is seq(u32) channel(u16) zero(u16) zero(u8), then [data]. */
    fun dataMessage(tagRemote: Int, keyPos: Long, chunkFlags: Int, seqNum: Int, channel: Int, data: ByteArray): ByteArray {
        val payloadSize = 9 + data.size
        val b = ByteBuffer.allocate(1 + TakionParams.MESSAGE_HEADER_SIZE + payloadSize)
        b.put(TakionPacketType.CONTROL.toByte())
        writeMessageHeader(b, tagRemote, keyPos, TakionChunkType.DATA, chunkFlags, payloadSize)
        b.putInt(seqNum)
        b.putShort(channel.toShort())
        b.putShort(0)
        b.put(0)
        b.put(data)
        return b.array()
    }

    /** DATA_ACK chunk acknowledging [seqNum]. */
    fun dataAck(tagRemote: Int, keyPos: Long, seqNum: Int): ByteArray {
        val b = ByteBuffer.allocate(1 + TakionParams.MESSAGE_HEADER_SIZE + 0xc)
        b.put(TakionPacketType.CONTROL.toByte())
        writeMessageHeader(b, tagRemote, keyPos, TakionChunkType.DATA_ACK, 0, 0xc)
        b.putInt(seqNum)
        b.putInt(TakionParams.A_RWND)
        b.putShort(0)
        b.putShort(0)
        return b.array()
    }

    /** Congestion report: word0(u16) received(u16) lost(u16) zero(u32) keyPos(u32). */
    fun congestion(word0: Int, received: Int, lost: Int, keyPos: Long): ByteArray {
        val b = ByteBuffer.allocate(0xf)
        b.put(TakionPacketType.CONGESTION.toByte())
        b.putShort(word0.toShort())
        b.putShort(received.toShort())
        b.putShort(lost.toShort())
        b.putInt(0)
        b.putInt(keyPos.toInt())
        return b.array()
    }

    /** Feedback header (type 1 history / type 6 state): type, seq(u16), 0, keyPos(u32), gmac(u32), then payload. */
    fun feedbackPacket(type: Int, seqNum: Int, payload: ByteArray): ByteArray {
        val b = ByteBuffer.allocate(TakionParams.FEEDBACK_HEADER_SIZE + payload.size)
        b.put(type.toByte())
        b.putShort(seqNum.toShort())
        b.put(0)
        b.putInt(0)
        b.putInt(0)
        b.put(payload)
        return b.array()
    }
}
