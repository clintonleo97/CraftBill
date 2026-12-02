package com.craftbill.invoice.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.craftbill.invoice.billing.BillingManager
import com.craftbill.invoice.data.DocumentStatus
import com.craftbill.invoice.data.DocumentType
import com.craftbill.invoice.data.DocumentWithItems
import com.craftbill.invoice.ui.DashboardStats
import com.craftbill.invoice.ui.theme.AmberBg
import com.craftbill.invoice.ui.theme.AmberPending
import com.craftbill.invoice.ui.theme.EmeraldBg
import com.craftbill.invoice.ui.theme.EmeraldPaid
import com.craftbill.invoice.ui.theme.IndigoContainer
import com.craftbill.invoice.ui.theme.IndigoDark
import com.craftbill.invoice.ui.theme.IndigoPrimary
import com.craftbill.invoice.ui.theme.NavyDeep
import com.craftbill.invoice.ui.theme.RoseBg
import com.craftbill.invoice.ui.theme.RoseOverdue
import com.craftbill.invoice.ui.theme.SlateDark
import com.craftbill.invoice.ui.theme.SlateMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DocFilter { ALL, INVOICES, ESTIMATES, UNPAID }

@Composable
fun DashboardScreen(
    stats: DashboardStats,
    documents: List<DocumentWithItems>,
    currencySymbol: String,
    isPro: Boolean,
    onOpenDocument: (Long) -> Unit,
    onPreviewPdf: (Long) -> Unit,
    onSharePdf: (DocumentWithItems) -> Unit,
    onRecordPayment: (DocumentWithItems, Double) -> Unit,
    onConvertToInvoice: (DocumentWithItems) -> Unit,
    onDuplicate: (DocumentWithItems) -> Unit,
    onSendReminder: (DocumentWithItems) -> Unit,
    onDeleteDocument: (Long) -> Unit,
    onOpenPaywall: () -> Unit
) {
    var filter by remember { mutableStateOf(DocFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var paymentTarget by remember { mutableStateOf<DocumentWithItems?>(null) }

    val filteredDocs = remember(documents, filter, searchQuery) {
        val byTab = when (filter) {
            DocFilter.ALL -> documents
            DocFilter.INVOICES -> documents.filter { it.document.type == DocumentType.INVOICE }
            DocFilter.ESTIMATES -> documents.filter { it.document.type == DocumentType.ESTIMATE }
            DocFilter.UNPAID -> documents.filter {
                it.document.type == DocumentType.INVOICE &&
                    (it.document.status == DocumentStatus.UNPAID || it.document.status == DocumentStatus.OVERDUE)
            }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byTab
        else byTab.filter {
            it.document.clientName.lowercase().contains(q) ||
                it.document.docNumber.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
                    )
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "TOTAL COLLECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$currencySymbol${String.format(Locale.US, "%,.2f", stats.totalCollected)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            "PENDING / UNPAID",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$currencySymbol${String.format(Locale.US, "%,.2f", stats.totalUnpaid)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (!isPro) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPaywall() },
                    colors = CardDefaults.cardColors(containerColor = IndigoContainer),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Free Plan: ${documents.size}/${BillingManager.FREE_DOCUMENT_LIMIT} documents used",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = NavyDeep
                            )
                            Text(
                                "Start 3-Day Free Trial for unlimited bills & custom business watermark",
                                style = MaterialTheme.typography.bodySmall,
                                color = IndigoDark
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search client or invoice #...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter == DocFilter.ALL,
                    onClick = { filter = DocFilter.ALL },
                    label = { Text("All (${documents.size})") }
                )
                FilterChip(
                    selected = filter == DocFilter.INVOICES,
                    onClick = { filter = DocFilter.INVOICES },
                    label = { Text("Invoices (${stats.invoiceCount})") }
                )
                FilterChip(
                    selected = filter == DocFilter.ESTIMATES,
                    onClick = { filter = DocFilter.ESTIMATES },
                    label = { Text("Estimates (${stats.estimateCount})") }
                )
                FilterChip(
                    selected = filter == DocFilter.UNPAID,
                    onClick = { filter = DocFilter.UNPAID },
                    label = { Text("Unpaid") }
                )
            }
        }

        if (filteredDocs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = SlateMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (searchQuery.isBlank()) "No documents yet" else "No matching results",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (searchQuery.isBlank()) "Tap + to create your first invoice or estimate in 30 seconds."
                            else "Try a different client name or invoice number.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted
                        )
                    }
                }
            }
        } else {
            items(filteredDocs, key = { it.document.id }) { docWithItems ->
                DocumentRowCard(
                    docWithItems = docWithItems,
                    currencySymbol = currencySymbol,
                    onClick = { onOpenDocument(docWithItems.document.id) },
                    onPreviewPdf = { onPreviewPdf(docWithItems.document.id) },
                    onSharePdf = { onSharePdf(docWithItems) },
                    onRecordPayment = { paymentTarget = docWithItems },
                    onConvertToInvoice = { onConvertToInvoice(docWithItems) },
                    onDuplicate = { onDuplicate(docWithItems) },
                    onSendReminder = { onSendReminder(docWithItems) },
                    onDelete = { onDeleteDocument(docWithItems.document.id) }
                )
            }
        }
    }

    paymentTarget?.let { target ->
        var amountStr by remember(target) {
            mutableStateOf(String.format(Locale.US, "%.2f", target.document.balanceDue))
        }
        AlertDialog(
            onDismissRequest = { paymentTarget = null },
            title = { Text("Record Payment (#${target.document.docNumber})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Balance Due: $currencySymbol${String.format(Locale.US, "%.2f", target.document.balanceDue)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Payment Received ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (amt > 0) onRecordPayment(target, amt)
                        paymentTarget = null
                    }
                ) { Text("Save Payment") }
            },
            dismissButton = {
                TextButton(onClick = { paymentTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DocumentRowCard(
    docWithItems: DocumentWithItems,
    currencySymbol: String,
    onClick: () -> Unit,
    onPreviewPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onRecordPayment: () -> Unit,
    onConvertToInvoice: () -> Unit,
    onDuplicate: () -> Unit,
    onSendReminder: () -> Unit,
    onDelete: () -> Unit
) {
    val doc = docWithItems.document
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val (statusText, statusColor, statusBg) = when (doc.status) {
        DocumentStatus.PAID -> Triple("PAID", EmeraldPaid, EmeraldBg)
        DocumentStatus.PARTIAL -> Triple("PARTIAL", IndigoPrimary, IndigoContainer)
        DocumentStatus.OVERDUE -> Triple("OVERDUE", RoseOverdue, RoseBg)
        DocumentStatus.DRAFT -> Triple("DRAFT", SlateMuted, Color(0xFFE2E8F0))
        DocumentStatus.UNPAID -> Triple("UNPAID", AmberPending, AmberBg)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${doc.type.name} • #${doc.docNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        doc.clientName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "$currencySymbol${String.format(Locale.US, "%,.2f", doc.totalAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateDark,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Issued ${dateFormat.format(Date(doc.issueDateMillis))} • Due ${dateFormat.format(Date(doc.dueDateMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    TextButton(onClick = onPreviewPdf) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Preview")
                    }
                    TextButton(onClick = onSharePdf) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                    if (doc.type == DocumentType.INVOICE && doc.status != DocumentStatus.PAID) {
                        TextButton(onClick = onRecordPayment) {
                            Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pay")
                        }
                        TextButton(onClick = onSendReminder) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remind")
                        }
                    }
                    if (doc.type == DocumentType.ESTIMATE) {
                        TextButton(onClick = onConvertToInvoice) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("To Invoice")
                        }
                    }
                    TextButton(onClick = onDuplicate) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = SlateMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
