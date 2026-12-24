package com.example.core

import android.content.Context
import com.example.model.JiskiiCredits
import java.io.File

data class FsEntry(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val relativePath: String,
)

class WorkspaceFs(context: Context) {
    val rootDir: File = File(context.filesDir, "jiskii_fs").apply { mkdirs() }

    init {
        ensureSeededWorkspace()
    }

    private fun ensureSeededWorkspace() {
        val dirs = listOf("Documents", "Projects", "WebApps", "Music", "Downloads", "Scripts")
        dirs.forEach { File(rootDir, it).mkdirs() }

        val readme = File(rootDir, "README.md")
        if (!readme.exists()) {
            readme.writeText(
                """
                # ${JiskiiCredits.PROJECT_NAME} ${JiskiiCredits.VERSION}
                Package: ${JiskiiCredits.PACKAGE_CODE}
                
                Developers:
                - ${JiskiiCredits.DEV_ORG} (${JiskiiCredits.DEV_ORG_GITHUB})
                - ${JiskiiCredits.DEV_LEAD} (${JiskiiCredits.DEV_LEAD_GITHUB})
                
                Welcome to your adaptive developer desktop environment.
                - Landscape: GNOME-inspired floating multi-window desktop with dock
                - Portrait: Kali NetHunter-inspired mobile shell with split view
                - Use HTML Studio to compile HTML/CSS/JS into home-screen apps
                - Try `neofetch`, `sysinfo`, `ps`, `netstat`, `curl`, `ping`, `logcat` in Terminal
                """.trimIndent()
            )
        }

        val sampleJson = File(rootDir, "Projects/manifest.json")
        if (!sampleJson.exists()) {
            sampleJson.writeText(
                """
                {
                  "project": "${JiskiiCredits.PROJECT_NAME}",
                  "version": "${JiskiiCredits.VERSION}",
                  "package": "${JiskiiCredits.PACKAGE_CODE}",
                  "shell": "jiskii-sh",
                  "maintainers": ["${JiskiiCredits.DEV_ORG}", "${JiskiiCredits.DEV_LEAD}"]
                }
                """.trimIndent()
            )
        }

        val sampleScript = File(rootDir, "Scripts/diag.sh")
        if (!sampleScript.exists()) {
            sampleScript.writeText(
                """
                # jiskii quick diagnostic reference
                neofetch
                free
                df
                battery
                netstat
                """.trimIndent()
            )
        }

        val welcomeHtml = File(rootDir, "Documents/starter_snippet.html")
        if (!welcomeHtml.exists()) {
            welcomeHtml.writeText(
                """
                <!DOCTYPE html>
                <html><body style="background:#0b1120;color:#00d2ff;font-family:monospace;padding:24px;">
                <h2>Hello from jiskii_fs</h2>
                <p>Import this snippet into HTML Studio to pin your own custom app.</p>
                </body></html>
                """.trimIndent()
            )
        }
    }

    fun resolveSafe(baseDir: File, targetPath: String): File {
        val candidate = when {
            targetPath == "~" || targetPath == "/" -> rootDir
            targetPath.startsWith("~/") -> File(rootDir, targetPath.removePrefix("~/"))
            targetPath.startsWith("/") -> File(rootDir, targetPath.removePrefix("/"))
            else -> File(baseDir, targetPath)
        }
        val rootCanonical = rootDir.canonicalPath
        val resolvedCanonical = candidate.canonicalPath
        return if (resolvedCanonical == rootCanonical || resolvedCanonical.startsWith("$rootCanonical/")) {
            File(resolvedCanonical)
        } else {
            rootDir
        }
    }

    fun toVirtualPath(dir: File): String {
        val rootCanonical = rootDir.canonicalPath
        val current = dir.canonicalPath
        return if (current == rootCanonical) "~"
        else "~" + current.removePrefix(rootCanonical)
    }

    fun listEntries(dir: File): List<FsEntry> {
        val safeDir = resolveSafe(rootDir, toVirtualPath(dir))
        val children = safeDir.listFiles()?.toList().orEmpty()
        return children
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { file ->
                FsEntry(
                    file = file,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isFile) file.length() else 0L,
                    lastModified = file.lastModified(),
                    relativePath = toVirtualPath(file),
                )
            }
    }

    fun writeWebAppMirror(id: Long, name: String, html: String): File {
        val safeName = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "app" }
        val file = File(File(rootDir, "WebApps").apply { mkdirs() }, "${safeName}_$id.html")
        file.writeText(html)
        return file
    }

    fun createDirectory(parent: File, name: String): Boolean {
        val target = resolveSafe(parent, name.trim())
        return if (!target.exists()) target.mkdirs() else false
    }

    fun writeTextFile(parent: File, name: String, content: String): File {
        val target = resolveSafe(parent, name.trim())
        target.parentFile?.mkdirs()
        target.writeText(content)
        return target
    }

    fun renameEntry(entry: File, newName: String): Boolean {
        if (entry.canonicalPath == rootDir.canonicalPath) return false
        val target = resolveSafe(entry.parentFile ?: rootDir, newName.trim())
        return if (!target.exists()) entry.renameTo(target) else false
    }

    fun deleteEntry(entry: File): Boolean {
        if (entry.canonicalPath == rootDir.canonicalPath) return false
        return if (entry.isDirectory) entry.deleteRecursively() else entry.delete()
    }

    fun findFiles(query: String, startDir: File = rootDir): List<FsEntry> {
        val q = query.lowercase()
        val matches = mutableListOf<FsEntry>()
        startDir.walkTopDown().forEach { file ->
            if (file != rootDir && file.name.lowercase().contains(q)) {
                matches.add(
                    FsEntry(
                        file = file,
                        name = file.name,
                        isDirectory = file.isDirectory,
                        sizeBytes = if (file.isFile) file.length() else 0L,
                        lastModified = file.lastModified(),
                        relativePath = toVirtualPath(file),
                    )
                )
            }
        }
        return matches.take(80)
    }
}
