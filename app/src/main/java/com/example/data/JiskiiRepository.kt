package com.example.data

import com.example.core.WorkspaceFs
import com.example.model.HtmlTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class JiskiiRepository(
    private val htmlAppDao: CustomHtmlAppDao,
    private val bookmarkDao: BookmarkDao,
    private val workspaceFs: WorkspaceFs,
) {
    val customHtmlApps: Flow<List<CustomHtmlApp>> = htmlAppDao.observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()

    suspend fun seedDefaultsIfEmpty() = withContext(Dispatchers.IO) {
        if (htmlAppDao.count() == 0) {
            val starter = HtmlTemplates.starterTemplates.take(2)
            starter.forEach { tpl ->
                val saved = CustomHtmlApp(
                    name = tpl.name,
                    description = tpl.description,
                    htmlContent = tpl.html,
                    iconKey = tpl.iconKey,
                    accentHex = tpl.accentHex,
                    defaultWidthDp = 420f,
                    defaultHeightDp = 340f,
                    showOnDesktop = true,
                )
                val id = htmlAppDao.insert(saved)
                workspaceFs.writeWebAppMirror(id, tpl.name, tpl.html)
            }
        }
        if (bookmarkDao.count() == 0) {
            listOf(
                BookmarkEntity(title = "HUNRUTECH GitHub", url = "https://github.com/HUNRUTECH"),
                BookmarkEntity(title = "Hunter zen RU", url = "https://github.com/hunter-zen-ru"),
                BookmarkEntity(title = "MDN Web Docs", url = "https://developer.mozilla.org"),
                BookmarkEntity(title = "DuckDuckGo", url = "https://duckduckgo.com"),
            ).forEach { bookmarkDao.insert(it) }
        }
    }

    suspend fun saveHtmlApp(app: CustomHtmlApp): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val id = if (app.id == 0L) {
            htmlAppDao.insert(app.copy(createdAt = now, updatedAt = now))
        } else {
            htmlAppDao.update(app.copy(updatedAt = now))
            app.id
        }
        workspaceFs.writeWebAppMirror(id, app.name, app.htmlContent)
        id
    }

    suspend fun deleteHtmlApp(id: Long) = withContext(Dispatchers.IO) {
        htmlAppDao.deleteById(id)
    }

    suspend fun getHtmlApp(id: Long): CustomHtmlApp? = withContext(Dispatchers.IO) {
        htmlAppDao.getById(id)
    }

    suspend fun addBookmark(title: String, url: String) = withContext(Dispatchers.IO) {
        bookmarkDao.insert(BookmarkEntity(title = title.ifBlank { url }, url = url))
    }

    suspend fun removeBookmark(id: Long) = withContext(Dispatchers.IO) {
        bookmarkDao.deleteById(id)
    }
}
