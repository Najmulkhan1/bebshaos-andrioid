package com.bebshaos.app.ui.metalrate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.repository.MetalRateRepository
import com.bebshaos.app.util.Jewellery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

data class MetalRateUiState(
    val rates: List<MetalRate> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val perGram: Boolean = false,
    /** Only what was typed, by "GOLD:K22"; untouched boxes show and re-save the current rate. */
    val drafts: Map<String, String> = emptyMap(),
    val message: String? = null
) {
    fun textFor(metal: String, purity: String): String =
        drafts["$metal:$purity"] ?: Jewellery.findRate(rates, metal, purity)?.let {
            val shown = if (perGram) it.rate.divide(Jewellery.GRAMS_PER_BHORI, 2, RoundingMode.HALF_UP) else it.rate
            Jewellery.plain(shown)
        }.orEmpty()
}

class MetalRateViewModel(
    private val repository: MetalRateRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val orgId = secureStorage.getActiveOrganizationId().orEmpty()
    private val _uiState = MutableStateFlow(MetalRateUiState())
    val uiState: StateFlow<MetalRateUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeRates(orgId).collect { rates -> _uiState.update { it.copy(rates = rates) } }
        }
        refresh()
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = repository.refresh(orgId)
            _uiState.update { it.copy(isLoading = false, message = result.exceptionOrNull()?.message) }
        }
    }

    fun setPerGram(perGram: Boolean) = _uiState.update { it.copy(perGram = perGram, drafts = emptyMap()) }

    fun onRateChange(metal: String, purity: String, text: String) =
        _uiState.update { it.copy(drafts = it.drafts + ("$metal:$purity" to text)) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val next = mutableListOf<MetalRate>()
        for ((metal, _) in Jewellery.metals) for ((purity, purityLabel) in Jewellery.purities) {
            val current = Jewellery.findRate(state.rates, metal, purity)
            val draft = state.drafts["$metal:$purity"]
            if (draft == null) {
                if (current != null) next += current
                continue
            }
            if (draft.isBlank() && current == null) continue
            val typed = Jewellery.number(draft)
            if (typed == null || typed.signum() <= 0) {
                _uiState.update { it.copy(message = "$purityLabel এর সঠিক রেট লিখুন") }
                return
            }
            val factor = if (state.perGram) Jewellery.GRAMS_PER_BHORI else BigDecimal.ONE
            next += MetalRate(metal, purity, typed.multiply(factor).setScale(4, RoundingMode.HALF_UP).toPlainString())
        }
        if (next.isEmpty()) {
            _uiState.update { it.copy(message = "অন্তত একটি রেট দিন") }
            return
        }
        _uiState.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            repository.setRates(orgId, next)
                .onSuccess { _uiState.update { it.copy(isSaving = false, drafts = emptyMap(), message = "আজকের রেট সেভ হয়েছে") } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val repository: MetalRateRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MetalRateViewModel(repository, secureStorage) as T
    }
}
