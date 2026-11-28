package com.mw305r.control.net

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** XOR based obfuscation used by the stock MW305R web UI. */
object XorCodec {
    private const val ORG_KEY = "RDpbLfCPsJZ7fiv"
    private const val ORG_DIC =
        "yLwVl0zKqws7LgKPRQ84Mdt708T1qQ3Ha7xv3H7NyU84p21BriUWBU43odz3iP4rBL3cD02KZciXTysVXiV8" +
        "ngg6vL48rPJyAUw0HurW20xqxv9aYb4M9wK1Ae0wlro510qXeU07kV57fQMc8L6aLgMLwygtc0F10a0Dg70T" +
        "OoouyFhdysuRMO51yY5ZlOZZLEal1h0t9YQW0Ko7oBwmCAHoic4HYbUyVeU3sfQ1xtXcPcf1aT303wAQhv66qzW"

    fun encode(a: String, b: String, dic: String): String {
        val out = StringBuilder(maxOf(a.length, b.length))
        for (i in 0 until maxOf(a.length, b.length)) {
            val cl: Int
            val cr: Int
            when {
                i >= a.length -> { cl = 187; cr = b[i].code }
                i >= b.length -> { cl = a[i].code; cr = 187 }
                else -> { cl = a[i].code; cr = b[i].code }
            }
            out.append(dic[(cl xor cr) % dic.length])
        }
        return out.toString()
    }

    fun orgAuth(pwd: String): String = encode(pwd, ORG_KEY, ORG_DIC)
}

class RouterException(message: String) : IOException(message)

data class Block(val id: Int) {
    val scalars = linkedMapOf<String, String>()
    val arrays = linkedMapOf<String, LinkedHashMap<Int, String>>()

    fun str(name: String): String = scalars[name] ?: ""
    fun int(name: String): Int = str(name).toIntOrNull() ?: 0
    fun bool(name: String): Boolean = str(name) == "1"
    fun arr(name: String): Map<Int, String> = arrays[name] ?: emptyMap()

    fun allStrings(name: String): List<String> =
        (0 until (arr(name).keys.maxOrNull()?.plus(1) ?: 0)).map { arr(name)[it] ?: "" }
}

/**
 * Minimal TDDP client (the same protocol the MW305R admin page uses).
 * All calls are blocking; use them from Dispatchers.IO.
 */
