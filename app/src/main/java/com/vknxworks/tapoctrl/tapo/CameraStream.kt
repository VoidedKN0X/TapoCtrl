package com.vknxworks.tapoctrl.tapo

import java.io.BufferedInputStream
import java.io.Closeable
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Why a camera's live picture can't be had, in a form the screen can put into words. */
sealed class StreamProblem(message: String) : IOException(message) {
    /** Nothing listens on the camera's stream port, or it didn't answer in time. */
    class Unreachable : StreamProblem("unreachable")

    /** The camera turned the account's password down. */
    class WrongAccount : StreamProblem("wrong account")

    /** It answered, but not the way a Tapo camera's stream port does. */
    class NotUnderstood(val detail: String) : StreamProblem("not understood: $detail")

    /** The stream stopped (the camera went away, privacy mode was turned on, the network dropped). */
    class Ended : StreamProblem("ended")
}

/**
 * A Tapo camera's live video the way the Tapo app gets it on your own network: the camera's stream port (8800),
 * signed in with the account's password hash (no separate "camera account" needed), as go2rtc's tapo source does it.
 *
 * 1. `POST /stream` (multipart/mixed, boundary `--client-stream-boundary--`); the camera answers 401 with an HTTP
 *    Digest challenge. The user is `admin`, the password the upper-case hex MD5 of the account password, or its
 *    SHA-256 when the challenge says `encrypt_type="3"`.
 * 2. The same request again with the Digest answer; the camera answers 200 with a `Key-Exchange` header whose nonce
 *    gives the stream's AES-128-CBC key, MD5(nonce:password), and IV, MD5(user:nonce).
 * 3. A JSON part asks for the preview ("HD" or "VGA"); the camera sends parts of its own (boundary
 *    `--device-stream-boundary--`): a JSON answer, then `video/mp2t` parts, each one encrypted on its own. Decrypted,
 *    they are an MPEG transport stream with H.264 or H.265 video.
 *
 * The password hash only ever goes into the Digest calculation and the key: never onto the wire, never into a log.
 * Blocking: use it off the main thread. [stream] gives the decrypted transport stream.
 */
