package com.rejowan.pdfreaderpro.domain.repository

import com.rejowan.pdfreaderpro.data.local.database.entity.CategoryEntity
import com.rejowan.pdfreaderpro.data.local.database.entity.DocumentCategoryCrossRef
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun getAllCategories(): Flow<List<CategoryEntity>>
    suspend fun createCategory(name: String, colorHex: Long): Long
    suspend fun renameCategory(categoryId: Long, newName: String)
    suspend fun deleteCategory(categoryId: Long)
    suspend fun assignDocumentToCategory(documentPath: String, categoryId: Long)
    suspend fun removeDocumentFromCategory(documentPath: String, categoryId: Long)
    suspend fun clearDocumentCategories(documentPath: String)
    suspend fun updateDocumentPath(oldPath: String, newPath: String)
    suspend fun removeMissingDocumentPaths()
    fun getCategoryIdsForDocument(documentPath: String): Flow<List<Long>>
    fun getDocumentPathsForCategory(categoryId: Long): Flow<List<String>>
    fun getAllDocumentCategoryMappings(): Flow<List<DocumentCategoryCrossRef>>
}
