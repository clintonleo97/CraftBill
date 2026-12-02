package com.craftbill.invoice.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object BackupManager {

    fun exportBackupJson(
        context: Context,
        businesses: List<BusinessProfileEntity>,
        clients: List<ClientEntity>,
        savedItems: List<SavedItemEntity>,
        documents: List<DocumentWithItems>
    ): File {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val bArr = JSONArray()
        businesses.forEach { b ->
            bArr.put(JSONObject().apply {
                put("id", b.id)
                put("businessName", b.businessName)
                put("ownerName", b.ownerName)
                put("email", b.email)
                put("phone", b.phone)
                put("address", b.address)
                put("taxIdLabel", b.taxIdLabel)
                put("taxIdValue", b.taxIdValue)
                put("taxLabel", b.taxLabel)
                put("upiId", b.upiId)
                put("paymentLink", b.paymentLink)
                put("showPaymentQr", b.showPaymentQr)
                put("pdfTemplate", b.pdfTemplate)
                put("brandColorHex", b.brandColorHex)
                put("currencySymbol", b.currencySymbol)
                put("defaultTaxPercent", b.defaultTaxPercent)
                put("invoicePrefix", b.invoicePrefix)
                put("estimatePrefix", b.estimatePrefix)
                put("paymentNotes", b.paymentNotes)
            })
        }
        root.put("businesses", bArr)

        val cArr = JSONArray()
        clients.forEach { c ->
            cArr.put(JSONObject().apply {
                put("name", c.name)
                put("email", c.email)
                put("phone", c.phone)
                put("address", c.address)
                put("taxId", c.taxId)
            })
        }
        root.put("clients", cArr)

        val iArr = JSONArray()
        savedItems.forEach { item ->
            iArr.put(JSONObject().apply {
                put("name", item.name)
                put("unitPrice", item.unitPrice)
                put("defaultQuantity", item.defaultQuantity)
            })
        }
        root.put("savedItems", iArr)

        val dArr = JSONArray()
        documents.forEach { (d, items) ->
            val itemsJson = JSONArray()
            items.forEach { li ->
                itemsJson.put(JSONObject().apply {
                    put("description", li.description)
                    put("quantity", li.quantity)
                    put("unitPrice", li.unitPrice)
                })
            }
            dArr.put(JSONObject().apply {
                put("businessId", d.businessId)
                put("docNumber", d.docNumber)
                put("type", d.type.name)
                put("status", d.status.name)
                put("clientName", d.clientName)
                put("clientEmail", d.clientEmail)
                put("clientPhone", d.clientPhone)
                put("clientAddress", d.clientAddress)
                put("issueDateMillis", d.issueDateMillis)
                put("dueDateMillis", d.dueDateMillis)
                put("taxPercent", d.taxPercent)
                put("discountAmount", d.discountAmount)
                put("amountPaid", d.amountPaid)
                put("notes", d.notes)
                put("items", itemsJson)
            })
        }
        root.put("documents", dArr)

        val outDir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(outDir, "craftbill_backup_${System.currentTimeMillis()}.json")
        file.writeText(root.toString(2))
        return file
    }

    suspend fun importBackupJson(
        context: Context,
        uri: Uri,
        repository: CraftBillRepository
    ): Int {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: return 0
        val root = JSONObject(raw)
        var importedCount = 0

        val bArr = root.optJSONArray("businesses")
        if (bArr != null) {
            for (i in 0 until bArr.length()) {
                val o = bArr.getJSONObject(i)
                repository.saveBusiness(
                    BusinessProfileEntity(
                        id = o.optLong("id", 0L),
                        businessName = o.optString("businessName", "My Business"),
                        ownerName = o.optString("ownerName", ""),
                        email = o.optString("email", ""),
                        phone = o.optString("phone", ""),
                        address = o.optString("address", ""),
                        taxIdLabel = o.optString("taxIdLabel", "Tax ID"),
                        taxIdValue = o.optString("taxIdValue", ""),
                        taxLabel = o.optString("taxLabel", "Tax"),
                        upiId = o.optString("upiId", ""),
                        paymentLink = o.optString("paymentLink", ""),
                        showPaymentQr = o.optBoolean("showPaymentQr", true),
                        pdfTemplate = o.optString("pdfTemplate", PdfTemplate.MODERN_BANNER.name),
                        brandColorHex = o.optString("brandColorHex", "#4F46E5"),
                        currencySymbol = o.optString("currencySymbol", "$"),
                        defaultTaxPercent = o.optDouble("defaultTaxPercent", 0.0),
                        invoicePrefix = o.optString("invoicePrefix", "INV-"),
                        estimatePrefix = o.optString("estimatePrefix", "EST-"),
                        paymentNotes = o.optString("paymentNotes", "")
                    )
                )
            }
        }

        val cArr = root.optJSONArray("clients")
        if (cArr != null) {
            for (i in 0 until cArr.length()) {
                val o = cArr.getJSONObject(i)
                repository.saveClient(
                    ClientEntity(
                        name = o.optString("name", ""),
                        email = o.optString("email", ""),
                        phone = o.optString("phone", ""),
                        address = o.optString("address", ""),
                        taxId = o.optString("taxId", "")
                    )
                )
            }
        }

        val iArr = root.optJSONArray("savedItems")
        if (iArr != null) {
            for (i in 0 until iArr.length()) {
                val o = iArr.getJSONObject(i)
                repository.saveCatalogItem(
                    SavedItemEntity(
                        name = o.optString("name", ""),
                        unitPrice = o.optDouble("unitPrice", 0.0),
                        defaultQuantity = o.optDouble("defaultQuantity", 1.0)
                    )
                )
            }
        }

        val dArr = root.optJSONArray("documents")
        if (dArr != null) {
            for (i in 0 until dArr.length()) {
                val o = dArr.getJSONObject(i)
                val itemsArr = o.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<LineItemEntity>()
                for (j in 0 until itemsArr.length()) {
                    val li = itemsArr.getJSONObject(j)
                    items.add(
                        LineItemEntity(
                            description = li.optString("description", ""),
                            quantity = li.optDouble("quantity", 1.0),
                            unitPrice = li.optDouble("unitPrice", 0.0)
                        )
                    )
                }
                repository.saveDocument(
                    DocumentEntity(
                        businessId = o.optLong("businessId", 1L),
                        docNumber = o.optString("docNumber", "INV-1000"),
                        type = runCatching { DocumentType.valueOf(o.optString("type")) }.getOrDefault(DocumentType.INVOICE),
                        status = runCatching { DocumentStatus.valueOf(o.optString("status")) }.getOrDefault(DocumentStatus.UNPAID),
                        clientName = o.optString("clientName", ""),
                        clientEmail = o.optString("clientEmail", ""),
                        clientPhone = o.optString("clientPhone", ""),
                        clientAddress = o.optString("clientAddress", ""),
                        issueDateMillis = o.optLong("issueDateMillis", System.currentTimeMillis()),
                        dueDateMillis = o.optLong("dueDateMillis", System.currentTimeMillis()),
                        taxPercent = o.optDouble("taxPercent", 0.0),
                        discountAmount = o.optDouble("discountAmount", 0.0),
                        amountPaid = o.optDouble("amountPaid", 0.0),
                        notes = o.optString("notes", "")
                    ),
                    items
                )
                importedCount++
            }
        }
        return importedCount
    }
}
