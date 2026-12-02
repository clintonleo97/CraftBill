package com.craftbill.invoice.ui.screens

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.craftbill.invoice.data.BusinessProfileEntity
import com.craftbill.invoice.data.PdfTemplate
import com.craftbill.invoice.ui.theme.IndigoContainer
import com.craftbill.invoice.ui.theme.IndigoDark
import com.craftbill.invoice.ui.theme.SlateMuted
import java.io.File
import java.io.FileOutputStream

private data class RegionPreset(
    val label: String,
    val currency: String,
    val taxLabel: String,
    val taxIdLabel: String,
    val defaultTax: String
)

private val regionPresets = listOf(
    RegionPreset("US ($)", "$", "Sales Tax", "EIN / Tax ID", "0.0"),
    RegionPreset("EU (€)", "€", "VAT", "VAT Number", "20.0"),
    RegionPreset("UK (£)", "£", "VAT", "VAT Reg No", "20.0"),
    RegionPreset("India (₹)", "₹", "GST", "GSTIN", "18.0"),
    RegionPreset("Canada (C$)", "C$", "HST / GST", "BN / Tax ID", "13.0"),
    RegionPreset("Australia (A$)", "A$", "GST", "ABN", "10.0"),
    RegionPreset("UAE (AED)", "AED ", "VAT", "TRN", "5.0")
)

private val brandColorOptions = listOf(
    "#0F172A" to "Slate",
    "#1E293B" to "Charcoal",
    "#1D4ED8" to "Cobalt",
    "#065F46" to "Forest",
    "#7C2D12" to "Espresso",
    "#881337" to "Burgundy"
)

