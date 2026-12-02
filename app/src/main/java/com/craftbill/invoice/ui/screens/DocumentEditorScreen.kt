package com.craftbill.invoice.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.craftbill.invoice.data.BusinessProfileEntity
import com.craftbill.invoice.data.ClientEntity
import com.craftbill.invoice.data.DocumentEntity
import com.craftbill.invoice.data.DocumentStatus
import com.craftbill.invoice.data.DocumentType
import com.craftbill.invoice.data.DocumentWithItems
import com.craftbill.invoice.data.LineItemEntity
import com.craftbill.invoice.data.SavedItemEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class EditableLineItem(
    val description: String = "",
    val quantity: String = "1",
    val unitPrice: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditorScreen(
    existingDoc: DocumentWithItems?,
    profile: BusinessProfileEntity,
    clients: List<ClientEntity>,
    savedItems: List<SavedItemEntity>,
    onBack: () -> Unit,
    onSendReminder: ((DocumentWithItems) -> Unit)? = null,
    onSave: (DocumentEntity, List<LineItemEntity>) -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    var docType by remember { mutableStateOf(existingDoc?.document?.type ?: DocumentType.INVOICE) }
    var docNumber by remember {
        mutableStateOf(
            existingDoc?.document?.docNumber ?: "${profile.invoicePrefix}${(1000..9999).random()}"
        )
    }
    var status by remember { mutableStateOf(existingDoc?.document?.status ?: DocumentStatus.UNPAID) }
    var issueDateMillis by remember { mutableLongStateOf(existingDoc?.document?.issueDateMillis ?: now) }
    var dueDateMillis by remember {
        mutableLongStateOf(existingDoc?.document?.dueDateMillis ?: (now + 14L * 24 * 60 * 60 * 1000))
    }
    var showIssueDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    var clientName by remember { mutableStateOf(existingDoc?.document?.clientName ?: "") }
    var clientEmail by remember { mutableStateOf(existingDoc?.document?.clientEmail ?: "") }
    var clientPhone by remember { mutableStateOf(existingDoc?.document?.clientPhone ?: "") }
    var clientAddress by remember { mutableStateOf(existingDoc?.document?.clientAddress ?: "") }
    var taxPercent by remember {
        mutableStateOf((existingDoc?.document?.taxPercent ?: profile.defaultTaxPercent).toString())
    }
    var discountAmount by remember {
        mutableStateOf((existingDoc?.document?.discountAmount ?: 0.0).toString())
    }
    var amountPaid by remember {
        mutableStateOf((existingDoc?.document?.amountPaid ?: 0.0).toString())
    }
    var notes by remember { mutableStateOf(existingDoc?.document?.notes ?: profile.paymentNotes) }
    var showClientPicker by remember { mutableStateOf(false) }
    var showItemPicker by remember { mutableStateOf(false) }

    val lineItems = remember {
        mutableStateListOf<EditableLineItem>().apply {
            if (existingDoc != null && existingDoc.items.isNotEmpty()) {
                addAll(existingDoc.items.map {
                    EditableLineItem(
                        description = it.description,
                        quantity = if (it.quantity % 1.0 == 0.0) it.quantity.toInt().toString() else it.quantity.toString(),
                        unitPrice = it.unitPrice.toString()
                    )
                })
            } else {
                add(EditableLineItem())
            }
        }
    }

    LaunchedEffect(docType) {
        if (existingDoc == null) {
            val prefix = if (docType == DocumentType.INVOICE) profile.invoicePrefix else profile.estimatePrefix
            val suffix = docNumber.substringAfterLast("-", (1000..9999).random().toString())
            docNumber = "$prefix$suffix"
        }
    }

    val subtotal = lineItems.sumOf {
        (it.quantity.toDoubleOrNull() ?: 0.0) * (it.unitPrice.toDoubleOrNull() ?: 0.0)
    }
    val discount = discountAmount.toDoubleOrNull() ?: 0.0
    val taxPct = taxPercent.toDoubleOrNull() ?: 0.0
    val taxable = (subtotal - discount).coerceAtLeast(0.0)
    val taxAmt = taxable * (taxPct / 100.0)
    val grandTotal = taxable + taxAmt

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (existingDoc == null) "New Document" else "Edit #${existingDoc.document.docNumber}")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (existingDoc != null && docType == DocumentType.INVOICE && onSendReminder != null) {
                        IconButton(onClick = { onSendReminder(existingDoc) }) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = "Send Reminder")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = docType == DocumentType.INVOICE,
                    onClick = { docType = DocumentType.INVOICE },
                    label = { Text("Invoice") }
                )
                FilterChip(
                    selected = docType == DocumentType.ESTIMATE,
                    onClick = { docType = DocumentType.ESTIMATE },
                    label = { Text("Estimate") }
                )
            }

            OutlinedTextField(
                value = docNumber,
                onValueChange = { docNumber = it },
                label = { Text("Document Number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text("Dates & Payment Due Date", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showIssueDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Issued: ${dateFormat.format(Date(issueDateMillis))}")
                }
                OutlinedButton(
                    onClick = { showDueDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Due: ${dateFormat.format(Date(dueDateMillis))}")
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "Due Today", 7 to "Net 7", 14 to "Net 14", 30 to "Net 30").forEach { (days, label) ->
                    val target = issueDateMillis + days.toLong() * 24L * 60L * 60L * 1000L
                    FilterChip(
                        selected = kotlin.math.abs(dueDateMillis - target) < 12L * 60L * 60L * 1000L,
                        onClick = { dueDateMillis = target },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Client Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (clients.isNotEmpty()) {
                    TextButton(onClick = { showClientPicker = true }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Pick Saved")
                    }
                }
            }

            OutlinedTextField(
                value = clientName,
                onValueChange = { clientName = it },
                label = { Text("Client Name *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("Phone") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = clientEmail,
                    onValueChange = { clientEmail = it },
                    label = { Text("Email") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            OutlinedTextField(
                value = clientAddress,
                onValueChange = { clientAddress = it },
                label = { Text("Address") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Line Items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (savedItems.isNotEmpty()) {
                    TextButton(onClick = { showItemPicker = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Pick Saved Item")
                    }
                }
            }

            lineItems.forEachIndexed { index, item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = item.description,
                                onValueChange = { lineItems[index] = item.copy(description = it) },
                                label = { Text("Service / Item Description") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            if (lineItems.size > 1) {
                                IconButton(onClick = { lineItems.removeAt(index) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove")
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = item.quantity,
                                onValueChange = { lineItems[index] = item.copy(quantity = it) },
                                label = { Text("Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = item.unitPrice,
                                onValueChange = { lineItems[index] = item.copy(unitPrice = it) },
                                label = { Text("Rate (${profile.currencySymbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1.4f),
                                singleLine = true
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { lineItems.add(EditableLineItem()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add Line Item")
            }

            val activeTaxLabel = profile.taxLabel.ifBlank { "Tax" }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = taxPercent,
                    onValueChange = { taxPercent = it },
                    label = { Text("$activeTaxLabel (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = discountAmount,
                    onValueChange = { discountAmount = it },
                    label = { Text("Discount (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            if (docType == DocumentType.INVOICE) {
                OutlinedTextField(
                    value = amountPaid,
                    onValueChange = { amountPaid = it },
                    label = { Text("Deposit / Amount Paid (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Payment Notes / Terms") },
                modifier = Modifier.fillMaxWidth()
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Subtotal", modifier = Modifier.weight(1f))
                        Text("${profile.currencySymbol}${String.format(Locale.US, "%,.2f", subtotal)}", maxLines = 1)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("$activeTaxLabel (${taxPct}%)", modifier = Modifier.weight(1f))
                        Text("${profile.currencySymbol}${String.format(Locale.US, "%,.2f", taxAmt)}", maxLines = 1)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Total", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            "${profile.currencySymbol}${String.format(Locale.US, "%,.2f", grandTotal)}",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (existingDoc != null && docType == DocumentType.INVOICE && onSendReminder != null) {
                OutlinedButton(
                    onClick = { onSendReminder(existingDoc) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Send Payment Reminder to Customer")
                }
            }

            Button(
                onClick = {
                    val entity = (existingDoc?.document ?: DocumentEntity(
                        docNumber = docNumber,
                        clientName = clientName
                    )).copy(
                        docNumber = docNumber.trim(),
                        type = docType,
                        status = status,
                        clientName = clientName.trim(),
                        clientEmail = clientEmail.trim(),
                        clientPhone = clientPhone.trim(),
                        clientAddress = clientAddress.trim(),
                        issueDateMillis = issueDateMillis,
                        dueDateMillis = dueDateMillis,
                        taxPercent = taxPct,
                        discountAmount = discount,
                        amountPaid = if (docType == DocumentType.INVOICE) (amountPaid.toDoubleOrNull() ?: 0.0) else 0.0,
                        notes = notes.trim()
                    )
                    val validItems = lineItems
                        .filter { it.description.isNotBlank() }
                        .map {
                            LineItemEntity(
                                description = it.description.trim(),
                                quantity = it.quantity.toDoubleOrNull() ?: 1.0,
                                unitPrice = it.unitPrice.toDoubleOrNull() ?: 0.0
                            )
                        }
                    onSave(entity, validItems)
                },
                enabled = clientName.isNotBlank() && lineItems.any { it.description.isNotBlank() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save ${if (docType == DocumentType.INVOICE) "Invoice" else "Estimate"}")
            }
        }
    }

    if (showIssueDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = issueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showIssueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { issueDateMillis = it }
                    showIssueDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showIssueDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDueDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDateMillis = it }
                    showDueDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showItemPicker) {
        AlertDialog(
            onDismissRequest = { showItemPicker = false },
            title = { Text("Add Saved Item") },
            text = {
                Column {
                    savedItems.forEach { catalogItem ->
                        TextButton(
                            onClick = {
                                if (lineItems.size == 1 && lineItems[0].description.isBlank()) {
                                    lineItems[0] = EditableLineItem(
                                        description = catalogItem.name,
                                        quantity = if (catalogItem.defaultQuantity % 1.0 == 0.0) {
                                            catalogItem.defaultQuantity.toInt().toString()
                                        } else catalogItem.defaultQuantity.toString(),
                                        unitPrice = catalogItem.unitPrice.toString()
                                    )
                                } else {
                                    lineItems.add(
                                        EditableLineItem(
                                            description = catalogItem.name,
                                            quantity = if (catalogItem.defaultQuantity % 1.0 == 0.0) {
                                                catalogItem.defaultQuantity.toInt().toString()
                                            } else catalogItem.defaultQuantity.toString(),
                                            unitPrice = catalogItem.unitPrice.toString()
                                        )
                                    )
                                }
                                showItemPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "${catalogItem.name} (${profile.currencySymbol}${catalogItem.unitPrice})",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showItemPicker = false }) { Text("Close") }
            }
        )
    }

    if (showClientPicker) {
        AlertDialog(
            onDismissRequest = { showClientPicker = false },
            title = { Text("Select Client") },
            text = {
                Column {
                    clients.forEach { client ->
                        TextButton(
                            onClick = {
                                clientName = client.name
                                clientEmail = client.email
                                clientPhone = client.phone
                                clientAddress = client.address
                                showClientPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(client.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showClientPicker = false }) {
                    Text("Close")
                }
            }
        )
    }
}
