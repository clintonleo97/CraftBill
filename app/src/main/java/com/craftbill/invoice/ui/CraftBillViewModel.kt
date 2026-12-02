package com.craftbill.invoice.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.craftbill.invoice.billing.BillingManager
import com.craftbill.invoice.billing.SubscriptionPlan
import com.craftbill.invoice.data.BackupManager
import com.craftbill.invoice.data.BusinessProfileEntity
import com.craftbill.invoice.data.ClientEntity
import com.craftbill.invoice.data.CraftBillRepository
import com.craftbill.invoice.data.DocumentEntity
import com.craftbill.invoice.data.DocumentStatus
import com.craftbill.invoice.data.DocumentType
import com.craftbill.invoice.data.DocumentWithItems
import com.craftbill.invoice.data.LineItemEntity
import com.craftbill.invoice.data.SavedItemEntity
import com.craftbill.invoice.pdf.PdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class DashboardStats(
    val totalCollected: Double = 0.0,
    val totalUnpaid: Double = 0.0,
    val invoiceCount: Int = 0,
    val estimateCount: Int = 0
)

class CraftBillViewModel(
    private val repository: CraftBillRepository,
    val billingManager: BillingManager,
    appContext: Context
) : ViewModel() {

    private val prefs = appContext.getSharedPreferences("craftbill_prefs", Context.MODE_PRIVATE)

    private val _onboardingDone = MutableStateFlow(prefs.getBoolean("onboarding_done", false))
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    val businesses: StateFlow<List<BusinessProfileEntity>> = repository.businesses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf(BusinessProfileEntity(id = 1)))

    private val _activeBusinessId = MutableStateFlow(prefs.getLong("active_business_id", 1L))

    val activeBusiness: StateFlow<BusinessProfileEntity> =
        combine(businesses, _activeBusinessId) { list, activeId ->
            list.firstOrNull { it.id == activeId } ?: list.first()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessProfileEntity(id = 1))

    val clients: StateFlow<List<ClientEntity>> = repository.clients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedItems: StateFlow<List<SavedItemEntity>> = repository.savedItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDocuments: StateFlow<List<DocumentWithItems>> = repository.documents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<DocumentWithItems>> =
        combine(allDocuments, activeBusiness) { docs, biz ->
            docs.filter { it.document.businessId == biz.id || (biz.id == 1L && it.document.businessId <= 1L) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isPro: StateFlow<Boolean> = billingManager.isPro
    val plans: StateFlow<List<SubscriptionPlan>> = billingManager.plans

    val stats: StateFlow<DashboardStats> = documents.combine(activeBusiness) { docs, _ ->
        val invoices = docs.filter { it.document.type == DocumentType.INVOICE }
        val estimates = docs.filter { it.document.type == DocumentType.ESTIMATE }
        val collected = invoices.sumOf {
            if (it.document.status == DocumentStatus.PAID) it.document.totalAmount else it.document.amountPaid
        }
        val unpaid = invoices.filter {
            it.document.status != DocumentStatus.PAID && it.document.status != DocumentStatus.DRAFT
        }.sumOf { it.document.balanceDue }
        DashboardStats(
            totalCollected = collected,
            totalUnpaid = unpaid,
            invoiceCount = invoices.size,
            estimateCount = estimates.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun completeOnboarding(initialProfile: BusinessProfileEntity) {
        viewModelScope.launch {
            val id = repository.saveBusiness(initialProfile.copy(id = activeBusiness.value.id))
            _activeBusinessId.value = id
            prefs.edit()
                .putBoolean("onboarding_done", true)
                .putLong("active_business_id", id)
                .apply()
            _onboardingDone.value = true
        }
    }

    fun skipOnboarding() {
        prefs.edit().putBoolean("onboarding_done", true).apply()
        _onboardingDone.value = true
    }

    fun switchBusiness(businessId: Long) {
        _activeBusinessId.value = businessId
        prefs.edit().putLong("active_business_id", businessId).apply()
    }

    fun canCreateMoreDocuments(): Boolean =
        isPro.value || allDocuments.value.size < BillingManager.FREE_DOCUMENT_LIMIT

    fun canAddBusiness(): Boolean = isPro.value || businesses.value.size < 1

    fun addNewBusiness(name: String, currency: String, taxLabel: String, taxRate: Double) {
        if (!canAddBusiness()) {
            _toastMessage.value = "Multiple businesses is a CraftBill Pro feature"
            return
        }
        viewModelScope.launch {
            val newId = repository.saveBusiness(
                BusinessProfileEntity(
                    businessName = name.trim(),
                    currencySymbol = currency,
                    taxLabel = taxLabel,
                    defaultTaxPercent = taxRate
                )
            )
            switchBusiness(newId)
            _toastMessage.value = "Switched to $name"
        }
    }

    fun saveBusinessProfile(profile: BusinessProfileEntity) {
        viewModelScope.launch {
            repository.saveBusiness(profile)
            _toastMessage.value = "Business profile saved"
        }
    }

    fun deleteBusiness(profile: BusinessProfileEntity) {
        viewModelScope.launch {
            repository.deleteBusiness(profile)
            businesses.value.firstOrNull { it.id != profile.id }?.let { switchBusiness(it.id) }
        }
    }

    fun saveClient(client: ClientEntity) {
        viewModelScope.launch {
            repository.saveClient(client)
            _toastMessage.value = "Client saved"
        }
    }

    fun deleteClient(client: ClientEntity) {
        viewModelScope.launch { repository.deleteClient(client) }
    }

    fun saveCatalogItem(item: SavedItemEntity) {
        viewModelScope.launch {
            repository.saveCatalogItem(item)
            _toastMessage.value = "Item saved to catalog"
        }
    }

    fun deleteCatalogItem(item: SavedItemEntity) {
        viewModelScope.launch { repository.deleteCatalogItem(item) }
    }

    fun saveDocument(
        document: DocumentEntity,
        items: List<LineItemEntity>,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val boundDoc = document.copy(businessId = activeBusiness.value.id)
            val id = repository.saveDocument(boundDoc, items)
            _toastMessage.value = "${document.type.name.lowercase().replaceFirstChar { it.uppercase() }} saved"
            onSaved(id)
        }
    }

    fun recordPayment(docWithItems: DocumentWithItems, amount: Double) {
        viewModelScope.launch {
            repository.recordPayment(docWithItems, amount)
            _toastMessage.value = "Payment recorded"
        }
    }

    fun updateDocumentStatus(document: DocumentEntity, status: DocumentStatus) {
        viewModelScope.launch { repository.updateStatus(document, status) }
    }

    fun convertEstimateToInvoice(docWithItems: DocumentWithItems) {
        viewModelScope.launch {
            repository.convertEstimateToInvoice(docWithItems, activeBusiness.value.invoicePrefix)
            _toastMessage.value = "Converted to Invoice"
        }
    }

    fun deleteDocument(id: Long) {
        viewModelScope.launch { repository.deleteDocument(id) }
    }

    fun duplicateDocument(docWithItems: DocumentWithItems) {
        if (!canCreateMoreDocuments()) {
            _toastMessage.value = "Free limit reached. Upgrade to Pro to duplicate!"
            return
        }
        viewModelScope.launch {
            val biz = activeBusiness.value
            val prefix = if (docWithItems.document.type == DocumentType.INVOICE) biz.invoicePrefix else biz.estimatePrefix
            val copyDoc = docWithItems.document.copy(
                id = 0,
                businessId = biz.id,
                docNumber = "$prefix${(1000..9999).random()}",
                status = DocumentStatus.UNPAID,
                amountPaid = 0.0,
                issueDateMillis = System.currentTimeMillis(),
                dueDateMillis = System.currentTimeMillis() + 14L * 24 * 60 * 60 * 1000,
                createdAt = System.currentTimeMillis()
            )
            repository.saveDocument(copyDoc, docWithItems.items)
            _toastMessage.value = "Duplicated as #${copyDoc.docNumber}"
        }
    }

    fun sendPaymentReminder(context: Context, docWithItems: DocumentWithItems) {
        val doc = docWithItems.document
        val profile = activeBusiness.value
        val dueAmt = "${profile.currencySymbol}${String.format(Locale.US, "%.2f", doc.balanceDue)}"
        val payLine = when {
            profile.paymentLink.isNotBlank() -> "\nPay online: ${profile.paymentLink}"
            profile.upiId.isNotBlank() -> "\nUPI ID: ${profile.upiId}"
            else -> ""
        }
        val message = "Hi ${doc.clientName},\n\nFriendly reminder for Invoice #${doc.docNumber} (Balance Due: $dueAmt) from ${profile.businessName.ifBlank { "us" }}.$payLine\n\nThank you!"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Payment Reminder: Invoice #${doc.docNumber}")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(intent, "Send Payment Reminder"))
    }

    suspend fun generatePdfFile(context: Context, docWithItems: DocumentWithItems): File {
        return withContext(Dispatchers.IO) {
            PdfGenerator.generateDocumentPdf(
                context = context,
                docWithItems = docWithItems,
                profile = activeBusiness.value,
                isPro = isPro.value
            )
        }
    }

    fun shareDocumentPdf(context: Context, docWithItems: DocumentWithItems) {
        viewModelScope.launch {
            val file = generatePdfFile(context, docWithItems)
            sharePdfFile(context, file, docWithItems)
        }
    }

    fun sharePdfFile(context: Context, file: File, docWithItems: DocumentWithItems) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${docWithItems.document.type.name} #${docWithItems.document.docNumber}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share PDF"))
    }

    fun exportCsv(context: Context) {
        if (!isPro.value) {
            _toastMessage.value = "CSV Export is a CraftBill Pro feature"
            return
        }
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { PdfGenerator.exportCsv(context, documents.value) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export CSV"))
        }
    }

    fun exportBackup(context: Context) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                BackupManager.exportBackupJson(
                    context = context,
                    businesses = businesses.value,
                    clients = clients.value,
                    savedItems = savedItems.value,
                    documents = allDocuments.value
                )
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Save CraftBill Backup"))
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                BackupManager.importBackupJson(context, uri, repository)
            }
            _toastMessage.value = "Restored $count documents from backup"
        }
    }

    fun subscribe(activity: Activity, plan: SubscriptionPlan) {
        billingManager.launchSubscription(activity, plan)
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    class Factory(
        private val repository: CraftBillRepository,
        private val billingManager: BillingManager,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CraftBillViewModel(repository, billingManager, appContext) as T
        }
    }
}
