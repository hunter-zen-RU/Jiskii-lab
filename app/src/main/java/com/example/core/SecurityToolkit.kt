package com.example.core

import org.json.JSONObject
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.log2
import kotlin.math.pow

data class SubnetInfo(
    val cidr: String,
    val networkAddress: String,
    val broadcastAddress: String,
    val subnetMask: String,
    val wildcardMask: String,
    val firstUsable: String,
    val lastUsable: String,
    val totalAddresses: Long,
    val usableHosts: Long,
)

data class HeaderAuditItem(
    val header: String,
    val value: String?,
    val status: String, // PASS, WARN, MISS
    val note: String,
)

data class PortCheckResult(
    val port: Int,
    val service: String,
    val isOpen: Boolean,
    val latencyMs: Long,
)

object SecurityToolkit {
    private val secureRandom = SecureRandom()
    private val commonPorts = listOf(
        21 to "FTP",
        22 to "SSH",
        25 to "SMTP",
        53 to "DNS",
        80 to "HTTP",
        110 to "POP3",
        143 to "IMAP",
        443 to "HTTPS",
        3000 to "Node/Dev",
        3306 to "MySQL",
        5432 to "PostgreSQL",
        6379 to "Redis",
        8080 to "HTTP-Alt",
        8443 to "HTTPS-Alt",
    )

    fun hashString(input: String, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generatePassword(length: Int = 20, includeSymbols: Boolean = true): String {
        val base = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"
        val syms = "!@#\$%^&*()-_=+[]{}?"
        val pool = if (includeSymbols) base + syms else base
        val safeLen = length.coerceIn(8, 64)
        return buildString(safeLen) {
            repeat(safeLen) {
                append(pool[secureRandom.nextInt(pool.length)])
            }
        }
    }

    fun estimateEntropyBits(password: String): Double {
        if (password.isEmpty()) return 0.0
        var charset = 0
        if (password.any { it.isLowerCase() }) charset += 26
        if (password.any { it.isUpperCase() }) charset += 26
        if (password.any { it.isDigit() }) charset += 10
        if (password.any { !it.isLetterOrDigit() }) charset += 33
        return if (charset == 0) 0.0 else password.length * log2(charset.toDouble())
    }

    fun strengthLabel(bits: Double): String = when {
        bits < 28 -> "Very Weak"
        bits < 45 -> "Weak"
        bits < 60 -> "Moderate"
        bits < 80 -> "Strong"
        else -> "Very Strong"
    }

    fun decodeJwt(token: String): Result<Pair<String, String>> = runCatching {
        val clean = token.trim().removePrefix("Bearer ").trim()
        val parts = clean.split(".")
        require(parts.size >= 2) { "JWT must contain at least header.payload" }
        val headerRaw = String(java.util.Base64.getUrlDecoder().decode(padBase64Url(parts[0])), Charsets.UTF_8)
        val payloadRaw = String(java.util.Base64.getUrlDecoder().decode(padBase64Url(parts[1])), Charsets.UTF_8)
        val prettyHeader = JSONObject(headerRaw).toString(2)
        val prettyPayload = JSONObject(payloadRaw).toString(2)
        prettyHeader to prettyPayload
    }

    private fun padBase64Url(input: String): String {
        val rem = input.length % 4
        return if (rem == 0) input else input + "=".repeat(4 - rem)
    }

    fun calculateSubnet(cidrInput: String): Result<SubnetInfo> = runCatching {
        val clean = cidrInput.trim()
        val parts = clean.split("/")
        require(parts.size == 2) { "Use IPv4 CIDR format e.g. 192.168.1.0/24" }
        val prefix = parts[1].toInt()
        require(prefix in 0..32) { "Prefix must be 0..32" }
        val octets = parts[0].split(".").map { it.toInt() }
        require(octets.size == 4 && octets.all { it in 0..255 }) { "Invalid IPv4 address" }

        val ipInt = (octets[0].toLong() shl 24) or
            (octets[1].toLong() shl 16) or
            (octets[2].toLong() shl 8) or
            octets[3].toLong()
        val mask = if (prefix == 0) 0L else ((0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL)
        val wildcard = mask.inv() and 0xFFFFFFFFL
        val network = ipInt and mask
        val broadcast = network or wildcard
        val total = 2.0.pow(32 - prefix).toLong()
        val usable = when {
            prefix >= 31 -> total
            else -> (total - 2).coerceAtLeast(0L)
        }
        val first = if (prefix >= 31) network else network + 1
        val last = if (prefix >= 31) broadcast else broadcast - 1

        SubnetInfo(
            cidr = "${longToIp(network)}/$prefix",
            networkAddress = longToIp(network),
            broadcastAddress = longToIp(broadcast),
            subnetMask = longToIp(mask),
            wildcardMask = longToIp(wildcard),
            firstUsable = longToIp(first),
            lastUsable = longToIp(last),
            totalAddresses = total,
            usableHosts = usable,
        )
    }

    private fun longToIp(v: Long): String =
        "${(v shr 24) and 0xFF}.${(v shr 16) and 0xFF}.${(v shr 8) and 0xFF}.${v and 0xFF}"

    fun checkSinglePort(host: String, port: Int, timeoutMs: Int = 700): PortCheckResult {
        val service = commonPorts.firstOrNull { it.first == port }?.second ?: "TCP/$port"
        val t0 = System.currentTimeMillis()
        val open = runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host.trim(), port), timeoutMs)
            }
            true
        }.getOrDefault(false)
        val dt = System.currentTimeMillis() - t0
        return PortCheckResult(port = port, service = service, isOpen = open, latencyMs = dt)
    }

    fun probeCommonPorts(host: String): List<PortCheckResult> {
        val resolvedHost = runCatching { InetAddress.getByName(host.trim()).hostAddress ?: host.trim() }
            .getOrDefault(host.trim())
        return commonPorts.map { (port, _) -> checkSinglePort(resolvedHost, port, timeoutMs = 450) }
    }

    fun auditSecurityHeaders(headersMap: Map<String, String>): List<HeaderAuditItem> {
        val ci = headersMap.entries.associate { it.key.lowercase() to it.value }
        return listOf(
            checkHeader(ci, "strict-transport-security", "HSTS", "Enforces HTTPS connections"),
            checkHeader(ci, "content-security-policy", "CSP", "Mitigates XSS & injection"),
            checkHeader(ci, "x-frame-options", "X-Frame-Options", "Protects against clickjacking"),
            checkHeader(ci, "x-content-type-options", "X-Content-Type-Options", "Prevents MIME sniffing"),
            checkHeader(ci, "referrer-policy", "Referrer-Policy", "Controls referrer leakage"),
            checkHeader(ci, "permissions-policy", "Permissions-Policy", "Restricts browser APIs"),
        )
    }

    private fun checkHeader(map: Map<String, String>, key: String, label: String, note: String): HeaderAuditItem {
        val v = map[key]
        return HeaderAuditItem(
            header = label,
            value = v,
            status = if (!v.isNullOrBlank()) "PASS" else "MISS",
            note = note,
        )
    }
}
