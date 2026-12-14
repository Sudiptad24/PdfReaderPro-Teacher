package com.rejowan.pdfreaderpro.data.local.database.entity

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "document_categories",
    primaryKeys = ["documentPath", "categoryId"],
    indices = [
        Index(value = ["documentPath"]),
        Index(value = ["categoryId"])
    ]
)
data class DocumentCategoryCrossRef(
    val documentPath: String,
    val categoryId: Long
)
