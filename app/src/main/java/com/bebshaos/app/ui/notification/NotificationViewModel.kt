package com.bebshaos.app.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.domain.model.NotificationItem
import com.bebshaos.app.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NotificationFilter {
    ALL,
    UNREAD
}

data class NotificationUiState(
    val notifications: List<NotificationItem> = emptyList(),
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val filter: NotificationFilter = NotificationFilter.ALL
)

class NotificationViewModel(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(NotificationFilter.ALL)
    private val _isLoading = MutableStateFlow(false)

    val uiState: StateFlow<NotificationUiState> = combine(
        notificationRepository.notificationsFlow,
        notificationRepository.unreadCountFlow,
        _filter,
        _isLoading
    ) { notifications: List<NotificationItem>, unreadCount: Int, filter: NotificationFilter, loading: Boolean ->
        val filteredList = when (filter) {
            NotificationFilter.ALL -> notifications
            NotificationFilter.UNREAD -> notifications.filter { !it.isRead }
        }
        NotificationUiState(
            notifications = filteredList,
            unreadCount = unreadCount,
            isLoading = loading,
            filter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NotificationUiState(isLoading = true)
    )

    init {
        refresh()
    }

    fun setFilter(filter: NotificationFilter) {
        _filter.value = filter
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                notificationRepository.refreshNotifications()
            } catch (_: Exception) {
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun markAsRead(id: String) {
        viewModelScope.launch {
            try {
                notificationRepository.markAsRead(id)
            } catch (_: Exception) {
            }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                notificationRepository.markAllAsRead()
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: NotificationRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NotificationViewModel(repository) as T
            }
        }
    }
}
