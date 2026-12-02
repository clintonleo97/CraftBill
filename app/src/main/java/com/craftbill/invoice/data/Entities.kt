package com.craftbill.invoice.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class DocumentType {
    INVOICE,
    ESTIMATE
}

enum class DocumentStatus {
    DRAFT,
    UNPAID,
    PARTIAL,
    PAID,
    OVERDUE
}

enum class PdfTemplate {
    MODERN_BANNER,
    CLASSIC_EXECUTIVE,
    MINIMAL_BOLD
}

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessName: String = "My Business",
    val ownerName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val taxIdLabel: String = "Tax ID",
    val taxIdValue: String = "",
    val taxLabel: String = "Tax",
    val upiId: String = "",
    val paymentLink: String = "",
    val showPaymentQr: Boolean = true,
    val logoPath: String = "",
    val signaturePath: String = "",
    val pdfTemplate: String = PdfTemplate.MODERN_BANNER.name,
    val brandColorHex: String = "#0F172A",
    val currencySymbol: String = "$",
    val defaultTaxPercent: Double = 0.0,
    val invoicePrefix: String = "INV-",
    val estimatePrefix: String = "EST-",
    val paymentNotes: String = "Thank you for your business! Please pay within 14 days."
)

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val taxId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_items")
data class SavedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unitPrice: Double = 0.0,
    val defaultQuantity: Double = 1.0
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long = 1L,
    val docNumber: String,
    val type: DocumentType = DocumentType.INVOICE,
    val status: DocumentStatus = DocumentStatus.UNPAID,
    val clientId: Long? = null,
    val clientName: String,
    val clientEmail: String = "",
    val clientPhone: String = "",
    val clientAddress: String = "",
    val issueDateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long = System.currentTimeMillis() + 14L * 24 * 60 * 60 * 1000,
    val taxPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val notes: String = "",
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val balanceDue: Double get() = (totalAmount - amountPaid).coerceAtLeast(0.0)
}

@Entity(
    tableName = "line_items",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("documentId")]
)
data class LineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long = 0,
    val description: String,
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class DocumentWithItems(
    @Embedded val document: DocumentEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "documentId"
    )
    val items: List<LineItemEntity>
)
