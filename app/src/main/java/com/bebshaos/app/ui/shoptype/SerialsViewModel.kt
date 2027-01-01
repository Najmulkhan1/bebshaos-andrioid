package com.bebshaos.app.ui.shoptype

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.SerialRecord
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.domain.repository.ShopTypeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Numbers separated by spaces, commas or new lines. */
fun splitSerials(text: String): List<String> = text.split(Regex("[\\s,]+")).filter { it.isNotEmpty() }

/** The "add numbers" form. */
data class SerialForm(val product: Product? = null, val branch: Branch? = null, val text: String = "", val error: String? = null) {
    val numbers: List<String> get() = splitSerials(text)
}

data class SerialsUiState(
    val search: String = "",
    val rows: List<SerialRecord> = emptyList(),
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    /** Products that record numbers. */
    val products: List<Product> = emptyList(),
    val branches: List<Branch> = emptyList(),
    /** Null while the form is closed. */
    val form: SerialForm? = null
)

class SerialsViewModel(
    private val repository: ShopTypeRepository,
    private val masterData: MasterDataRepository,
    private val sales: SalesRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val orgId = secureStorage.getActiveOrganizationId().orEmpty()
    private val _uiState = MutableStateFlow(SerialsUiState())
    val uiState: StateFlow<SerialsUiState> = _uiState.asStateFlow()
    private var searching: Job? = null
    private var page = 1

    init {
        load()
        viewModelScope.launch { masterData.refreshProducts(orgId) }
        viewModelScope.launch {
            masterData.observeProducts(orgId).collect { all ->
                _uiState.update { it.copy(products = all.filter { p -> p.trackSerial && isOnServer(p.id) }) }
            }
        }
    }

    fun onSearchChange(text: String) {
        _uiState.update { it.copy(search = text) }
        load(waitMs = 350)
    }

    fun load(waitMs: Long = 0) {
        searching?.cancel()
        searching = viewModelScope.launch {
            delay(waitMs)
            _uiState.update { it.copy(isLoading = true, error = null) }
            fetch(1)
        }
    }

    fun loadMore() {
        if (_uiState.value.isLoading || !_uiState.value.hasMore) return
        _uiState.update { it.copy(isLoading = true) }
        searching = viewModelScope.launch { fetch(page + 1) }
    }

    private suspend fun fetch(wanted: Int) {
        repository.serials(_uiState.value.search, wanted)
            .onSuccess { found ->
                page = wanted
                _uiState.update {
                    it.copy(
                        rows = if (wanted == 1) found else (it.rows + found).distinctBy { row -> row.id },
                        hasMore = found.size == ShopTypeRepository.SERIAL_PAGE,
                        isLoading = false, error = null
                    )
                }
            }
            .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.message, rows = if (wanted == 1) emptyList() else it.rows) } }
    }

    fun openForm() {
        _uiState.update { it.copy(form = SerialForm(product = it.products.singleOrNull(), branch = it.branches.firstOrNull())) }
        if (_uiState.value.branches.isNotEmpty()) return
        viewModelScope.launch {
            sales.serverBranches(orgId)
                .onSuccess { list -> _uiState.update { it.copy(branches = list, form = it.form?.copy(branch = list.first())) } }
                .onFailure { e -> _uiState.update { it.copy(form = it.form?.copy(error = e.message)) } }
        }
    }

    fun changeForm(transform: (SerialForm) -> SerialForm) = _uiState.update { it.copy(form = it.form?.let(transform)?.copy(error = null)) }

    fun closeForm() = _uiState.update { it.copy(form = null) }

    fun saveForm() {
        val form = _uiState.value.form ?: return
        val product = form.product ?: return
        val branch = form.branch ?: return
        if (form.numbers.isEmpty() || _uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            repository.registerSerials(branch.id, product.id, form.numbers)
                .onSuccess {
                    _uiState.update { it.copy(isWorking = false, form = null, message = "${form.numbers.size}টি নম্বর যোগ হয়েছে") }
                    load()
                }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, form = it.form?.copy(error = e.message)) } }
        }
    }

    fun delete(row: SerialRecord) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val failure = repository.deleteSerial(row.id).exceptionOrNull()
            _uiState.update { it.copy(isWorking = false, message = failure?.message ?: "${row.serialNo} মুছে ফেলা হয়েছে") }
            load()
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val repository: ShopTypeRepository,
        private val masterData: MasterDataRepository,
        private val sales: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SerialsViewModel(repository, masterData, sales, secureStorage) as T
    }
}
