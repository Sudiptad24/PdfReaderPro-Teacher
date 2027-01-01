package com.rejowan.pdfreaderpro.di

import com.rejowan.pdfreaderpro.data.repository.FavoriteRepositoryImpl
import com.rejowan.pdfreaderpro.data.repository.PdfFileRepositoryImpl
import com.rejowan.pdfreaderpro.data.repository.PdfToolsRepositoryImpl
import com.rejowan.pdfreaderpro.data.repository.PreferencesRepositoryImpl
import com.rejowan.pdfreaderpro.data.repository.RecentRepositoryImpl
import com.rejowan.pdfreaderpro.data.repository.UpdateRepositoryImpl
import com.rejowan.pdfreaderpro.domain.repository.FavoriteRepository
import com.rejowan.pdfreaderpro.domain.repository.PdfFileRepository
import com.rejowan.pdfreaderpro.domain.repository.PdfToolsRepository
import com.rejowan.pdfreaderpro.domain.repository.PreferencesRepository
import com.rejowan.pdfreaderpro.domain.repository.RecentRepository
import com.rejowan.pdfreaderpro.domain.repository.UpdateRepository
import com.rejowan.pdfreaderpro.data.local.CustomFontStore
import com.rejowan.pdfreaderpro.data.local.FlashcardStore
import com.rejowan.pdfreaderpro.data.local.McqExamStore
import com.rejowan.pdfreaderpro.data.local.StudyNoteStore
import com.rejowan.pdfreaderpro.util.ApkDownloadManager
import com.rejowan.pdfreaderpro.util.QuizSoundEngine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val repositoryModule = module {
    single<PdfFileRepository> {
        PdfFileRepositoryImpl(
            androidContext(),
            get<PreferencesRepository>().preferences.map { it.hideHiddenFiles }.distinctUntilChanged()
        )
    }
    single<RecentRepository> { RecentRepositoryImpl(get()) }
    single<FavoriteRepository> { FavoriteRepositoryImpl(get()) }
    single<PreferencesRepository> { PreferencesRepositoryImpl(get()) }
    single<PdfToolsRepository> { PdfToolsRepositoryImpl(androidContext()) }
    single<UpdateRepository> { UpdateRepositoryImpl(get(), get()) }
    single<com.rejowan.pdfreaderpro.domain.repository.CategoryRepository> {
        com.rejowan.pdfreaderpro.data.repository.CategoryRepositoryImpl(get())
    }
    single { ApkDownloadManager(androidContext()) }
    single { com.rejowan.pdfreaderpro.util.AppUpdateController(androidContext(), get(), get(), get()) }
    single { McqExamStore(androidContext()) }
    single { FlashcardStore(androidContext()) }
    single { CustomFontStore(androidContext()) }
    single { StudyNoteStore(androidContext()) }
    factory { QuizSoundEngine() }
}
