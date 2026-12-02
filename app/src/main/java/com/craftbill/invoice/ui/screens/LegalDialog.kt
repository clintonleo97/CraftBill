package com.craftbill.invoice.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun LegalDialog(
    initialTab: Int = 0, // 0 = Privacy Policy, 1 = Terms of Service
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (selectedTab == 0) "Privacy Policy" else "Terms of Service",
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Privacy Policy") }
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Terms of Service") }
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    Text("Effective Date: December 2026", style = MaterialTheme.typography.labelMedium)
                    Text("Developer: CJL Studios • Contact: clintonleo97@gmail.com", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)

                    SectionTitle("1. Local-First Data Storage")
                    Text(
                        "CraftBill is built with a 100% local-first architecture. All business profiles, client details, saved items, invoices, estimates, logos, and signatures you create are stored strictly on your own device using local storage. CJL Studios does not collect, transmit, sell, or store your personal or financial data on external servers.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    SectionTitle("2. Permissions & Media")
                    Text(
                        "When you choose to upload a business logo or restore a local backup file, CraftBill accesses only the specific file you select via Android's system file picker. Generated PDFs and backups are shared only when you explicitly tap Share or Export.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    SectionTitle("3. Third-Party Services (Google Play)")
                    Text(
                        "CraftBill uses Google Play Billing to process optional CraftBill Pro subscriptions. Payment processing, billing details, and subscription management are handled securely by Google Play in accordance with Google's Privacy Policy.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { openUrl("https://policies.google.com/privacy") }) {
                        Text("View Google Privacy Policy →")
                    }

                    SectionTitle("4. Data Control & Deletion")
                    Text(
                        "You have full control over your data. You can edit or delete any invoice, client, logo, or business profile inside the app, export a local backup, or uninstall CraftBill at any time to permanently remove all local app data.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    SectionTitle("5. Children's Privacy")
                    Text(
                        "CraftBill is a business invoicing utility and is not directed at children under 13. We do not knowingly collect any personal information from children.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    SectionTitle("6. Contact Us")
                    Text(
                        "If you have any questions about this Privacy Policy, contact CJL Studios at clintonleo97@gmail.com.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { openUrl("mailto:clintonleo97@gmail.com") }) {
                        Text("Email clintonleo97@gmail.com →")
                    }
                } else {
                    Text("Effective Date: December 2026", style = MaterialTheme.typography.labelMedium)
                    Text("Developer: CJL Studios • Contact: clintonleo97@gmail.com", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)

                    SectionTitle("1. Acceptance of Terms")
                    Text(
                        "By downloading or using CraftBill, you agree to these Terms of Service provided by CJL Studios. If you do not agree, please discontinue use of the app.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    SectionTitle("2. Invoice & Tax Accuracy")
                    Text(
                        "CraftBill provides tools to generate invoices, estimates, and PDFs. You are solely responsible for verifying tax rates (VAT, GST, Sales Tax, etc.), legal compliance, and invoice accuracy required in your country or jurisdiction.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    SectionTitle("3. Subscriptions & Auto-Renewal")
                    Text(
                        "CraftBill Pro is offered as an optional auto-renewing subscription (e.g., Monthly at $8.99/mo or Annual at $59.99/yr, localized in your local currency via Google Play) with a 3-day free trial where eligible. Payment is charged to your Google Play account upon confirmation or at the end of the free trial. Subscriptions automatically renew unless canceled at least 24 hours before the end of the current period. You can manage or cancel anytime in Google Play Store → Subscriptions.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { openUrl("https://play.google.com/intl/en_us/about/play-terms/") }) {
                        Text("View Google Play Terms of Service →")
                    }

                    SectionTitle("4. Data Backups & Liability")
                    Text(
                        "Because CraftBill stores data locally on your device, CJL Studios is not responsible for data loss caused by device damage, loss, or uninstallation. We recommend using the built-in Backup feature regularly. To the maximum extent permitted by law, CraftBill is provided \"as is\" without warranties of any kind.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    SectionTitle("5. Contact")
                    Text(
                        "For support, billing questions, or legal inquiries, contact CJL Studios at clintonleo97@gmail.com.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
}
