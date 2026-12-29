package vn.connectopen.nav.data

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

/**
 * Monotonic accurate UTC clock anchor fetched automatically from NTP servers
 * or HTTPS Date headers so head units with drifting / wrong RTC clocks always display exact time.
 */
data class TimeAnchor(
    val serverEpochMs: Long,
    val elapsedRealtimeMs: Long,
    val source: String
)

object AccurateClockSync {

    private const val NTP_OFFSET_1900_TO_1970_SEC = 2_208_988_800L
    private const val MIN_VALID_EPOCH_MS = 1_700_000_000_000L // Late 2023+ sanity guard

    private val NTP_HOSTS = listOf(
        "time.google.com",
        "time.cloudflare.com",
        "pool.ntp.org"
    )

    private val HTTPS_DATE_URLS = listOf(
        "https://www.google.com/generate_204",
        "https://github.com"
    )

    fun resolveNowMs(anchor: TimeAnchor?, currentElapsedMs: Long, systemNowMs: Long): Long {
        if (anchor == null) return systemNowMs
        val delta = (currentElapsedMs - anchor.elapsedRealtimeMs).coerceAtLeast(0L)
        return anchor.serverEpochMs + delta
    }

    fun isReasonableUtcEpoch(epochMs: Long): Boolean = epochMs >= MIN_VALID_EPOCH_MS

    /**
     * Parses a 48-byte NTP response packet's transmit timestamp (bytes 40..47) into Unix epoch millis.
     */
    fun parseNtpTransmitTimestampMs(packet: ByteArray): Long? {
        if (packet.size < 48) return null
        val seconds =
            ((packet[40].toLong() and 0xFFL) shl 24) or
                ((packet[41].toLong() and 0xFFL) shl 16) or
                ((packet[42].toLong() and 0xFFL) shl 8) or
                (packet[43].toLong() and 0xFFL)
        if (seconds < NTP_OFFSET_1900_TO_1970_SEC) return null
        val fraction =
            ((packet[44].toLong() and 0xFFL) shl 24) or
                ((packet[45].toLong() and 0xFFL) shl 16) or
                ((packet[46].toLong() and 0xFFL) shl 8) or
                (packet[47].toLong() and 0xFFL)
        val unixSec = seconds - NTP_OFFSET_1900_TO_1970_SEC
        val millisPart = (fraction * 1000L) / 0x1_0000_0000L
        val epochMs = unixSec * 1000L + millisPart
        return epochMs.takeIf { isReasonableUtcEpoch(it) }
    }

    fun syncBestEffort(elapsedRealtimeProvider: () -> Long): TimeAnchor? {
        for (host in NTP_HOSTS) {
            val anchor = querySntpHost(host, elapsedRealtimeProvider)
            if (anchor != null) return anchor
        }
        for (url in HTTPS_DATE_URLS) {
            val anchor = queryHttpsDate(url, elapsedRealtimeProvider)
            if (anchor != null) return anchor
        }
        return null
    }

    private fun querySntpHost(host: String, elapsedProvider: () -> Long): TimeAnchor? {
        var socket: DatagramSocket? = null
        return try {
            val address = InetAddress.getByName(host)
            val buf = ByteArray(48)
            buf[0] = 0x1B // LI = 0, VN = 3, Mode = 3 (client)

            socket = DatagramSocket().apply { soTimeout = 3_500 }
            val tStart = elapsedProvider()
            socket.send(DatagramPacket(buf, buf.size, address, 123))
            val response = DatagramPacket(buf, buf.size)
            socket.receive(response)
            val tEnd = elapsedProvider()
            val txMs = parseNtpTransmitTimestampMs(buf) ?: return null
            val midElapsed = tStart + ((tEnd - tStart).coerceAtLeast(0L) / 2L)
            TimeAnchor(serverEpochMs = txMs, elapsedRealtimeMs = midElapsed, source = "NTP:$host")
        } catch (_: Exception) {
            null
        } finally {
            runCatching { socket?.close() }
        }
    }

    private fun queryHttpsDate(url: String, elapsedProvider: () -> Long): TimeAnchor? {
        var conn: HttpURLConnection? = null
        return try {
            val tStart = elapsedProvider()
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            conn.connect()
            val tEnd = elapsedProvider()
            val dateMs = conn.date
            if (!isReasonableUtcEpoch(dateMs)) return null
            val midElapsed = tStart + ((tEnd - tStart).coerceAtLeast(0L) / 2L)
            TimeAnchor(serverEpochMs = dateMs + 500L, elapsedRealtimeMs = midElapsed, source = "HTTPS")
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
