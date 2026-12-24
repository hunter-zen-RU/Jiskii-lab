package com.example.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.HeaderAuditItem
import com.example.core.PortCheckResult
import com.example.core.SecurityToolkit
import com.example.core.SubnetInfo
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.util.Base64
import java.util.concurrent.TimeUnit

private val netlabHttpClient = OkHttpClient.Builder()
    .connectTimeout(6, TimeUnit.SECONDS)
    .readTimeout(6, TimeUnit.SECONDS)
    .build()

@Composable
fun NetLabApp(viewModel: JiskiiViewModel) {
    val shell = LocalJiskiiColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=Net, 1=Crypto/JWT, 2=CIDR/Regex/Pass, 3=Audit

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Shield, null, tint = shell.terminalGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("NetLab Security & Dev Toolkit", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Authorized testing, network diagnostics & defensive crypto",
                    style = MaterialTheme.typography.labelSmall,
                    color = shell.accent,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = activeTab == 0, onClick = { activeTab = 0 }, label = { Text("Net & Headers") }, modifier = Modifier.testTag("netlab_tab_net"))
            FilterChip(selected = activeTab == 1, onClick = { activeTab = 1 }, label = { Text("Crypto & JWT") }, modifier = Modifier.testTag("netlab_tab_crypto"))
            FilterChip(selected = activeTab == 2, onClick = { activeTab = 2 }, label = { Text("CIDR / Pass / Regex") }, modifier = Modifier.testTag("netlab_tab_tools"))
            FilterChip(selected = activeTab == 3, onClick = { activeTab = 3 }, label = { Text("Device Audit") }, modifier = Modifier.testTag("netlab_tab_audit"))
        }

        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (activeTab) {
                0 -> NetworkProbeTab(viewModel)
                1 -> CryptoJwtTab(viewModel)
                2 -> CidrRegexPassTab(viewModel)
                3 -> DeviceAuditTab(viewModel)
            }
        }
    }
}

