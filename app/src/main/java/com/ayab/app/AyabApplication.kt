package com.ayab.app

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.ayab.app.data.CatalogRepository
import com.ayab.app.data.DraftRepository
import com.ayab.app.data.FavouritesRepository
import com.ayab.app.data.FilesRepository
import com.ayab.app.data.RequisitionRepository
import com.ayab.app.data.demo.DemoCatalogRepository
import com.ayab.app.data.demo.DemoFilesRepository
import com.ayab.app.data.demo.DemoRequisitionRepository
import com.ayab.app.data.local.LocalDraftRepository
import com.ayab.app.data.local.LocalFavouritesRepository
import java.time.Clock

private val Context.ayabStore by preferencesDataStore(
    name = "ayab",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

open class AyabApplication : Application() {
    open val container by lazy { AppContainer(ayabStore) }
}

/** The one place that decides where data comes from. Swap the Demo classes here for a real backend. */
class AppContainer(store: DataStore<Preferences>, val clock: Clock = Clock.systemDefaultZone()) {
    val catalog: CatalogRepository = DemoCatalogRepository()
    val files: FilesRepository = DemoFilesRepository(clock)
    val requisitions: RequisitionRepository = DemoRequisitionRepository(clock)
    val favourites: FavouritesRepository = LocalFavouritesRepository(store)
    val drafts: DraftRepository = LocalDraftRepository(store)
}
