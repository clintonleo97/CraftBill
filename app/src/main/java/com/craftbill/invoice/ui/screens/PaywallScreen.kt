package com.craftbill.invoice.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.craftbill.invoice.billing.BillingManager
import com.craftbill.invoice.billing.SubscriptionPlan
import com.craftbill.invoice.ui.theme.IndigoContainer
import com.craftbill.invoice.ui.theme.IndigoPrimary
import com.craftbill.invoice.ui.theme.SlateDark
import com.craftbill.invoice.ui.theme.SlateMuted

@Composable
fun PaywallScreen(
    plans: List<SubscriptionPlan>,
    onSelectPlan: (SubscriptionPlan) -> Unit,
    onRestorePurchases: () -> Unit,
    onClose: () -> Unit
) {
    var selectedProductId by remember(plans) {
        mutableStateOf(
            plans.firstOrNull { it.productId == BillingManager.PRODUCT_PRO_ANNUAL }?.productId
                ?: plans.firstOrNull()?.productId
                ?: BillingManager.PRODUCT_PRO_ANNUAL
        )
    }

    val features = listOf(
        "Custom Business Name watermark across your PDFs",
        "Unlimited Invoices, Estimates & Businesses",
        "Remove 'CraftBill Free' footer branding",
        "Payment QR Code / Link embedded on every Invoice",
        "1-Click Estimate to Invoice conversion",
        "Export CSV tax & revenue reports anytime"
    )
    var legalTab by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.WorkspacePremium,
                contentDescription = null,
                tint = IndigoPrimary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "CraftBill Pro",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = SlateDark
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Send professional invoices & get paid faster",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
        }

        Spacer(Modifier.height(24.dp))

        features.forEach { feat ->
            Row(
                modifier = Modifier.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(feat, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(24.dp))

        if (plans.isEmpty()) {
            // Preview cards when Play Console products are not yet configured locally
            PlanOptionCard(
                title = "Annual Pro (Best Value — Save 44%)",
                price = "$59.99 / year (localized in your currency)",
                selected = selectedProductId == BillingManager.PRODUCT_PRO_ANNUAL,
                onClick = { selectedProductId = BillingManager.PRODUCT_PRO_ANNUAL }
            )
            Spacer(Modifier.height(10.dp))
            PlanOptionCard(
                title = "Monthly Pro",
                price = "$8.99 / month (localized in your currency)",
                selected = selectedProductId == BillingManager.PRODUCT_PRO_MONTHLY,
                onClick = { selectedProductId = BillingManager.PRODUCT_PRO_MONTHLY }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Configure '${BillingManager.PRODUCT_PRO_ANNUAL}' and '${BillingManager.PRODUCT_PRO_MONTHLY}' in Google Play Console to activate live checkout.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
        } else {
            plans.forEach { plan ->
                PlanOptionCard(
                    title = plan.title,
                    price = plan.formattedPrice,
                    selected = selectedProductId == plan.productId,
                    onClick = { selectedProductId = plan.productId }
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        Spacer(Modifier.height(20.dp))

        val selectedPlan = plans.firstOrNull { it.productId == selectedProductId }
        Button(
            onClick = {
                if (selectedPlan != null) {
                    onSelectPlan(selectedPlan)
                }
            },
            enabled = selectedPlan != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                if (selectedPlan != null) "Start 3-Day Free Trial" else "3-Day Free Trial (Connect Play Console)",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onRestorePurchases,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Restore Purchases")
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "3-day free trial converts to a recurring subscription unless canceled at least 24 hours before the trial or current period ends. Manage or cancel anytime in Google Play Store → Subscriptions. All invoice data stays 100% private on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted
        )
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
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (selected) IndigoContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) IndigoPrimary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(price, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
            }
            if (selected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IndigoPrimary)
            }
        }
    }
}