class RouterClient(
    var host: String = "192.168.1.1",
    var password: String = "",
    private val timeoutMs: Int = 8000,
) {
    @Volatile
    private var session: String? = null
    private val lock = Any()

    val isLoggedIn: Boolean get() = session != null

    fun login(pwd: String? = null) {
        if (pwd != null) password = pwd
        session = null
        val (err, data) = post(CODE_READ, ByteArray(0))
        if (err != ERR_UNAUTH) throw RouterException("Unexpected reply (errno=$err)")
        val lines = data.split("\r\n")
        if (lines.size < 4) throw RouterException("Bad login challenge")
        val key = lines[2]
        val dic = lines[3]
        val step1 = XorCodec.orgAuth(password)
        session = XorCodec.encode(key, step1, dic)
        val (authErr, _) = post(CODE_AUTH, ByteArray(0))
        if (authErr != ERR_OK) {
            session = null
            throw RouterException("Wrong password")
        }
    }

    fun logout() {
        if (session != null) {
            try { post(CODE_LOGOUT, ByteArray(0)) } catch (_: Exception) { }
        }
        session = null
    }

    fun read(vararg ids: Int): List<Block> = read(ids.toList())

    fun read(ids: List<Int>): List<Block> {
        ensureLogin()
        val (err, data) = post(CODE_READ, ids.joinToString("#").toByteArray())
        if (err == ERR_UNAUTH) {
            login()
            return read(ids)
        }
        if (err != ERR_OK) fail("Read", err)
        return parseBlocks(data)
    }

    fun write(blockId: Int, fields: Map<String, Any?>) {
        ensureLogin()
        val sb = StringBuilder("id ").append(blockId).append("\r\n")
        for ((name, value) in fields) {
            when (value) {
                null -> Unit
                is Map<*, *> -> value.forEach { (idx, v) ->
                    sb.append(name).append(' ').append(idx).append(' ').append(enc(v.toString())).append("\r\n")
                }
                is Iterable<*> -> value.forEachIndexed { idx, v ->
                    sb.append(name).append(' ').append(idx).append(' ').append(enc(v.toString())).append("\r\n")
                }
                else -> sb.append(name).append(' ').append(enc(value.toString())).append("\r\n")
            }
        }
        val (err, _) = post(CODE_WRITE, sb.toString().toByteArray())
        if (err == ERR_UNAUTH) { login(); return write(blockId, fields) }
        if (err != ERR_OK) fail("Save", err)
    }

    fun instr(command: String): String {
        ensureLogin()
        val (err, data) = post(CODE_INSTRUCT, command.toByteArray())
        if (err == ERR_UNAUTH) { login(); return instr(command) }
        if (err != ERR_OK) fail("Command", err)
        return data
    }

    fun reboot() {
        ensureLogin()
        val (err, _) = post(CODE_REBOOT, ByteArray(0))
        if (err != ERR_OK) fail("Reboot", err)
    }

    fun changePassword(oldPwd: String, newPwd: String) {
        ensureLogin()
        val oldHash = XorCodec.orgAuth(oldPwd)
        val newHash = XorCodec.orgAuth(newPwd)
        val (err, _) = post(CODE_CHGPWD, newHash.toByteArray(), extraQuery = "&auth=${enc(oldHash)}")
        if (err != ERR_OK) fail("Password change", err)
        password = newPwd
    }

    private fun ensureLogin() {
        if (session == null) login()
    }

    private fun fail(action: String, errno: Int): Nothing =
        throw RouterException("$action failed — ${errorText(errno)}")

    private fun post(code: Int, body: ByteArray, asyn: Int = 0, extraQuery: String = ""): Pair<Int, String> =
        synchronized(lock) {
            val url = buildString {
                append("http://").append(host).append("/?code=").append(code)
                append("&asyn=").append(asyn)
                append(extraQuery)
                session?.let { append("&id=").append(enc(it)) }
            }
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "text/plain")
                setRequestProperty("Connection", "close")
            }
            try {
                conn.outputStream.use { it.write(body) }
                val stream = if (conn.responseCode >= 400) conn.errorStream else conn.inputStream
                val text = (stream?.bufferedReader()?.readText() ?: "")
                val cut = text.indexOf("\r\n")
                if (cut < 0) return@synchronized 0 to text
                val errno = text.substring(0, cut).trim().toIntOrNull() ?: 0
                errno to text.substring(cut + 2)
            } catch (e: IOException) {
                throw RouterException("Router ${host} unreachable")
            } finally {
                conn.disconnect()
            }
        }

    companion object {
        const val CODE_INSTRUCT = 0
        const val CODE_WRITE = 1
        const val CODE_READ = 2
        const val CODE_RESET = 5
        const val CODE_REBOOT = 6
        const val CODE_AUTH = 7
        const val CODE_CHGPWD = 10
        const val CODE_LOGOUT = 11

        const val ERR_OK = 0
        const val ERR_UNAUTH = 7

        private fun enc(s: String): String =
            URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        fun errorText(errno: Int): String = when (errno) {
            1 -> "router is out of memory"
            2, 3 -> "invalid value"
            6 -> "operation not allowed"
            9 -> "invalid command"
            23 -> "router system error"
            26, 131 -> "invalid IP address"
            27 -> "invalid subnet mask"
            28 -> "invalid gateway"
            30 -> "gateway unreachable"
            32 -> "invalid MAC address"
            33 -> "entry already exists"
            34 -> "entry does not exist"
            35 -> "entry conflicts with another"
            36 -> "table is full"
            37 -> "table is empty"
            38, 122 -> "invalid port"
            39 -> "port is reserved"
            40 -> "invalid protocol"
            45 -> "invalid time"
            46 -> "invalid primary DNS"
            47 -> "invalid secondary DNS"
            48 -> "invalid data"
            49 -> "invalid lease time"
            50 -> "invalid address pool"
            54 -> "router is busy, try again"
            70 -> "invalid Wi-Fi name length"
            77 -> "Wi-Fi password must be 8–63 characters"
            95 -> "invalid Wi-Fi password"
            97 -> "invalid speed limit"
            112 -> "password must be 6–15 characters"
            113 -> "password has invalid characters"
            114 -> "new password must be different"
            120 -> "current password is incorrect"
            123 -> "name is too long"
            124 -> "invalid password length"
            134 -> "invalid password"
            137 -> "address pool is outside the LAN subnet"
            else -> "router error $errno"
        }

        fun parseBlocks(text: String): List<Block> {
            val blocks = mutableListOf<Block>()
            var cur: Block? = null
            for (line in text.split("\r\n")) {
                if (line.isEmpty()) continue
                val parts = line.split(" ", limit = 3)
                if (parts.size == 2 && parts[0] == "id") {
                    cur = Block(parts[1].toIntOrNull() ?: -1)
                    blocks.add(cur)
                    continue
                }
                val b = cur ?: continue
                when (parts.size) {
                    2 -> b.scalars[parts[0]] = decode(parts[1])
                    3 -> {
                        val idx = parts[1].toIntOrNull() ?: continue
                        b.arrays.getOrPut(parts[0]) { LinkedHashMap() }[idx] = decode(parts[2])
                    }
                }
            }
            return blocks
        }

        private fun decode(s: String): String =
            try { java.net.URLDecoder.decode(s, "UTF-8") } catch (_: Exception) { s }
    }
}
