package com.nexuswriter.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.nexuswriter.app.data.local.entities.Book
import com.nexuswriter.app.data.local.entities.Chapter
import com.nexuswriter.app.data.local.entities.Character
import com.nexuswriter.app.data.local.entities.Universe
import kotlinx.coroutines.flow.Flow

@Dao
interface NexusDao {
    // --- Universe ---
    @Query("SELECT * FROM universes ORDER BY id DESC")
    fun getAllUniverses(): Flow<List<Universe>>

    @Query("SELECT * FROM universes WHERE id = :id")
    suspend fun getUniverseById(id: Int): Universe?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUniverse(universe: Universe): Long

    @Update
    suspend fun updateUniverse(universe: Universe)

    @Delete
    suspend fun deleteUniverse(universe: Universe)

    // --- Book ---
    @Query("SELECT * FROM books WHERE universeId = :universeId ORDER BY lastUpdated DESC")
    fun getBooksForUniverse(universeId: Int): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBookById(id: Int): Book?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book): Long

    @Update
    suspend fun updateBook(book: Book)

    @Delete
    suspend fun deleteBook(book: Book)

    @Query("SELECT SUM(wordCount) FROM chapters WHERE bookId = :bookId")
    fun getBookTotalWordCount(bookId: Int): Flow<Int?>

    // --- Chapter ---
    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY orderIndex ASC")
    fun getChaptersForBook(bookId: Int): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE id = :id")
    suspend fun getChapterById(id: Int): Chapter?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: Chapter): Long

    @Update
    suspend fun updateChapter(chapter: Chapter)

    @Delete
    suspend fun deleteChapter(chapter: Chapter)

    @Query("SELECT MAX(orderIndex) FROM chapters WHERE bookId = :bookId")
    suspend fun getMaxOrderIndex(bookId: Int): Int?

    @Transaction
    suspend fun swapChapterOrders(chapter1Id: Int, order1: Int, chapter2Id: Int, order2: Int) {
        updateChapterOrder(chapter1Id, order2)
        updateChapterOrder(chapter2Id, order1)
    }

    @Query("UPDATE chapters SET orderIndex = :newOrder WHERE id = :chapterId")
    suspend fun updateChapterOrder(chapterId: Int, newOrder: Int)

    @Query("SELECT COUNT(*) FROM chapters WHERE status = 'Polishing'")
    fun getPolishingChaptersCount(): Flow<Int>

    // --- Character ---
    @Query("SELECT * FROM characters WHERE universeId = :universeId ORDER BY name ASC")
    fun getCharactersForUniverse(universeId: Int): Flow<List<Character>>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getCharacterById(id: Int): Character?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: Character): Long

    @Update
    suspend fun updateCharacter(character: Character)

    @Delete
    suspend fun deleteCharacter(character: Character)
}
