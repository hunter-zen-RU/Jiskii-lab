package com.example.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.JiskiiCredits
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class TermLine(val text: String, val colorHex: Long)

private val sharedHttpClient = OkHttpClient.Builder()
    .connectTimeout(6, TimeUnit.SECONDS)
    .readTimeout(8, TimeUnit.SECONDS)
    .build()

@Composable
fun TerminalApp(
    viewModel: JiskiiViewModel,
    isDesktopMode: Boolean,
) {
    val context = LocalContext.current
    val shell = LocalJiskiiColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val apps by viewModel.allApps.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()

    val fs = viewModel.container.workspaceFs
    var currentDir by remember { mutableStateOf<File>(fs.rootDir) }
    var command by remember { mutableStateOf("") }
    val history = remember { mutableStateListOf<String>() }
    var historyCursor by remember { mutableIntStateOf(-1) }
    val lines = remember {
        mutableStateListOf(
            TermLine("┌──(${settings.shellUser}@${settings.shellHostname})-[~]", 0xFF10B981),
            TermLine("│ jiskii-sh ${JiskiiCredits.VERSION}  •  ${JiskiiCredits.PACKAGE_CODE}", 0xFF00D2FF),
            TermLine("│ Type 'help' for dev & debug commands, or 'neofetch'.", 0xFF94A3B8),
            TermLine("└───────────────────────────────────────────────", 0xFF10B981),
        )
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    fun emit(text: String, colorHex: Long = 0xFFE2E8F0) {
        text.lines().forEach { lines.add(TermLine(it, colorHex)) }
        while (lines.size > 400) lines.removeAt(0)
    }

    fun runCmd(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        history.add(0, trimmed)
        historyCursor = -1
        val vPath = fs.toVirtualPath(currentDir)
        emit("${settings.shellUser}@${settings.shellHostname}:$vPath$ $trimmed", 0xFF00D2FF)
        viewModel.container.systemBridge.log("D", "SH", "$vPath$ $trimmed")

        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts.first().lowercase(Locale.US)
        val args = parts.drop(1)

        scope.launch {
            when (cmd) {
                "help" -> emit(
                    """
                    Files:    ls, cd <dir>, pwd, mkdir <name>, touch <f>, cat <f>, echo <t> > <f>, rm <f>, find <q>, wc <f>
                    System:   neofetch, sysinfo, secinfo, uname -a, whoami, date, uptime, free, df, battery, ps, kill <winId>
                    Network:  netstat, ifconfig, ping <host>, dns <host>, curl <url>, headers <url>, portcheck <host> <port>
                    Sec/Dev:  subnet <ip/cidr>, jwt <token>, pwgen [len], entropy <pw>, base64 <t>, b64d <b>, hex <t>, sha256 <t>, sha512 <t>, md5 <t>, json <s>
                    Shell:    logcat [clear], apps, launch <name>, credits, clear
                    """.trimIndent(),
                    0xFFA7F3D0,
                )
                "clear" -> lines.clear()
                "pwd" -> emit(fs.toVirtualPath(currentDir), 0xFFE2E8F0)
                "whoami" -> emit("${settings.shellUser} (uid=1000 jiskii-dev)", 0xFFE2E8F0)
                "date" -> emit(SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US).format(Date()), 0xFFE2E8F0)
                "uptime" -> emit("session=${telemetry.uptimeLabel}  device=${viewModel.container.systemBridge.systemBootDurationFormatted()}", 0xFFE2E8F0)
                "uname" -> emit("jiskiiOS ${JiskiiCredits.VERSION} ${settings.shellHostname} Android-${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"}", 0xFFE2E8F0)
                "credits" -> emit(
                    """
                    Project:    ${JiskiiCredits.PROJECT_NAME} (${JiskiiCredits.VERSION})
                    Code:       ${JiskiiCredits.PACKAGE_CODE}
                    Org:        ${JiskiiCredits.DEV_ORG} -> ${JiskiiCredits.DEV_ORG_GITHUB}
                    Developer:  ${JiskiiCredits.DEV_LEAD} -> ${JiskiiCredits.DEV_LEAD_GITHUB}
                    """.trimIndent(),
                    0xFF38BDF8,
                )
                "neofetch" -> emit(
                    """
                         ╔══╗   ${settings.shellUser}@${settings.shellHostname}
                       ╔═╝  ╚═╗ ─────────────────────────────
                       ║  >_  ║ OS:     ${JiskiiCredits.PROJECT_NAME} ${JiskiiCredits.VERSION}
                       ╚═╗  ╔═╝ Pkg:    ${JiskiiCredits.PACKAGE_CODE}
                         ╚══╝   Kernel: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                                Arch:   ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"} (${telemetry.cpuCores} cores)
                                RAM:    ${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB
                                Disk:   ${telemetry.storageFreeMb} MB free / ${telemetry.storageTotalMb} MB
                                Net:    ${telemetry.networkType} (${telemetry.localIp})
                                Bat:    ${telemetry.batteryPercent}%${if (telemetry.isCharging) " [CHG]" else ""}
                                Shell:  jiskii-sh / WM: ${windows.size} active
                                Devs:   ${JiskiiCredits.DEV_ORG} & ${JiskiiCredits.DEV_LEAD}
                    """.trimIndent(),
                    0xFF10B981,
                )
                "sysinfo" -> emit(
                    """
                    Device:   ${Build.MANUFACTURER} ${Build.MODEL}
                    Android:  ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})
                    Board:    ${Build.BOARD} / ABI: ${Build.SUPPORTED_ABIS.joinToString(", ")}
                    CPU:      ${telemetry.cpuCores} cores
                    Memory:   ${telemetry.ramUsedMb} MB used / ${telemetry.ramTotalMb} MB total
                    Storage:  ${telemetry.storageFreeMb} MB free / ${telemetry.storageTotalMb} MB total
                    Battery:  ${telemetry.batteryPercent}% (charging=${telemetry.isCharging})
                    Network:  ${telemetry.networkType} IP=${telemetry.localIp}
                    """.trimIndent(),
                    0xFFE2E8F0,
                )
                "free" -> emit(
                    "              total       used       free\nMem:       ${telemetry.ramTotalMb.toString().padStart(7)} MB ${telemetry.ramUsedMb.toString().padStart(7)} MB ${(telemetry.ramTotalMb - telemetry.ramUsedMb).toString().padStart(7)} MB",
                    0xFFE2E8F0,
                )
                "df" -> emit(
                    "Filesystem      Size     Avail   Mounted on\n/data/jiskii  ${telemetry.storageTotalMb}M   ${telemetry.storageFreeMb}M   ~",
                    0xFFE2E8F0,
                )
                "battery" -> emit("LEVEL=${telemetry.batteryPercent}% CHARGING=${telemetry.isCharging}", 0xFF34D399)
                "ps" -> {
                    if (windows.isEmpty()) {
                        emit("No active jiskii windows. Launch an app to inspect PIDs.", 0xFF94A3B8)
                    } else {
                        emit("WIN_ID   Z     SNAP          TITLE", 0xFF38BDF8)
                        windows.forEach { w ->
                            emit("${w.windowId.padEnd(8)} ${w.zIndex.toString().padEnd(5)} ${w.snapMode.name.padEnd(13)} ${w.title}", 0xFFE2E8F0)
                        }
                    }
                }
                "kill" -> {
                    val target = args.firstOrNull()
                    if (target.isNullOrBlank()) emit("usage: kill <win_id>", 0xFFF59E0B)
                    else {
                        viewModel.closeWindow(target)
                        emit("sent SIGTERM to $target", 0xFFF43F5E)
                    }
                }
                "ls" -> {
                    val target = if (args.isEmpty()) currentDir else fs.resolveSafe(currentDir, args.first())
                    val entries = fs.listEntries(target)
                    if (entries.isEmpty()) emit("(empty)", 0xFF94A3B8)
                    else entries.forEach { e ->
                        val tag = if (e.isDirectory) "DIR " else "${e.sizeBytes}B".padEnd(6)
                        emit("$tag  ${e.name}${if (e.isDirectory) "/" else ""}", if (e.isDirectory) 0xFF38BDF8 else 0xFFE2E8F0)
                    }
                }
                "cd" -> {
                    val next = fs.resolveSafe(currentDir, args.firstOrNull() ?: "~")
                    if (next.exists() && next.isDirectory) currentDir = next
                    else emit("cd: no such directory: ${args.firstOrNull()}", 0xFFF43F5E)
                }
                "mkdir" -> {
                    val name = args.firstOrNull()
                    if (name.isNullOrBlank()) emit("usage: mkdir <dir>", 0xFFF59E0B)
                    else if (fs.createDirectory(currentDir, name)) emit("created $name/", 0xFF34D399)
                    else emit("mkdir: failed or already exists", 0xFFF43F5E)
                }
                "touch" -> {
                    val name = args.firstOrNull()
                    if (name.isNullOrBlank()) emit("usage: touch <file>", 0xFFF59E0B)
                    else {
                        val f = fs.resolveSafe(currentDir, name)
                        if (!f.exists()) f.writeText("")
                        emit("touched ${f.name}", 0xFF34D399)
                    }
                }
                "cat" -> {
                    val name = args.firstOrNull()
                    if (name.isNullOrBlank()) emit("usage: cat <file>", 0xFFF59E0B)
                    else {
                        val f = fs.resolveSafe(currentDir, name)
                        if (f.exists() && f.isFile) emit(f.readText().take(4000), 0xFFE2E8F0)
                        else emit("cat: file not found: $name", 0xFFF43F5E)
                    }
                }
                "echo" -> {
                    val gtIdx = trimmed.indexOf(">")
                    if (gtIdx > 5) {
                        val body = trimmed.substring(5, gtIdx).trim().trim('"')
                        val fileName = trimmed.substring(gtIdx + 1).trim()
                        if (fileName.isNotBlank()) {
                            fs.writeTextFile(currentDir, fileName, body)
                            emit("wrote ${body.length} bytes to $fileName", 0xFF34D399)
                        }
                    } else emit(args.joinToString(" "), 0xFFE2E8F0)
                }
                "rm" -> {
                    val name = args.firstOrNull()
                    if (name.isNullOrBlank()) emit("usage: rm <path>", 0xFFF59E0B)
                    else {
                        val f = fs.resolveSafe(currentDir, name)
                        if (f.exists() && fs.deleteEntry(f)) emit("removed $name", 0xFF34D399)
                        else emit("rm: cannot remove $name", 0xFFF43F5E)
                    }
                }
                "find" -> {
                    val q = args.firstOrNull().orEmpty()
                    val found = fs.findFiles(q, currentDir)
                    if (found.isEmpty()) emit("no matches", 0xFF94A3B8)
                    else found.forEach { emit(it.relativePath, 0xFFE2E8F0) }
                }
                "wc" -> {
                    val name = args.firstOrNull()
                    if (name.isNullOrBlank()) emit("usage: wc <file>", 0xFFF59E0B)
                    else {
                        val f = fs.resolveSafe(currentDir, name)
                        if (f.exists() && f.isFile) {
                            val txt = f.readText()
                            val l = txt.lines().size
                            val w = txt.split(Regex("\\s+")).count { it.isNotBlank() }
                            emit("lines=$l words=$w bytes=${txt.length}  ${f.name}", 0xFFE2E8F0)
                        } else emit("wc: not found", 0xFFF43F5E)
                    }
                }
                "netstat", "ifconfig" -> {
                    val out = withContext(Dispatchers.IO) { viewModel.container.systemBridge.getNetworkInterfaceSummary() }
                    emit(out, 0xFF38BDF8)
                }
                "dns" -> {
                    val host = args.firstOrNull()
                    if (host.isNullOrBlank()) emit("usage: dns <hostname>", 0xFFF59E0B)
                    else {
                        val res = withContext(Dispatchers.IO) {
                            runCatching { InetAddress.getAllByName(host).joinToString("\n") { "${it.hostName} -> ${it.hostAddress}" } }
                                .getOrElse { "dns error: ${it.message}" }
                        }
                        emit(res, 0xFF34D399)
                    }
                }
                "ping" -> {
                    val host = args.firstOrNull() ?: "1.1.1.1"
                    emit("PING $host ...", 0xFF94A3B8)
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
                            val t0 = System.currentTimeMillis()
                            val addr = InetAddress.getByName(host)
                            val ok = addr.isReachable(2500)
                            val dt = System.currentTimeMillis() - t0
                            if (ok) "reply from ${addr.hostAddress}: time=${dt}ms"
                            else "resolved ${addr.hostAddress} in ${dt}ms (ICMP filtered/unreachable)"
                        }.getOrElse { "ping error: ${it.message}" }
                    }
                    emit(res, 0xFF34D399)
                }
                "curl" -> {
                    var url = args.firstOrNull()
                    if (url.isNullOrBlank()) emit("usage: curl <https://url>", 0xFFF59E0B)
                    else {
                        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://$url"
                        emit("GET $url ...", 0xFF94A3B8)
                        val res = withContext(Dispatchers.IO) {
                            runCatching {
                                val t0 = System.currentTimeMillis()
                                val req = Request.Builder().url(url).header("User-Agent", "jiskii-curl/1.0").build()
                                sharedHttpClient.newCall(req).execute().use { resp ->
                                    val dt = System.currentTimeMillis() - t0
                                    val body = resp.body?.string()?.take(500).orEmpty()
                                    "HTTP ${resp.code} ${resp.message} (${dt}ms)\nContent-Type: ${resp.header("Content-Type") ?: "n/a"}\n\n$body"
                                }
                            }.getOrElse { "curl error: ${it.message}" }
                        }
                        emit(res, 0xFFE2E8F0)
                    }
                }
                "logcat" -> {
                    if (args.firstOrNull() == "clear") {
                        viewModel.container.systemBridge.clearLogs()
                        emit("log buffer cleared", 0xFF34D399)
                    } else {
                        logs.takeLast(24).forEach { l ->
                            val c = when (l.level) {
                                "E" -> 0xFFF43F5EL
                                "W" -> 0xFFF59E0BL
                                "D" -> 0xFF38BDF8L
                                else -> 0xFFA7F3D0L
                            }
                            emit("${l.timestamp} ${l.level}/${l.tag}: ${l.message}", c)
                        }
                    }
                }
                "apps" -> {
                    apps.forEach { a ->
                        emit("[${a.source.name.take(3)}] ${a.title}  (${a.id})", 0xFFE2E8F0)
                    }
                }
                "launch" -> {
                    val query = args.joinToString(" ").lowercase(Locale.US)
                    val target = apps.firstOrNull { it.title.lowercase(Locale.US).contains(query) || it.id.lowercase(Locale.US).contains(query) }
                    if (target != null) {
                        viewModel.openApp(target.id, isDesktopMode)
                        emit("launched ${target.title}", 0xFF34D399)
                    } else emit("launch: app not found '$query'", 0xFFF43F5E)
                }
                "base64" -> {
                    val txt = args.joinToString(" ")
                    emit(Base64.encodeToString(txt.toByteArray(), Base64.NO_WRAP), 0xFF38BDF8)
                }
                "sha256", "sha512", "md5" -> {
                    val txt = args.joinToString(" ")
                    val algo = when (cmd) {
                        "sha512" -> "SHA-512"
                        "sha256" -> "SHA-256"
                        else -> "MD5"
                    }
                    emit(com.example.core.SecurityToolkit.hashString(txt, algo), 0xFF38BDF8)
                }
                "b64d" -> {
                    val txt = args.joinToString(" ")
                    val decoded = runCatching { String(Base64.decode(txt, Base64.DEFAULT)) }.getOrElse { "invalid base64" }
                    emit(decoded, 0xFF38BDF8)
                }
                "hex" -> {
                    val txt = args.joinToString(" ")
                    emit(txt.toByteArray().joinToString("") { "%02x".format(it) }, 0xFF38BDF8)
                }
                "pwgen" -> {
                    val len = args.firstOrNull()?.toIntOrNull() ?: 20
                    val pw = com.example.core.SecurityToolkit.generatePassword(len)
                    val bits = com.example.core.SecurityToolkit.estimateEntropyBits(pw).toInt()
                    emit("$pw  (~$bits bits)", 0xFF34D399)
                }
                "entropy" -> {
                    val pw = args.joinToString(" ")
                    val bits = com.example.core.SecurityToolkit.estimateEntropyBits(pw)
                    emit("${bits.toInt()} bits (${com.example.core.SecurityToolkit.strengthLabel(bits)})", 0xFF34D399)
                }
                "subnet" -> {
                    val cidr = args.firstOrNull() ?: "192.168.1.0/24"
                    com.example.core.SecurityToolkit.calculateSubnet(cidr)
                        .onSuccess { s ->
                            emit("CIDR: ${s.cidr}\nMask: ${s.subnetMask} (wild ${s.wildcardMask})\nBcast: ${s.broadcastAddress}\nUsable: ${s.firstUsable} - ${s.lastUsable} (${s.usableHosts} hosts)", 0xFFA7F3D0)
                        }
                        .onFailure { emit("subnet error: ${it.message}", 0xFFF43F5E) }
                }
                "jwt" -> {
                    val tok = args.joinToString(" ")
                    com.example.core.SecurityToolkit.decodeJwt(tok)
                        .onSuccess { (h, p) -> emit("HEADER:\n$h\nPAYLOAD:\n$p", 0xFFA7F3D0) }
                        .onFailure { emit("jwt error: ${it.message}", 0xFFF43F5E) }
                }
                "portcheck" -> {
                    val host = args.getOrNull(0)
                    val port = args.getOrNull(1)?.toIntOrNull()
                    if (host.isNullOrBlank() || port == null) emit("usage: portcheck <host> <port>", 0xFFF59E0B)
                    else {
                        val r = withContext(Dispatchers.IO) { com.example.core.SecurityToolkit.checkSinglePort(host, port) }
                        emit("$host:${r.port} (${r.service}) -> ${if (r.isOpen) "OPEN" else "CLOSED"} (${r.latencyMs}ms)", if (r.isOpen) 0xFF34D399 else 0xFF94A3B8)
                    }
                }
                "headers" -> {
                    var url = args.firstOrNull()
                    if (url.isNullOrBlank()) emit("usage: headers <https://url>", 0xFFF59E0B)
                    else {
                        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://$url"
                        val out = withContext(Dispatchers.IO) {
                            runCatching {
                                val req = Request.Builder().url(url).header("User-Agent", "jiskii-audit/1.0").build()
                                sharedHttpClient.newCall(req).execute().use { resp ->
                                    val hMap = resp.headers.names().associateWith { resp.header(it).orEmpty() }
                                    val items = com.example.core.SecurityToolkit.auditSecurityHeaders(hMap)
                                    "HTTP ${resp.code} ${resp.protocol}\n" + items.joinToString("\n") { "[${it.status}] ${it.header}: ${it.value ?: "missing"}" }
                                }
                            }.getOrElse { "headers error: ${it.message}" }
                        }
                        emit(out, 0xFF38BDF8)
                    }
                }
                "secinfo" -> {
                    val patch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "N/A"
                    emit("TAGS=${Build.TAGS}\nPATCH=$patch\nSDK=${Build.VERSION.SDK_INT} (Android ${Build.VERSION.RELEASE})\nNET=${telemetry.networkType} IP=${telemetry.localIp}", 0xFF34D399)
                }
                "json" -> {
                    val txt = args.joinToString(" ")
                    val pretty = runCatching {
                        if (txt.trim().startsWith("[")) JSONArray(txt).toString(2)
                        else JSONObject(txt).toString(2)
                    }.getOrElse { "invalid JSON: ${it.message}" }
                    emit(pretty, 0xFFA7F3D0)
                }
                else -> emit("jiskii-sh: command not found: $cmd (try 'help')", 0xFFF43F5E)
            }
        }
        command = ""
    }

    val quickCmds = listOf("neofetch", "secinfo", "pwgen", "subnet", "headers", "ps", "netstat", "logcat", "help")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(shell.terminalBg)
            .padding(8.dp),
    ) {
        // Quick dev command strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            quickCmds.forEach { qc ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0F1E2E))
                        .clickable { runCmd(qc) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(qc, fontFamily = MonoFontFamily, fontSize = 11.sp, color = Color(0xFF38BDF8))
                }
            }
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("jiskii-term", lines.joinToString("\n") { it.text }))
                    viewModel.showToast("Copied terminal buffer")
                },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, stringResource(R.string.cd_copy_output), tint = Color(0xFF94A3B8), modifier = Modifier.size(15.dp))
            }
            IconButton(
                onClick = { lines.clear() },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Rounded.CleaningServices, stringResource(R.string.cd_clear_terminal), tint = Color(0xFF94A3B8), modifier = Modifier.size(15.dp))
            }
        }

        Spacer(Modifier.height(6.dp))

        // Scrollable output buffer
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF03070D))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(lines) { line ->
                Text(
                    text = line.text,
                    fontFamily = MonoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = Color(line.colorHex),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Command input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0C1524))
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${fs.toVirtualPath(currentDir)}$",
                fontFamily = MonoFontFamily,
                fontSize = 12.sp,
                color = shell.terminalGreen,
            )
            Spacer(Modifier.width(6.dp))
            BasicTextField(
                value = command,
                onValueChange = { command = it },
                singleLine = true,
                cursorBrush = SolidColor(shell.accent),
                textStyle = TextStyle(
                    fontFamily = MonoFontFamily,
                    fontSize = 12.5.sp,
                    color = Color(0xFFF1F5F9),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { runCmd(command) }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_input"),
            )
            IconButton(
                onClick = {
                    if (history.isNotEmpty()) {
                        historyCursor = (historyCursor + 1).coerceAtMost(history.lastIndex)
                        command = history[historyCursor]
                    }
                },
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, "Previous command", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    if (historyCursor > 0) {
                        historyCursor--
                        command = history[historyCursor]
                    } else {
                        historyCursor = -1
                        command = ""
                    }
                },
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Next command", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = { runCmd(command) },
                modifier = Modifier.testTag("terminal_run_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, stringResource(R.string.cd_run_command), tint = shell.accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}
