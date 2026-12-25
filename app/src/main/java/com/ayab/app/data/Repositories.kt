package com.ayab.app.data

import com.ayab.app.domain.CatalogItem
import com.ayab.app.domain.FileFolder
import com.ayab.app.domain.OrderDraft
import com.ayab.app.domain.Requisition
import kotlinx.coroutines.flow.Flow

// The UI only knows these interfaces. A real backend replaces the classes in data/demo
// inside AppContainer; suspend functions may throw, and the view models handle that.

interface CatalogRepository {
    suspend fun items(): List<CatalogItem>
}

interface FilesRepository {
    suspend fun folders(): List<FileFolder>
}

interface RequisitionRepository {
    /** Newest first. */
    val requisitions: Flow<List<Requisition>>

    suspend fun submit(draft: OrderDraft): Requisition

    /**
     * Sends waiting requisitions for confirmation. [reviewed] is what the user was shown; if it is
     * not exactly the set that is waiting now, nothing is sent and the result is false.
     */
    suspend fun sendToConfirm(reviewed: Set<String>): Boolean

    /** Answers the requisition's pending yes/no question. */
    suspend fun answer(number: String, yes: Boolean)
}

interface FavouritesRepository {
    val favourites: Flow<Set<String>>
    suspend fun toggle(code: String)
}

interface DraftRepository {
    suspend fun load(): OrderDraft
    suspend fun save(draft: OrderDraft)
}
