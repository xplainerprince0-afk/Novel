package com.nexuswriter.app.data.repository

import com.nexuswriter.app.data.local.NexusDao
import com.nexuswriter.app.data.local.entities.Book
import com.nexuswriter.app.data.local.entities.Chapter
import com.nexuswriter.app.data.local.entities.Character
import com.nexuswriter.app.data.local.entities.Universe
import com.nexuswriter.app.util.ImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import android.net.Uri

@Singleton
class MainRepository @Inject constructor(
    private val dao: NexusDao,
    private val imageHelper: ImageHelper
) {

    // --- Universes ---
    fun getAllUniverses(): Flow<List<Universe>> = dao.getAllUniverses()

    suspend fun createUniverse(name: String, description: String, themeColorHex: String, coverUri: Uri?): Long {
        return withContext(Dispatchers.IO) {
            val localPath = coverUri?.let { imageHelper.copyImageToInternalStorage(it) }
            val universe = Universe(
                name = name,
                description = description,
                themeColorHex = themeColorHex,
                localCoverPath = localPath
            )
            dao.insertUniverse(universe)
        }
    }

    suspend fun getUniverseById(id: Int) = dao.getUniverseById(id)

    suspend fun deleteUniverse(universe: Universe) = dao.deleteUniverse(universe)

    // --- Books ---
    fun getBooksForUniverse(universeId: Int): Flow<List<Book>> = dao.getBooksForUniverse(universeId)

    suspend fun createBook(universeId: Int, title: String, synopsis: String, coverUri: Uri?, targetWordCount: Int): Long {
        return withContext(Dispatchers.IO) {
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
        }
    }

    fun getBookTotalWordCount(bookId: Int): Flow<Int?> = dao.getBookTotalWordCount(bookId)

    suspend fun getBookById(id: Int) = dao.getBookById(id)

    suspend fun deleteBook(book: Book) = dao.deleteBook(book)

    // --- Chapters ---
    fun getChaptersForBook(bookId: Int): Flow<List<Chapter>> = dao.getChaptersForBook(bookId)

    suspend fun createChapter(bookId: Int, title: String): Long {
        return withContext(Dispatchers.IO) {
            val maxOrder = dao.getMaxOrderIndex(bookId) ?: -1
            val chapter = Chapter(
                bookId = bookId,
                title = title,
                content = "",
                wordCount = 0,
                orderIndex = maxOrder + 1
            )
            val id = dao.insertChapter(chapter)
            updateBookTimestamp(bookId)
            id
        }
    }

    suspend fun updateChapterContent(chapterId: Int, title: String, content: String) {
        withContext(Dispatchers.IO) {
            val chapter = dao.getChapterById(chapterId) ?: return@withContext
            val wordCount = content.trim().split("\\s+".toRegex()).count { it.isNotEmpty() }
            val updated = chapter.copy(title = title, content = content, wordCount = wordCount)
            dao.updateChapter(updated)
            updateBookTimestamp(chapter.bookId)
        }
    }

    suspend fun reorderChapter(chapter1Id: Int, order1: Int, chapter2Id: Int, order2: Int) {
        withContext(Dispatchers.IO) {
            dao.swapChapterOrders(chapter1Id, order1, chapter2Id, order2)
        }
    }

    suspend fun getChapterById(id: Int) = dao.getChapterById(id)

    suspend fun deleteChapter(chapter: Chapter) = dao.deleteChapter(chapter)

    private suspend fun updateBookTimestamp(bookId: Int) {
        val book = dao.getBookById(bookId)
        book?.let {
            dao.updateBook(it.copy(lastUpdated = System.currentTimeMillis()))
        }
    }

    // --- Characters ---
    fun getCharactersForUniverse(universeId: Int): Flow<List<Character>> = dao.getCharactersForUniverse(universeId)

    suspend fun createCharacter(universeId: Int, name: String, role: String, bio: String, imageUri: Uri?): Long {
        return withContext(Dispatchers.IO) {
            val localPath = imageUri?.let { imageHelper.copyImageToInternalStorage(it) }
            val character = Character(
                universeId = universeId,
                name = name,
                role = role,
                bio = bio,
                localImagePath = localPath
            )
            dao.insertCharacter(character)
        }
    }

    suspend fun updateCharacter(character: Character, newImageUri: Uri?) {
        withContext(Dispatchers.IO) {
             val localPath = newImageUri?.let { imageHelper.copyImageToInternalStorage(it) } ?: character.localImagePath
             dao.updateCharacter(character.copy(localImagePath = localPath))
        }
    }

    suspend fun deleteCharacter(character: Character) = dao.deleteCharacter(character)
}