@Composable
fun SettingsScreen(
    profile: BusinessProfileEntity,
    isPro: Boolean,
    onToggleTestPro: (Boolean) -> Unit,
    onSaveProfile: (BusinessProfileEntity) -> Unit,
    onExportCsv: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: (Uri) -> Unit,
    onOpenPaywall: () -> Unit
) {
    val context = LocalContext.current

    var businessName by remember(profile) { mutableStateOf(profile.businessName) }
    var ownerName by remember(profile) { mutableStateOf(profile.ownerName) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var taxIdLabel by remember(profile) { mutableStateOf(profile.taxIdLabel) }
    var taxIdValue by remember(profile) { mutableStateOf(profile.taxIdValue) }
    var taxLabel by remember(profile) { mutableStateOf(profile.taxLabel) }
    var paymentLink by remember(profile) { mutableStateOf(profile.paymentLink) }
    var upiId by remember(profile) { mutableStateOf(profile.upiId) }
    var showPaymentQr by remember(profile) { mutableStateOf(profile.showPaymentQr) }
    var logoPath by remember(profile) { mutableStateOf(profile.logoPath) }
    var signaturePath by remember(profile) { mutableStateOf(profile.signaturePath) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var legalTab by remember { mutableStateOf<Int?>(null) }
    var logoBmp by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(logoPath) {
        logoBmp = if (logoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(logoPath)
                    if (!file.exists()) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > 256 && bounds.outHeight / sample > 256) {
                        sample *= 2
                    }
                    BitmapFactory.decodeFile(
                        file.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )?.asImageBitmap()
                }.getOrNull()
            }
        } else null
    }
    var pdfTemplate by remember(profile) { mutableStateOf(profile.pdfTemplate) }
    var brandColorHex by remember(profile) { mutableStateOf(profile.brandColorHex) }
    var currencySymbol by remember(profile) { mutableStateOf(profile.currencySymbol) }
    var defaultTax by remember(profile) { mutableStateOf(profile.defaultTaxPercent.toString()) }
    var paymentNotes by remember(profile) { mutableStateOf(profile.paymentNotes) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val dest = File(context.filesDir, "business_logo_${profile.id}.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                logoPath = dest.absolutePath
                onSaveProfile(profile.copy(logoPath = dest.absolutePath))
            }
        }
    }

    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isPro) {
            Card(
                colors = CardDefaults.cardColors(containerColor = IndigoContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = IndigoDark)
                        Text("Upgrade to CraftBill Pro", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Unlock unlimited invoices, custom business watermark, multi-business & CSV export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IndigoDark
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onOpenPaywall) {
                        Text("View Pro Plans")
                    }
                }
            }
        }

        val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebugBuild) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Test Pro Mode (Debug Only)", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Preview Pro features: Business Name watermark, unlimited docs & CSV export",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
                Switch(checked = isPro, onCheckedChange = onToggleTestPro)
            }
        }

        // Bill Design & Branding Section
        Text("Invoice Design & Logo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = logoBmp
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Business Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Image, contentDescription = null, tint = SlateMuted)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Business Logo", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Appears at the top of every invoice PDF",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                    TextButton(onClick = { logoPicker.launch("image/*") }) {
                        Text(if (logoPath.isBlank()) "Upload" else "Change")
                    }
                    if (logoPath.isNotBlank()) {
                        TextButton(onClick = {
                            runCatching { File(logoPath).delete() }
                            logoPath = ""
                            logoBmp = null
                            onSaveProfile(profile.copy(logoPath = ""))
                        }) {
                            Text("Remove")
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Draw, contentDescription = null, tint = SlateMuted)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Digital Signature", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (signaturePath.isBlank()) "Draw your signature for PDFs" else "Signature saved",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                    TextButton(onClick = { showSignaturePad = true }) {
                        Text(if (signaturePath.isBlank()) "Draw" else "Redraw")
                    }
                    if (signaturePath.isNotBlank()) {
                        TextButton(onClick = {
                            runCatching { File(signaturePath).delete() }
                            signaturePath = ""
                            onSaveProfile(profile.copy(signaturePath = ""))
                        }) { Text("Clear") }
                    }
                }

                Text("PDF Template Style", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        PdfTemplate.MODERN_BANNER.name to "Modern Banner",
                        PdfTemplate.CLASSIC_EXECUTIVE.name to "Classic Executive",
                        PdfTemplate.MINIMAL_BOLD.name to "Minimal Bold"
                    ).forEach { (id, title) ->
                        FilterChip(
                            selected = pdfTemplate == id,
                            onClick = { pdfTemplate = id },
                            label = { Text(title) }
                        )
                    }
                }

                Text("Brand Accent Color", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    brandColorOptions.forEach { (hex, _) ->
                        val parsed = Color(android.graphics.Color.parseColor(hex))
                        val isSelected = brandColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(parsed)
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) Color.Black else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { brandColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        Text("Quick Region & Tax Presets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            regionPresets.forEach { preset ->
                FilterChip(
                    selected = currencySymbol == preset.currency && taxLabel == preset.taxLabel,
                    onClick = {
                        currencySymbol = preset.currency
                        taxLabel = preset.taxLabel
                        taxIdLabel = preset.taxIdLabel
                        defaultTax = preset.defaultTax
                        onSaveProfile(
                            profile.copy(
                                businessName = businessName.trim(),
                                ownerName = ownerName.trim(),
                                email = email.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                taxIdLabel = preset.taxIdLabel,
                                taxIdValue = taxIdValue.trim(),
                                taxLabel = preset.taxLabel,
                                paymentLink = paymentLink.trim(),
                                upiId = upiId.trim(),
                                showPaymentQr = showPaymentQr,
                                logoPath = logoPath,
                                signaturePath = signaturePath,
                                pdfTemplate = pdfTemplate,
                                brandColorHex = brandColorHex,
                                currencySymbol = preset.currency,
                                defaultTaxPercent = preset.defaultTax.toDoubleOrNull() ?: 0.0,
                                paymentNotes = paymentNotes.trim()
                            )
                        )
                    },
                    label = { Text(preset.label) }
                )
            }
        }

        Text("Business Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = businessName,
            onValueChange = { businessName = it },
            label = { Text("Business / Studio Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = ownerName,
            onValueChange = { ownerName = it },
            label = { Text("Your Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Business Address") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = taxIdLabel,
                onValueChange = { taxIdLabel = it },
                label = { Text("Tax ID Label (VAT/EIN/GSTIN)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = taxIdValue,
                onValueChange = { taxIdValue = it },
                label = { Text("Tax ID Number (optional)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = currencySymbol,
                onValueChange = { currencySymbol = it },
                label = { Text("Currency ($, €, £, ₹)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = taxLabel,
                onValueChange = { taxLabel = it },
                label = { Text("Tax Name (Tax/VAT/GST)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = defaultTax,
                onValueChange = { defaultTax = it },
                label = { Text("Rate %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(0.8f),
                singleLine = true
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Show Payment QR on PDF", fontWeight = FontWeight.SemiBold)
                Text(
                    "Generates a scannable QR from your Payment Link or UPI ID below",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
            Switch(checked = showPaymentQr, onCheckedChange = { showPaymentQr = it })
        }

        OutlinedTextField(
            value = paymentLink,
            onValueChange = { paymentLink = it },
            label = { Text("Payment Link (e.g. https://paypal.me/you or Stripe link)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = upiId,
            onValueChange = { upiId = it },
            label = { Text("UPI ID for India QR (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = paymentNotes,
            onValueChange = { paymentNotes = it },
            label = { Text("Default Payment Terms / Bank Details") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                onSaveProfile(
                    profile.copy(
                        businessName = businessName.trim(),
                        ownerName = ownerName.trim(),
                        email = email.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        taxIdLabel = taxIdLabel.ifBlank { "Tax ID" }.trim(),
                        taxIdValue = taxIdValue.trim(),
                        taxLabel = taxLabel.ifBlank { "Tax" }.trim(),
                        paymentLink = paymentLink.trim(),
                        upiId = upiId.trim(),
                        showPaymentQr = showPaymentQr,
                        logoPath = logoPath,
                        signaturePath = signaturePath,
                        pdfTemplate = pdfTemplate,
                        brandColorHex = brandColorHex,
                        currencySymbol = currencySymbol.ifBlank { "$" },
                        defaultTaxPercent = defaultTax.toDoubleOrNull() ?: 0.0,
                        paymentNotes = paymentNotes.trim()
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Save Business Profile & Design")
        }

        OutlinedButton(
            onClick = onExportCsv,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Download, contentDescription = null)
            Text("  Export All Invoices (CSV)")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onExportBackup,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Text(" Backup")
            }
            OutlinedButton(
                onClick = { backupPicker.launch("application/json") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Restore, contentDescription = null)
                Text(" Restore")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(onClick = { legalTab = 0 }) { Text("Privacy Policy") }
            TextButton(onClick = { legalTab = 1 }) { Text("Terms of Service") }
        }
    }

    legalTab?.let { tab ->
        LegalDialog(initialTab = tab, onDismiss = { legalTab = null })
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            onDismiss = { showSignaturePad = false },
            onSaveBitmap = { bmp ->
                runCatching {
                    val dest = File(context.filesDir, "signature_${profile.id}.png")
                    FileOutputStream(dest).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    signaturePath = dest.absolutePath
                    onSaveProfile(profile.copy(signaturePath = dest.absolutePath))
                }
                showSignaturePad = false
            }
        )
    }
}
