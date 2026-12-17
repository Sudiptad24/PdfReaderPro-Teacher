package com.rejowan.pdfreaderpro.data.repository

import com.rejowan.pdfreaderpro.data.local.database.dao.CategoryDao
import com.rejowan.pdfreaderpro.data.local.database.entity.CategoryEntity
import com.rejowan.pdfreaderpro.data.local.database.entity.DocumentCategoryCrossRef
import com.rejowan.pdfreaderpro.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class CategoryRepositoryImpl(
    private val categoryDao: CategoryDao
) : CategoryRepository {

    override fun getAllCategories(): Flow<List<CategoryEntity>> {
        return categoryDao.getAllCategories()
    }

    override suspend fun createCategory(name: String, colorHex: Long): Long {
        return categoryDao.insertCategory(
            CategoryEntity(
                name = name,
                colorHex = colorHex
            )
        )
    }

    override suspend fun renameCategory(categoryId: Long, newName: String) {
        categoryDao.renameCategory(categoryId, newName)
    }

    override suspend fun deleteCategory(categoryId: Long) {
        categoryDao.deleteCategoryMappings(categoryId)
        categoryDao.deleteCategory(categoryId)
    }

    override suspend fun assignDocumentToCategory(documentPath: String, categoryId: Long) {
        categoryDao.assignDocumentToCategory(
            DocumentCategoryCrossRef(
                documentPath = documentPath,
                categoryId = categoryId
            )
        )
    }

    override suspend fun removeDocumentFromCategory(documentPath: String, categoryId: Long) {
        categoryDao.removeDocumentFromCategory(documentPath, categoryId)
    }

    override suspend fun clearDocumentCategories(documentPath: String) {
        categoryDao.clearDocumentCategories(documentPath)
    }

    override suspend fun updateDocumentPath(oldPath: String, newPath: String) {
        categoryDao.renameDocumentPath(oldPath, newPath)
    }

    override suspend fun removeMissingDocumentPaths() {
        val stale = categoryDao.getAllDocumentCategoryMappings().first()
            .map { it.documentPath }
            .distinct()
            .filter { path -> !java.io.File(path).exists() }
        stale.forEach { path -> categoryDao.clearDocumentCategories(path) }
    }

    override fun getCategoryIdsForDocument(documentPath: String): Flow<List<Long>> {
        return categoryDao.getCategoryIdsForDocument(documentPath)
    }

    override fun getDocumentPathsForCategory(categoryId: Long): Flow<List<String>> {
        return categoryDao.getDocumentPathsForCategory(categoryId)
    }

    override fun getAllDocumentCategoryMappings(): Flow<List<DocumentCategoryCrossRef>> {
        return categoryDao.getAllDocumentCategoryMappings()
    }
}
