package com.craftbill.invoice.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CraftBillRepository(private val dao: CraftBillDao) {

    val businesses: Flow<List<BusinessProfileEntity>> = dao.observeBusinesses().map { list ->
        list.ifEmpty { listOf(BusinessProfileEntity(id = 1)) }
    }

    val clients: Flow<List<ClientEntity>> = dao.observeClients()

    val savedItems: Flow<List<SavedItemEntity>> = dao.observeSavedItems()

    val documents: Flow<List<DocumentWithItems>> = dao.observeAllDocuments()

    suspend fun saveBusiness(profile: BusinessProfileEntity): Long =
        dao.upsertBusiness(profile)

    suspend fun deleteBusiness(profile: BusinessProfileEntity) {
        if (dao.getBusinessesOnce().size > 1) {
            dao.deleteBusiness(profile)
        }
    }

    suspend fun saveClient(client: ClientEntity): Long = dao.upsertClient(client)

    suspend fun deleteClient(client: ClientEntity) = dao.deleteClient(client)

    suspend fun saveCatalogItem(item: SavedItemEntity): Long = dao.upsertSavedItem(item)

    suspend fun deleteCatalogItem(item: SavedItemEntity) = dao.deleteSavedItem(item)

    suspend fun saveDocument(document: DocumentEntity, items: List<LineItemEntity>): Long {
        val subtotal = items.sumOf { it.quantity * it.unitPrice }
        val taxable = (subtotal - document.discountAmount).coerceAtLeast(0.0)
        val taxAmount = taxable * (document.taxPercent / 100.0)
        val total = taxable + taxAmount
        val resolvedStatus = when {
            document.type == DocumentType.ESTIMATE -> document.status
            document.amountPaid >= total && total > 0.0 -> DocumentStatus.PAID
            document.amountPaid > 0.0 -> DocumentStatus.PARTIAL
            document.status == DocumentStatus.PAID -> DocumentStatus.PAID
            else -> document.status
        }
        val resolvedPaid = if (resolvedStatus == DocumentStatus.PAID) total else document.amountPaid
        val computed = document.copy(
            subtotal = subtotal,
            taxAmount = taxAmount,
            totalAmount = total,
            amountPaid = resolvedPaid,
            status = resolvedStatus
        )
        return dao.saveDocumentWithItems(computed, items)
    }

    suspend fun recordPayment(docWithItems: DocumentWithItems, addedAmount: Double) {
        val doc = docWithItems.document
        val newPaid = (doc.amountPaid + addedAmount).coerceAtLeast(0.0)
        val newStatus = when {
            newPaid >= doc.totalAmount -> DocumentStatus.PAID
            newPaid > 0.0 -> DocumentStatus.PARTIAL
            else -> DocumentStatus.UNPAID
        }
        dao.updateDocument(doc.copy(amountPaid = newPaid.coerceAtMost(doc.totalAmount), status = newStatus))
    }

    suspend fun convertEstimateToInvoice(docWithItems: DocumentWithItems, invoicePrefix: String): Long {
        val nextNum = "${invoicePrefix}${(1000..9999).random()}"
        val invoice = docWithItems.document.copy(
            id = 0,
            docNumber = nextNum,
            type = DocumentType.INVOICE,
            status = DocumentStatus.UNPAID,
            amountPaid = 0.0,
            issueDateMillis = System.currentTimeMillis(),
            dueDateMillis = System.currentTimeMillis() + 14L * 24 * 60 * 60 * 1000,
            createdAt = System.currentTimeMillis()
        )
        return dao.saveDocumentWithItems(invoice, docWithItems.items)
    }

    suspend fun updateStatus(doc: DocumentEntity, status: DocumentStatus) {
        val paid = if (status == DocumentStatus.PAID) doc.totalAmount else doc.amountPaid
        dao.updateDocument(doc.copy(status = status, amountPaid = paid))
    }

    suspend fun deleteDocument(id: Long) {
        dao.deleteDocumentById(id)
    }
}
