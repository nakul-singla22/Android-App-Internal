package com.example.ui

import com.example.ui.theme.*
import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CashTransaction
import com.example.data.TransactionType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardApp(
    viewModel: CashTrackerViewModel,
    modifier: Modifier = Modifier
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val selectedTransaction by viewModel.selectedTransaction.collectAsState()
    val balanceSummary by viewModel.balanceState.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()
    val filteredTransactions by viewModel.filteredTransactions.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val startDateFilter by viewModel.startDateFilter.collectAsState()
    val endDateFilter by viewModel.endDateFilter.collectAsState()

    var showDeleteConfirmDialog by remember { mutableStateOf<CashTransaction?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentScreen) {
                            Screen.HOME -> "Cash Box"
                            Screen.HISTORY -> "Transaction Ledger"
                            Screen.ADD -> "New Entry"
                            Screen.EDIT -> "Edit Entry"
                            Screen.SUMMARY -> "Cash Analytics"
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    if (currentScreen == Screen.ADD || currentScreen == Screen.EDIT) {
                        IconButton(
                            onClick = { viewModel.navigateTo(Screen.HOME) },
                            modifier = Modifier.testTag("back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Go back"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
                )
            )
        },
        bottomBar = {
            if (currentScreen == Screen.HOME || currentScreen == Screen.HISTORY || currentScreen == Screen.SUMMARY) {
                NavigationBar(
                    modifier = Modifier.navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                ) {
                    NavigationBarItem(
                        selected = currentScreen == Screen.HOME,
                        onClick = { viewModel.navigateTo(Screen.HOME) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home dashboard") },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentScreen == Screen.HISTORY,
                        onClick = { viewModel.navigateTo(Screen.HISTORY) },
                        icon = { Icon(Icons.Default.Search, contentDescription = "History ledger") },
                        label = { Text("Ledger") }
                    )
                    NavigationBarItem(
                        selected = currentScreen == Screen.SUMMARY,
                        onClick = { viewModel.navigateTo(Screen.SUMMARY) },
                        icon = { Icon(Icons.Default.Info, contentDescription = "Summaries") },
                        label = { Text("Analytics") }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentScreen == Screen.HOME || currentScreen == Screen.HISTORY) {
                FloatingActionButton(
                    onClick = { viewModel.navigateTo(Screen.ADD) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("quick_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add new transaction")
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (currentScreen) {
                Screen.HOME -> HomeScreen(
                    balanceSummary = balanceSummary,
                    recentTransactions = transactions.take(5),
                    onViewAllClick = { viewModel.navigateTo(Screen.HISTORY) },
                    onTransactionClick = { tx -> viewModel.navigateTo(Screen.EDIT, tx) }
                )
                Screen.HISTORY -> HistoryScreen(
                    transactions = filteredTransactions,
                    searchQuery = searchQuery,
                    filterType = filterType,
                    startDate = startDateFilter,
                    endDate = endDateFilter,
                    onSearchChange = { viewModel.setSearchQuery(it) },
                    onTypeFilterChange = { viewModel.setFilterType(it) },
                    onDateFilterChange = { s, e -> viewModel.setDateFilter(s, e) },
                    onClearFilters = { viewModel.clearFilters() },
                    onTransactionClick = { tx -> viewModel.navigateTo(Screen.EDIT, tx) }
                )
                Screen.ADD -> AddEditTransactionScreen(
                    transaction = null,
                    onSave = { name, amount, type, date, note ->
                        viewModel.addTransaction(name, amount, type, date, note)
                    },
                    onCancel = { viewModel.navigateTo(Screen.HOME) }
                )
                Screen.EDIT -> AddEditTransactionScreen(
                    transaction = selectedTransaction,
                    onSave = { name, amount, type, date, note ->
                        selectedTransaction?.let {
                            viewModel.updateTransaction(it.id, name, amount, type, date, note)
                        }
                    },
                    onDelete = { tx -> showDeleteConfirmDialog = tx },
                    onCancel = { viewModel.navigateTo(Screen.HOME) }
                )
                Screen.SUMMARY -> SummaryScreen(
                    balanceSummary = balanceSummary,
                    allTransactions = transactions
                )
            }
        }

        showDeleteConfirmDialog?.let { transaction ->
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = null },
                title = { Text("Confirm Deletion", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to permanently delete this cash box entry of ${formatCurrency(transaction.amount)} by ${transaction.personName}?"
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteTransaction(transaction)
                            showDeleteConfirmDialog = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("confirm_delete_button")
                    ) {
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

// ==================== HOME SCREEN ====================
@Composable
fun HomeScreen(
    balanceSummary: BalanceSummary,
    recentTransactions: List<CashTransaction>,
    onViewAllClick: () -> Unit,
    onTransactionClick: (CashTransaction) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Current Balance Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (balanceSummary.netBalance >= 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Current Cash Box Balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (balanceSummary.netBalance >= 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = formatCurrency(balanceSummary.netBalance),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (balanceSummary.netBalance >= 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Calculated from ${balanceSummary.count} entries",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (balanceSummary.netBalance >= 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
                        }
                    )
                }
            }
        }

        // Mini Summaries Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Total Deposits",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatCurrency(balanceSummary.totalDeposits),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ProfessionalDepositGreen
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Total Withdrawals",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatCurrency(balanceSummary.totalWithdrawals),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ProfessionalWithdrawalRed
                        )
                    }
                }
            }
        }

        // Recent Entries Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (recentTransactions.isNotEmpty()) {
                    TextButton(onClick = onViewAllClick) {
                        Text("View Ledger", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Recent Entries Items
        if (recentTransactions.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Empty cache box",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "Your Cash Box is empty",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Record dynamic deposits or cash withdrawals to keep track.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        } else {
            items(recentTransactions) { tx ->
                TransactionRowItem(transaction = tx, onClick = { onTransactionClick(tx) })
            }
        }
    }
}

// ==================== TRANSACTION ROW ITEM ====================
@Composable
fun TransactionRowItem(
    transaction: CashTransaction,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Indicator Circle
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (transaction.transactionType == TransactionType.DEPOSIT.name) {
                            ProfessionalDepositBg
                        } else {
                            ProfessionalWithdrawalBg
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (transaction.transactionType == TransactionType.DEPOSIT.name) {
                        Icons.Default.Add
                    } else {
                        Icons.Default.Close
                    },
                    contentDescription = transaction.transactionType,
                    tint = if (transaction.transactionType == TransactionType.DEPOSIT.name) {
                        ProfessionalDepositGreen
                    } else {
                        ProfessionalWithdrawalRed
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Info Detail
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = transaction.personName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDate(transaction.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    transaction.note?.let {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Note",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                transaction.note?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Amount
            Text(
                text = "${if (transaction.transactionType == TransactionType.DEPOSIT.name) "+" else "-"}${formatCurrency(transaction.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (transaction.transactionType == TransactionType.DEPOSIT.name) {
                    ProfessionalDepositGreen
                } else {
                    ProfessionalWithdrawalRed
                }
            )
        }
    }
}

// ==================== HISTORY LEDGER SCREEN ====================
@Composable
fun HistoryScreen(
    transactions: List<CashTransaction>,
    searchQuery: String,
    filterType: String?,
    startDate: Long?,
    endDate: Long?,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (String?) -> Unit,
    onDateFilterChange: (Long?, Long?) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (CashTransaction) -> Unit
) {
    val context = LocalContext.current
    var isFilterExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Input Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_bar_input"),
            label = { Text("Search by Person or Notes...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        // Filter and Options Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { isFilterExpanded = !isFilterExpanded },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (filterType != null || startDate != null || endDate != null) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (filterType != null || startDate != null || endDate != null) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.List,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (filterType != null || startDate != null || endDate != null) "Filters Active" else "Filter Ledger",
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (filterType != null || startDate != null || endDate != null || searchQuery.isNotEmpty()) {
                TextButton(onClick = onClearFilters) {
                    Text("Reset All", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Expanded Filters Option Draw Drawer
        AnimatedVisibility(
            visible = isFilterExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Type Filter Block
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Transaction Type", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = filterType == null,
                                onClick = { onTypeFilterChange(null) },
                                label = { Text("All") },
                                modifier = Modifier.testTag("filter_all_chip")
                            )
                            FilterChip(
                                selected = filterType == TransactionType.DEPOSIT.name,
                                onClick = { onTypeFilterChange(TransactionType.DEPOSIT.name) },
                                label = { Text("Deposits") },
                                modifier = Modifier.testTag("filter_deposit_chip")
                            )
                            FilterChip(
                                selected = filterType == TransactionType.WITHDRAWAL.name,
                                onClick = { onTypeFilterChange(TransactionType.WITHDRAWAL.name) },
                                label = { Text("Withdrawals") },
                                modifier = Modifier.testTag("filter_withdrawal_chip")
                            )
                        }
                    }

                    // Date Filters Block
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Date Range", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Start Date Box
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val cal = Calendar.getInstance()
                                        startDate?.let { cal.timeInMillis = it }
                                        DatePickerDialog(
                                            context,
                                            { _, yr, mo, dy ->
                                                val sel = Calendar.getInstance().apply {
                                                    set(yr, mo, dy, 0, 0, 0)
                                                    set(Calendar.MILLISECOND, 0)
                                                }
                                                onDateFilterChange(sel.timeInMillis, endDate)
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    }
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = startDate?.let { formatDate(it) } ?: "From Date",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Text("to", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            // End Date Box
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val cal = Calendar.getInstance()
                                        endDate?.let { cal.timeInMillis = it }
                                        DatePickerDialog(
                                            context,
                                            { _, yr, mo, dy ->
                                                val sel = Calendar.getInstance().apply {
                                                    set(yr, mo, dy, 23, 59, 59)
                                                    set(Calendar.MILLISECOND, 999)
                                                }
                                                onDateFilterChange(startDate, sel.timeInMillis)
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    }
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = endDate?.let { formatDate(it) } ?: "To Date",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ledger list
        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recorded transactions match your search.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions) { tx ->
                    TransactionRowItem(transaction = tx, onClick = { onTransactionClick(tx) })
                }
            }
        }
    }
}

// ==================== ADD / EDIT TRANS SCREEN ====================
@Composable
fun AddEditTransactionScreen(
    transaction: CashTransaction?,
    onSave: (name: String, amount: Double, type: TransactionType, date: Long, note: String?) -> Unit,
    onDelete: ((CashTransaction) -> Unit)? = null,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf(transaction?.personName ?: "") }
    var amountStr by remember { mutableStateOf(transaction?.amount?.let { formatAmountString(it) } ?: "") }
    var transactionType by remember {
        mutableStateOf(
            if (transaction?.transactionType == TransactionType.WITHDRAWAL.name) {
                TransactionType.WITHDRAWAL
            } else {
                TransactionType.DEPOSIT
            }
        )
    }
    var transactionDate by remember { mutableStateOf(transaction?.date ?: System.currentTimeMillis()) }
    var note by remember { mutableStateOf(transaction?.note ?: "") }

    var nameError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Toggle transaction type
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (transactionType == TransactionType.DEPOSIT) ProfessionalDepositGreen else Color.Transparent
                            )
                            .clickable { transactionType = TransactionType.DEPOSIT }
                            .padding(12.dp)
                            .testTag("type_deposit_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Deposit (+)",
                            fontWeight = FontWeight.Bold,
                            color = if (transactionType == TransactionType.DEPOSIT) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (transactionType == TransactionType.WITHDRAWAL) ProfessionalWithdrawalRed else Color.Transparent
                            )
                            .clickable { transactionType = TransactionType.WITHDRAWAL }
                            .padding(12.dp)
                            .testTag("type_withdrawal_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Withdrawal (-)",
                            fontWeight = FontWeight.Bold,
                            color = if (transactionType == TransactionType.WITHDRAWAL) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Person Name Input
        item {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = name.trim().isEmpty()
                },
                label = { Text("Person Name *") },
                isError = nameError,
                supportingText = {
                    if (nameError) {
                        Text("Person name is required", color = MaterialTheme.colorScheme.error)
                    }
                },
                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("name_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Amount Input
        item {
            OutlinedTextField(
                value = amountStr,
                onValueChange = { input ->
                    // only allow numeric character formats
                    if (input.isEmpty() || input.toDoubleOrNull() != null || (input.count { it == '.' } <= 1 && input.all { it.isDigit() || it == '.' })) {
                        amountStr = input
                        val parsed = amountStr.toDoubleOrNull()
                        amountError = parsed == null || parsed <= 0
                    }
                },
                label = { Text("Amount (₹) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError,
                supportingText = {
                    if (amountError) {
                        Text("Enter a positive transaction amount", color = MaterialTheme.colorScheme.error)
                    }
                },
                leadingIcon = {
                    Text(
                        "₹   ",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Date Picker Selection Trigger Text
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val cal = Calendar.getInstance()
                        cal.timeInMillis = transactionDate
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val sel = Calendar.getInstance().apply {
                                    set(y, m, d)
                                }
                                transactionDate = sel.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Transaction Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatDate(transactionDate),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Settings, // Fallback core icon
                        contentDescription = "Pick transaction date",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Optional notes note field
        item {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes / Remark (Optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("note_input"),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3
            )
        }

        // Control Buttons Block
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Save Control Button
                Button(
                    onClick = {
                        val isNameInvalid = name.trim().isEmpty()
                        val parsedAmount = amountStr.toDoubleOrNull()
                        val isAmountInvalid = parsedAmount == null || parsedAmount <= 0

                        nameError = isNameInvalid
                        amountError = isAmountInvalid

                        if (!isNameInvalid && !isAmountInvalid && parsedAmount != null) {
                            onSave(name.trim(), parsedAmount, transactionType, transactionDate, note.trim())
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Entry", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }

                // Delete Button (Only on edit)
                if (transaction != null && onDelete != null) {
                    Button(
                        onClick = { onDelete(transaction) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("delete_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Entry", fontWeight = FontWeight.Bold)
                    }
                }

                // Cancel button
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

// ==================== SUMMARY SCREEN ====================
@Composable
fun SummaryScreen(
    balanceSummary: BalanceSummary,
    allTransactions: List<CashTransaction>
) {
    val depositTransactionsCount = allTransactions.count { it.transactionType == TransactionType.DEPOSIT.name }
    val withdrawalTransactionsCount = allTransactions.size - depositTransactionsCount

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Balance Stat Summary Chart Container Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Net Cash Movement",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(balanceSummary.netBalance),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Draw a custom financial Canvas ratio ring!
                    val depositPct = if (balanceSummary.totalDeposits + balanceSummary.totalWithdrawals == 0.0) {
                        0.5f
                    } else {
                        (balanceSummary.totalDeposits / (balanceSummary.totalDeposits + balanceSummary.totalWithdrawals)).toFloat()
                    }

                    Box(
                        modifier = Modifier.size(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(130.dp)) {
                            // Deposits circular segment (Green segment)
                            drawArc(
                                color = ProfessionalDepositGreen,
                                startAngle = -90f,
                                sweepAngle = 360f * depositPct,
                                useCenter = false,
                                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                            )
                            // Withdrawals circular segment (Red segment)
                            drawArc(
                                color = ProfessionalWithdrawalRed,
                                startAngle = -90f + (360f * depositPct),
                                sweepAngle = 360f * (1f - depositPct),
                                useCenter = false,
                                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(depositPct * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Deposits",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }

        // Details grid information
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Cash Box Distribution Summary",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Deposits Value", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            formatCurrency(balanceSummary.totalDeposits),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = ProfessionalDepositGreen
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Deposits Transaction Count", style = MaterialTheme.typography.bodyMedium)
                        Text("$depositTransactionsCount items", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Withdrawals Value", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            formatCurrency(balanceSummary.totalWithdrawals),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = ProfessionalWithdrawalRed
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Withdrawals Transaction Count", style = MaterialTheme.typography.bodyMedium)
                        Text("$withdrawalTransactionsCount items", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("All Cash Log Entities", style = MaterialTheme.typography.bodyMedium)
                        Text("${balanceSummary.count} Entries", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Let's draw a beautiful visual representation bar graph: Weekday/Month activities!
        if (allTransactions.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Daily Entry Metrics (Count)",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        // Group list of transactions by weekday count
                        val cal = Calendar.getInstance()
                        val weekdayCounts = IntArray(7) { 0 } // index 0 is Sun, ..., 6 is Sat
                        allTransactions.forEach { tx ->
                            cal.timeInMillis = tx.date
                            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0-based
                            if (dayOfWeek in 0..6) {
                                weekdayCounts[dayOfWeek]++
                            }
                        }

                        val maxCount = weekdayCounts.maxOrNull() ?: 1
                        val limitMax = if (maxCount == 0) 1 else maxCount

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val dayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                            weekdayCounts.forEachIndexed { idx, value ->
                                val pct = value.toFloat() / limitMax
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .height(90.dp * pct + 4.dp) // minimal size
                                            .background(
                                                color = if (value > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                    )
                                    Text(
                                        text = dayLabels[idx],
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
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

// ==================== CONVERSION FORMAT UTILS ====================

fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return format.format(amount)
}

fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.US)
    return sdf.format(Date(millis))
}

fun formatAmountString(amount: Double): String {
    // If it's a whole number, format it as an integer statement (avoid decimals like .0)
    return if (amount % 1.0 == 0.0) {
        amount.toInt().toString()
    } else {
        amount.toString()
    }
}
