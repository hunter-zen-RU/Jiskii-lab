package com.example.model

data class HtmlTemplate(
    val id: String,
    val name: String,
    val iconKey: String,
    val accentHex: Long,
    val description: String,
    val html: String,
)

val AvailableIconKeys: List<Pair<String, String>> = listOf(
    "code" to "Code",
    "terminal" to "Terminal",
    "globe" to "Web",
    "rocket" to "Launch",
    "bolt" to "Speed",
    "dashboard" to "Dash",
    "memory" to "Chip",
    "storage" to "Disk",
    "shield" to "Shield",
    "bug" to "Debug",
    "analytics" to "Chart",
    "music" to "Audio",
    "palette" to "Design",
    "gamepad" to "Game",
    "note" to "Notes",
    "clock" to "Clock",
    "calculate" to "Calc",
    "folder" to "Files",
    "star" to "Star",
    "build" to "Tools",
)

object HtmlTemplates {
    val starterTemplates: List<HtmlTemplate> = listOf(
        HtmlTemplate(
            id = "cyber_clock",
            name = "Chrono HUD",
            iconKey = "clock",
            accentHex = 0xFF00D2FF,
            description = "Live digital clock & stopwatch widget",
            html = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Chrono HUD</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    background: radial-gradient(circle at top, #0f172a, #060a12);
    color: #e2e8f0;
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    display: flex; flex-direction: column; align-items: center; justify-content: center;
    min-height: 100vh; padding: 18px; text-align: center;
  }
  .panel {
    background: rgba(15, 23, 42, 0.72);
    border: 1px solid rgba(0, 210, 255, 0.35);
    border-radius: 18px; padding: 24px 28px; width: 100%; max-width: 380px;
    box-shadow: 0 12px 36px rgba(0, 210, 255, 0.12);
  }
  .tag { font-size: 11px; letter-spacing: 2px; color: #00d2ff; margin-bottom: 10px; }
  #time { font-size: 40px; font-weight: 700; color: #f8fafc; letter-spacing: 1px; }
  #date { font-size: 13px; color: #94a3b8; margin-top: 6px; margin-bottom: 18px; }
  .sw { font-size: 22px; color: #10b981; margin: 10px 0 14px; }
  .btns { display: flex; gap: 10px; justify-content: center; }
  button {
    background: #0f2942; color: #38bdf8; border: 1px solid #0284c7;
    padding: 10px 18px; border-radius: 10px; font-weight: 600; cursor: pointer;
    font-family: inherit;
  }
  button:hover { background: #0284c7; color: #fff; }
</style>
</head>
<body>
  <div class="panel">
    <div class="tag">JISKII // CHRONO HUD</div>
    <div id="time">00:00:00</div>
    <div id="date">--</div>
    <div class="sw" id="sw">00:00.0</div>
    <div class="btns">
      <button onclick="toggleSw()" id="toggleBtn">Start</button>
      <button onclick="resetSw()">Reset</button>
    </div>
  </div>
<script>
  let running = false, elapsed = 0, last = 0, raf;
  function tick() {
    const now = new Date();
    document.getElementById('time').textContent = now.toLocaleTimeString([], {hour12:false});
    document.getElementById('date').textContent = now.toDateString();
  }
  setInterval(tick, 500); tick();
  function updateSw() {
    if (!running) return;
    const now = performance.now();
    elapsed += now - last; last = now;
    const s = elapsed / 1000;
    const m = Math.floor(s / 60).toString().padStart(2,'0');
    const sec = (s % 60).toFixed(1).padStart(4,'0');
    document.getElementById('sw').textContent = m + ':' + sec;
    raf = requestAnimationFrame(updateSw);
  }
  function toggleSw() {
    running = !running;
    document.getElementById('toggleBtn').textContent = running ? 'Pause' : 'Start';
    if (running) { last = performance.now(); updateSw(); } else { cancelAnimationFrame(raf); }
  }
  function resetSw() {
    running = false; elapsed = 0; cancelAnimationFrame(raf);
    document.getElementById('toggleBtn').textContent = 'Start';
    document.getElementById('sw').textContent = '00:00.0';
  }
</script>
</body>
</html>
            """.trimIndent(),
        ),
        HtmlTemplate(
            id = "matrix_rain",
            name = "Matrix Lab",
            iconKey = "terminal",
            accentHex = 0xFF10B981,
            description = "Interactive canvas rain & speed control",
            html = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Matrix Lab</title>
<style>
  * { margin:0; padding:0; box-sizing:border-box; }
  body { background:#030806; overflow:hidden; font-family:monospace; }
  canvas { display:block; width:100vw; height:100vh; }
  .hud {
    position:fixed; bottom:14px; left:50%; transform:translateX(-50%);
    background:rgba(3,16,10,0.82); border:1px solid #10b981;
    border-radius:999px; padding:8px 16px; display:flex; gap:10px; align-items:center;
    color:#6ee7b7; font-size:12px;
  }
  button {
    background:#064e3b; color:#a7f3d0; border:1px solid #10b981;
    border-radius:999px; padding:5px 12px; cursor:pointer; font-family:inherit;
  }
</style>
</head>
<body>
<canvas id="c"></canvas>
<div class="hud">
  <span>MATRIX // JISKII</span>
  <button onclick="switchColor()">Tint</button>
  <button onclick="togglePause()" id="pb">Pause</button>
</div>
<script>
  const c = document.getElementById('c'), ctx = c.getContext('2d');
  const chars = '01JISKIIHUNRUTECH<>/{}[]#$';
  const colors = ['#10b981','#00d2ff','#a855f7','#f59e0b'];
  let ci = 0, paused = false, fs = 15, cols = 0, drops = [];
  function resize() {
    c.width = window.innerWidth; c.height = window.innerHeight;
    cols = Math.floor(c.width / fs);
    drops = Array(cols).fill(1).map(()=>Math.random()*20);
  }
  window.addEventListener('resize', resize); resize();
  function draw() {
    if (!paused) {
      ctx.fillStyle = 'rgba(3,8,6,0.08)';
      ctx.fillRect(0, 0, c.width, c.height);
      ctx.fillStyle = colors[ci];
      ctx.font = fs + 'px monospace';
      drops.forEach((y, i) => {
        const ch = chars[Math.floor(Math.random()*chars.length)];
        ctx.fillText(ch, i*fs, y*fs);
        if (y*fs > c.height && Math.random() > 0.975) drops[i] = 0;
        drops[i] += 0.9;
      });
    }
    requestAnimationFrame(draw);
  }
  function switchColor() { ci = (ci + 1) % colors.length; }
  function togglePause() {
    paused = !paused;
    document.getElementById('pb').textContent = paused ? 'Resume' : 'Pause';
  }
  draw();
</script>
</body>
</html>
            """.trimIndent(),
        ),
        HtmlTemplate(
            id = "json_tool",
            name = "JSON Lint",
            iconKey = "bug",
            accentHex = 0xFFF59E0B,
            description = "Format, minify, and validate JSON",
            html = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>JSON Lint</title>
<style>
  * { box-sizing:border-box; margin:0; padding:0; }
  body {
    background:#0b1120; color:#e2e8f0; font-family:ui-monospace,monospace;
    padding:14px; display:flex; flex-direction:column; height:100vh; gap:10px;
  }
  h3 { font-size:13px; color:#f59e0b; letter-spacing:1px; }
  textarea {
    flex:1; background:#0f172a; color:#38bdf8; border:1px solid #334155;
    border-radius:12px; padding:12px; font-family:inherit; font-size:13px; resize:none;
  }
  .row { display:flex; gap:8px; flex-wrap:wrap; align-items:center; }
  button {
    background:#1e293b; color:#f8fafc; border:1px solid #475569;
    padding:8px 14px; border-radius:10px; cursor:pointer; font-family:inherit; font-weight:600;
  }
  button.primary { background:#f59e0b; color:#0b1120; border-color:#f59e0b; }
  #status { font-size:12px; color:#94a3b8; margin-left:auto; }
</style>
</head>
<body>
  <h3>JSON LINT // DEV TOOL</h3>
  <textarea id="inp">{"project":"jiskii","version":"1.0.0-strap","devs":["HUNRUTECH","Hunter zen RU"]}</textarea>
  <div class="row">
    <button class="primary" onclick="fmt()">Pretty</button>
    <button onclick="min()">Minify</button>
    <button onclick="validate()">Validate</button>
    <span id="status">Ready</span>
  </div>
<script>
  const inp = document.getElementById('inp'), st = document.getElementById('status');
  function fmt() {
    try { inp.value = JSON.stringify(JSON.parse(inp.value), null, 2); st.textContent = 'Formatted ✓'; st.style.color='#10b981'; }
    catch(e) { st.textContent = e.message; st.style.color='#f43f5e'; }
  }
  function min() {
    try { inp.value = JSON.stringify(JSON.parse(inp.value)); st.textContent = 'Minified ✓'; st.style.color='#10b981'; }
    catch(e) { st.textContent = e.message; st.style.color='#f43f5e'; }
  }
  function validate() {
    try { const o = JSON.parse(inp.value); st.textContent = 'Valid ('+Object.keys(o).length+' keys)'; st.style.color='#10b981'; }
    catch(e) { st.textContent = e.message; st.style.color='#f43f5e'; }
  }
</script>
</body>
</html>
            """.trimIndent(),
        ),
        HtmlTemplate(
            id = "scratch_notes",
            name = "Quick Pad",
            iconKey = "note",
            accentHex = 0xFFA855F7,
            description = "Persistent HTML scratchpad using localStorage",
            html = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Quick Pad</title>
<style>
  * { box-sizing:border-box; margin:0; padding:0; }
  body { background:#11101d; color:#f1f5f9; font-family:system-ui,sans-serif; padding:14px; display:flex; flex-direction:column; height:100vh; gap:10px; }
  header { display:flex; justify-content:space-between; align-items:center; }
  header h3 { color:#c084fc; font-size:14px; }
  span { font-size:11px; color:#94a3b8; }
  textarea {
    flex:1; background:#19172a; color:#e2e8f0; border:1px solid #312e59;
    border-radius:14px; padding:14px; font-size:14px; line-height:1.5; resize:none;
  }
</style>
</head>
<body>
  <header><h3>Quick Pad</h3><span id="saved">Auto-saved</span></header>
  <textarea id="pad" placeholder="Write dev notes, ideas, or snippets..."></textarea>
<script>
  const pad = document.getElementById('pad'), saved = document.getElementById('saved');
  pad.value = localStorage.getItem('jiskii_pad') || '# jiskii dev notes\n- Try editing this app in HTML Studio!\n';
  pad.addEventListener('input', () => {
    localStorage.setItem('jiskii_pad', pad.value);
    saved.textContent = 'Saved ' + new Date().toLocaleTimeString();
  });
</script>
</body>
</html>
            """.trimIndent(),
        ),
    )
}
