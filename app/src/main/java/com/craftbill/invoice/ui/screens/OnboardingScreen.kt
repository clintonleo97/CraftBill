package com.craftbill.invoice.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.craftbill.invoice.data.BusinessProfileEntity
import com.craftbill.invoice.ui.theme.IndigoPrimary
import com.craftbill.invoice.ui.theme.SlateMuted
import java.io.File
import java.io.FileOutputStream

private data class OnboardingRegion(
    val label: String,
    val currency: String,
    val taxLabel: String,
    val taxIdLabel: String,
    val taxRate: String
)

private val onboardingRegions = listOf(
    OnboardingRegion("United States ($)", "$", "Sales Tax", "EIN / Tax ID", "0.0"),
    OnboardingRegion("Europe (€)", "€", "VAT", "VAT Number", "20.0"),
    OnboardingRegion("United Kingdom (£)", "£", "VAT", "VAT Reg No", "20.0"),
    OnboardingRegion("India (₹)", "₹", "GST", "GSTIN", "18.0"),
    OnboardingRegion("UAE (AED)", "AED ", "VAT", "TRN", "5.0"),
    OnboardingRegion("Canada (C$)", "C$", "HST / GST", "BN / Tax ID", "13.0"),
    OnboardingRegion("Australia (A$)", "A$", "GST", "ABN", "10.0"),
    OnboardingRegion("Singapore (S$)", "S$", "GST", "UEN / GST", "9.0")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: (BusinessProfileEntity) -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(1) }

    var currencySymbol by remember { mutableStateOf("$") }
    var taxLabel by remember { mutableStateOf("Sales Tax") }
    var taxIdLabel by remember { mutableStateOf("Tax ID") }
    var defaultTax by remember { mutableStateOf("0.0") }

    var businessName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var taxIdValue by remember { mutableStateOf("") }
    var logoPath by remember { mutableStateOf("") }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val dest = File(context.filesDir, "business_logo_1.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                logoPath = dest.absolutePath
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Step $step of 2",
                style = MaterialTheme.typography.labelLarge,
                color = IndigoPrimary,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onSkip) { Text("Skip for now") }
        }

        LinearProgressIndicator(
            progress = { if (step == 1) 0.5f else 1.0f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )

        if (step == 1) {
            Spacer(Modifier.height(6.dp))
            Icon(Icons.Default.Public, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(40.dp))
            Text(
                "Choose your Currency & Tax",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Select your country preset or customize your currency and tax rate below. You can add more businesses anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                onboardingRegions.forEach { region ->
                    FilterChip(
                        selected = currencySymbol == region.currency && taxLabel == region.taxLabel,
                        onClick = {
                            currencySymbol = region.currency
                            taxLabel = region.taxLabel
                            taxIdLabel = region.taxIdLabel
                            defaultTax = region.taxRate
                        },
                        label = { Text(region.label) }
                    )
                }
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
                    label = { Text("Tax Name (VAT/GST/Tax)") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = defaultTax,
                    onValueChange = { defaultTax = it },
                    label = { Text("Default Tax %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = taxIdLabel,
                    onValueChange = { taxIdLabel = it },
                    label = { Text("Tax ID Label") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { step = 2 },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Continue to Business Details")
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Icon(Icons.Default.Business, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(40.dp))
            Text(
                "Your Business Profile",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "This appears at the top of your invoices & estimates.",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .clickable { logoPicker.launch("image/*") }
                    .padding(12.dp)
            ) {
                val logoBmp = remember(logoPath) {
                    if (logoPath.isNotBlank() && File(logoPath).exists()) {
                        BitmapFactory.decodeFile(logoPath)?.asImageBitmap()
                    } else null
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoBmp != null) {
                        Image(bitmap = logoBmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Default.Image, contentDescription = null, tint = SlateMuted)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (logoPath.isBlank()) "Add Business Logo (optional)" else "Logo selected", fontWeight = FontWeight.SemiBold)
                    Text("Tap to pick from gallery", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            }

            OutlinedTextField(
                value = businessName,
                onValueChange = { businessName = it },
                label = { Text("Business / Freelance Name *") },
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
                label = { Text("Address") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = taxIdValue,
                onValueChange = { taxIdValue = it },
                label = { Text("$taxIdLabel Number (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { step = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Back")
                }
                Button(
                    onClick = {
                        onComplete(
                            BusinessProfileEntity(
                                businessName = businessName.ifBlank { "My Business" }.trim(),
                                ownerName = ownerName.trim(),
                                email = email.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                taxIdLabel = taxIdLabel.ifBlank { "Tax ID" }.trim(),
                                taxIdValue = taxIdValue.trim(),
                                taxLabel = taxLabel.ifBlank { "Tax" }.trim(),
                                logoPath = logoPath,
                                currencySymbol = currencySymbol.ifBlank { "$" },
                                defaultTaxPercent = defaultTax.toDoubleOrNull() ?: 0.0
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.6f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Get Started")
                }
            }
        }
    }
}
