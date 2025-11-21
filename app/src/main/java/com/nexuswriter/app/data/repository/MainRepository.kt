package com.nexuswriter.app.data.repository

import com.nexuswriter.app.data.local.NexusDao
import com.nexuswriter.app.data.local.entities.Book
import com.nexuswriter.app.data.local.entities.Chapter
import com.nexuswriter.app.data.local.entities.Character
import com.nexuswriter.app.data.local.entities.Universe
import com.nexuswriter.app.util.ImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import android.net.Uri
import android.util.Log

@Singleton
class MainRepository @Inject constructor(
    private val dao: NexusDao,
    private val imageHelper: ImageHelper
) {

    // --- Universes ---
    fun getAllUniverses(): Flow<List<Universe>> = dao.getAllUniverses().catch { emit(emptyList()) }

    suspend fun createUniverse(name: String, description: String, themeColorHex: String, coverUri: Uri?): Long {
        return withContext(Dispatchers.IO) {
            try {
                val localPath = coverUri?.let { imageHelper.copyImageToInternalStorage(it) }
                val universe = Universe(
                    name = name,
                    description = description,
                    themeColorHex = themeColorHex,
                    localCoverPath = localPath
                )
                dao.insertUniverse(universe)
            } catch (e: Exception) {
                Log.e("Repository", "Error creating universe", e)
                -1L
            }
        }
    }

    suspend fun getUniverseById(id: Int) = try { dao.getUniverseById(id) } catch (e: Exception) { null }

    suspend fun deleteUniverse(universe: Universe) = try { dao.deleteUniverse(universe) } catch (e: Exception) { }

    // --- Books ---
    fun getBooksForUniverse(universeId: Int): Flow<List<Book>> = dao.getBooksForUniverse(universeId).catch { emit(emptyList()) }

    suspend fun createBook(universeId: Int, title: String, synopsis: String, coverUri: Uri?, targetWordCount: Int): Long {
        return withContext(Dispatchers.IO) {
            try {
                val localPath = coverUri?.let { imageHelper.copyImageToInternalStorage(it) }
                val book = Book(
                    universeId = universeId,
                    title = title,
                    synopsis = synopsis,
                    localCoverPath = localPath,
                    status = "Draft",
                    lastUpdated = System.currentTimeMillis(),
                    targetWordCount = targetWordCount
                )
                dao.insertBook(book)
            } catch (e: Exception) {
                Log.e("Repository", "Error creating book", e)
                -1L
            }
        }
    }

    fun getBookTotalWordCount(bookId: Int): Flow<Int?> = dao.getBookTotalWordCount(bookId)

    suspend fun getBookById(id: Int) = try { dao.getBookById(id) } catch (e: Exception) { null }

    suspend fun deleteBook(book: Book) = try { dao.deleteBook(book) } catch (e: Exception) { }

    // --- Chapters ---
    fun getChaptersForBook(bookId: Int): Flow<List<Chapter>> = dao.getChaptersForBook(bookId).catch { emit(emptyList()) }

    suspend fun createChapter(bookId: Int, title: String): Long {
        return withContext(Dispatchers.IO) {
            try {
                val maxOrder = dao.getMaxOrderIndex(bookId) ?: -1
                val chapter = Chapter(
                    bookId = bookId,
                    title = title,
                    content = "",
                    wordCount = 0,
                    orderIndex = maxOrder + 1,
                    status = "Draft"
                )
                val id = dao.insertChapter(chapter)
                updateBookTimestamp(bookId)
                id
            } catch (e: Exception) {
                Log.e("Repository", "Error creating chapter", e)
                -1L
            }
        }
    }

    suspend fun updateChapterContent(chapterId: Int, title: String, content: String) {
        withContext(Dispatchers.IO) {
            try {
                val chapter = dao.getChapterById(chapterId) ?: return@withContext
                val wordCount = content.trim().split("\\s+".toRegex()).count { it.isNotEmpty() }
                val updated = chapter.copy(title = title, content = content, wordCount = wordCount)
                dao.updateChapter(updated)
                updateBookTimestamp(chapter.bookId)
            } catch (e: Exception) {
                Log.e("Repository", "Error updating chapter", e)
            }
        }
    }

    suspend fun updateChapterStatus(chapterId: Int, status: String) {
        withContext(Dispatchers.IO) {
            try {
                val chapter = dao.getChapterById(chapterId) ?: return@withContext
                dao.updateChapter(chapter.copy(status = status))
            } catch (e: Exception) {
                Log.e("Repository", "Error updating status", e)
            }
        }
    }

    fun getPolishingBufferHealth(): Flow<Int> = dao.getPolishingChaptersCount().catch { emit(0) }

    suspend fun reorderChapter(chapter1Id: Int, order1: Int, chapter2Id: Int, order2: Int) {
        withContext(Dispatchers.IO) {
            try {
                dao.swapChapterOrders(chapter1Id, order1, chapter2Id, order2)
            } catch (e: Exception) {
                Log.e("Repository", "Error reordering", e)
            }
        }
    }

    suspend fun getChapterById(id: Int) = try { dao.getChapterById(id) } catch (e: Exception) { null }

    suspend fun deleteChapter(chapter: Chapter) = try { dao.deleteChapter(chapter) } catch (e: Exception) { }

    private suspend fun updateBookTimestamp(bookId: Int) {
        try {
            val book = dao.getBookById(bookId)
            book?.let {
                dao.updateBook(it.copy(lastUpdated = System.currentTimeMillis()))
            }
        } catch (e: Exception) { }
    }

    // --- Characters ---
    fun getCharactersForUniverse(universeId: Int): Flow<List<Character>> = dao.getCharactersForUniverse(universeId).catch { emit(emptyList()) }

    suspend fun createCharacter(universeId: Int, name: String, role: String, bio: String, imageUri: Uri?): Long {
        return withContext(Dispatchers.IO) {
            try {
                val localPath = imageUri?.let { imageHelper.copyImageToInternalStorage(it) }
                val character = Character(
                    universeId = universeId,
                    name = name,
                    role = role,
                    bio = bio,
                    localImagePath = localPath
                )
                dao.insertCharacter(character)
            } catch (e: Exception) {
                Log.e("Repository", "Error creating character", e)
                -1L
            }
        }
    }

    suspend fun updateCharacter(character: Character, newImageUri: Uri?) {
        withContext(Dispatchers.IO) {
             try {
                 val localPath = newImageUri?.let { imageHelper.copyImageToInternalStorage(it) } ?: character.localImagePath
                 dao.updateCharacter(character.copy(localImagePath = localPath))
             } catch (e: Exception) { }
        }
    }

    suspend fun deleteCharacter(character: Character) = try { dao.deleteCharacter(character) } catch (e: Exception) { }
}
