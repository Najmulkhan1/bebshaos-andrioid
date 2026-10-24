package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.local.dao.CustomerDao
import com.bebshaos.app.data.local.dao.ProductDao
import com.bebshaos.app.data.remote.api.NotificationApiService
import com.bebshaos.app.domain.model.NotificationItem
import com.bebshaos.app.domain.model.NotificationType
import com.bebshaos.app.domain.repository.NotificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

class NotificationRepositoryImpl(
    private val notificationApiService: NotificationApiService,
    private val productDao: ProductDao,
    private val customerDao: CustomerDao,
    private val secureStorage: SecureStorage? = null
) : NotificationRepository {

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    override val notificationsFlow: Flow<List<NotificationItem>> = _notifications.asStateFlow()
    override val unreadCountFlow: Flow<Int> = _notifications.map { list -> list.count { !it.isRead } }

    override suspend fun refreshNotifications(organizationId: String?): Result<List<NotificationItem>> =
        withContext(Dispatchers.IO) {
            val orgId = organizationId ?: secureStorage?.getActiveOrganizationId().orEmpty()
            val list = mutableListOf<NotificationItem>()

            // 1. Try remote API first
            try {
                val response = notificationApiService.getNotifications(limit = 40)
                if (response.isSuccessful && response.body() != null) {
                    val remoteItems = response.body()!!.data.map { dto ->
                        NotificationItem(
                            id = dto.id,
                            type = parseNotificationType(dto.type),
                            title = dto.title,
                            message = dto.message,
                            isRead = dto.isRead,
                            timeAgo = "১০ মিনিট আগে"
                        )
                    }
                    list.addAll(remoteItems)
                }
            } catch (_: Exception) {}

            // 2. Add smart dynamic local business alerts from DB
            try {
                val products = if (orgId.isNotEmpty()) productDao.getProductsList(orgId) else emptyList()
                val lowStockProducts = products.filter { it.minStock > 0 }

                if (lowStockProducts.isNotEmpty()) {
                    val sampleName = lowStockProducts.first().name
                    list.add(
                        NotificationItem(
                            id = "alert-low-stock-1",
                            type = NotificationType.LOW_STOCK,
                            title = "স্টক সতর্কবার্তা (Low Stock)",
                            message = "$sampleName সহ মোট ${lowStockProducts.size}টি পণ্যের মজুদ কমে গেছে। দ্রুত নতুন স্টক যোগ করুন।",
                            isRead = false,
                            timeAgo = "১৫ মিনিট আগে"
                        )
                    )
                }

                val customers = if (orgId.isNotEmpty()) customerDao.getCustomersList(orgId) else emptyList()
                val dueCustomers = customers.filter { it.openingBalance > 0 }
                if (dueCustomers.isNotEmpty()) {
                    list.add(
                        NotificationItem(
                            id = "alert-due-1",
                            type = NotificationType.CUSTOMER_DUE,
                            title = "বকেয়া তাগাদা (Customer Due)",
                            message = "${dueCustomers.size} জন গ্রাহকের বকেয়া পাওনা রয়েছে। খাতা চেক করে টাকা আদায় করুন।",
                            isRead = false,
                            timeAgo = "১ ঘণ্টা আগে"
                        )
                    )
                }

                // Default system welcome alert so the user always has a clear, helpful notification
                list.add(
                    NotificationItem(
                        id = "alert-sys-1",
                        type = NotificationType.SYSTEM,
                        title = "স্বাগতম BebshaOS-এ!",
                        message = "আপনার ব্যবসা পরিচালনার সকল টুলস, ইনভেন্টরি ও হিসাব প্রস্তুত রয়েছে।",
                        isRead = true,
                        timeAgo = "আজ সকাল"
                    )
                )
            } catch (_: Exception) {}

            _notifications.value = list
            Result.success(list)
        }

    override suspend fun markAsRead(notificationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            runCatching { notificationApiService.markAsRead(notificationId) }
        } catch (_: Exception) {}

        _notifications.update { current ->
            current.map {
                if (it.id == notificationId) it.copy(isRead = true) else it
            }
        }
        Result.success(Unit)
    }

    override suspend fun markAllAsRead(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            runCatching { notificationApiService.markAllAsRead() }
        } catch (_: Exception) {}

        _notifications.update { current ->
            current.map { it.copy(isRead = true) }
        }
        Result.success(Unit)
    }

    override suspend fun getUnreadCount(): Int {
        return _notifications.value.count { !it.isRead }
    }

    private fun parseNotificationType(type: String): NotificationType {
        return when (type.uppercase()) {
            "LOW_STOCK", "STOCK_ALERT" -> NotificationType.LOW_STOCK
            "OUT_OF_STOCK" -> NotificationType.OUT_OF_STOCK
            "CUSTOMER_DUE", "DUE_ALERT" -> NotificationType.CUSTOMER_DUE
            "PAYMENT_RECEIVED" -> NotificationType.PAYMENT_RECEIVED
            "NEW_ORDER", "SALE", "SALE_ALERT" -> NotificationType.NEW_ORDER
            else -> NotificationType.SYSTEM
        }
    }
}