class CameraStream(
    private val host: String,
    private val port: Int,
    private val secret: CameraSecret,
    private val hd: Boolean,
    private val connectTimeoutMs: Int = 6_000,
    private val readTimeoutMs: Int = 12_000,
) : Closeable {
    private var socket: Socket? = null
    private var input: BufferedInputStream? = null
    private var decrypt: ((ByteArray) -> ByteArray)? = null

    @Volatile private var closed = false

    /** Connects, signs in and asks for the picture. Throws a [StreamProblem]. */
    fun open(): CameraStream {
        val s = Socket(Proxy.NO_PROXY)
        socket = s
        try {
            try {
                s.connect(InetSocketAddress(host, port), connectTimeoutMs)
            } catch (e: IOException) {
                throw StreamProblem.Unreachable()
            }
            s.soTimeout = readTimeoutMs
            s.tcpNoDelay = true
            val out = s.getOutputStream()
            val inp = BufferedInputStream(s.getInputStream(), 64 * 1024)
            input = inp

            writeRequest(out, null)
            val first = readResponse(inp)
            val challenge = first.headers["www-authenticate"].orEmpty()
            if (first.status != 401 || !challenge.startsWith("Digest", ignoreCase = true)) throw StreamProblem.NotUnderstood("status ${first.status}")
            val password = if (challenge.contains("encrypt_type=\"3\"")) secret.sha256Upper else secret.md5Upper

            writeRequest(out, digest(challenge, USER, password))
            val second = readResponse(inp)
            if (second.status == 401 || second.status == 403) throw StreamProblem.WrongAccount()
            if (second.status != 200) throw StreamProblem.NotUnderstood("status ${second.status}")
            val exchange = second.headers["key-exchange"].orEmpty()
            val nonce = between(exchange, "nonce=\"", "\"") ?: throw StreamProblem.NotUnderstood("no key exchange")
            // Some firmware encrypts the stream with a password built into every camera instead of yours. TapoCtrl only
            // ever uses your own account (no built-in credentials), so that mode isn't supported.
            if (exchange.contains("username=\"none\"")) throw StreamProblem.NotUnderstood("built-in stream key")
            decrypt = decrypter(md5("$nonce:$password".toByteArray()), md5("$USER:$nonce".toByteArray()))

            val ask = """{"params":{"preview":{"audio":["default"],"channels":[0],"resolutions":["${if (hd) "HD" else "VGA"}"]},"method":"get"},"seq":1,"type":"request"}""".toByteArray()
            out.write("--$CLIENT_BOUNDARY\r\nContent-Type: application/json\r\nContent-Length: ${ask.size}\r\n\r\n".toByteArray())
            out.write(ask)
            out.write("\r\n".toByteArray())
            out.flush()
            return this
        } catch (e: StreamProblem) {
            close()
            throw e
        } catch (e: IOException) {
            close()
            throw if (closed) StreamProblem.Ended() else StreamProblem.Unreachable()
        }
    }

    /** The decrypted transport stream. Ends with [StreamProblem.Ended] when the camera stops sending. */
    fun stream(): InputStream = object : InputStream() {
        private var chunk = ByteArray(0)
        private var at = 0

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (at >= chunk.size) {
                chunk = nextVideoPart() ?: return -1
                at = 0
            }
            val n = minOf(len, chunk.size - at)
            System.arraycopy(chunk, at, b, off, n)
            at += n
            return n
        }
    }

    /** The next decrypted `video/mp2t` part; other parts (the JSON answers, audio-less keep-alives) are skipped. */
    private fun nextVideoPart(): ByteArray? {
        val inp = input ?: return null
        try {
            while (true) {
                val headers = readPartHeaders(inp) ?: return null
                val size = headers["content-length"]?.trim()?.toIntOrNull() ?: throw StreamProblem.NotUnderstood("part without a length")
                if (size < 0 || size > MAX_PART) throw StreamProblem.NotUnderstood("part of $size bytes")
                val body = ByteArray(size)
                readFully(inp, body)
                if (headers["content-type"]?.startsWith("video/mp2t") != true) continue
                if (size == 0) continue
                return decrypt!!(body)
            }
        } catch (e: StreamProblem) {
            throw e
        } catch (e: IOException) {
            if (closed) return null
            throw StreamProblem.Ended()
        }
    }

    override fun close() {
        closed = true
        runCatching { socket?.close() }
    }

    private fun writeRequest(out: OutputStream, authorization: String?) {
        val sb = StringBuilder("POST $PATH HTTP/1.1\r\nHost: $host:$port\r\nUser-Agent: TapoCtrl\r\nContent-Type: multipart/mixed; boundary=$CLIENT_BOUNDARY\r\n")
        if (authorization != null) sb.append("Authorization: $authorization\r\n") else sb.append("Content-Length: 0\r\n")
        sb.append("\r\n")
        out.write(sb.toString().toByteArray(Charsets.ISO_8859_1))
        out.flush()
    }

    private class Response(val status: Int, val headers: Map<String, String>)

    /** Status line and headers; a body announced with Content-Length (the 401's page) is read and dropped. */
    private fun readResponse(inp: InputStream): Response {
        val status = readLine(inp)?.split(' ')?.getOrNull(1)?.toIntOrNull() ?: throw StreamProblem.NotUnderstood("no HTTP answer")
        val headers = readHeaders(inp)
        if (status != 200) headers["content-length"]?.trim()?.toIntOrNull()?.takeIf { it in 1..MAX_PART }?.let { readFully(inp, ByteArray(it)) }
        return Response(status, headers)
    }

    /** Skips to the next part's boundary line and reads its headers; null at the end of the stream. */
    private fun readPartHeaders(inp: InputStream): Map<String, String>? {
        while (true) {
            val line = readLine(inp) ?: return null
            if (line.startsWith("--$DEVICE_BOUNDARY")) {
                if (line.endsWith("--") && line.length > DEVICE_BOUNDARY.length + 2) return null
                return readHeaders(inp)
            }
        }
    }

    private fun readHeaders(inp: InputStream): Map<String, String> {
        val h = HashMap<String, String>()
        while (true) {
            val line = readLine(inp) ?: throw EOFException()
            if (line.isEmpty()) return h
            val i = line.indexOf(':')
            if (i > 0) h[line.substring(0, i).trim().lowercase()] = line.substring(i + 1).trim()
        }
    }

    private fun readLine(inp: InputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val c = inp.read()
            if (c < 0) return if (sb.isEmpty()) null else sb.toString()
            if (c == '\n'.code) return sb.toString().trimEnd('\r')
            if (sb.length > 8192) throw StreamProblem.NotUnderstood("line too long")
            sb.append(c.toChar())
        }
    }

    private fun readFully(inp: InputStream, b: ByteArray) {
        var n = 0
        while (n < b.size) {
            val r = inp.read(b, n, b.size - n)
            if (r < 0) throw EOFException()
            n += r
        }
    }

    companion object {
        const val PORT = 8800
        const val USER = "admin"
        private const val PATH = "/stream"
        private const val CLIENT_BOUNDARY = "--client-stream-boundary--"
        private const val DEVICE_BOUNDARY = "--device-stream-boundary--"
        private const val MAX_PART = 32 shl 20

        fun md5(b: ByteArray): ByteArray = MessageDigest.getInstance("MD5").digest(b)

        private fun hexMd5(vararg parts: String): String = md5(parts.joinToString(":").toByteArray()).joinToString("") { "%02x".format(it) }

        fun between(s: String, a: String, b: String): String? {
            val i = s.indexOf(a)
            if (i < 0) return null
            val j = s.indexOf(b, i + a.length)
            return if (j < 0) null else s.substring(i + a.length, j)
        }

        /** The HTTP Digest answer (RFC 7616, MD5, qop=auth) to [challenge] for `POST /stream`. */
        fun digest(challenge: String, user: String, password: String, cnonce: String = randomHex(16)): String {
            val realm = between(challenge, "realm=\"", "\"").orEmpty()
            val nonce = between(challenge, "nonce=\"", "\"").orEmpty()
            val qop = between(challenge, "qop=\"", "\"") ?: "auth"
            val nc = "00000001"
            val response = hexMd5(hexMd5(user, realm, password), nonce, nc, cnonce, qop, hexMd5("POST", PATH))
            var h = "Digest username=\"$user\", realm=\"$realm\", nonce=\"$nonce\", uri=\"$PATH\", qop=$qop, nc=$nc, cnonce=\"$cnonce\", response=\"$response\""
            between(challenge, "opaque=\"", "\"")?.takeIf { it.isNotEmpty() }?.let { h += ", opaque=\"$it\", algorithm=MD5" }
            return h
        }

        /** AES-128-CBC with PKCS#7 padding, every part from the same IV. */
        fun decrypter(key: ByteArray, iv: ByteArray): (ByteArray) -> ByteArray {
            val k = SecretKeySpec(key, "AES")
            val v = IvParameterSpec(iv)
            return { data ->
                if (data.isEmpty() || data.size % 16 != 0) throw StreamProblem.NotUnderstood("part isn't whole blocks")
                try {
                    Cipher.getInstance("AES/CBC/PKCS5Padding").apply { init(Cipher.DECRYPT_MODE, k, v) }.doFinal(data)
                } catch (e: java.security.GeneralSecurityException) {
                    // The key didn't fit: the account's password isn't the camera's.
                    throw StreamProblem.WrongAccount()
                }
            }
        }

        private fun randomHex(bytes: Int): String = ByteArray(bytes).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    }
}