@Composable
private fun NetworkProbeTab(viewModel: JiskiiViewModel) {
    val shell = LocalJiskiiColors.current
    val scope = rememberCoroutineScope()
    var targetInput by remember { mutableStateOf("example.com") }
    var busy by remember { mutableStateOf(false) }
    var dnsSummary by remember { mutableStateOf("") }
    var httpStatus by remember { mutableStateOf("") }
    var headerAudit by remember { mutableStateOf<List<HeaderAuditItem>>(emptyList()) }
    var portResults by remember { mutableStateOf<List<PortCheckResult>>(emptyList()) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = targetInput,
            onValueChange = { targetInput = it },
            label = { Text("Authorized host or URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("netlab_host_input"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val host = targetInput.trim().removePrefix("https://").removePrefix("http://").substringBefore("/")
                    if (host.isBlank()) return@Button
                    busy = true
                    dnsSummary = ""
                    headerAudit = emptyList()
                    scope.launch {
                        val url = if (targetInput.startsWith("http")) targetInput.trim() else "https://$host"
                        val (dnsText, statusText, auditList) = withContext(Dispatchers.IO) {
                            val dns = runCatching {
                                val t0 = System.currentTimeMillis()
                                val addrs = InetAddress.getAllByName(host)
                                val dt = System.currentTimeMillis() - t0
                                "DNS (${dt}ms):\n" + addrs.joinToString("\n") { "  ${it.hostAddress}" }
                            }.getOrElse { "DNS Error: ${it.message}" }

                            var status = ""
                            var audit = emptyList<HeaderAuditItem>()
                            runCatching {
                                val t0 = System.currentTimeMillis()
                                val req = Request.Builder().url(url).header("User-Agent", "jiskii-netlab/1.0").build()
                                netlabHttpClient.newCall(req).execute().use { resp ->
                                    val dt = System.currentTimeMillis() - t0
                                    status = "HTTP ${resp.code} ${resp.message} (${dt}ms) • Proto: ${resp.protocol}"
                                    val hMap = resp.headers.names().associateWith { resp.header(it).orEmpty() }
                                    audit = SecurityToolkit.auditSecurityHeaders(hMap)
                                }
                            }.onFailure {
                                status = "HTTP Error: ${it.message}"
                            }
                            Triple(dns, status, audit)
                        }
                        dnsSummary = dnsText
                        httpStatus = statusText
                        headerAudit = auditList
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = shell.accent, contentColor = Color(0xFF061018)),
                modifier = Modifier.weight(1f).testTag("netlab_audit_button"),
            ) {
                Icon(Icons.Rounded.Dns, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("DNS & Headers")
            }
            OutlinedButton(
                onClick = {
                    val host = targetInput.trim().removePrefix("https://").removePrefix("http://").substringBefore("/").substringBefore(":")
                    if (host.isBlank()) return@OutlinedButton
                    busy = true
                    portResults = emptyList()
                    scope.launch {
                        val res = withContext(Dispatchers.IO) { SecurityToolkit.probeCommonPorts(host) }
                        portResults = res
                        busy = false
                        val openCount = res.count { it.isOpen }
                        viewModel.pushNotification(
                            appName = "NetLab",
                            title = "Port check complete ($host)",
                            body = "$openCount / ${res.size} common service ports open.",
                            accentHex = 0xFF10B981,
                            iconKey = "shield",
                        )
                    }
                },
                modifier = Modifier.weight(1f).testTag("netlab_port_button"),
            ) {
                Icon(Icons.Rounded.Radar, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Port Check")
            }
        }

        if (busy) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = shell.accent)
                Text("Running authorized probe...", style = MaterialTheme.typography.labelSmall)
            }
        }

        if (dnsSummary.isNotBlank() || httpStatus.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(shell.terminalBg)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (dnsSummary.isNotBlank()) Text(dnsSummary, fontFamily = MonoFontFamily, fontSize = 11.sp, color = Color(0xFF38BDF8))
                if (httpStatus.isNotBlank()) Text(httpStatus, fontFamily = MonoFontFamily, fontSize = 11.sp, color = shell.terminalGreen)
            }
        }

        if (headerAudit.isNotEmpty()) {
            val score = headerAudit.count { it.status == "PASS" }
            Text("Security Headers ($score/${headerAudit.size} present)", style = MaterialTheme.typography.labelMedium, color = shell.accent)
            headerAudit.forEach { item ->
                val badgeColor = if (item.status == "PASS") shell.terminalGreen else Color(0xFFF59E0B)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        item.status,
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = badgeColor,
                        modifier = Modifier.width(42.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.header, style = MaterialTheme.typography.titleSmall)
                        Text(item.value ?: item.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }

        if (portResults.isNotEmpty()) {
            Text("Common Ports (Open first)", style = MaterialTheme.typography.labelMedium, color = shell.accent)
            portResults.sortedByDescending { it.isOpen }.forEach { r ->
                val col = if (r.isOpen) shell.terminalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (r.isOpen) shell.terminalGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (r.isOpen) "OPEN " else "CLSD ",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = col,
                    )
                    Text("${r.port}", fontFamily = MonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(52.dp))
                    Text(r.service, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("${r.latencyMs}ms", fontFamily = MonoFontFamily, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CryptoJwtTab(viewModel: JiskiiViewModel) {
    val context = LocalContext.current
    val shell = LocalJiskiiColors.current
    var inputText by remember { mutableStateOf("jiskii-1.0.0-strap") }
    var outputText by remember { mutableStateOf("") }
    var jwtInput by remember { mutableStateOf("") }
    var jwtOutput by remember { mutableStateOf("") }

    fun copy(txt: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("jiskii-netlab", txt))
        viewModel.showToast("Copied to clipboard")
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("Plaintext / Base64 input") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("MD5", "SHA-1", "SHA-256", "SHA-512").forEach { algo ->
                FilterChip(
                    selected = false,
                    onClick = { outputText = "$algo:\n${SecurityToolkit.hashString(inputText, algo)}" },
                    label = { Text(algo) },
                )
            }
            FilterChip(
                selected = false,
                onClick = { outputText = "Base64 Enc:\n${Base64.getEncoder().encodeToString(inputText.toByteArray())}" },
                label = { Text("B64 Enc") },
            )
            FilterChip(
                selected = false,
                onClick = {
                    outputText = runCatching {
                        "Base64 Dec:\n${String(Base64.getDecoder().decode(inputText.trim()))}"
                    }.getOrElse { "Invalid Base64" }
                },
                label = { Text("B64 Dec") },
            )
            FilterChip(
                selected = false,
                onClick = {
                    outputText = "Hex:\n${inputText.toByteArray().joinToString("") { "%02x".format(it) }}"
                },
                label = { Text("Hex") },
            )
        }
        if (outputText.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(shell.terminalBg)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(outputText, fontFamily = MonoFontFamily, fontSize = 11.sp, color = shell.accent, modifier = Modifier.weight(1f))
                IconButton(onClick = { copy(outputText) }) {
                    Icon(Icons.Rounded.ContentCopy, "Copy", tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Key, null, tint = shell.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Offline JWT Decoder", style = MaterialTheme.typography.titleSmall)
        }
        OutlinedTextField(
            value = jwtInput,
            onValueChange = { jwtInput = it },
            placeholder = { Text("eyJhbGciOiJIUzI1NiIs...") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = {
                jwtOutput = SecurityToolkit.decodeJwt(jwtInput)
                    .map { (h, p) -> "HEADER:\n$h\n\nPAYLOAD:\n$p" }
                    .getOrElse { "Decode error: ${it.message}" }
            },
        ) {
            Text("Decode Locally")
        }
        if (jwtOutput.isNotBlank()) {
            Text(
                jwtOutput,
                fontFamily = MonoFontFamily,
                fontSize = 10.5.sp,
                color = Color(0xFFA7F3D0),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(shell.terminalBg)
                    .padding(10.dp),
            )
        }
    }
}

@Composable
private fun CidrRegexPassTab(viewModel: JiskiiViewModel) {
    val shell = LocalJiskiiColors.current
    var cidrInput by remember { mutableStateOf("192.168.1.0/24") }
    var subnet by remember { mutableStateOf<SubnetInfo?>(null) }
    var subnetErr by remember { mutableStateOf("") }

    var pwLen by remember { mutableFloatStateOf(20f) }
    var generatedPw by remember { mutableStateOf(SecurityToolkit.generatePassword(20)) }
    val entropy = remember(generatedPw) { SecurityToolkit.estimateEntropyBits(generatedPw) }

    var regexPattern by remember { mutableStateOf("""\b\d{1,3}(\.\d{1,3}){3}\b""") }
    var regexSample by remember { mutableStateOf("Host 10.0.0.14 reached gateway 192.168.1.1") }
    val regexMatches = remember(regexPattern, regexSample) {
        runCatching { Regex(regexPattern).findAll(regexSample).map { it.value }.toList() }.getOrDefault(emptyList())
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // CIDR calculator
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lan, null, tint = shell.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("CIDR Subnet Calculator", style = MaterialTheme.typography.titleSmall)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = cidrInput,
                onValueChange = { cidrInput = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    SecurityToolkit.calculateSubnet(cidrInput)
                        .onSuccess { subnet = it; subnetErr = "" }
                        .onFailure { subnetErr = it.message ?: "Invalid CIDR"; subnet = null }
                },
            ) { Text("Calc") }
        }
        if (subnetErr.isNotBlank()) Text(subnetErr, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF43F5E))
        subnet?.let { s ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(shell.terminalBg)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("CIDR:      ${s.cidr}", fontFamily = MonoFontFamily, fontSize = 11.sp, color = shell.accent)
                Text("Netmask:   ${s.subnetMask}  (wild ${s.wildcardMask})", fontFamily = MonoFontFamily, fontSize = 10.5.sp, color = Color(0xFFE2E8F0))
                Text("Broadcast: ${s.broadcastAddress}", fontFamily = MonoFontFamily, fontSize = 10.5.sp, color = Color(0xFFE2E8F0))
                Text("Usable:    ${s.firstUsable} – ${s.lastUsable} (${s.usableHosts} hosts)", fontFamily = MonoFontFamily, fontSize = 10.5.sp, color = shell.terminalGreen)
            }
        }

        // Password Generator & Entropy
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Password, null, tint = shell.terminalGreen, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Password Entropy & CSPRNG (${pwLen.toInt()} chars)", style = MaterialTheme.typography.titleSmall)
        }
        Slider(
            value = pwLen,
            onValueChange = { pwLen = it },
            valueRange = 8f..48f,
            colors = SliderDefaults.colors(thumbColor = shell.terminalGreen, activeTrackColor = shell.terminalGreen),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(shell.terminalBg)
                .clickable {
                    generatedPw = SecurityToolkit.generatePassword(pwLen.toInt())
                    viewModel.showToast("Generated new CSPRNG password")
                }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(generatedPw, fontFamily = MonoFontFamily, fontSize = 12.sp, color = shell.terminalGreen, modifier = Modifier.weight(1f))
            Text("${entropy.toInt()}b", fontFamily = MonoFontFamily, fontSize = 11.sp, color = shell.accent)
        }
        LinearProgressIndicator(
            progress = { (entropy / 128.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
            color = if (entropy >= 60) shell.terminalGreen else Color(0xFFF59E0B),
        )
        Text("Strength: ${SecurityToolkit.strengthLabel(entropy)} (~${entropy.toInt()} bits entropy) • Tap password to regenerate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        // Regex tester
        Text("Live Regex Tester (${regexMatches.size} match)", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(value = regexPattern, onValueChange = { regexPattern = it }, label = { Text("Pattern") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = regexSample, onValueChange = { regexSample = it }, label = { Text("Sample text") }, modifier = Modifier.fillMaxWidth())
        if (regexMatches.isNotEmpty()) {
            Text("Matches: ${regexMatches.joinToString(", ")}", fontFamily = MonoFontFamily, fontSize = 11.sp, color = shell.accent)
        }
    }
}

@Composable
private fun DeviceAuditTab(viewModel: JiskiiViewModel) {
    val shell = LocalJiskiiColors.current
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val tags = Build.TAGS ?: "unknown"
    val isReleaseKeys = tags.contains("release-keys", ignoreCase = true)
    val patchLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "N/A"
    val hasVpn = telemetry.networkType.equals("VPN", ignoreCase = true)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Security, null, tint = shell.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Local Device Security Posture", style = MaterialTheme.typography.titleSmall)
        }

        AuditRow("Build Signing", tags, if (isReleaseKeys) "OK" else "DEV", if (isReleaseKeys) shell.terminalGreen else Color(0xFFF59E0B))
        AuditRow("Android Security Patch", patchLevel, "INFO", shell.accent)
        AuditRow("OS / API Level", "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})", "INFO", shell.accent)
        AuditRow("Network Transport", "${telemetry.networkType} (${telemetry.localIp})", if (hasVpn) "VPN" else "STD", if (hasVpn) shell.terminalGreen else MaterialTheme.colorScheme.onSurfaceVariant)
        AuditRow("CPU / ABI", "${telemetry.cpuCores} cores • ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}", "INFO", shell.accent)
        AuditRow("Memory Usage", "${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB", "LIVE", shell.terminalGreen)
        AuditRow("Storage Available", "${telemetry.storageFreeMb} / ${telemetry.storageTotalMb} MB", "LIVE", shell.terminalGreen)
    }
}

@Composable
private fun AuditRow(label: String, value: String, badge: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(value, fontFamily = MonoFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(badge, fontFamily = MonoFontFamily, fontSize = 10.sp, color = accent)
    }
}
