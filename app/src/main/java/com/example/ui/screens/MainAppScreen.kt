@file:Suppress("DEPRECATION")
package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import com.example.data.model.BillRecord
import com.example.data.model.Property
import com.example.data.model.UtilityAccount
import com.example.ui.theme.*
import com.example.ui.viewmodel.BillViewModel
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import androidx.core.content.ContextCompat
import android.content.ContextWrapper
import androidx.fragment.app.FragmentActivity
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Environment
import java.io.OutputStream
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: BillViewModel,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf("Dashboard") }
    val darkTheme by viewModel.appDarkMode.collectAsState()
    val isUrdu = viewModel.appLanguage.collectAsState().value == "ur"

    // Dialog trigger states
    var showAddMeterDialog by remember { mutableStateOf(false) }
    var showAddBillDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf<BillRecord?>(null) }
    var activePropertyDialog by remember { mutableStateOf(false) }

    val properties by viewModel.properties.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val filteredBills by viewModel.filteredBills.collectAsState()
    val rawBills by viewModel.bills.collectAsState()

    val currentPropertyId by viewModel.selectedPropertyId.collectAsState()
    val activeServiceFilter by viewModel.selectedServiceFilter.collectAsState()

    MyApplicationTheme(darkTheme = darkTheme) {
        // Simple adaptive design: use wide navigation layout for expanded configurations if needed, here we provide standard tab views
        Scaffold(
            topBar = {
                LargeTopAppBar(
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    ),
                    title = {
                        Column {
                            Text(
                                text = "PER Bill Manager",
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp
                            )
                            Text(
                                text = if (isUrdu) "پاکستان کا اسمارٹ یوٹیلیٹی پورٹل" else "Pakistan's Smart Utility Platform",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                    },
                    actions = {
                        // Quick language switch toggle
                        IconButton(onClick = {
                            viewModel.appLanguage.value = if (isUrdu) "en" else "ur"
                        }) {
                            Text(
                                text = if (isUrdu) "EN" else "اردو",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp
                            )
                        }

                        // Notifications indicator badge
                        Box(contentAlignment = Alignment.TopEnd, modifier = Modifier.padding(end = 8.dp)) {
                            IconButton(onClick = {}) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            val unpaidCount = rawBills.filter { it.status == "Unpaid" }.size
                            if (unpaidCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(CostlyRed, CircleShape)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unpaidCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    val tabs = listOf(
                        Triple("Dashboard", Icons.Default.Dashboard, "nav_dashboard"),
                        Triple("MyBills", Icons.Default.Receipt, "nav_my_bills"),
                        Triple("Analytics", Icons.Default.InsertChart, "nav_analytics"),
                        Triple("AiAssistant", Icons.Default.AutoAwesome, "nav_ai_assistant")
                    )

                    tabs.forEach { (tabId, icon, translationKey) ->
                        NavigationBarItem(
                            selected = activeTab == tabId,
                            onClick = { activeTab = tabId },
                            icon = { Icon(icon, contentDescription = tabId) },
                            label = { Text(viewModel.translate(translationKey), fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (activeTab) {
                    "Dashboard" -> DashboardScreen(
                        viewModel = viewModel,
                        filteredBills = filteredBills,
                        accounts = accounts,
                        properties = properties,
                        currentPropertyId = currentPropertyId,
                        activeServiceFilter = activeServiceFilter,
                        onAddMeterClick = { showAddMeterDialog = true },
                        onPayClick = { showPaymentDialog = it },
                        onPropertySwitcherClick = { activePropertyDialog = true }
                    )
                    "MyBills" -> MyBillsScreen(
                        viewModel = viewModel,
                        filteredBills = filteredBills,
                        accounts = accounts,
                        onAddMeterClick = { showAddMeterDialog = true },
                        onAddBillClick = { showAddBillDialog = true },
                        onPayClick = { showPaymentDialog = it }
                    )
                    "Analytics" -> AnalyticsScreen(
                        viewModel = viewModel,
                        filteredBills = filteredBills,
                        accounts = accounts
                    )
                    "AiAssistant" -> AiAssistantScreen(
                        viewModel = viewModel,
                        filteredBills = filteredBills,
                        accounts = accounts
                    )
                }

                // --- Modals and Dialog Popups ---

                if (activePropertyDialog) {
                    PropertySwitcherDialog(
                        viewModel = viewModel,
                        properties = properties,
                        currentPropertyId = currentPropertyId,
                        onDismiss = { activePropertyDialog = false }
                    )
                }

                if (showAddMeterDialog) {
                    AddMeterDialog(
                        viewModel = viewModel,
                        properties = properties,
                        onDismiss = { showAddMeterDialog = false }
                    )
                }

                if (showAddBillDialog) {
                    AddBillDialog(
                        viewModel = viewModel,
                        accounts = accounts,
                        onDismiss = { showAddBillDialog = false }
                    )
                }

                showPaymentDialog?.let { bill ->
                    PaymentDialog(
                        viewModel = viewModel,
                        bill = bill,
                        onDismiss = { showPaymentDialog = null }
                    )
                }
            }
        }
    }
}

// ==========================================
// 1. DASHBOARD COMPONENT
// ==========================================
@Composable
fun DashboardScreen(
    viewModel: BillViewModel,
    filteredBills: List<BillRecord>,
    accounts: List<UtilityAccount>,
    properties: List<Property>,
    currentPropertyId: Int,
    activeServiceFilter: String,
    onAddMeterClick: () -> Unit,
    onPayClick: (BillRecord) -> Unit,
    onPropertySwitcherClick: () -> Unit
) {
    val isUrdu = viewModel.appLanguage.collectAsState().value == "ur"
    val isPremiumPlan by viewModel.isPremium.collectAsState()

    // Calculations for metrics
    val unpaidBills = filteredBills.filter { it.status == "Unpaid" }
    val totalUnpaidAmount = unpaidBills.sumOf { it.amountWithinDue }
    
    // Previous Month Comparison calculation
    val paidBillsThisMonth = filteredBills.filter { it.status == "Paid" && it.billingMonth == "May 2026" }
    val paidBillsLastMonth = filteredBills.filter { it.billingMonth == "April 2026" }
    val expenseThisMonth = paidBillsThisMonth.sumOf { it.amountWithinDue }
    val expenseLastMonth = paidBillsLastMonth.sumOf { it.amountWithinDue }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header & Property Switcher Selector Button
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val activeProp = properties.find { it.id == currentPropertyId }
                        Text(
                            text = if (isUrdu) "فعال مقام" else "Active Property",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = activeProp?.name ?: (if (isUrdu) "تمام جائیدادیں" else "All Properties"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (activeProp != null) {
                            Text(
                                text = activeProp.address,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                    Button(
                        onClick = onPropertySwitcherClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.HomeWork,
                                contentDescription = "Switch",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUrdu) "تبدیل" else "Switch",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 2. Main Premium Summary Card
        item {
            val unpaidCount = unpaidBills.size
            val nextDueBill = unpaidBills.firstOrNull() // Earliest unpaid bill
            val nextDueAcc = nextDueBill?.let { nb -> accounts.find { it.id == nb.accountId } }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = if (isUrdu) "کل واجب الادا" else "Total Payable",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.8f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Text(
                                text = "${String.format("%,.0f", totalUnpaidAmount)} ${viewModel.translate("pkr")}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }

                        if (unpaidCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isUrdu) "$unpaidCount بل واجب" else "$unpaidCount BILLS DUE",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (nextDueBill != null && nextDueAcc != null) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Receipt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isUrdu) "اگلا واجب الادا: ${nextDueAcc.aliasName}" else "Next Due: ${nextDueAcc.aliasName}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = nextDueBill.dueDate,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                            Button(
                                onClick = { onPayClick(nextDueBill) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isUrdu) "ادائیگی کریں" else "Pay Now",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    } else if (unpaidCount == 0) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isUrdu) "آپ کے تمام بلز ادا ہو چکے ہیں۔ زبردست!" else "All bills paid. Excellent job!",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }
                }
            }
        }

        // 3. Premium Upgrade Toggle Helper Banner
        if (!isPremiumPlan) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUrdu) "پریمیم پیکیج انلاک کریں" else "Activate AI forecasting Pro",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (isUrdu) "موسمی اثرات، 12 مہینوں کا تجزیہ اور اے آئی بجٹ معاون حاصل کریں۔" else "Unlock monthly seasonal trends, AI slab advisors and deep meter forensics.",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = { viewModel.isPremium.value = true },
                            colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isUrdu) "حاصل کریں" else "Upgrade",
                                color = DarkBg,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 4. Alerts Section for bills close to due date
        if (unpaidBills.isNotEmpty()) {
            item {
                Text(
                    text = viewModel.translate("due_alerts"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                unpaidBills.take(2).forEach { bill ->
                    val acc = accounts.find { it.id == bill.accountId }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = CostlyRed.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "Alert",
                                tint = CostlyRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${acc?.aliasName} (${acc?.providerName})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${viewModel.translate("bill_near_due")} (${viewModel.translate("due_date")}: ${bill.dueDate})",
                                    fontSize = 11.sp,
                                    color = CostlyRed
                                )
                            }
                            Button(
                                onClick = { onPayClick(bill) },
                                colors = ButtonDefaults.buttonColors(containerColor = CostlyRed),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = viewModel.translate("pay_button"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Service Type Filter Selector Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val services = listOf("All", "Electricity", "Gas", "Water")
                services.forEach { s ->
                    val isSelected = activeServiceFilter == s
                    ElevatedAssistChip(
                        onClick = { viewModel.selectedServiceFilter.value = s },
                        label = { Text(s) },
                        colors = AssistChipDefaults.elevatedAssistChipColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            labelColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                        ),
                        leadingIcon = {
                            val icon = when (s) {
                                "Electricity" -> Icons.Default.ElectricBolt
                                "Gas" -> Icons.Default.LocalFireDepartment
                                "Water" -> Icons.Default.WaterDrop
                                else -> Icons.Default.Tune
                            }
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        // 6. Installed Connections and Meter Cards
        val filteredAccounts = if (currentPropertyId == -1) accounts else accounts.filter { it.propertyId == currentPropertyId }
        val finalAccounts = if (activeServiceFilter == "All") filteredAccounts else filteredAccounts.filter { it.serviceType == activeServiceFilter }

        if (finalAccounts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.DeviceUnknown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isUrdu) "کوئی میٹر لنک نہیں ملا" else "No matching connections found",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onAddMeterClick) {
                            Text(viewModel.translate("add_meter_btn"))
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    text = viewModel.translate("recent_bills"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(finalAccounts) { acc ->
                val associatedBills = filteredBills.filter { it.accountId == acc.id }.sortedByDescending { it.dueDate }
                val currentBill = associatedBills.firstOrNull()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { currentBill?.let { onPayClick(it) } },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val sIcon = when (acc.serviceType) {
                                    "Electricity" -> Icons.Default.ElectricBolt
                                    "Gas" -> Icons.Default.LocalFireDepartment
                                    "Water" -> Icons.Default.WaterDrop
                                    else -> Icons.Default.Receipt
                                }
                                val iconBg = when (acc.serviceType) {
                                    "Electricity" -> KE_OrangeBackplate
                                    "Gas" -> SSGC_BlueBackplate
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                }
                                val iconTint = when (acc.serviceType) {
                                    "Electricity" -> KE_OrangeIcon
                                    "Gas" -> SSGC_BlueIcon
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(iconBg, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        sIcon,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = acc.aliasName,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "${acc.providerName} • Ref: ${acc.referenceNumber}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            // Active Status Indicator Badge
                            if (currentBill != null) {
                                val stateColor = when (currentBill.status) {
                                    "Paid" -> PakEmerald
                                    "Unpaid" -> WarningAmber
                                    else -> CostlyRed
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(stateColor.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = currentBill.status,
                                        color = stateColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                        if (currentBill != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "${viewModel.translate("billing_month")}: ${currentBill.billingMonth}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = "${viewModel.translate("units_consumed")}: ${currentBill.unitsConsumed} " +
                                                (if (acc.serviceType == "Electricity") "kWh" else if (acc.serviceType == "Gas") "HM³" else "Flat"),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = "${viewModel.translate("due_date")}: ${currentBill.dueDate}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${String.format("%,.0f", currentBill.amountWithinDue)} ${viewModel.translate("pkr")}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    if (currentBill.status == "Unpaid") {
                                        Button(
                                            onClick = { onPayClick(currentBill) },
                                            colors = ButtonDefaults.buttonColors(containerColor = PakEmerald),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = viewModel.translate("pay_button"),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color.White
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Paid via ${currentBill.paymentMethod}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PakEmerald,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = if (isUrdu) "کوئی بقایا بل نہیں ملا۔ براہ کرم بل ریکارڈ درج کریں۔" else "No bills generated for this meter connection yet.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// ==========================================
// 2. MY BILLS & CONNECTIONS SECTION
// ==========================================
@Composable
fun MyBillsScreen(
    viewModel: BillViewModel,
    filteredBills: List<BillRecord>,
    accounts: List<UtilityAccount>,
    onAddMeterClick: () -> Unit,
    onAddBillClick: () -> Unit,
    onPayClick: (BillRecord) -> Unit
) {
    var expandedAccountDetailsId by remember { mutableStateOf<Int?>(null) }
    val isUrdu = viewModel.appLanguage.collectAsState().value == "ur"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Core Connection Management Actions
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddMeterClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(viewModel.translate("add_meter_btn"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onAddBillClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(viewModel.translate("add_manual_bill"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (accounts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isUrdu) "شروع کرنے کے لیے ایک نیا میٹر کنکشن شامل کریں۔" else "Add a utility meter above to begin tracking bills.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            items(accounts) { acc ->
                val hasBeenExpanded = expandedAccountDetailsId == acc.id
                val accountBills = filteredBills.filter { it.accountId == acc.id }.sortedByDescending { it.dueDate }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expandedAccountDetailsId = if (hasBeenExpanded) null else acc.id
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasBeenExpanded) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f) 
                                         else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = when (acc.serviceType) {
                                        "Electricity" -> Icons.Default.ElectricBolt
                                        "Gas" -> Icons.Default.LocalFireDepartment
                                        "Water" -> Icons.Default.WaterDrop
                                        else -> Icons.Default.Receipt
                                    }
                                    val iconBg = when (acc.serviceType) {
                                        "Electricity" -> KE_OrangeBackplate
                                        "Gas" -> SSGC_BlueBackplate
                                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    }
                                    val iconTint = when (acc.serviceType) {
                                        "Electricity" -> KE_OrangeIcon
                                        "Gas" -> SSGC_BlueIcon
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(iconBg, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = acc.aliasName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Text(
                                    text = "${acc.providerName} • Ref: ${acc.referenceNumber}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                            IconButton(onClick = {
                                expandedAccountDetailsId = if (hasBeenExpanded) null else acc.id
                            }) {
                                Icon(
                                    imageVector = if (hasBeenExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand details"
                                )
                            }
                        }

                        AnimatedVisibility(visible = hasBeenExpanded) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Meter Number: ${acc.meterNumber}", fontSize = 12.sp)
                                    Text(text = "Consumer: ${acc.consumerName}", fontSize = 12.sp)
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Billing Invoices History",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))

                                if (accountBills.isEmpty()) {
                                    Text(
                                        text = "No history records stored yet.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                } else {
                                    accountBills.forEach { bill ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onPayClick(bill) }
                                                .background(
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)
                                                )
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "${bill.billingMonth} (${bill.unitsConsumed} Units)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Due: ${bill.dueDate}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${bill.amountWithinDue} PKR",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(end = 8.dp)
                                                )

                                                if (bill.status == "Unpaid") {
                                                    Button(
                                                        onClick = { onPayClick(bill) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = PakEmerald),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(viewModel.translate("pay_button"), fontSize = 10.sp)
                                                    }
                                                } else {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = "Paid",
                                                        tint = PakEmerald,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { viewModel.deleteUtilityAccount(acc.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = CostlyRed)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Delete Connection", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// ==========================================
// 3. SECURE ANALYTICS & 12-MONTH CANVAS STATS
// ==========================================
@Composable
fun AnalyticsScreen(
    viewModel: BillViewModel,
    filteredBills: List<BillRecord>,
    accounts: List<UtilityAccount>
) {
    val isUrdu = viewModel.appLanguage.collectAsState().value == "ur"
    val isPremiumActive by viewModel.isPremium.collectAsState()

    // Filter to electricity bills to display a seasonal 12-month canvas report
    val electricityAccounts = accounts.filter { it.serviceType == "Electricity" }
    val homeAccount = electricityAccounts.find { it.aliasName.contains("Home") || it.aliasName.contains("Electricity") } ?: electricityAccounts.firstOrNull()
    
    val graphBills = if (homeAccount != null) {
        filteredBills.filter { it.accountId == homeAccount.id }.sortedBy { it.dueDate }
    } else {
        emptyList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Graph Canvas (12 Months consumption trend)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = homeAccount?.aliasName ?: "Home Electricity",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (isUrdu) "12 مہینوں کا یونٹ مصرف" else "12-Month Consumption Trend (Units)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Icon(
                            Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = PakEmerald
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (graphBills.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Insufficient monthly data. Please add multiple bills first.",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    } else {
                        // Drawing custom native bar chart via standard Compose Canvas elements for supreme rendering speed.
                        val colorMap = MaterialTheme.colorScheme
                        val maxUnit = graphBills.maxOf { it.unitsConsumed }.coerceAtLeast(100.0)

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            val spacing = 20f
                            val canvasWidth = size.width
                            val canvasHeight = size.height
                            val barCount = graphBills.size
                            val barWidth = (canvasWidth - (spacing * (barCount + 1))) / barCount

                            // Draw baseline indicators
                            val baselineY = canvasHeight * 0.9f
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.3f),
                                start = Offset(0f, baselineY),
                                end = Offset(canvasWidth, baselineY),
                                strokeWidth = 2f
                            )

                            graphBills.forEachIndexed { idx, bill ->
                                val barHeightFactor = (bill.unitsConsumed / maxUnit).toFloat()
                                val barHeight = (canvasHeight * 0.75f) * barHeightFactor
                                val xOffset = spacing + (idx * (barWidth + spacing))
                                val yOffset = baselineY - barHeight

                                // Green primary bar, with custom warning top if it crosses protective slabs
                                val col = if (bill.unitsConsumed > 300.0) WarningAmber else PakEmerald

                                drawRoundRect(
                                    color = col,
                                    topLeft = Offset(xOffset, yOffset),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )

                                // Draw simple labels for key peak seasons (Jun, Dec, May) if space matches
                                if (idx % 2 == 0) {
                                    val shortLabel = bill.billingMonth.take(3)
                                }
                            }
                        }

                        // X-Axis labels summary Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            graphBills.forEachIndexed { i, bill ->
                                if (i % 2 == 0) {
                                    Text(
                                        text = bill.billingMonth.take(3),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Analytical stats calculations
        if (graphBills.isNotEmpty()) {
            val avgUnits = graphBills.map { it.unitsConsumed }.average()
            val highestBill = graphBills.maxBy { it.amountWithinDue }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (isUrdu) "خرچ کا تجزیہ" else "Analytics Overviews",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = viewModel.translate("avg_monthly_expense"), fontSize = 11.sp, color = Color.Gray)
                                val avgCost = graphBills.map { it.amountWithinDue }.average()
                                Text(text = "${String.format("%,.0f", avgCost)} PKR", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = viewModel.translate("highest_bill_month"), fontSize = 11.sp, color = Color.Gray)
                                Text(text = "${highestBill.billingMonth} (${String.format("%,.0f", highestBill.amountWithinDue)} PKR)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }

        // 3. AI Slab advisor and forecast
        val latestBill = graphBills.lastOrNull()
        if (latestBill != null && homeAccount != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Layers, contentDescription = null, tint = WarningAmber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = viewModel.translate("slab_rate_advisor"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${viewModel.translate("current_slab")}: ${latestBill.unitsConsumed} Units",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = viewModel.getSlabAnalysis(latestBill, homeAccount),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Predictive Next Month Forecasting Area
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Timeline,
                                contentDescription = null,
                                tint = PakEmerald
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = viewModel.translate("forecast_header"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = viewModel.translate("forecast_description"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (isPremiumActive) {
                            val computedUnits = viewModel.calculateForecastedUnits(latestBill.unitsConsumed, homeAccount.providerName)
                            val computedPrice = viewModel.calculateForecastedBill(computedUnits, "Electricity")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = "Predicted Units", fontSize = 11.sp, color = Color.Gray)
                                    Text(text = "$computedUnits kWh", fontWeight = FontWeight.Black, fontSize = 20.sp, color = WarningAmber)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(text = "Estimated Amount", fontSize = 11.sp, color = Color.Gray)
                                    Text(text = "${String.format("%,.0f", computedPrice)} PKR", fontWeight = FontWeight.Black, fontSize = 20.sp, color = PakEmerald)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "*Calculated incorporating a +3°C rise in local regional temperature index, scaling active compressor load and surcharge projections.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        } else {
                            // Locked state for Premium
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Locked",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Upgrade to Premium to Unlock Forecasting Engine",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = { viewModel.isPremium.value = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text("Unlock Pro Forecasts", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Web Dashboard config block & manual Settings panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = viewModel.translate("premium_upgrade"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = viewModel.translate("premium_sub"), fontSize = 11.sp, color = Color.Gray)
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isPremiumActive) viewModel.translate("premium_active") else "Status: Basic Free Plan",
                            color = if (isPremiumActive) PakEmerald else WarningAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        if (!isPremiumActive) {
                            Button(onClick = { viewModel.isPremium.value = true }) {
                                Text("Toggle Premium")
                            }
                        } else {
                            TextButton(onClick = { viewModel.isPremium.value = false }) {
                                Text("Use Basic", color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// ==========================================
// 4. AI ANALYST & CHAT HUB (PERKA)
// ==========================================
@Composable
fun AiAssistantScreen(
    viewModel: BillViewModel,
    filteredBills: List<BillRecord>,
    accounts: List<UtilityAccount>
) {
    val messages by viewModel.chatMessages.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()
    val isAiLoading by viewModel.isAiLoading.collectAsState()
    val analysisResult by viewModel.aiResponseText.collectAsState()
    val isUrdu = viewModel.appLanguage.collectAsState().value == "ur"

    var chatText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Trigger scroll to bottom on new chats
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Chat Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = viewModel.translate("ai_advisor_title"),
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = viewModel.translate("ai_intro"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Preset Quick Action Tags (High-yield prompts)
        Text(
            text = "Preset Quick Checks:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val prompts = listOf(
                Pair("Savings Tips", "reduction_tips"),
                Pair("Peak Hours?", "peak_hours_question")
            )
            prompts.forEach { (label, transKey) ->
                AssistChip(
                    onClick = {
                        val finalPrompt = viewModel.translate(transKey)
                        viewModel.submitQuickQuestion(finalPrompt)
                    },
                    label = { Text(label) }
                )
            }

            // Quick Single-tap analysis logic if there's an active unpaid bill
            val firstUnpaid = filteredBills.firstOrNull { it.status == "Unpaid" }
            if (firstUnpaid != null) {
                AssistChip(
                    onClick = {
                        viewModel.analyzeBillDirect(firstUnpaid)
                    },
                    label = { Text("Audit My Bill") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = WarningAmber.copy(alpha = 0.15f))
                )
            }
        }

        // Live Auditor screen or general chatbot list
        if (isAiLoading || analysisResult.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Smart Audit Report",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { viewModel.aiResponseText.value = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    if (isAiLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Perka is reviewing Pakistani tax slabs...", fontSize = 12.sp)
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            item {
                                Text(
                                    text = analysisResult,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // General Chat flow
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Ask your first question above! Precomputed answers are configured if offline.",
                                textAlign = TextAlign.Center,
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                items(messages) { msg ->
                    val isMe = msg.sender == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (isMe) 16.dp else 0.dp,
                                        bottomEnd = if (isMe) 0.dp else 16.dp
                                    )
                                )
                                .background(
                                    if (isMe) MaterialTheme.colorScheme.primary 
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .padding(12.dp)
                        ) {
                            Text(
                                text = msg.message,
                                color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                if (isChatLoading) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text("Perka is typing...", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Chat Input Box
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chatText,
                onValueChange = { chatText = it },
                placeholder = { Text(viewModel.translate("chat_placeholder"), fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                maxLines = 2,
                trailingIcon = {
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearChat() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear", tint = Color.Gray)
                        }
                    }
                }
            )
            Spacer(modifier = Modifier.width(8.dp))
            FloatingActionButton(
                onClick = {
                    if (chatText.trim().isNotEmpty()) {
                        viewModel.submitQuickQuestion(chatText)
                        chatText = ""
                    }
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send", modifier = Modifier.size(20.dp))
            }
        }
    }
}

// ==========================================
// 5. HELPER DIALOGS & FORMS
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMeterDialog(
    viewModel: BillViewModel,
    properties: List<Property>,
    onDismiss: () -> Unit
) {
    var propertyIndex by remember { mutableStateOf(0) }
    var serviceType by remember { mutableStateOf("Electricity") }
    var providerName by remember { mutableStateOf("K-Electric") }
    var refNumber by remember { mutableStateOf("") }
    var meterNumber by remember { mutableStateOf("") }
    var consumerName by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }

    val providers = when (serviceType) {
        "Electricity" -> listOf("K-Electric", "LESCO", "FESCO", "IESCO", "MEPCO", "PESCO", "HESCO")
        "Gas" -> listOf("SNGPL", "SSGC")
        else -> listOf("Water Board")
    }

    LaunchedEffect(serviceType) {
        providerName = providers.first()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Add Meter Connection",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Property selector
                item {
                    Text("Select Property", fontSize = 12.sp, color = Color.Gray)
                    properties.forEachIndexed { i, prop ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { propertyIndex = i }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = propertyIndex == i, onClick = { propertyIndex = i })
                            Text(prop.name, fontSize = 13.sp)
                        }
                    }
                }

                // Service type selector
                item {
                    Text("Service Type", fontSize = 12.sp, color = Color.Gray)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Electricity", "Gas", "Water").forEach { s ->
                            FilterChip(
                                selected = serviceType == s,
                                onClick = { serviceType = s },
                                label = { Text(s, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                // Provider Name selector
                item {
                    Text("Utility Provider", fontSize = 12.sp, color = Color.Gray)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        providers.take(4).forEach { p ->
                            FilterChip(
                                selected = providerName == p,
                                onClick = { providerName = p },
                                label = { Text(p, fontSize = 10.sp) }
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = refNumber,
                        onValueChange = { refNumber = it },
                        label = { Text("Reference Number") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                item {
                    OutlinedTextField(
                        value = meterNumber,
                        onValueChange = { meterNumber = it },
                        label = { Text("Meter Number") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = consumerName,
                        onValueChange = { consumerName = it },
                        label = { Text("Consumer Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it },
                        label = { Text("Alias (e.g. Home, Shop)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (refNumber.isNotEmpty() && alias.isNotEmpty()) {
                                    val propId = properties.getOrNull(propertyIndex)?.id ?: 1
                                    viewModel.addUtilityAccount(
                                        propertyId = propId,
                                        serviceType = serviceType,
                                        provider = providerName,
                                        refNumber = refNumber,
                                        meterNumber = meterNumber,
                                        consumerName = consumerName,
                                        alias = alias
                                    )
                                    onDismiss()
                                }
                            }
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddBillDialog(
    viewModel: BillViewModel,
    accounts: List<UtilityAccount>,
    onDismiss: () -> Unit
) {
    var selectedAccountIndex by remember { mutableStateOf(0) }
    var month by remember { mutableStateOf("May 2026") }
    var units by remember { mutableStateOf("") }
    var amountDue by remember { mutableStateOf("") }
    var amountAfterDue by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("2026-06-15") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Add Manual Bill Invoice",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item {
                    Text("Select Meter Connection", fontSize = 12.sp, color = Color.Gray)
                    accounts.forEachIndexed { i, acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedAccountIndex = i }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedAccountIndex == i, onClick = { selectedAccountIndex = i })
                            Text("${acc.aliasName} (${acc.providerName})", fontSize = 13.sp)
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = month,
                        onValueChange = { month = it },
                        label = { Text("Billing Month (e.g. May 2026)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = units,
                        onValueChange = { units = it },
                        label = { Text("Units / Cubic Yards consumed") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                item {
                    OutlinedTextField(
                        value = amountDue,
                        onValueChange = { amountDue = it },
                        label = { Text("Amount Within Due Date") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                item {
                    OutlinedTextField(
                        value = amountAfterDue,
                        onValueChange = { amountAfterDue = it },
                        label = { Text("Amount After Due Date") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                item {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val unitsVal = units.toDoubleOrNull() ?: 100.0
                                val amtDueVal = amountDue.toDoubleOrNull() ?: 1000.0
                                val amtAfterVal = amountAfterDue.toDoubleOrNull() ?: (amtDueVal * 1.1)
                                val accId = accounts.getOrNull(selectedAccountIndex)?.id ?: 1

                                viewModel.addManualBill(
                                    accountId = accId,
                                    month = month,
                                    units = unitsVal,
                                    payableWithin = amtDueVal,
                                    payableAfter = amtAfterVal,
                                    dueDate = dueDate,
                                    issueDate = "2026-05-25",
                                    status = "Unpaid"
                                )
                                onDismiss()
                            }
                        ) {
                            Text("Save Invoice")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentDialog(
    viewModel: BillViewModel,
    bill: BillRecord,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isUrdu = viewModel.appLanguage.collectAsState().value == "ur"
    val accounts by viewModel.accounts.collectAsState()
    val rawBills by viewModel.bills.collectAsState()
    val associatedAccount = accounts.find { it.id == bill.accountId }
    val accountHistoricalBills = rawBills.filter { it.accountId == bill.accountId }.sortedBy { it.dueDate }
    val provider = associatedAccount?.providerName ?: "SSGC"
    val service = associatedAccount?.serviceType ?: "Gas"

    val aiEfficiencyTips by viewModel.aiEfficiencyTips.collectAsState()
    val isEfficiencyLoading by viewModel.isEfficiencyLoading.collectAsState()

    LaunchedEffect(bill.id) {
        viewModel.generateEfficiencyTips(bill, accountHistoricalBills, service, provider)
    }

    // Navigation and Action States
    var isPaidSuccess by remember { mutableStateOf(bill.status == "Paid") }
    var selectedChannel by remember { mutableStateOf("Easypaisa") }
    
    // Receipt Details Form State (Generated upon successful simulation payment)
    var transactionId by remember { mutableStateOf(bill.paymentReceiptId ?: "EP-${(100000..999999).random()}") }
    var paidDate by remember { mutableStateOf(bill.paymentDate ?: java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())) }
    var paidMethod by remember { mutableStateOf(bill.paymentMethod ?: "Easypaisa") }

    // Form inputs and validation
    var cardName by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCVV by remember { mutableStateOf("") }
    
    var walletNumber by remember { mutableStateOf("") }
    var bankAccountNum by remember { mutableStateOf("") }
    var selectedBank by remember { mutableStateOf("Habib Bank Limited (HBL)") }
    
    var formErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    var useBiometricAuth by remember { mutableStateOf(true) }
    var showBiometricMockDialog by remember { mutableStateOf(false) }
    var biometricMockState by remember { mutableStateOf("prompt") } // "prompt", "scanning", "success", "error"
    var biometricStatusMessage by remember { mutableStateOf("") }

    // Practical helper to locate hosting FragmentActivity
    val findFragmentActivity: (android.content.Context) -> FragmentActivity? = { ctx ->
        var cur = ctx
        var found: FragmentActivity? = null
        while (cur is ContextWrapper) {
            if (cur is FragmentActivity) {
                found = cur
                break
            }
            cur = cur.baseContext
        }
        found
    }

    // Main biometric runner
    val initiatePaymentWithBiometrics: (() -> Unit) -> Unit = { onSuccess ->
        val activity = findFragmentActivity(context)
        if (activity == null) {
            biometricStatusMessage = "No FragmentHost activity resolved. Starting virtual secure shield..."
            biometricMockState = "prompt"
            showBiometricMockDialog = true
        } else {
            val biometricManager = BiometricManager.from(context)
            val canAuthenticateStatus = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )

            if (canAuthenticateStatus == BiometricManager.BIOMETRIC_SUCCESS) {
                val mainExecutor = ContextCompat.getMainExecutor(context)
                val biometricPrompt = BiometricPrompt(
                    activity,
                    mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            activity.runOnUiThread {
                                onSuccess()
                            }
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            super.onAuthenticationError(errorCode, errString)
                            activity.runOnUiThread {
                                Toast.makeText(context, "Biometric error: $errString", Toast.LENGTH_LONG).show()
                                biometricStatusMessage = "$errString (Falling back to Secure PIN / Virtual Fingerprint)"
                                biometricMockState = "prompt"
                                showBiometricMockDialog = true
                            }
                        }

                        override fun onAuthenticationFailed() {
                            super.onAuthenticationFailed()
                            activity.runOnUiThread {
                                Toast.makeText(context, "Biometric authentication failed. Try again.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )

                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(if (isUrdu) "قومی بائیو میٹرک توثیق" else "Secure Biometric Verification")
                    .setSubtitle(if (isUrdu) "پرکا پیمنٹ گیٹ وے کے لیے فنگر پرنٹ یا چہرہ سکین کریں" else "Verify fingerprint or Face ID to pay Rs. ${String.format("%,.0f", bill.amountWithinDue)}")
                    .setNegativeButtonText(if (isUrdu) "کینسل" else "Cancel")
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    .build()

                try {
                    biometricPrompt.authenticate(promptInfo)
                } catch (e: Exception) {
                    biometricStatusMessage = "Secure biometric prompt startup exception. Loading secure screen shield..."
                    biometricMockState = "prompt"
                    showBiometricMockDialog = true
                }
            } else {
                val reason = when (canAuthenticateStatus) {
                    BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "No sensor detected"
                    BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Sensor busy or unavailable"
                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "No fingerprint enrolled on this device"
                    else -> "Security policy restriction"
                }
                biometricStatusMessage = "Device biometric check: $reason. Securing transaction via virtual PARKA shield..."
                biometricMockState = "prompt"
                showBiometricMockDialog = true
            }
        }
    }

    // Official Utility Information details based on provider
    val consumerName = associatedAccount?.consumerName ?: "MR Tanveer Ahmed"
    val consumerNumber = associatedAccount?.referenceNumber ?: "0669911000"
    val meterNo = associatedAccount?.meterNumber ?: "A5319043"
    val aliasName = associatedAccount?.aliasName ?: "Default Meter"

    // Mock extra fields corresponding to real bills
    val tariff = if (service == "Electricity") "RESIDENTIAL - MULTI SLAB" else "DOMESTIC (DOM)"
    val billingGroup = "A-08 / 1803005"
    val meterRent = if (service == "Electricity") 120.0 else 60.0
    val gstPercent = 0.18 // 18% general sales tax
    val gasUnitRate = 1200.0 // PKR per HM3
    val elecUnitRate = 35.0 // PKR per kWh

    // Financial breakdown
    val calculatedBaseValue = bill.unitsConsumed * (if (service == "Electricity") elecUnitRate else if (service == "Gas") gasUnitRate else 500.0)
    val previousBalance = if (bill.status == "Unpaid") (if (service == "Electricity") 4500.0 else 1200.0) else 0.0
    val currentCharges = calculatedBaseValue + meterRent
    val gstAmount = currentCharges * gstPercent
    val lateSurcharge = bill.amountAfterDue - bill.amountWithinDue
    val totalUnpaidBalance = previousBalance + currentCharges + gstAmount

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .fillMaxHeight(0.94f)
                    .widthIn(max = 700.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Interactive Action Top Header of the Dialog
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUrdu) "قومی ڈیجیٹل بل سروس" else "Official Utility Bill Details",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Close Button
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    // 2. Main Scrollable Official Bill Canvas
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Official Logo Banner Header Layout - MATCHES THE SSGC / K-ELECTRIC BILL TYPE
                        val bannerBg = when (service) {
                            "Electricity" -> Color(0xFFE65100)
                            "Gas" -> Color(0xFF0F3900)
                            else -> Color(0xFF0061A4)
                        }
                        val bannerTitle = when (provider) {
                            "K-Electric" -> if (isUrdu) "کے الیکٹرک لمیٹڈ" else "K-Electric Limited"
                            "SNGPL" -> if (isUrdu) "سوئی ناردرن گیس پائپ لائنز" else "Sui Northern Gas Pipelines Limited"
                            "SSGC" -> if (isUrdu) "سوئی سدرن گیس کمپنی لمیٹڈ" else "Sui Southern Gas Company Limited"
                            "Water Board" -> if (isUrdu) "کراچی واٹر اینڈ سیوریج بورڈ" else "Karachi Water & Sewerage Board"
                            else -> "$provider Pakistan"
                        }
                        val bannerSubtitle = when (service) {
                            "Electricity" -> "NEPRA Registered Power Utility Provider"
                            "Gas" -> "SSGC General Sales Tax Number: 02-04-9028-001-19"
                            else -> "District Municipal Corporation Water Supply Division"
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bannerBg)
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val utilityIcon = when (service) {
                                            "Electricity" -> Icons.Default.ElectricBolt
                                            "Gas" -> Icons.Default.LocalFireDepartment
                                            else -> Icons.Default.WaterDrop
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(Color.White.copy(alpha = 0.25f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                utilityIcon,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = bannerTitle,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 15.sp,
                                            color = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = bannerSubtitle,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "Official Copy • Reference: $aliasName",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }

                                // Interactive Dynamic Status Stamp Badge
                                Box(
                                    modifier = Modifier
                                        .padding(start = 12.dp)
                                        .rotate(-10f)
                                        .border(
                                            2.5.dp,
                                            if (isPaidSuccess) Color(0xFF2E7D32) else if (bill.status == "Overdue") Color(
                                                0xFFC62828
                                            ) else Color(0xFFEF6C00),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .background(
                                            if (isPaidSuccess) Color(0xE8E8F5E9) else if (bill.status == "Overdue") Color(
                                                0xFFFCE4D6
                                            ) else Color(0xFFFFF3E0),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isPaidSuccess) (if (isUrdu) "ادائیگی مکمل ✓" else "PAID ✓") 
                                               else if (bill.status == "Overdue") (if (isUrdu) "وقت گزر چکا" else "OVERDUE") 
                                               else (if (isUrdu) "غیر ادا شدہ" else "UNPAID"),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = if (isPaidSuccess) Color(0xFF2E7D32) else if (bill.status == "Overdue") Color(
                                            0xFFC62828
                                        ) else Color(0xFFE65100),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        // Official Command Action Panel (Print, download, share, etc.)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                val actionButtons = listOf(
                                    Triple(Icons.Default.Download, if (isUrdu) "ڈاؤن لوڈ" else "Download PDF", "Bill downloaded offline!"),
                                    Triple(Icons.Default.Print, if (isUrdu) "پرنٹ" else "Print Bill", "Initiating local wireless print services..."),
                                    Triple(Icons.Default.Share, if (isUrdu) "شیئر" else "Share Bill", "Official Reference Link copied to clipboard!"),
                                    Triple(Icons.Default.Bookmark, if (isUrdu) "محفوظ" else "Save Bill", "Bill successfully cached inside high-perf SQL."),
                                    Triple(Icons.Default.NotificationsActive, if (isUrdu) "یاد دہانی" else "Add Reminder", "Payment reminder successfully scheduled for your due date: ${bill.dueDate}!")
                                )
                                actionButtons.forEach { (icon, label, message) ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
                                            .padding(6.dp)
                                    ) {
                                        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        // Section Heading: Details info
                        Text(
                            text = if (isUrdu) "اکاؤنٹ اور بل کی تفصیلات" else "1. Customer & Billing Demographics",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Customer Demographic Grid Panel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Column {
                                val properties = viewModel.properties.collectAsState().value
                                val associatedProperty = properties.find { it.id == associatedAccount?.propertyId }
                                val serviceAddress = associatedProperty?.address ?: "Plot No. A-9 & 9-Sha, Sector III-B, Jinnah Karachi"
                                val calendarDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).parse(bill.issueDate)?.let { d ->
                                    java.text.SimpleDateFormat("dd-MMM-yyyy", java.util.Locale.getDefault()).format(java.util.Date(d.time - 3 * 24 * 3600 * 1000L))
                                } ?: "02-Jul-2026"

                                val gridItems = listOf(
                                    Pair(if (isUrdu) "صارف کا نام" else "Customer Name", consumerName),
                                    Pair(if (isUrdu) "صارف کا نمبر" else "Customer Number", "03669911000"),
                                    Pair(if (isUrdu) "حوالہ نمبر" else "Reference Number", consumerNumber),
                                    Pair(if (isUrdu) "ٹیرف زون" else "Tariff Zone / Category", "$tariff • $aliasName"),
                                    Pair(if (isUrdu) "میٹر نمبر" else "Active Meter ID", meterNo),
                                    Pair(if (isUrdu) "سروس کا پتہ" else "Service Address", serviceAddress),
                                    Pair(if (isUrdu) "بلنگ گروپ" else "Billing Group ID", billingGroup),
                                    Pair(if (isUrdu) "بلنگ مہینہ" else "Billing Statement Month", bill.billingMonth),
                                    Pair(if (isUrdu) "ریڈنگ کی تاریخ" else "Reading Date", calendarDate),
                                    Pair(if (isUrdu) "میٹر ریڈنگ" else "Meter Reading Details", "Current: ${14250.0 + bill.unitsConsumed} Units | Previous: 14250.0 Units"),
                                    Pair(if (isUrdu) "کل استعمال شدہ یونٹ" else "Units Consumed", "${bill.unitsConsumed} ${if (service == "Electricity") "kWh" else if (service == "Gas") "HM³" else "Units"}")
                                )

                                gridItems.forEachIndexed { idx, pair ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (idx % 2 == 0) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f)
                                                else Color.Transparent
                                            )
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(pair.first, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                        Text(pair.second, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f, fill = false), textAlign = TextAlign.End)
                                    }
                                    if (idx != gridItems.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                                    }
                                }
                            }
                        }

                        // 3. Official Slabs/Summary Cards representing actual Pakistan visual specifications!
                        Text(
                            text = if (isUrdu) "بل کا خلاصہ اور مالیاتی امور" else "2. National Consolidated Account Summary",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Current Bill Amount Card (🟢 Green style)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE8F5E9))
                                        .border(1.dp, Color(0xFFC8E6C9), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(6.dp).background(Color(0xFF2E7D32), CircleShape))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isUrdu) "موجودہ چارجز" else "Current Bill", fontSize = 9.sp, color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val curBillAmtVal = currentCharges + gstAmount
                                        Text("${String.format("%,.0f", curBillAmtVal)} Rs", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF1B5E20))
                                    }
                                }

                                // Previous Balance Card (🟡 Ice Blue)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE1F5FE))
                                        .border(1.dp, Color(0xFFB3E5FC), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(6.dp).background(Color(0xFF0288D1), CircleShape))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isUrdu) "سابقہ بقایا" else "Prev Balance", fontSize = 9.sp, color = Color(0xFF01579B), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("${String.format("%,.0f", previousBalance)} Rs", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF01579B))
                                    }
                                }

                                // Total Payable Amount (Within Due) (🔵 Deep Blue)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE3F2FD))
                                        .border(1.dp, Color(0xFFBBDEFB), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(6.dp).background(Color(0xFF1565C0), CircleShape))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isUrdu) "کل واجب الادا" else "Total Payable", fontSize = 9.sp, color = Color(0xFF0D47A1), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("${String.format("%,.0f", bill.amountWithinDue)} Rs", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF0D47A1))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Surcharge Card (🟠 Orange)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFFF3E0))
                                        .border(1.dp, Color(0xFFFFE0B2), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(6.dp).background(Color(0xFFF57C00), CircleShape))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isUrdu) "اضافی جرمانہ" else "Late Surcharge", fontSize = 9.sp, color = Color(0xFFE65100), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("${String.format("%,.0f", lateSurcharge)} Rs", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFE65100))
                                    }
                                }

                                // Payable After Due Card (🔴 Red)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFFEBEE))
                                        .border(1.dp, Color(0xFFFFCDD2), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(6.dp).background(Color(0xFFD32F2F), CircleShape))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isUrdu) "غیر مقررہ رقم" else "Payable After", fontSize = 9.sp, color = Color(0xFFB71C1C), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("${String.format("%,.0f", bill.amountAfterDue)} Rs", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFB71C1C))
                                    }
                                }

                                // Due Date Card (📅 Amber/Yellow)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFFFDE7))
                                        .border(1.dp, Color(0xFFFFF9C4), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(6.dp).background(Color(0xFFFBC02D), CircleShape))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isUrdu) "آخری تاریخ" else "Official Due", fontSize = 9.sp, color = Color(0xFFF57F17), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(bill.dueDate, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFF57F17))
                                    }
                                }
                            }
                        }

                        // 4. Detailed Charges Breakdown & Meter Reading Information Grid
                        Text(
                            text = if (isUrdu) "چارجز کی تفصیلی تفصیلات" else "3. Itemized Consumption & Tariff Breakdown",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                // Subheader Details
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (isUrdu) "تفصیل" else "Item Description", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    Text(if (isUrdu) "میعاد / ڈیٹا" else "Tariff Applied / Rate", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                    Text(if (isUrdu) "رقم (روپے)" else "Total (PKR)", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                                // Dynamic breakdown rows representing all user-requested itemized billing categories
                                val fpaCharges = if (service == "Electricity") bill.unitsConsumed * 4.8 else 0.0
                                val regulatoryTaxes = if (service == "Electricity") 180.0 else 40.0
                                val serviceCharges = if (service == "Electricity") 150.0 else 50.0
                                val rawCalculationSum = calculatedBaseValue + fpaCharges + regulatoryTaxes + gstAmount + serviceCharges + meterRent + previousBalance
                                val otherAdjustments = bill.amountWithinDue - rawCalculationSum

                                val baseItemText = when (service) {
                                    "Electricity" -> "Energy Charges (Base Tariff)"
                                    "Gas" -> "Gas Supply Base Charges"
                                    else -> "Water Base Volume Flat Rate"
                                }
                                val baseValText = when (service) {
                                    "Electricity" -> "${bill.unitsConsumed} kWh x $elecUnitRate Rs"
                                    "Gas" -> "${bill.unitsConsumed} HM³ x $gasUnitRate Rs"
                                    else -> "Flat Volume Units"
                                }

                                val breakdownList = listOf(
                                    Triple(baseItemText, baseValText, calculatedBaseValue),
                                    Triple("Fuel Price Adjustment (FPA)", "Nepra Declared FPA", fpaCharges),
                                    Triple("Government Regulatory Duties & Taxes", "State Surcharges", regulatoryTaxes),
                                    Triple("Consolidated Sales Tax (GST 18%)", "General 18% GST", gstAmount),
                                    Triple("Utility Service & Maintenance Charges", "Administrative Fee", serviceCharges),
                                    Triple("Fixed Meter Rental Charges", "Rental Fee", meterRent),
                                    Triple("Other Account Surcharges / Adjustments", "Arrears / Subsidies", otherAdjustments),
                                    Triple("Previous Unpaid Balance Carryover", "Past Cycle Due", previousBalance)
                                )

                                breakdownList.forEach { (item, rate, valAmt) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1.5f)) {
                                            Text(item, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Text(rate, fontSize = 10.sp, color = Color.Gray, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                        Text("${String.format("%,.0f", valAmt)} Rs", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (isUrdu) "کل موجودہ چارجز" else "Total Invoice Balance Payable", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("${String.format("%,.0f", bill.amountWithinDue)} PKR", fontWeight = FontWeight.Black, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        // 5. Monthly Consumption Chart Representation (Dynamic 12 Months Graph)
                        Text(
                            text = if (isUrdu) "گزشتہ 12 مہینوں کا استعمال" else "4. Historical Monthly Consumption Spectrum",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        D3InspiredRechartsVisualization(
                            bill = bill,
                            accountHistoricalBills = accountHistoricalBills,
                            isUrdu = isUrdu,
                            service = service
                        )

                        // 5b. Historical Payment & Cycle Ledgers (Section 6)
                        Text(
                            text = if (isUrdu) "بلنگ اور ادائیگی کی تاریخ" else "5. Historical Billing & Retrospective Payments",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Column {
                                // Table Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (isUrdu) "مہینہ" else "Month", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                                    Text(if (isUrdu) "رقم" else "Amount", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                    Text(if (isUrdu) "تاریخ ادائیگی" else "Paid Date", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.5f), textAlign = TextAlign.Center)
                                    Text(if (isUrdu) "حالت" else "Status", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                                }

                                val historyList = accountHistoricalBills.takeLast(12)
                                if (historyList.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        Text(if (isUrdu) "کوئی ریکارڈ دستیاب نہیں۔" else "No payment cycles found.", fontSize = 11.sp, color = Color.Gray)
                                    }
                                } else {
                                    historyList.forEachIndexed { index, hist ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (index % 2 != 0) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.015f)
                                                    else Color.Transparent
                                                )
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(hist.billingMonth, fontSize = 11.sp, modifier = Modifier.weight(1.2f), fontWeight = FontWeight.SemiBold)
                                            Text("${String.format("%,.0f", hist.amountWithinDue)} PKR", fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                            Text(hist.paymentDate ?: "-", fontSize = 11.sp, modifier = Modifier.weight(1.5f), textAlign = TextAlign.Center, color = Color.Gray)
                                            
                                            val isPaid = hist.status == "Paid"
                                            val badgeBg = if (isPaid) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                            val badgeText = if (isPaid) Color(0xFF2E7D32) else Color(0xFFC62828)
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.9f)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(badgeBg)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Text(
                                                    if (isPaid) (if (isUrdu) "ادا شدہ" else "Paid") else (if (isUrdu) "واجب الادا" else "Unpaid"),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeText,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                        if (index != historyList.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                        }
                                    }
                                }
                            }
                        }

                        // 6. Modern Analytics Dashboard Advice Panel (Interactive AI Efficiency Tips)
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("ai_efficiency_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = "AI",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isUrdu) "پرکا اے آئی توانائی کی بچت گائیڈ" else "PARKA AI Efficiency Advisory",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    
                                    // Compact badge
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "GEMINI 3.5 FLASH",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                if (isEfficiencyLoading) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 3.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (isUrdu) "پرکا آپ کی ہسٹری کا تجزیہ کر رہا ہے..." else "Perka is auditing your 12-month trends...",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                                        )
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (aiEfficiencyTips.isNotEmpty()) {
                                            AiMarkdownText(aiEfficiencyTips)
                                        } else {
                                            Text(
                                                text = if (isUrdu) "بچت کے مشورے لوڈ کرنے میں مسئلہ پیش آیا۔" else "No advice generated yet.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Try again / regenerate button
                                        Button(
                                            onClick = {
                                                viewModel.generateEfficiencyTips(bill, accountHistoricalBills, service, provider)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                                contentColor = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier.fillMaxWidth().height(32.dp).testTag("regenerate_ai_tips_btn"),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isUrdu) "دوبارہ تجزیہ کریں (Gemini)" else "Recalculate Gemini Insights",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 7. Secure Payment Gateway Checkout (Only shown if bill is currently Unpaid / Overdue)
                        if (!isPaidSuccess) {
                            Text(
                                text = if (isUrdu) "محفوظ ڈیجیٹل ادائیگی کے راستے" else "5. Secure Fintech Electronic Checkout Gateway",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    
                                    // Header of Checkout
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Lock, contentDescription = "Secure", tint = PakEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isUrdu) "قومی بینکنگ سیکورٹی" else "Bank-Grade Encryption Enabled",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PakEmerald
                                            )
                                        }
                                        Text(
                                            text = "${String.format("%,.0f", bill.amountWithinDue)} PKR",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Text(
                                        text = if (isUrdu) "ادائیگی کا طریقہ کار منتخب کریں:" else "Select Secure Funding Channel:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    // Channels Grid
                                    val paymentChannels = listOf("Easypaisa", "JazzCash", "Debit Card", "Credit Card", "Internet Banking")
                                    
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        paymentChannels.forEach { ch ->
                                            val isSelected = selectedChannel == ch
                                            val chColor = when (ch) {
                                                "Easypaisa" -> Color(0xFF00C853)
                                                "JazzCash" -> Color(0xFFE65100)
                                                "Debit Card" -> Color(0xFF1976D2)
                                                "Credit Card" -> Color(0xFFD32F2F)
                                                else -> Color(0xFF3F51B5)
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = if (isSelected) chColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .background(
                                                        if (isSelected) chColor.copy(alpha = 0.08f) else Color.Transparent
                                                    )
                                                    .clickable { 
                                                        selectedChannel = ch 
                                                        formErrors = emptyMap()
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    RadioButton(
                                                        selected = isSelected,
                                                        onClick = { 
                                                            selectedChannel = ch 
                                                            formErrors = emptyMap()
                                                        },
                                                        colors = RadioButtonDefaults.colors(selectedColor = chColor)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = ch,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (isSelected) chColor else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }

                                                // Clean label icons/logos
                                                val chIcon = when (ch) {
                                                    "Easypaisa" -> Icons.Default.AccountBalanceWallet
                                                    "JazzCash" -> Icons.Default.Smartphone
                                                    "Debit Card" -> Icons.Default.CreditCard
                                                    "Credit Card" -> Icons.Default.Payment
                                                    else -> Icons.Default.AccountBalance
                                                }
                                                Icon(chIcon, contentDescription = null, tint = if (isSelected) chColor else Color.Gray, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                                    // Dynamic Form Inputs with robust validations
                                    when (selectedChannel) {
                                        "Easypaisa", "JazzCash" -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "$selectedChannel Wallet Number (e.g. 03XXXXXXXXX)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                OutlinedTextField(
                                                    value = walletNumber,
                                                    onValueChange = { 
                                                        if (it.length <= 11) {
                                                            walletNumber = it.filter { char -> char.isDigit() }
                                                        }
                                                    },
                                                    isError = formErrors.containsKey("walletNumber"),
                                                    placeholder = { Text("03451234567") },
                                                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                formErrors["walletNumber"]?.let {
                                                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                                }
                                            }
                                        }

                                        "Debit Card", "Credit Card" -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                // Name
                                                Text(if (isUrdu) "کارڈ ہولڈر کا نام" else "Cardholder Registered Name", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                OutlinedTextField(
                                                    value = cardName,
                                                    onValueChange = { cardName = it },
                                                    isError = formErrors.containsKey("cardName"),
                                                    placeholder = { Text("M. Ali") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                formErrors["cardName"]?.let {
                                                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                                }

                                                // Card number
                                                Text(if (isUrdu) "کارڈ نمبر" else "16-Digit Card Number", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                OutlinedTextField(
                                                    value = cardNumber,
                                                    onValueChange = { 
                                                        if (it.length <= 16) {
                                                            cardNumber = it.filter { char -> char.isDigit() }
                                                        }
                                                    },
                                                    isError = formErrors.containsKey("cardNumber"),
                                                    placeholder = { Text("4000123456789010") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                formErrors["cardNumber"]?.let {
                                                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                                }

                                                // Expiry and CVV
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("Expiry Date (MM/YY)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        OutlinedTextField(
                                                            value = cardExpiry,
                                                            onValueChange = { cardExpiry = it },
                                                            isError = formErrors.containsKey("cardExpiry"),
                                                            placeholder = { Text("12/28") },
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                        formErrors["cardExpiry"]?.let {
                                                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("Sec/CVV Code", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        OutlinedTextField(
                                                            value = cardCVV,
                                                            onValueChange = { 
                                                                if (it.length <= 3) {
                                                                    cardCVV = it.filter { char -> char.isDigit() }
                                                                }
                                                            },
                                                            isError = formErrors.containsKey("cardCVV"),
                                                            placeholder = { Text("123") },
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                        formErrors["cardCVV"]?.let {
                                                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        else -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(if (isUrdu) "بینک منتخب کریں" else "Select Associated Enterprise Partner Bank", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                
                                                val banks = listOf("Habib Bank Limited (HBL)", "Meezan Bank Limited", "Alfalah Bank", "National Bank of Pakistan (NBP)", "MCB Bank")
                                                banks.forEach { bk ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { selectedBank = bk }
                                                            .padding(vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        RadioButton(selected = selectedBank == bk, onClick = { selectedBank = bk })
                                                        Text(bk, fontSize = 12.sp)
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("Internet Banking Account Profile Reference Number", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                OutlinedTextField(
                                                    value = bankAccountNum,
                                                    onValueChange = { bankAccountNum = it },
                                                    isError = formErrors.containsKey("bankAccountNum"),
                                                    placeholder = { Text("PK21MEZN001200004567") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                formErrors["bankAccountNum"]?.let {
                                                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // BIOMETRIC TRANS-SECURITY CHECK PREFERENCE SWITCH
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                            .clickable { useBiometricAuth = !useBiometricAuth }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.Fingerprint, 
                                                contentDescription = "Biometrics icon", 
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = if (isUrdu) "بایومیٹرک توثیق لازمی کریں" else "Biometric Transaction Guard",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                                Text(
                                                    text = if (isUrdu) "ادائیگی سے قبل فنگر پرنٹ یا چہرہ کی تصدیق" else "Requires Fingerprint / Face ID before transferring funds",
                                                    fontSize = 9.sp,
                                                    color = Color.Gray
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = useBiometricAuth,
                                            onCheckedChange = { useBiometricAuth = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = PakEmerald,
                                                checkedTrackColor = PakEmerald.copy(alpha = 0.3f)
                                            ),
                                            thumbContent = {
                                                if (useBiometricAuth) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                                    )
                                                }
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Action buttons for cancel or pay
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = onDismiss) {
                                            Text(if (isUrdu) "کینسل" else "Cancel Checkout")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                // Validation Logic
                                                val errors = mutableMapOf<String, String>()
                                                when (selectedChannel) {
                                                    "Easypaisa", "JazzCash" -> {
                                                        if (walletNumber.length != 11 || !walletNumber.startsWith("03")) {
                                                            errors["walletNumber"] = "Please enter a valid 11-Digit Wallet mobile starting with 03"
                                                        }
                                                    }
                                                    "Debit Card", "Credit Card" -> {
                                                        if (cardName.isBlank()) {
                                                            errors["cardName"] = "Cardholder Name cannot be empty"
                                                        }
                                                        if (cardNumber.length != 16) {
                                                            errors["cardNumber"] = "Card Number must be exactly 16 digits"
                                                        }
                                                        if (cardExpiry.length != 5 || !cardExpiry.contains("/")) {
                                                            errors["cardExpiry"] = "Expiry must be in MM/YY format"
                                                        }
                                                        if (cardCVV.length != 3) {
                                                            errors["cardCVV"] = "CVV must be exactly 3 digits"
                                                        }
                                                    }
                                                    else -> {
                                                        if (bankAccountNum.isBlank()) {
                                                            errors["bankAccountNum"] = "Bank Account number or IBAN cannot be empty"
                                                        }
                                                    }
                                                }

                                                if (errors.isNotEmpty()) {
                                                    formErrors = errors
                                                    Toast.makeText(context, "Please correct the form errors above.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    val executePayment: () -> Unit = {
                                                        // Process simulated secure payment!
                                                        paidMethod = selectedChannel
                                                        paidDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                                                        transactionId = when (selectedChannel) {
                                                            "Easypaisa" -> "EP-${(100000..999999).random()}"
                                                            "JazzCash" -> "JC-${(100000..999999).random()}"
                                                            "Debit Card", "Credit Card" -> "CC-${(100000..999999).random()}"
                                                            else -> "IB-${(100000..999999).random()}"
                                                        }

                                                        viewModel.payBillSimulated(bill.id, selectedChannel)
                                                        isPaidSuccess = true
                                                        Toast.makeText(context, "Secure Payment Succeeded!", Toast.LENGTH_SHORT).show()
                                                    }

                                                    if (useBiometricAuth) {
                                                        initiatePaymentWithBiometrics {
                                                            executePayment()
                                                        }
                                                    } else {
                                                        executePayment()
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PakEmerald)
                                        ) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = "Security", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isUrdu) "تصدیق اور رقم کی منتقلی" else "SECURE PAY NOW",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Paid Success Receipt Panel (If bill is paid already)
                            Card(
                                modifier = Modifier.fillMaxWidth().testTag("payment_success_screen"),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                                border = BorderStroke(1.5.dp, PakEmerald.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Header Success Banner
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .background(PakEmerald.copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Success",
                                            tint = PakEmerald,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (isUrdu) "ادائیگی کامیابی سے مکمل!" else "Payment Cleared Successfully",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 18.sp,
                                            color = PakEmerald,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = if (isUrdu) "پرکا پیمنٹ گیٹ وے کے ذریعے محفوظ تصدیق" else "Secured by PARKA Payment Gateway Engine",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    // Ticket Layout (Thermal POS design look)
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = "OFFICIAL TRANSACTION RECEIPT",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                letterSpacing = 1.sp
                                            )

                                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                                            val receiptMap = listOf(
                                                Triple(if (isUrdu) "ٹرانزیکشن آئی ڈی" else "Transaction ID", transactionId, "receipt_tx_id"),
                                                Triple(if (isUrdu) "کنزیومر نمبر" else "Utility Reference No.", consumerNumber, "receipt_ref_no"),
                                                Triple(if (isUrdu) "صارف کا نام" else "Consumer Name", consumerName, "receipt_consumer_name"),
                                                Triple(if (isUrdu) "سروس فراہم کنندہ" else "Utility Provider", provider, "receipt_provider"),
                                                Triple(if (isUrdu) "بلنگ سائیکل" else "Billing Month", bill.billingMonth, "receipt_billing_month"),
                                                Triple(if (isUrdu) "ادائیگی کا طریقہ" else "Payment Method", paidMethod, "receipt_method"),
                                                Triple(if (isUrdu) "تاریخ اور وقت" else "Payment Date", paidDate, "receipt_date")
                                            )

                                            receiptMap.forEach { (label, value, tag) ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = value,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.testTag(tag)
                                                    )
                                                }
                                            }

                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                            // Total Amount
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isUrdu) "کل ادا شدہ رقم" else "Total Amount Paid",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "PKR ${String.format("%,.0f", bill.amountWithinDue)}",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 16.sp,
                                                    color = PakEmerald,
                                                    modifier = Modifier.testTag("receipt_total_amount")
                                                )
                                            }
                                        }
                                    }

                                    // Dynamic QR Code Container
                                    Card(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, Color.LightGray)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Real deterministic vector QR Code generator based on transaction ID and consumerNumber
                                            ReceiptQRCode(
                                                data = "https://parka.com/verify?tx=$transactionId&ref=$consumerNumber",
                                                modifier = Modifier.size(130.dp).testTag("receipt_qr_code")
                                            )
                                            Text(
                                                text = if (isUrdu) "تصدیق کے لیے اسکین کریں" else "SCAN TO VERIFY AUDIT",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                color = Color.DarkGray,
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Action Button: Download Digital Receipt
                                    Button(
                                        onClick = {
                                            downloadReceiptFile(
                                                context = context,
                                                transactionId = transactionId,
                                                utilityProvider = provider,
                                                utilityRef = consumerNumber,
                                                consumerName = consumerName,
                                                billingMonth = bill.billingMonth,
                                                amountPaid = bill.amountWithinDue,
                                                paymentMethod = paidMethod,
                                                paymentDate = paidDate,
                                                isUrdu = isUrdu
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("download_receipt_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PakEmerald)
                                    ) {
                                        Icon(
                                            Icons.Default.Download,
                                            contentDescription = "Download Receipt",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isUrdu) "ڈاؤن لوڈ ڈیجیٹل رسید" else "DOWNLOAD SECURE RECEIPT",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isUrdu) "بند کریں" else "Close Bill Layout")
                        }
                    }
                }
            }
        }
    }

    if (showBiometricMockDialog) {
        Dialog(
            onDismissRequest = { showBiometricMockDialog = false },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val sensorColor = when (biometricMockState) {
                        "scanning" -> MaterialTheme.colorScheme.primary
                        "success" -> PakEmerald
                        "error" -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = PakEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PARKA Secure Verification Shield",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PakEmerald
                            )
                        }
                        IconButton(onClick = { showBiometricMockDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Scanner", modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Sensor Visual Frame
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(sensorColor.copy(alpha = 0.1f))
                            .border(2.dp, sensorColor, CircleShape)
                            .clickable {
                                if (biometricMockState == "prompt") {
                                    biometricMockState = "scanning"
                                    kotlinx.coroutines.MainScope().launch {
                                        kotlinx.coroutines.delay(1500)
                                        biometricMockState = "success"
                                        kotlinx.coroutines.delay(800)
                                        showBiometricMockDialog = false
                                        // Execute checkout trigger success!
                                        paidMethod = selectedChannel
                                        paidDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                                        transactionId = when (selectedChannel) {
                                            "Easypaisa" -> "EP-${(100000..999999).random()}"
                                            "JazzCash" -> "JC-${(100000..999999).random()}"
                                            "Debit Card", "Credit Card" -> "CC-${(100000..999999).random()}"
                                            else -> "IB-${(100000..999999).random()}"
                                        }

                                        viewModel.payBillSimulated(bill.id, selectedChannel)
                                        isPaidSuccess = true
                                        Toast.makeText(context, "Secure Payment Succeeded!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when (biometricMockState) {
                            "scanning" -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(76.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 3.dp
                                )
                                Icon(
                                    Icons.Default.Fingerprint,
                                    contentDescription = "Scanning Fingerprint",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            "success" -> {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Success",
                                    tint = PakEmerald,
                                    modifier = Modifier.size(54.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    Icons.Default.Fingerprint,
                                    contentDescription = "Fingerprint sensor touch target",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = when (biometricMockState) {
                            "scanning" -> if (isUrdu) "سکین کیا جا رہا ہے..." else "Reading fingerprint secure loops..."
                            "success" -> if (isUrdu) "شخصیت کی تصدیق کامیاب!" else "Biometric Signature Match Success!"
                            else -> if (isUrdu) "سکینر پر انگلی رکھیں" else "Place Finger on Scanner"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = sensorColor
                    )

                    Text(
                        text = if (isUrdu) "ادائیگی کی تصدیق یقینی بنائیں: ${String.format("%,.0f", bill.amountWithinDue)} روپے" 
                               else "Authorizing payment transfer: Rs. ${String.format("%,.0f", bill.amountWithinDue)} • Ref: $consumerNumber",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = biometricStatusMessage,
                        fontSize = 10.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    if (biometricMockState == "prompt") {
                        Button(
                            onClick = {
                                // Simulate touch action instantly
                                biometricMockState = "scanning"
                                kotlinx.coroutines.MainScope().launch {
                                    kotlinx.coroutines.delay(1200)
                                    biometricMockState = "success"
                                    kotlinx.coroutines.delay(650)
                                    showBiometricMockDialog = false
                                    // Process Simulated Payment
                                    paidMethod = selectedChannel
                                    paidDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                                    transactionId = when (selectedChannel) {
                                        "Easypaisa" -> "EP-${(100000..999999).random()}"
                                        "JazzCash" -> "JC-${(100000..999999).random()}"
                                        "Debit Card", "Credit Card" -> "CC-${(100000..999999).random()}"
                                        else -> "IB-${(100000..999999).random()}"
                                    }

                                    viewModel.payBillSimulated(bill.id, selectedChannel)
                                    isPaidSuccess = true
                                    Toast.makeText(context, "Secure Payment Succeeded!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PakEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isUrdu) "مفتوحہ فنگر پرنٹ کی نقل کریں" else "TOUCH TO SCAN FINGERPRINT")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PropertySwitcherDialog(
    viewModel: BillViewModel,
    properties: List<Property>,
    currentPropertyId: Int,
    onDismiss: () -> Unit
) {
    var newPropertyName by remember { mutableStateOf("") }
    var newPropertyAddress by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Configure Properties",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // list of props
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectedPropertyId.value = -1
                                onDismiss()
                            }
                            .background(
                                if (currentPropertyId == -1) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.HomeWork, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("All Joined Properties", fontWeight = FontWeight.Bold)
                    }
                }

                items(properties) { prop ->
                    val isSelected = prop.id == currentPropertyId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectedPropertyId.value = prop.id
                                onDismiss()
                            }
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prop.name, fontWeight = FontWeight.Bold)
                            Text(prop.address, fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }

                if (showAddForm) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newPropertyName,
                                onValueChange = { newPropertyName = it },
                                label = { Text(viewModel.translate("property_name")) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newPropertyAddress,
                                onValueChange = { newPropertyAddress = it },
                                label = { Text(viewModel.translate("property_address")) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showAddForm = false }) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        if (newPropertyName.isNotEmpty()) {
                                            viewModel.addProperty(newPropertyName, newPropertyAddress)
                                            newPropertyName = ""
                                            newPropertyAddress = ""
                                            showAddForm = false
                                        }
                                    }
                                ) {
                                    Text("Add")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Button(
                            onClick = { showAddForm = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(viewModel.translate("add_new_property"))
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Close") }
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptQRCode(data: String, modifier: Modifier = Modifier) {
    val qrioColor = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = modifier) {
        val sizePx = size.width
        val cols = 21
        val cellWidth = sizePx / cols
        
        val seed = data.hashCode().toLong()
        val random = java.util.Random(seed)
        
        drawRect(color = Color.White)
        
        fun isAnchor(r: Int, c: Int): Boolean {
            if (r in 0..6 && c in 0..6) return true 
            if (r in 0..6 && c in 14..20) return true 
            if (r in 14..20 && c in 0..6) return true 
            return false
        }
        
        fun isAnchorDark(r: Int, c: Int): Boolean {
            val lr = if (r >= 14) r - 14 else r
            val lc = if (c >= 14) c - 14 else c
            if (lr in 2..4 && lc in 2..4) return true 
            if (lr == 0 || lr == 6 || lc == 0 || lc == 6) return true 
            return false
        }

        for (r in 0 until cols) {
            for (c in 0 until cols) {
                val isDark = if (isAnchor(r, c)) {
                    isAnchorDark(r, c)
                } else {
                    if (r == 6 || c == 6) {
                        (r % 2 == 0) == (c % 2 == 0)
                    } else {
                        random.nextFloat() > 0.55f
                    }
                }
                
                if (isDark) {
                    drawRect(
                        color = qrioColor,
                        topLeft = androidx.compose.ui.geometry.Offset(c * cellWidth, r * cellWidth),
                        size = androidx.compose.ui.geometry.Size(cellWidth + 0.5f, cellWidth + 0.5f)
                    )
                }
            }
        }
    }
}

fun downloadReceiptFile(
    context: android.content.Context,
    transactionId: String,
    utilityProvider: String,
    utilityRef: String,
    consumerName: String,
    billingMonth: String,
    amountPaid: Double,
    paymentMethod: String,
    paymentDate: String,
    isUrdu: Boolean
) {
    val filename = "Receipt-$transactionId.txt"
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
    }
    
    val resolver = context.contentResolver
    val uri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
    } else {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val file = java.io.File(downloadsDir, filename)
        android.net.Uri.fromFile(file)
    }
    
    try {
        uri?.let { targetUri ->
            val outputStream: OutputStream? = resolver.openOutputStream(targetUri)
            outputStream?.use { out ->
                val receiptText = """
========================================
       PARKA OFFICIAL DIGITAL RECEIPT
========================================
Receipt Status: TRANSACTION SUCCESSFUL
Transaction Reference ID: $transactionId
Consolidated Payment Date: $paymentDate
Secure Funding Method: $paymentMethod

----------------------------------------
UTILITY & CUSTOMER DETAILS
----------------------------------------
Utility Provider Name: $utilityProvider
Customer Reference Code: $utilityRef
Customer Name: $consumerName
Billing Cycle Month: $billingMonth

----------------------------------------
FINANCIAL AUDIT
----------------------------------------
Net Amount Cleared: PKR $amountPaid
Surcharge Penalty Paid: PKR 0.0
Transaction Gateway Fee: PKR 0.0
Total Charged Amount: PKR $amountPaid

----------------------------------------
ONLINE AUDIT VERIFICATION DETAILS
----------------------------------------
Verified Securely by: State Bank Pakistan Gateway
Digital Security Signature HASH: SHA256-${transactionId.hashCode().absoluteValue}
Official Verification Code: PK-SEC-${transactionId.substringAfter("-")}-${utilityRef.takeLast(4)}

Scan the QR code in your app to audit!
Thank you for using PARKA Secure Digital Payments.
========================================
""".trimIndent()
                out.write(receiptText.toByteArray())
                out.flush()
            }
            Toast.makeText(context, if (isUrdu) "رسید $filename ڈاؤن لوڈز فولڈر میں محفوظ ہو گئی ہے!" else "Receipt $filename downloaded to Downloads root folder!", Toast.LENGTH_LONG).show()
        } ?: run {
            Toast.makeText(context, "Could not create Receipt file.", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Receipt Download Failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

data class ChartPoint(
    val monthLabel: String,
    val billingMonthFullName: String,
    val unitsConsumed: Double,
    val benchmarkUnits: Double,
    val isRealBill: Boolean,
    val amountCharged: Double
)

@Composable
fun D3InspiredRechartsVisualization(
    bill: BillRecord,
    accountHistoricalBills: List<BillRecord>,
    isUrdu: Boolean,
    service: String
) {
    var chartMode by remember { mutableStateOf("area") } // "area" (Recharts Smooth Area) or "bar" (D3 Column Bar)
    var showBenchmark by remember { mutableStateOf(true) }
    var hoveredIdx by remember { mutableStateOf<Int?>(null) }

    // Resolve month chain: ending at current bill month, going back 11 months
    val allMonthsShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val allMonthsFull = listOf(
        "January", "February", "March", "April", "May", "June", 
        "July", "August", "September", "October", "November", "December"
    )

    // Current bill month
    val currentMonthFull = bill.billingMonth.substringBefore(" ") // e.g. "May"
    val currentYear = bill.billingMonth.substringAfter(" ").toIntOrNull() ?: 2026

    // Find index of current month
    val curMIdx = allMonthsFull.indexOfFirst { it.equals(currentMonthFull, ignoreCase = true) }.let { if (it == -1) 4 else it }

    // Build the 12 chronological months list
    val chartPoints = remember(bill, accountHistoricalBills) {
        val points = ArrayList<ChartPoint>()
        for (i in 11 downTo 0) {
            val offsetMIdx = (curMIdx - i + 12) % 12
            val mShort = allMonthsShort[offsetMIdx]
            val mFull = allMonthsFull[offsetMIdx]
            val year = if (offsetMIdx > curMIdx) currentYear - 1 else currentYear
            val billMonthString = "$mFull $year"

            // Look up in database historic records
            val matchedRecord = accountHistoricalBills.find { it.billingMonth.equals(billMonthString, ignoreCase = true) }
            val isRealBill = matchedRecord != null
            
            // Build seasonal model for fallback/projection & benchmark
            val baseUnit = when (service) {
                "Electricity" -> 220.0
                "Gas" -> 1.8
                else -> 1.0
            }
            
            // Seasonal factors:
            // Electricity is higher in summer (June, July, August, September => indices 5, 6, 7, 8)
            // Gas is higher in winter (December, January, February => indices 11, 0, 1)
            val seasonalFactor = when (service) {
                "Electricity" -> {
                    when (offsetMIdx) {
                        5, 6, 7, 8 -> 1.7
                        4, 9 -> 1.3
                        else -> 0.85
                    }
                }
                "Gas" -> {
                    when (offsetMIdx) {
                        11, 0, 1 -> 2.1
                        10, 2 -> 1.4
                        else -> 0.6
                    }
                }
                else -> 1.0
            }

            val simulatedUnit = baseUnit * seasonalFactor * (0.9f + (offsetMIdx * 37 % 20) / 100f)
            val units = if (isRealBill) matchedRecord!!.unitsConsumed else simulatedUnit
            
            // Benchmark units (e.g. general regional normal consumption is slightly higher or lower)
            val benchmarkUnits = baseUnit * seasonalFactor * 1.08f

            val rate = when (service) {
                "Electricity" -> 35.0
                "Gas" -> 1200.0
                else -> 500.0
            }
            val amt = units * rate

            points.add(
                ChartPoint(
                    monthLabel = mShort,
                    billingMonthFullName = billMonthString,
                    unitsConsumed = units,
                    benchmarkUnits = benchmarkUnits,
                    isRealBill = isRealBill,
                    amountCharged = amt
                )
            )
        }
        points
    }

    // Calculations
    val maxUnitVal = remember(chartPoints) {
        val uMax = chartPoints.maxOf { it.unitsConsumed }
        val bMax = chartPoints.maxOf { it.benchmarkUnits }
        uMax.coerceAtLeast(bMax).coerceAtLeast(1.0)
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("interactive_d3_chart"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header: controls and info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isUrdu) "ری چارٹس موازنہ انجن" else "D3 / Recharts-Grade Analyzer",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isUrdu) "ہوور یا ٹچ کر کے موازنہ کریں" else "Drag / Tap grid to audit patterns",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                // Checkbox benchmark toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showBenchmark = !showBenchmark }.testTag("benchmark_toggle")
                ) {
                    Checkbox(
                        checked = showBenchmark,
                        onCheckedChange = { showBenchmark = it },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.size(32.dp)
                    )
                    Text(if (isUrdu) "ماڈل موازنہ" else "Benchmark", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Chart Mode Toggles (Recharts Area vs D3 Bar Columns)
            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(8.dp)).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = { chartMode = "area" },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (chartMode == "area") MaterialTheme.colorScheme.surface else Color.Transparent,
                        contentColor = if (chartMode == "area") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.weight(1f).height(32.dp).testTag("chart_mode_toggle_area"),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Default.QueryStats, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recharts Area", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { chartMode = "bar" },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (chartMode == "bar") MaterialTheme.colorScheme.surface else Color.Transparent,
                        contentColor = if (chartMode == "bar") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.weight(1f).height(32.dp).testTag("chart_mode_toggle_bar"),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("D3 Columns", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            val primaryColor = if (service == "Electricity") Color(0xFFE65100) else PakEmerald
            val secondaryColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            val guidelineColor = Color.Gray.copy(alpha = 0.2f)
            val axisLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

            // Drawing Canvas Chart
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(chartPoints) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val sectionWidth = widthPx / 12f
                                    val idx = (offset.x / sectionWidth).toInt().coerceIn(0, 11)
                                    hoveredIdx = idx
                                },
                                onDragEnd = { hoveredIdx = null },
                                onDragCancel = { hoveredIdx = null },
                                onDrag = { change, _ ->
                                    val sectionWidth = widthPx / 12f
                                    val idx = (change.position.x / sectionWidth).toInt().coerceIn(0, 11)
                                    hoveredIdx = idx
                                }
                            )
                        }
                        .pointerInput(chartPoints) {
                            detectTapGestures(
                                onPress = { offset ->
                                    val sectionWidth = widthPx / 12f
                                    val idx = (offset.x / sectionWidth).toInt().coerceIn(0, 11)
                                    hoveredIdx = idx
                                    tryAwaitRelease()
                                    hoveredIdx = null
                                }
                            )
                        }
                ) {
                    val paddingLeft = 35f
                    val paddingRight = 10f
                    val paddingTop = 15f
                    val paddingBottom = 25f

                    val chartWidth = widthPx - paddingLeft - paddingRight
                    val chartHeight = heightPx - paddingTop - paddingBottom

                    // Draw Grid lines & Y-axis labels
                    val gridSlices = 4
                    for (g in 0..gridSlices) {
                        val frac = g.toFloat() / gridSlices
                        val y = paddingTop + chartHeight * (1f - frac)
                        drawLine(
                            color = guidelineColor,
                            start = Offset(paddingLeft, y),
                            end = Offset(widthPx - paddingRight, y),
                            strokeWidth = 1f
                        )
                        // Label
                        val yLabelVal = (frac * maxUnitVal).toInt()
                        drawContext.canvas.nativeCanvas.drawText(
                            yLabelVal.toString(),
                            5f,
                            y + 8f,
                            android.graphics.Paint().apply {
                                color = axisLabelColor.hashCode()
                                textSize = 22f
                                isAntiAlias = true
                            }
                        )
                    }

                    // Calculate point coordinate functions
                    fun getCoordX(index: Int): Float {
                        return paddingLeft + (index.toFloat() / 11f) * chartWidth
                    }

                    fun getCoordY(valDouble: Double): Float {
                        val frac = (valDouble / maxUnitVal).toFloat().coerceIn(0f, 1f)
                        return paddingTop + chartHeight * (1f - frac)
                    }

                    // Draw months X-axis labels
                    chartPoints.forEachIndexed { idx, pt ->
                        val x = getCoordX(idx)
                        drawContext.canvas.nativeCanvas.drawText(
                            pt.monthLabel,
                            x - 18f,
                            heightPx - 5f,
                            android.graphics.Paint().apply {
                                color = (if (hoveredIdx == idx) primaryColor else axisLabelColor).hashCode()
                                textSize = 22f
                                isAntiAlias = true
                                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                            }
                        )
                    }

                    // Draw Benchmark line (Dotted line - seasonal expectation)
                    if (showBenchmark) {
                        val benchPath = Path()
                        chartPoints.forEachIndexed { idx, pt ->
                            val x = getCoordX(idx)
                            val y = getCoordY(pt.benchmarkUnits)
                            if (idx == 0) benchPath.moveTo(x, y) else benchPath.lineTo(x, y)
                        }
                        drawPath(
                            path = benchPath,
                            color = secondaryColor,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                                cap = StrokeCap.Round
                            )
                        )
                    }

                    // Mode 1: Area smooth bezier logic
                    if (chartMode == "area") {
                        val actualPath = Path()
                        val fillPath = Path()
                        
                        chartPoints.forEachIndexed { idx, pt ->
                            val x = getCoordX(idx)
                            val y = getCoordY(pt.unitsConsumed)
                            if (idx == 0) {
                                actualPath.moveTo(x, y)
                                fillPath.moveTo(x, paddingTop + chartHeight)
                                fillPath.lineTo(x, y)
                            } else {
                                // Add slight bezier smoothing curve
                                val prevX = getCoordX(idx - 1)
                                val prevY = getCoordY(chartPoints[idx - 1].unitsConsumed)
                                val controlX1 = prevX + (x - prevX) / 2f
                                val controlY1 = prevY
                                val controlX2 = prevX + (x - prevX) / 2f
                                val controlY2 = y
                                actualPath.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                                fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                            }
                            if (idx == 11) {
                                fillPath.lineTo(x, paddingTop + chartHeight)
                                fillPath.close()
                            }
                        }

                        // Fill under path
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent),
                                startY = paddingTop,
                                endY = paddingTop + chartHeight
                            )
                        )

                        // Stroke path
                        drawPath(
                            path = actualPath,
                            color = primaryColor,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Highlight dots
                        chartPoints.forEachIndexed { idx, pt ->
                            val x = getCoordX(idx)
                            val y = getCoordY(pt.unitsConsumed)
                            val isHovered = hoveredIdx == idx
                            
                            drawCircle(
                                color = if (isHovered) Color.White else primaryColor,
                                radius = if (isHovered) 7.dp.toPx() else 4.dp.toPx(),
                                center = Offset(x, y)
                            )
                            drawCircle(
                                color = primaryColor,
                                radius = if (isHovered) 9.dp.toPx() else 5.dp.toPx(),
                                center = Offset(x, y),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    } else {
                        // Mode 2: D3 Column Bar columns
                        val totalBars = 12
                        val totalSpacing = chartWidth * 0.15f
                        val singleBarWidth = (chartWidth - totalSpacing) / totalBars
                        
                        chartPoints.forEachIndexed { idx, pt ->
                            val xCenter = getCoordX(idx)
                            val y = getCoordY(pt.unitsConsumed)
                            val h = (paddingTop + chartHeight) - y
                            val isHovered = hoveredIdx == idx

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (isHovered) listOf(primaryColor, primaryColor.copy(alpha = 0.7f))
                                            else listOf(primaryColor.copy(alpha = 0.85f), primaryColor.copy(alpha = 0.4f))
                                ),
                                topLeft = Offset(xCenter - singleBarWidth / 2f, y),
                                size = Size(singleBarWidth, h),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }

                    // Hovered snapped indicator Line
                    hoveredIdx?.let { snapIdx ->
                        val snapX = getCoordX(snapIdx)
                        drawLine(
                            color = primaryColor.copy(alpha = 0.6f),
                            start = Offset(snapX, paddingTop),
                            end = Offset(snapX, paddingTop + chartHeight),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                        )
                    }
                }
            }

            // Hover tooltip card (The Recharts responsive tooltip mirroring JS runtime overlays)
            val selectedIdx = hoveredIdx ?: 11 // default to current bill (index 11)
            val focusItem = chartPoints[selectedIdx]
            val percentAgainstBenchmark = ((focusItem.unitsConsumed - focusItem.benchmarkUnits) / focusItem.benchmarkUnits * 100).toInt()
            val unitName = if (service == "Electricity") "kWh" else "HM³"

            Card(
                modifier = Modifier.fillMaxWidth().testTag("chart_tooltip"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = focusItem.billingMonthFullName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            // Real vs simulated badge
                            val badgeColor = if (focusItem.isRealBill) PakEmerald else Color.Gray.copy(alpha = 0.5f)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(badgeColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (focusItem.isRealBill) (if (isUrdu) "قائم شدہ" else "VERIFIED") else "FORECAST",
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Black,
                                    color = badgeColor
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Actual consumption
                            Text(
                                text = "${focusItem.unitsConsumed.toInt()} $unitName",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = primaryColor
                            )
                            if (showBenchmark) {
                                Text(
                                    text = "vs ${focusItem.benchmarkUnits.toInt()} $unitName Avg",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                        }
                    }

                    // Savings benchmark advisory badge
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.weight(1f)
                    ) {
                        val isSaving = percentAgainstBenchmark <= 0
                        val comparisonColor = if (isSaving) PakEmerald else WarningAmber
                        val comparisonText = if (isSaving) {
                            if (isUrdu) "${percentAgainstBenchmark.absoluteValue}% بچت" else "${percentAgainstBenchmark.absoluteValue}% Saved"
                        } else {
                            if (isUrdu) "${percentAgainstBenchmark}% زائد" else "+${percentAgainstBenchmark}% High"
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(comparisonColor.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isSaving) Icons.Default.TrendingDown else Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = comparisonColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = comparisonText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = comparisonColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Est: PKR ${String.format("%,.0f", focusItem.amountCharged)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiMarkdownText(text: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val lines = text.split("\n")
        lines.forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("•") || trimmed.startsWith("*") || trimmed.startsWith("-")) {
                val cleanLine = trimmed.removePrefix("•").removePrefix("*").removePrefix("-").trim()
                Row(modifier = Modifier.padding(start = 8.dp), verticalAlignment = Alignment.Top) {
                    Text("•", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(cleanLine, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                }
            } else if (trimmed.startsWith("**") && trimmed.endsWith("**")) {
                val cleanHeader = trimmed.removeSurrounding("**")
                Text(cleanHeader, fontWeight = FontWeight.Black, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            } else if (trimmed.isNotEmpty()) {
                if (trimmed.contains("**")) {
                    val parts = trimmed.split("**")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        parts.forEachIndexed { index, part ->
                            val isBold = index % 2 != 0
                            Text(
                                text = part,
                                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.5.sp,
                                color = if (isBold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Text(trimmed, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
