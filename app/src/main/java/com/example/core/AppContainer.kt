package com.example.core

import android.content.Context
import com.example.core.ai.AiAssistantRepository
import com.example.core.data.DocumentRepository
import com.example.core.database.PdfNovaDatabase
import com.example.core.datastore.ReadingPreferencesStore
import com.example.core.pdf.PdfEngine

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: PdfNovaDatabase by lazy { PdfNovaDatabase.getInstance(appContext) }
    val preferencesStore: ReadingPreferencesStore by lazy { ReadingPreferencesStore(appContext) }
    val pdfEngine: PdfEngine by lazy { PdfEngine(appContext) }
    val documentRepository: DocumentRepository by lazy {
        DocumentRepository(appContext, database, pdfEngine)
    }
    val aiRepository: AiAssistantRepository by lazy { AiAssistantRepository() }
}
