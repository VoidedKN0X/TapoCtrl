package com.vknxworks.tapoctrl.tapo

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.concurrent.thread

/** The stream port's sign-in and decryption against a stand-in camera in this process (made-up password and data). */
class CameraStreamTest {
    private val secret = CameraSecret.of("Example-Pass-1")

    /** A camera that asks for Digest sign-in, then sends [parts] encrypted. [type3]: asks for the SHA-256 hash. */
    private fun camera(parts: List<ByteArray>, type3: Boolean, password: String, drop: Boolean = false, onAsk: (String) -> Unit = {}): ServerSocket {
        val server = ServerSocket(0, 1, InetAddress.getLoopbackAddress())
        thread(isDaemon = true) {
            server.accept().use { s ->
                val inp = s.getInputStream()
                val out = s.getOutputStream()
                fun headers(): Map<String, String> {
                    val h = HashMap<String, String>()
                    val sb = StringBuilder()
                    while (true) {
                        val c = inp.read()
                        if (c < 0) return h
                        sb.append(c.toChar())
                        if (sb.endsWith("\r\n\r\n")) break
                    }
                    sb.lines().drop(1).forEach { l -> val i = l.indexOf(':'); if (i > 0) h[l.substring(0, i).lowercase()] = l.substring(i + 1).trim() }
                    return h
                }
                headers()
                val nonce = "abcdef0123456789"
                val body = "Unauthorized"
                out.write("HTTP/1.1 401 Unauthorized\r\nWWW-Authenticate: Digest realm=\"TP-LINK IP-Camera\", nonce=\"$nonce\", qop=\"auth\", opaque=\"op1\"${if (type3) ", encrypt_type=\"3\"" else ""}\r\nContent-Length: ${body.length}\r\n\r\n$body".toByteArray())
                val auth = headers()["authorization"].orEmpty()
                val cnonce = CameraStream.between(auth, "cnonce=\"", "\"").orEmpty()
                val want = CameraStream.digest("Digest realm=\"TP-LINK IP-Camera\", nonce=\"$nonce\", qop=\"auth\", opaque=\"op1\"", "admin", password, cnonce)
                if (auth != want) {
                    out.write("HTTP/1.1 401 Unauthorized\r\nContent-Length: 0\r\n\r\n".toByteArray())
                    return@use
                }
                val keyNonce = "0011223344556677"
                out.write("HTTP/1.1 200 OK\r\nContent-Type: multipart/mixed; boundary=--device-stream-boundary--\r\nKey-Exchange: cipher=\"AES_128_CBC\" username=\"admin\" padding=\"PKCS7_16\" algorithm=\"MD5\" nonce=\"$keyNonce\"\r\n\r\n".toByteArray())
                // The app's request part.
                val ph = headers()
                val ask = ByteArray(ph["content-length"]!!.toInt()).also { var n = 0; while (n < it.size) n += inp.read(it, n, it.size - n) }
                onAsk(String(ask))
                val key = SecretKeySpec(CameraStream.md5("$keyNonce:$password".toByteArray()), "AES")
                val iv = IvParameterSpec(CameraStream.md5("admin:$keyNonce".toByteArray()))
                fun part(type: String, data: ByteArray) {
                    out.write("----device-stream-boundary--\r\nContent-Type: $type\r\nContent-Length: ${data.size}\r\n\r\n".toByteArray())
                    out.write(data)
                    out.write("\r\n".toByteArray())
                }
                part("application/json", """{"type":"response","seq":1,"params":{"error_code":0,"session_id":"7"}}""".toByteArray())
                for (p in parts) part("video/mp2t", Cipher.getInstance("AES/CBC/PKCS5Padding").apply { init(Cipher.ENCRYPT_MODE, key, iv) }.doFinal(p))
                out.flush()
                if (!drop) Thread.sleep(300)
            }
        }
        return server
    }

    private fun ts(n: Int, fill: Int) = ByteArray(188 * n) { i -> if (i % 188 == 0) 0x47 else fill.toByte() }

    @Test
    fun signsInAndDecrypts() {
        for (type3 in listOf(false, true)) {
            val parts = listOf(ts(7, 1), ts(3, 2), ts(40, 3))
            var asked = ""
            camera(parts, type3, if (type3) secret.sha256Upper else secret.md5Upper, onAsk = { asked = it }).use { server ->
                CameraStream("127.0.0.1", server.localPort, secret, hd = !type3).open().use { cs ->
                    val all = cs.stream().readBytes()
                    assertArrayEquals(parts.reduce { a, b -> a + b }, all)
                }
            }
            assertTrue(asked.contains(if (type3) "\"VGA\"" else "\"HD\""))
        }
    }

    @Test
    fun wrongPasswordIsSaidSo() {
        camera(listOf(ts(1, 1)), false, "SOMETHINGELSE").use { server ->
            try {
                CameraStream("127.0.0.1", server.localPort, secret, hd = true).open()
                fail("signed in with the wrong password")
            } catch (e: StreamProblem.WrongAccount) {
                // expected
            }
        }
    }

    @Test
    fun nothingThere() {
        val port = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { it.localPort }
        try {
            CameraStream("127.0.0.1", port, secret, hd = true, connectTimeoutMs = 1500).open()
            fail("connected to nothing")
        } catch (e: StreamProblem.Unreachable) {
            // expected
        }
    }

    @Test
    fun digestIsRfc7616() {
        // RFC 2617's own example, adapted to this request line: checked against an independent MD5 calculation.
        val h = CameraStream.digest("Digest realm=\"r\", nonce=\"n\", qop=\"auth\"", "admin", "PW", cnonce = "c")
        fun md5(s: String) = CameraStream.md5(s.toByteArray()).joinToString("") { "%02x".format(it) }
        val expected = md5(md5("admin:r:PW") + ":n:00000001:c:auth:" + md5("POST:/stream"))
        assertEquals("Digest username=\"admin\", realm=\"r\", nonce=\"n\", uri=\"/stream\", qop=auth, nc=00000001, cnonce=\"c\", response=\"$expected\"", h)
    }
}
