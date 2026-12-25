package com.ayab.app.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ayab.app.R
import com.ayab.app.data.CatalogRepository
import com.ayab.app.data.DraftRepository
import com.ayab.app.data.FavouritesRepository
import com.ayab.app.data.FilesRepository
import com.ayab.app.data.RequisitionRepository
import com.ayab.app.domain.CatalogItem
import com.ayab.app.domain.DraftProblem
import com.ayab.app.domain.FileFolder
import com.ayab.app.domain.OrderDraft
import com.ayab.app.domain.Requisition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

/** Runs a repository call, reporting failure instead of crashing. */
private fun CoroutineScope.attempt(onError: () -> Unit, block: suspend () -> Unit) = launch {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        onError()
    }
}

class RequisitionsViewModel(private val repository: RequisitionRepository) : ViewModel() {
    private val _message = MutableStateFlow<Int?>(null)

    /** A one-off notice to show in the snackbar. */
    val message = _message.asStateFlow()

    val requisitions = repository.requisitions
        .catch { _message.value = R.string.load_failed }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList<Requisition>())

    private val _sending = MutableStateFlow(false)
    val sending = _sending.asStateFlow()

    /** Number of the requisition whose answer is being saved. */
    private val _answering = MutableStateFlow<String?>(null)
    val answering = _answering.asStateFlow()

    /** [reviewed] must be the numbers that were on screen when the user confirmed. */
    fun sendToConfirm(reviewed: Set<String>, onSent: () -> Unit) {
        if (_sending.value) return
        _sending.value = true
        viewModelScope.attempt(::fail) {
            val sent = repository.sendToConfirm(reviewed)
            _message.value = if (sent) R.string.sent_to_confirm else R.string.waiting_changed
            if (sent) onSent()
        }.invokeOnCompletion { _sending.value = false }
    }

    fun answer(number: String, yes: Boolean) {
        if (_answering.value != null) return
        _answering.value = number
        viewModelScope.attempt(::fail) { repository.answer(number, yes) }.invokeOnCompletion { _answering.value = null }
    }

    fun show(@StringRes text: Int) { _message.value = text }

    fun messageShown() { _message.value = null }

    private fun fail() { _message.value = R.string.error_generic }
}

enum class OrderStep { ITEM, LEVELS, DETAILS }

data class OrderUiState(
    /** False until the saved draft has been read; edits before that would be lost. */
    val loaded: Boolean = false,
    val loadFailed: Boolean = false,
    val items: List<CatalogItem> = emptyList(),
    val draft: OrderDraft = OrderDraft(),
    val step: OrderStep = OrderStep.ITEM,
    val reviewing: Boolean = false,
    val sending: Boolean = false,
    val sendFailed: Boolean = false,
    /** Set after a successful send, until the user moves on. */
    val sent: Requisition? = null,
) {
    val item: CatalogItem? get() = items.find { it.code == draft.itemCode }
}

class OrderViewModel(
    private val catalog: CatalogRepository,
    private val favouritesRepository: FavouritesRepository,
    private val drafts: DraftRepository,
    private val requisitions: RequisitionRepository,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(OrderUiState())
    val state = _state.asStateFlow()

    val favourites = favouritesRepository.favourites
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val today: LocalDate get() = LocalDate.now(clock)

    init {
        load()
        viewModelScope.launch {
            // Every edit is saved as it happens; collect is sequential, so the newest draft wins.
            _state.filter { it.loaded }.map { it.draft }.distinctUntilChanged().collect {
                try {
                    drafts.save(it)
                } catch (_: java.io.IOException) {
                    // Storage is full or unavailable: the draft still works until the app closes.
                }
            }
        }
    }

    fun load() {
        _state.update { it.copy(loadFailed = false) }
        viewModelScope.attempt({ _state.update { it.copy(loadFailed = true) } }) {
            val items = catalog.items()
            val draft = drafts.load().sanitized(items.map { it.code }.toSet())
            _state.update { it.copy(loaded = true, items = items, draft = draft, step = firstUnfinishedStep(draft)) }
        }
    }

    fun edit(change: OrderDraft.() -> OrderDraft) = _state.update {
        if (it.loaded && !it.sending) it.copy(draft = it.draft.change(), sendFailed = false) else it
    }

    fun toggleFavourite(code: String) {
        viewModelScope.attempt({}) { favouritesRepository.toggle(code) }
    }

    fun goTo(step: OrderStep) = _state.update { it.copy(step = step) }

    fun problems(): List<DraftProblem> = _state.value.draft.problems(today)

    fun review(open: Boolean) = _state.update {
        if (it.sending) it else it.copy(reviewing = open && it.draft.problems(today).isEmpty(), sendFailed = false)
    }

    fun send() {
        val now = _state.value
        if (now.sending || !now.reviewing || problems().isNotEmpty()) return
        _state.update { it.copy(sending = true, sendFailed = false) }
        viewModelScope.attempt({ _state.update { it.copy(sending = false, sendFailed = true) } }) {
            val created = requisitions.submit(now.draft)
            _state.update {
                it.copy(draft = OrderDraft(), step = OrderStep.ITEM, reviewing = false, sending = false, sent = created)
            }
        }
    }

    fun discard() = _state.update {
        if (it.sending) it else it.copy(draft = OrderDraft(), step = OrderStep.ITEM, reviewing = false)
    }

    fun startAnother() = _state.update { it.copy(sent = null) }

    private fun firstUnfinishedStep(draft: OrderDraft) = when {
        draft.itemCode == null -> OrderStep.ITEM
        draft.entries.isEmpty() -> OrderStep.LEVELS
        else -> OrderStep.DETAILS
    }
}

data class FilesUiState(val folders: List<FileFolder>? = null, val failed: Boolean = false)

class FilesViewModel(private val repository: FilesRepository) : ViewModel() {
    private val _state = MutableStateFlow(FilesUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = FilesUiState()
        viewModelScope.attempt({ _state.value = FilesUiState(failed = true) }) {
            _state.value = FilesUiState(repository.folders())
        }
    }
}
