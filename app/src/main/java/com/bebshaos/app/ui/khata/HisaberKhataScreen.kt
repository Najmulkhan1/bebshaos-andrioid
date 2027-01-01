package com.bebshaos.app.ui.khata

import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.bsTextFieldColors
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.data.remote.dto.decodeDataOrSelf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.api.MasterDataApiService
import com.bebshaos.app.data.remote.dto.CreateCustomerRequestDto
import com.bebshaos.app.data.remote.dto.CreateManualJournalEntryRequestDto
import com.bebshaos.app.data.remote.dto.CustomerDto
import com.bebshaos.app.data.remote.dto.JournalEntryDto
import com.bebshaos.app.data.remote.dto.JournalEntryLineRequestDto
import com.bebshaos.app.data.remote.dto.LedgerAccountDto
import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.data.remote.dto.UpdateCustomerRequestDto
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val KhataCreamBg = BsColors.Canvas
private val KhataOrange = BsColors.Brand
private val KhataTextDark = BsColors.Ink
private val KhataTextMuted = BsColors.InkMuted
private val KhataBorder = BsColors.Border
private val KhataGreen = BsColors.Success
private val KhataRed = BsColors.Danger

private data class KhataCartItem(
    val name: String,
    val qty: Double,
    val unit: String,
    val rate: Double,
    val purchasePrice: Double = 0.0
) {
    val lineTotal: Double
        get() {
            val effectiveQty = when (unit) {
                "গ্রাম" -> qty / 1000.0
                "মিলি" -> qty / 1000.0
                else -> qty
            }
            return effectiveQty * rate
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisaberKhataScreen(
    financeApiService: FinanceApiService,
    masterDataApiService: MasterDataApiService,
    secureStorage: SecureStorage,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val orgId = remember { secureStorage.getActiveOrganizationId() ?: "" }
    val branchId: String? = null

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    var entries by remember { mutableStateOf<List<JournalEntryDto>>(emptyList()) }
    var customers by remember { mutableStateOf<List<CustomerDto>>(emptyList()) }
    var products by remember { mutableStateOf<List<ProductDto>>(emptyList()) }
    var accounts by remember { mutableStateOf<List<LedgerAccountDto>>(emptyList()) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = এন্ট্রি খাতা, 1 = কাস্টমার তালিকা
    var searchQuery by remember { mutableStateOf("") }
    var entryFilter by remember { mutableStateOf("ALL") } // ALL, DUE, CASH

    var showNewEntryDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerDto?>(null) }
    var showCreateCustomerDialog by remember { mutableStateOf(false) }

    fun loadAll() {
        if (orgId.isBlank()) {
            errorMessage = "অর্গানাইজেশন নির্বাচন করা নেই"
            isLoading = false
            return
        }
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                val entriesRes = financeApiService.getJournalEntries(orgId, page = 1, limit = 80)
                if (entriesRes.isSuccessful) {
                    entries = entriesRes.body()?.decodeDataOrSelf<com.bebshaos.app.data.remote.dto.JournalEntriesPageDto>()?.entries ?: emptyList()
                }
                val custRes = masterDataApiService.getCustomers(orgId, page = 1, limit = 100)
                if (custRes.isSuccessful) {
                    customers = custRes.body()?.data ?: emptyList()
                }
                val prodRes = masterDataApiService.getProducts(page = 1, limit = 100)
                if (prodRes.isSuccessful) {
                    // Dues in a wholesale shop are mostly trade buyers'; the rate stays editable
                    val wholesale = secureStorage.isActiveOrganizationWholesale()
                    products = prodRes.body()?.data.orEmpty().map { if (wholesale) it.copy(sellingPrice = it.wholesalePrice ?: it.sellingPrice) else it }
                }
                val accRes = financeApiService.getLedgerAccounts(orgId)
                if (accRes.isSuccessful) {
                    accounts = accRes.body()?.decodeDataOrSelf<List<com.bebshaos.app.data.remote.dto.LedgerAccountDto>>() ?: emptyList()
                }
            } catch (e: Exception) {
                errorMessage = "তথ্য লোড করতে সমস্যা হয়েছে: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(orgId) {
        loadAll()
    }

    val filteredEntries = remember(entries, searchQuery, entryFilter) {
        entries.filter { e ->
            val desc = (e.description ?: "") + " " + (e.entryNumber ?: "")
            val matchesSearch = searchQuery.isBlank() || desc.contains(searchQuery, ignoreCase = true)
            val isCash = (e.description ?: "").contains("নগদ", ignoreCase = true) ||
                e.lines.any { (it.shownName ?: "").contains("Cash", ignoreCase = true) && it.debit > 0 }
            val isDue = (e.description ?: "").contains("বাকি", ignoreCase = true) ||
                e.lines.any { (it.shownName ?: "").contains("Receivable", ignoreCase = true) && it.debit > 0 }
            val matchesFilter = when (entryFilter) {
                "CASH" -> isCash
                "DUE" -> isDue
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val filteredCustomers = remember(customers, searchQuery) {
        customers.filter { c ->
            searchQuery.isBlank() ||
                c.name.contains(searchQuery, ignoreCase = true) ||
                (c.phone ?: "").contains(searchQuery, ignoreCase = true) ||
                (c.address ?: "").contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = KhataCreamBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "হিসাবের খাতা",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = KhataTextDark
                        )
                        Text(
                            text = "বাকি ও নগদ বিক্রি • কাস্টমার ও পণ্য",
                            fontSize = 11.5.sp,
                            color = KhataTextMuted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান", tint = KhataTextDark)
                    }
                },
                actions = {
                    IconButton(onClick = { loadAll() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "আবার লোড করুন", tint = KhataTextDark)
                    }
                    Button(
                        onClick = { showNewEntryDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = KhataOrange),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("নতুন এন্ট্রি", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BsColors.Canvas)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            errorMessage?.let { msg ->
                Surface(
                    color = BsColors.DangerSubtle,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = KhataRed, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                }
            }
            successMessage?.let { msg ->
                Surface(
                    color = BsColors.SuccessSubtle,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, color = KhataGreen, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { successMessage = null }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = null, tint = KhataGreen, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Tab switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BsColors.SurfaceSunken, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("এন্ট্রি খাতা (${entries.size})", "কাস্টমার (${customers.size})").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        color = if (selected) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = idx }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) KhataOrange else KhataTextMuted
                            )
                        }
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        if (activeTab == 0) "বিবরণ বা এন্ট্রি নম্বর খুঁজুন..." else "কাস্টমারের নাম, ফোন বা ঠিকানা খুঁজুন...",
                        fontSize = 13.sp
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = KhataTextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = KhataOrange,
                    unfocusedBorderColor = KhataBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (activeTab == 0) {
                // Filter chips for entries
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "সব", "DUE" to "বাকিতে বিক্রি", "CASH" to "নগদ বিক্রি").forEach { (key, label) ->
                        BsChip(label, entryFilter == key, { entryFilter = key })
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(
                        onClick = { showCreateCustomerDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KhataOrange)
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = KhataOrange, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("নতুন কাস্টমার যোগ করুন", color = KhataOrange, fontSize = 12.sp)
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KhataOrange)
                }
            } else if (activeTab == 0) {
                if (filteredEntries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("কোনো খাতার এন্ট্রি পাওয়া যায়নি", color = KhataTextMuted, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            val isCash = (entry.description ?: "").contains("নগদ", ignoreCase = true) ||
                                entry.lines.any { (it.shownName ?: "").contains("Cash", ignoreCase = true) && it.debit > 0 }
                            val isDue = (entry.description ?: "").contains("বাকি", ignoreCase = true) ||
                                entry.lines.any { (it.shownName ?: "").contains("Receivable", ignoreCase = true) && it.debit > 0 }
                            val badgeLabel = when {
                                isCash -> "নগদ বিক্রি"
                                isDue -> "বাকিতে বিক্রি"
                                else -> "খাতা"
                            }
                            val badgeColor = when {
                                isCash -> KhataGreen
                                isDue -> KhataOrange
                                else -> KhataTextMuted
                            }

                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = entry.entryNumber ?: "JE",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = KhataTextDark
                                            )
                                            Surface(
                                                color = badgeColor.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = badgeLabel,
                                                    color = badgeColor,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatKhataCurrency(entry.amount),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = KhataTextDark
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = entry.description ?: "বিবরণ নেই",
                                        fontSize = 13.sp,
                                        color = KhataTextDark,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = (entry.shownDate ?: "").take(10),
                                        fontSize = 11.5.sp,
                                        color = KhataTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (filteredCustomers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("কোনো কাস্টমার পাওয়া যায়নি", color = KhataTextMuted, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredCustomers, key = { it.id }) { cust ->
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(KhataOrange.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cust.name.take(1).uppercase(),
                                            color = KhataOrange,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cust.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = KhataTextDark)
                                        Text(
                                            text = "ফোন: ${cust.phone?.ifBlank { "নেই" } ?: "নেই"}",
                                            fontSize = 12.sp,
                                            color = KhataTextMuted
                                        )
                                        if (!cust.address.isNullOrBlank()) {
                                            Text(
                                                text = "ঠিকানা: ${cust.address}",
                                                fontSize = 11.5.sp,
                                                color = KhataTextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { editingCustomer = cust }) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = "Edit customer",
                                            tint = KhataOrange,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewEntryDialog) {
        NewKhataEntryDialog(
            customers = customers,
            products = products,
            accounts = accounts,
            onDismiss = { showNewEntryDialog = false },
            onCreateCustomerQuick = { name, phone, address ->
                scope.launch {
                    try {
                        val res = masterDataApiService.createCustomer(
                            orgId,
                            CreateCustomerRequestDto(name = name, phone = phone.ifBlank { null }, address = address.ifBlank { null })
                        )
                        if (res.isSuccessful && res.body()?.data != null) {
                            customers = listOf(res.body()!!.data) + customers
                        }
                    } catch (_: Exception) {}
                }
            },
            onSubmit = { saleType, selectedCustomer, items, manualAmount, note ->
                scope.launch {
                    try {
                        val arAccount = accounts.firstOrNull {
                            it.category.equals("ACCOUNTS_RECEIVABLE", ignoreCase = true) ||
                                it.name.contains("Receivable", ignoreCase = true)
                        }
                        val cashAccount = accounts.firstOrNull {
                            it.category.equals("CASH", ignoreCase = true) ||
                                it.name.contains("Cash", ignoreCase = true)
                        }
                        val salesAccount = accounts.firstOrNull {
                            it.type.equals("REVENUE", ignoreCase = true) ||
                                it.name.contains("Sales", ignoreCase = true)
                        }

                        val debitAccount = if (saleType == "CASH") (cashAccount ?: arAccount) else (arAccount ?: cashAccount)
                        if (debitAccount == null || salesAccount == null) {
                            errorMessage = "অ্যাকাউন্ট পাওয়া যায়নি (Cash/Receivable বা Sales)"
                            return@launch
                        }

                        val computedTotal = if (items.isNotEmpty()) items.sumOf { it.lineTotal } else manualAmount
                        if (computedTotal <= 0.0) {
                            errorMessage = "টাকার পরিমাণ ০ এর বেশি হতে হবে"
                            return@launch
                        }

                        val itemsDesc = if (items.isNotEmpty()) {
                            items.joinToString(", ") { "${it.name} (${it.qty} ${it.unit})" }
                        } else ""
                        val typeLabel = if (saleType == "CASH") "নগদ বিক্রি" else "বাকিতে বিক্রি"
                        val custLabel = selectedCustomer?.let { " — ${it.name}" } ?: ""
                        val fullDesc = buildString {
                            append(typeLabel)
                            append(custLabel)
                            if (itemsDesc.isNotBlank()) append(" | পণ্য: $itemsDesc")
                            if (note.isNotBlank()) append(" ($note)")
                        }

                        val req = CreateManualJournalEntryRequestDto(
                            branchId = branchId,
                            description = fullDesc,
                            sourceType = "MANUAL",
                            lines = listOf(
                                JournalEntryLineRequestDto(
                                    accountId = debitAccount.id,
                                    debit = computedTotal,
                                    credit = 0.0,
                                    customerId = selectedCustomer?.id,
                                    description = fullDesc
                                ),
                                JournalEntryLineRequestDto(
                                    accountId = salesAccount.id,
                                    debit = 0.0,
                                    credit = computedTotal,
                                    customerId = selectedCustomer?.id,
                                    description = fullDesc
                                )
                            )
                        )
                        val res = financeApiService.createManualJournalEntry(orgId, req)
                        if (res.isSuccessful) {
                            showNewEntryDialog = false
                            successMessage = "$typeLabel সফলভাবে হিসাবের খাতায় যোগ হয়েছে!"
                            loadAll()
                        } else {
                            errorMessage = "এন্ট্রি সেভ করা যায়নি (${res.code()})"
                        }
                    } catch (e: Exception) {
                        errorMessage = "ত্রুটি: ${e.message}"
                    }
                }
            }
        )
    }

    editingCustomer?.let { cust ->
        CustomerEditDialog(
            title = "কাস্টমার তথ্য আপডেট করুন",
            initialName = cust.name,
            initialPhone = cust.phone ?: "",
            initialAddress = cust.address ?: "",
            onDismiss = { editingCustomer = null },
            onSave = { name, phone, address ->
                scope.launch {
                    try {
                        val res = masterDataApiService.updateCustomer(
                            orgId,
                            cust.id,
                            UpdateCustomerRequestDto(
                                name = name,
                                phone = phone.ifBlank { null },
                                address = address.ifBlank { null }
                            )
                        )
                        if (res.isSuccessful) {
                            editingCustomer = null
                            successMessage = "কাস্টমার তথ্য আপডেট হয়েছে"
                            loadAll()
                        } else {
                            errorMessage = "আপডেট করা যায়নি (${res.code()})"
                        }
                    } catch (e: Exception) {
                        errorMessage = "ত্রুটি: ${e.message}"
                    }
                }
            }
        )
    }

    if (showCreateCustomerDialog) {
        CustomerEditDialog(
            title = "নতুন কাস্টমার যোগ করুন",
            initialName = "",
            initialPhone = "",
            initialAddress = "",
            onDismiss = { showCreateCustomerDialog = false },
            onSave = { name, phone, address ->
                scope.launch {
                    try {
                        val res = masterDataApiService.createCustomer(
                            orgId,
                            CreateCustomerRequestDto(
                                name = name,
                                phone = phone.ifBlank { null },
                                address = address.ifBlank { null }
                            )
                        )
                        if (res.isSuccessful) {
                            showCreateCustomerDialog = false
                            successMessage = "নতুন কাস্টমার যোগ হয়েছে"
                            loadAll()
                        } else {
                            errorMessage = "কাস্টমার যোগ করা যায়নি (${res.code()})"
                        }
                    } catch (e: Exception) {
                        errorMessage = "ত্রুটি: ${e.message}"
                    }
                }
            }
        )
    }
}

@Composable
private fun NewKhataEntryDialog(
    customers: List<CustomerDto>,
    products: List<ProductDto>,
    accounts: List<LedgerAccountDto>,
    onDismiss: () -> Unit,
    onCreateCustomerQuick: (String, String, String) -> Unit,
    onSubmit: (saleType: String, customer: CustomerDto?, items: List<KhataCartItem>, manualAmount: Double, note: String) -> Unit
) {
    var saleType by remember { mutableStateOf("DUE") } // DUE or CASH
    var selectedCustomer by remember { mutableStateOf<CustomerDto?>(null) }
    var customerSearch by remember { mutableStateOf("") }
    var showCustomerPicker by remember { mutableStateOf(false) }

    var productSearch by remember { mutableStateOf("") }
    var showProductPicker by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<ProductDto?>(null) }
    var customItemName by remember { mutableStateOf("") }
    var itemQtyText by remember { mutableStateOf("1") }
    var itemUnit by remember { mutableStateOf("পিস") }
    var itemRateText by remember { mutableStateOf("") }
    var showPurchaseCost by remember { mutableStateOf(false) }

    var cartItems by remember { mutableStateOf<List<KhataCartItem>>(emptyList()) }
    var manualAmountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    // Weight/Calc helper
    var calcQtyText by remember { mutableStateOf("") }
    var calcRateText by remember { mutableStateOf("") }
    var showQuickCalc by remember { mutableStateOf(false) }

    val totalFromCart = cartItems.sumOf { it.lineTotal }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("নতুন হিসাব এন্ট্রি", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = KhataTextDark)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                // Sale Type Toggle: বাকিতে বিক্রি vs নগদ বিক্রি
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("DUE" to "বাকিতে বিক্রি", "CASH" to "নগদ বিক্রি").forEach { (key, label) ->
                        val active = saleType == key
                        Surface(
                            color = if (active) KhataOrange else BsColors.SurfaceSunken,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { saleType = key }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    color = if (active) Color.White else KhataTextDark,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // Customer Selector (Required for DUE, Optional for CASH)
                Text(
                    text = if (saleType == "DUE") "কাস্টমার নির্বাচন করুন *" else "কাস্টমার (ঐচ্ছিক - নগদ বিক্রি)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KhataTextDark
                )
                OutlinedButton(
                    onClick = { showCustomerPicker = !showCustomerPicker },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selectedCustomer?.let { "${it.name}${it.phone?.let { p -> " ($p)" } ?: ""}" }
                            ?: "কাস্টমার বেছে নিন...",
                        color = if (selectedCustomer != null) KhataTextDark else KhataTextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = KhataTextMuted)
                }

                if (showCustomerPicker) {
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = customerSearch,
                        onValueChange = { customerSearch = it },
                        placeholder = { Text("নাম বা ফোন দিয়ে খুঁজুন...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState())
                            .background(BsColors.Canvas, RoundedCornerShape(8.dp))
                    ) {
                        if (saleType == "CASH") {
                            Text(
                                "কাস্টমার ছাড়া (ওয়াক-ইন)",
                                fontSize = 12.sp,
                                color = KhataOrange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomer = null
                                        showCustomerPicker = false
                                    }
                                    .padding(8.dp)
                            )
                        }
                        customers.filter {
                            customerSearch.isBlank() ||
                                it.name.contains(customerSearch, ignoreCase = true) ||
                                (it.phone ?: "").contains(customerSearch, ignoreCase = true)
                        }.take(15).forEach { cust ->
                            Text(
                                "${cust.name} ${cust.phone ?: ""}",
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomer = cust
                                        showCustomerPicker = false
                                    }
                                    .padding(8.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = KhataBorder)

                // Product Picker / Custom Item Adder
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("পণ্য যোগ করুন (ঐচ্ছিক)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KhataTextDark)
                    Text(
                        text = if (showProductPicker) "তালিকা লুকান" else "পণ্য তালিকা থেকে বাছুন",
                        fontSize = 11.5.sp,
                        color = KhataOrange,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { showProductPicker = !showProductPicker }
                    )
                }

                if (showProductPicker) {
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = productSearch,
                        onValueChange = { productSearch = it },
                        placeholder = { Text("পণ্যের নাম খুঁজুন...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 130.dp)
                            .verticalScroll(rememberScrollState())
                            .background(BsColors.Canvas, RoundedCornerShape(8.dp))
                    ) {
                        products.filter {
                            productSearch.isBlank() || it.name.contains(productSearch, ignoreCase = true)
                        }.take(15).forEach { prod ->
                            val defaultRate = if (prod.sellingPrice > 0.0) prod.sellingPrice else prod.purchasePrice
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedProduct = prod
                                        customItemName = prod.name
                                        itemRateText = if (defaultRate > 0) defaultRate.toString() else ""
                                        showProductPicker = false
                                    }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(prod.name, fontSize = 12.sp, color = KhataTextDark)
                                Text("৳${defaultRate.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = KhataOrange)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = customItemName,
                    onValueChange = { customItemName = it },
                    label = { Text("পণ্যের নাম", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Masked purchase price indicator when product has purchasePrice
                selectedProduct?.let { prod ->
                    if (prod.purchasePrice > 0.0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (showPurchaseCost) "ক্রয়মূল্য: ৳${prod.purchasePrice}" else "ক্রয়মূল্য: ••••",
                                fontSize = 11.5.sp,
                                color = KhataTextMuted
                            )
                            Text(
                                text = if (showPurchaseCost) "লুকান" else "দেখুন",
                                fontSize = 11.5.sp,
                                color = KhataOrange,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showPurchaseCost = !showPurchaseCost }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = itemQtyText,
                        onValueChange = { itemQtyText = it },
                        label = { Text("পরিমাণ", fontSize = 11.5.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = itemRateText,
                        onValueChange = { itemRateText = it },
                        label = { Text("দর (৳)", fontSize = 11.5.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Unit chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("পিস", "কেজি", "গ্রাম", "লিটার", "মিলি").forEach { unit ->
                        BsChip(unit, itemUnit == unit, { itemUnit = unit })
                    }
                }

                OutlinedButton(
                    onClick = {
                        val qty = itemQtyText.toDoubleOrNull() ?: 0.0
                        val rate = itemRateText.toDoubleOrNull() ?: 0.0
                        val name = customItemName.trim()
                        if (name.isNotBlank() && qty > 0 && rate > 0) {
                            cartItems = cartItems + KhataCartItem(
                                name = name,
                                qty = qty,
                                unit = itemUnit,
                                rate = rate,
                                purchasePrice = selectedProduct?.purchasePrice ?: 0.0
                            )
                            customItemName = ""
                            itemQtyText = "1"
                            itemRateText = ""
                            selectedProduct = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("তালিকায় পণ্য যোগ করুন", fontSize = 12.sp)
                }

                if (cartItems.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BsColors.Canvas, RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        cartItems.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${item.name} (${item.qty} ${item.unit} × ৳${item.rate})",
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("৳${String.format(Locale.US, "%.2f", item.lineTotal)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                IconButton(
                                    onClick = { cartItems = cartItems.filterIndexed { i, _ -> i != idx } },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = KhataRed, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                        Text(
                            "মোট পণ্যের দাম: ৳${String.format(Locale.US, "%.2f", totalFromCart)}",
                            fontWeight = FontWeight.Bold,
                            color = KhataOrange,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    // Direct manual amount + quick calculator helper
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = manualAmountText,
                        onValueChange = { manualAmountText = it },
                        label = { Text("মোট টাকা (৳) *", fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (showQuickCalc) "ক্যালকুলেটর বন্ধ করুন" else "ক্যালকুলেটর / ওজন হিসাব ব্যবহার করুন",
                        fontSize = 11.5.sp,
                        color = KhataOrange,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { showQuickCalc = !showQuickCalc }
                    )
                    if (showQuickCalc) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                colors = bsTextFieldColors(),
                                value = calcQtyText,
                                onValueChange = { calcQtyText = it },
                                label = { Text("পরিমাণ", fontSize = 11.5.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                colors = bsTextFieldColors(),
                                value = calcRateText,
                                onValueChange = { calcRateText = it },
                                label = { Text("দর", fontSize = 11.5.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                shape = RoundedCornerShape(BsRadius.control),
                                onClick = {
                                    val res = (calcQtyText.toDoubleOrNull() ?: 0.0) * (calcRateText.toDoubleOrNull() ?: 0.0)
                                    if (res > 0) manualAmountText = String.format(Locale.US, "%.2f", res)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = KhataOrange)
                            ) {
                                Text("বসান", fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("মন্তব্য / নোট (ঐচ্ছিক)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val canSubmit = (saleType == "CASH" || selectedCustomer != null) &&
                    (cartItems.isNotEmpty() || (manualAmountText.toDoubleOrNull() ?: 0.0) > 0.0)

                Button(
                    onClick = {
                        val manualAmt = manualAmountText.toDoubleOrNull() ?: 0.0
                        onSubmit(saleType, selectedCustomer, cartItems, manualAmt, noteText.trim())
                    },
                    enabled = canSubmit,
                    colors = ButtonDefaults.buttonColors(containerColor = KhataOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("হিসাবের খাতায় সেভ করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CustomerEditDialog(
    title: String,
    initialName: String,
    initialPhone: String,
    initialAddress: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var address by remember { mutableStateOf(initialAddress) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = KhataTextDark)
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("কাস্টমারের নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("ফোন নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("ঠিকানা") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("বাতিল")
                    }
                    Button(
                        shape = RoundedCornerShape(BsRadius.control),
                        onClick = { if (name.isNotBlank()) onSave(name.trim(), phone.trim(), address.trim()) },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = KhataOrange),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("সেভ করুন")
                    }
                }
            }
        }
    }
}

private fun formatKhataCurrency(amount: Double): String = com.bebshaos.app.ui.components.formatTaka(java.math.BigDecimal.valueOf(amount))
