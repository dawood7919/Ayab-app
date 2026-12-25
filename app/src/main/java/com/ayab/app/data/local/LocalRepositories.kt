package com.ayab.app.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.ayab.app.data.DraftRepository
import com.ayab.app.data.FavouritesRepository
import com.ayab.app.domain.OrderDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private val FAVOURITES = stringSetPreferencesKey("favourites")
private val DRAFT = stringPreferencesKey("draft_order")

class LocalFavouritesRepository(private val store: DataStore<Preferences>) : FavouritesRepository {
    override val favourites = store.data.map { it[FAVOURITES].orEmpty() }

    override suspend fun toggle(code: String) {
        store.edit {
            val now = it[FAVOURITES].orEmpty()
            it[FAVOURITES] = if (code in now) now - code else now + code
        }
    }
}

class LocalDraftRepository(private val store: DataStore<Preferences>) : DraftRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): OrderDraft {
        val saved = store.data.first()[DRAFT] ?: return OrderDraft()
        return try {
            json.decodeFromString<OrderDraft>(saved)
        } catch (_: SerializationException) {
            OrderDraft() // An unreadable draft must not stop the app from opening.
        }
    }

    override suspend fun save(draft: OrderDraft) {
        store.edit { if (draft.isEmpty) it.remove(DRAFT) else it[DRAFT] = json.encodeToString(draft) }
    }
}
