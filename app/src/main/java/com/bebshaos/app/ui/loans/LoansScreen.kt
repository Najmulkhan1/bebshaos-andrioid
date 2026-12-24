package com.bebshaos.app.ui.loans

import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.bsTextFieldColors
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.dto.BusinessLoanDto
import com.bebshaos.app.data.remote.dto.CreateLoanRequestDto
import com.bebshaos.app.data.remote.dto.RecordLoanPaymentRequestDto
import com.bebshaos.app.ui.components.EmptyStateView
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(
    financeApiService: FinanceApiService,
    secureStorage: SecureStorage,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val orgId = remember { secureStorage.getActiveOrganizationId().orEmpty() }
    val fmt = remember { NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val todayYmd = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val nextMonthYmd = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, 1)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    var loans by remember { mutableStateOf<List<BusinessLoanDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var filterMode by remember { mutableStateOf("ALL") }
    var expandedLoanId by remember { mutableStateOf<String?>(null) }

    var showAddDialog by remember { mutableStateOf(false) }
    var payingLoan by remember { mutableStateOf<BusinessLoanDto?>(null) }

    fun loadLoans() {
        if (orgId.isBlank()) return
        scope.launch {
            isLoading = true
            errorMsg = null
            try {
                val res = financeApiService.getLoans(orgId)
                if (res.isSuccessful) {
                    loans = res.body()?.data ?: emptyList()
                } else {
                    errorMsg = "লোনের তথ্য লোড করা যায়নি (${res.code()})"
                }
            } catch (e: Exception) {
                errorMsg = e.localizedMessage ?: "নেটওয়ার্ক সমস্যা"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(orgId) {
        loadLoans()
    }

    val totalPayable = loans.sumOf { it.totalPayable }
    val totalPaid = loans.sumOf { it.totalPaid }
    val totalRemaining = loans.sumOf { it.remainingAmount }
    val monthlyEmiTotal = loans.filter { it.status == "ACTIVE" }.sumOf { minOf(it.monthlyInstallment, it.remainingAmount) }
    val nextLoan = loans.filter { it.status == "ACTIVE" && !it.nextDueDate.isNullOrBlank() }
        .minByOrNull { it.nextDueDate.orEmpty() }

    val filtered = remember(loans, filterMode) {
        loans.filter {
            when (filterMode) {
                "ACTIVE" -> it.status == "ACTIVE"
                "COMPLETED" -> it.status == "COMPLETED"
                "BANK" -> it.lenderType == "BANK"
                "PERSON" -> it.lenderType == "PERSON"
                else -> true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BsColors.Canvas, scrolledContainerColor = BsColors.Canvas),
                title = {
                    Column {
                        Text("লোন ও কিস্তির হিসাব", fontWeight = FontWeight.Bold)
                        Text(
                            "ব্যাংক ও ব্যক্তিগত লোন ট্র্যাকার",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    IconButton(onClick = { loadLoans() }, enabled = !isLoading) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "আবার লোড করুন")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = BsColors.Brand,
                contentColor = Color.White
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন লোন")
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BsColors.Canvas)
        ) {
            // Summary 2x2 Grid
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LoanStatCard(
                        label = "মোট লোন",
                        value = "৳${fmt.format(totalPayable)}",
                        valueColor = BsColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    LoanStatCard(
                        label = "মোট দিয়েছি",
                        value = "৳${fmt.format(totalPaid)}",
                        valueColor = BsColors.Success,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LoanStatCard(
                        label = "বাকি আছে",
                        value = "৳${fmt.format(totalRemaining)}",
                        valueColor = BsColors.Danger,
                        modifier = Modifier.weight(1f)
                    )
                    LoanStatCard(
                        label = if (nextLoan?.nextDueDate != null) "মাসিক কিস্তি (${nextLoan.nextDueDate})" else "মাসিক কিস্তি",
                        value = "৳${fmt.format(monthlyEmiTotal)}",
                        valueColor = BsColors.Warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "ALL" to "সব লোন",
                    "ACTIVE" to "চলমান",
                    "COMPLETED" to "পরিশোধিত",
                    "BANK" to "ব্যাংক",
                    "PERSON" to "ব্যক্তি"
                )
                items(tabs) { (key, label) ->
                    BsChip(label, filterMode == key, { filterMode = key })
                }
            }

            errorMsg?.let { msg ->
                Surface(
                    color = BsColors.DangerSubtle,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(msg, color = BsColors.Danger, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                }
            }

            if (isLoading && loans.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filtered.isEmpty()) {
                EmptyStateView(
                    message = "কোনো লোনের হিসাব নেই। নিচের + বাটনে চাপ দিয়ে ব্যাংক বা ব্যক্তির কাছ থেকে নেওয়া লোন ও কিস্তি যোগ করুন।"
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { loan ->
                        val progress = if (loan.totalPayable > 0) (loan.totalPaid / loan.totalPayable).toFloat().coerceIn(0f, 1f) else 0f
                        val isExpanded = expandedLoanId == loan.id

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(
                                                imageVector = if (loan.lenderType == "BANK") Icons.Outlined.AccountBalance else Icons.Outlined.Person,
                                                contentDescription = null,
                                                tint = BsColors.Warning,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(loan.lenderName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BsColors.Ink)
                                        }
                                        Text(
                                            text = "মাসিক কিস্তি: ৳${fmt.format(loan.monthlyInstallment)} • কিস্তি ${loan.paidInstallmentsCount}/${loan.totalInstallments}",
                                            fontSize = 12.sp,
                                            color = BsColors.InkSecondary
                                        )
                                        if (!loan.nextDueDate.isNullOrBlank() && loan.status == "ACTIVE") {
                                            Text(
                                                text = "পরবর্তী কিস্তির তারিখ: ${loan.nextDueDate}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = BsColors.Warning
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (loan.status == "COMPLETED") BsColors.SuccessSubtle else BsColors.DangerSubtle
                                    ) {
                                        Text(
                                            text = if (loan.status == "COMPLETED") "পরিশোধিত" else "চলমান",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (loan.status == "COMPLETED") BsColors.Success else BsColors.Danger,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("দিয়েছি: ৳${fmt.format(loan.totalPaid)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BsColors.Success)
                                    Text("বাকি: ৳${fmt.format(loan.remainingAmount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BsColors.Danger)
                                }

                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                                    color = if (loan.status == "COMPLETED") BsColors.Success else BsColors.Warning,
                                    trackColor = BsColors.Border
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (loan.status == "ACTIVE") {
                                        Button(
                                            shape = RoundedCornerShape(BsRadius.control),
                                            onClick = { payingLoan = loan },
                                            colors = ButtonDefaults.buttonColors(containerColor = BsColors.Success),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Outlined.Payment, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("কিস্তি দিন", fontSize = 12.sp)
                                        }
                                    }

                                    OutlinedButton(
                                        shape = RoundedCornerShape(BsRadius.control),
                                        onClick = { expandedLoanId = if (isExpanded) null else loan.id },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("ইতিহাস (${loan.payments.size})", fontSize = 12.sp)
                                    }

                                    Spacer(Modifier.weight(1f))

                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    val res = financeApiService.deleteLoan(orgId, loan.id)
                                                    if (res.isSuccessful) loadLoans()
                                                } catch (_: Exception) {}
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = BsColors.Danger, modifier = Modifier.size(18.dp))
                                    }
                                }

                                if (isExpanded) {
                                    HorizontalDivider(color = BsColors.Border)
                                    if (loan.payments.isEmpty()) {
                                        Text("এখনো কোনো কিস্তি পরিশোধ করা হয়নি।", fontSize = 12.sp, color = BsColors.InkMuted)
                                    } else {
                                        loan.payments.forEach { p ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("${p.paidAt} (${p.method})${if (!p.note.isNullOrBlank()) " • ${p.note}" else ""}", fontSize = 11.5.sp, color = BsColors.InkSecondary)
                                                Text("৳${fmt.format(p.amount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BsColors.Success)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Loan Dialog
    if (showAddDialog) {
        var lenderType by remember { mutableStateOf("BANK") }
        var lenderName by remember { mutableStateOf("") }
        var lenderPhone by remember { mutableStateOf("") }
        var principalStr by remember { mutableStateOf("") }
        var interestStr by remember { mutableStateOf("0") }
        var totalPayableStr by remember { mutableStateOf("") }
        var monthsStr by remember { mutableStateOf("12") }
        var emiStr by remember { mutableStateOf("") }
        var firstDueDate by remember { mutableStateOf(nextMonthYmd) }
        var note by remember { mutableStateOf("") }
        var isSaving by remember { mutableStateOf(false) }

        fun recalc(pStr: String, rStr: String, mStr: String) {
            val p = pStr.toDoubleOrNull() ?: return
            val r = rStr.toDoubleOrNull() ?: 0.0
            val m = mStr.toIntOrNull() ?: 1
            val tot = p * (1 + r / 100.0)
            totalPayableStr = String.format(Locale.US, "%.0f", tot)
            if (m > 0) emiStr = String.format(Locale.US, "%.0f", tot / m)
        }

        AlertDialog(
            onDismissRequest = { if (!isSaving) showAddDialog = false },
            title = { Text("নতুন লোন যোগ করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BsChip("ব্যাংক / এনজিও", lenderType == "BANK", { lenderType = "BANK" })
                        BsChip("ব্যক্তি", lenderType == "PERSON", { lenderType = "PERSON" })
                    }
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = lenderName,
                        onValueChange = { lenderName = it },
                        label = { Text(if (lenderType == "BANK") "ব্যাংকের নাম *" else "ব্যক্তির নাম *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = lenderPhone,
                        onValueChange = { lenderPhone = it },
                        label = { Text("মোবাইল / অ্যাকাউন্ট (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            colors = bsTextFieldColors(),
                            value = principalStr,
                            onValueChange = {
                                principalStr = it
                                recalc(it, interestStr, monthsStr)
                            },
                            label = { Text("মূল লোন (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            colors = bsTextFieldColors(),
                            value = interestStr,
                            onValueChange = {
                                interestStr = it
                                recalc(principalStr, it, monthsStr)
                            },
                            label = { Text("সুদ (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = totalPayableStr,
                        onValueChange = { totalPayableStr = it },
                        label = { Text("মোট পরিশোধযোগ্য (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            colors = bsTextFieldColors(),
                            value = monthsStr,
                            onValueChange = {
                                monthsStr = it
                                recalc(principalStr, interestStr, it)
                            },
                            label = { Text("কিস্তি (মাস) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            colors = bsTextFieldColors(),
                            value = emiStr,
                            onValueChange = { emiStr = it },
                            label = { Text("মাসিক কিস্তি (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = firstDueDate,
                        onValueChange = { firstDueDate = it },
                        label = { Text("প্রথম কিস্তির তারিখ (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("নোট (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(BsRadius.control),
                    enabled = !isSaving && lenderName.isNotBlank() && (principalStr.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        val principal = principalStr.toDoubleOrNull() ?: return@Button
                        val total = totalPayableStr.toDoubleOrNull() ?: principal
                        val months = (monthsStr.toIntOrNull() ?: 1).coerceAtLeast(1)
                        val emi = emiStr.toDoubleOrNull() ?: (total / months)
                        isSaving = true
                        scope.launch {
                            try {
                                val res = financeApiService.createLoan(
                                    orgId,
                                    CreateLoanRequestDto(
                                        lenderType = lenderType,
                                        lenderName = lenderName.trim(),
                                        lenderPhone = lenderPhone.trim().ifBlank { null },
                                        principalAmount = principal,
                                        interestRate = interestStr.toDoubleOrNull() ?: 0.0,
                                        totalPayable = total,
                                        totalInstallments = months,
                                        monthlyInstallment = emi,
                                        takenDate = todayYmd,
                                        firstInstallmentDate = firstDueDate.ifBlank { nextMonthYmd },
                                        notes = note.trim().ifBlank { null }
                                    )
                                )
                                if (res.isSuccessful) {
                                    showAddDialog = false
                                    loadLoans()
                                } else {
                                    errorMsg = "লোন সেভ করা যায়নি"
                                }
                            } catch (e: Exception) {
                                errorMsg = e.localizedMessage
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                ) {
                    Text(if (isSaving) "সেভ হচ্ছে..." else "সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }, enabled = !isSaving) { Text("বাতিল") }
            }
        )
    }

    // Pay Installment Dialog
    payingLoan?.let { targetLoan ->
        var amountStr by remember(targetLoan.id) {
            val def = minOf(targetLoan.monthlyInstallment, targetLoan.remainingAmount)
            mutableStateOf(String.format(Locale.US, "%.0f", if (def > 0) def else targetLoan.remainingAmount))
        }
        var method by remember { mutableStateOf(if (targetLoan.lenderType == "BANK") "BANK" else "CASH") }
        var note by remember { mutableStateOf("") }
        var isPaying by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isPaying) payingLoan = null },
            title = { Text("কিস্তি পরিশোধ — ${targetLoan.lenderName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("অবশিষ্ট বাকি: ৳${fmt.format(targetLoan.remainingAmount)}", fontSize = 13.sp, color = BsColors.Danger, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("টাকার পরিমাণ (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("CASH" to "ক্যাশ", "BANK" to "ব্যাংক", "BKASH" to "বিকাশ", "NAGAD" to "নগদ")) { (k, lbl) ->
                            BsChip(lbl, method == k, { method = k })
                        }
                    }
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("নোট (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(BsRadius.control),
                    enabled = !isPaying && (amountStr.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: return@Button
                        isPaying = true
                        scope.launch {
                            try {
                                val res = financeApiService.recordLoanPayment(
                                    orgId,
                                    targetLoan.id,
                                    RecordLoanPaymentRequestDto(
                                        amount = amt,
                                        paidAt = todayYmd,
                                        method = method,
                                        note = note.trim().ifBlank { null }
                                    )
                                )
                                if (res.isSuccessful) {
                                    payingLoan = null
                                    loadLoans()
                                }
                            } catch (e: Exception) {
                                errorMsg = e.localizedMessage
                            } finally {
                                isPaying = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BsColors.Success)
                ) {
                    Text(if (isPaying) "জমা হচ্ছে..." else "কিস্তি জমা দিন")
                }
            },
            dismissButton = {
                TextButton(onClick = { payingLoan = null }, enabled = !isPaying) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun LoanStatCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.5.sp, color = BsColors.InkMuted, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}
