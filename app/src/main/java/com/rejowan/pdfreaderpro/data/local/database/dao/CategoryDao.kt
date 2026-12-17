package com.rejowan.pdfreaderpro.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rejowan.pdfreaderpro.data.local.database.entity.CategoryEntity
import com.rejowan.pdfreaderpro.data.local.database.entity.DocumentCategoryCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Query("UPDATE categories SET name = :newName WHERE id = :categoryId")
    suspend fun renameCategory(categoryId: Long, newName: String)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: Long)

    @Query("DELETE FROM document_categories WHERE categoryId = :categoryId")
    suspend fun deleteCategoryMappings(categoryId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun assignDocumentToCategory(crossRef: DocumentCategoryCrossRef)

    @Query("DELETE FROM document_categories WHERE documentPath = :documentPath AND categoryId = :categoryId")
    suspend fun removeDocumentFromCategory(documentPath: String, categoryId: Long)

    @Query("DELETE FROM document_categories WHERE documentPath = :documentPath")
    suspend fun clearDocumentCategories(documentPath: String)

    @Query("UPDATE document_categories SET documentPath = :newPath WHERE documentPath = :oldPath")
    suspend fun renameDocumentPath(oldPath: String, newPath: String)

    @Query("SELECT categoryId FROM document_categories WHERE documentPath = :documentPath")
    fun getCategoryIdsForDocument(documentPath: String): Flow<List<Long>>

    @Query("SELECT documentPath FROM document_categories WHERE categoryId = :categoryId")
    fun getDocumentPathsForCategory(categoryId: Long): Flow<List<String>>

    @Query("SELECT * FROM document_categories")
    fun getAllDocumentCategoryMappings(): Flow<List<DocumentCategoryCrossRef>>
}
