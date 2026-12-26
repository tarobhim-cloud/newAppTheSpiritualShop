package com.thespiritualshop.panditji.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thespiritualshop.panditji.ui.theme.*
import com.thespiritualshop.panditji.viewmodel.PartnerUiState

@Composable
fun PartnerWalletBankScreen(
    uiState: PartnerUiState,
    onSaveBankAndUpi: (
        holderName: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String,
        upiLink: String
    ) -> Unit
) {
    val profile = uiState.profile ?: return
    val isHindi = uiState.isHindi

    var holderName by remember(profile.bankAccountHolderName) { mutableStateOf(profile.bankAccountHolderName) }
    var bankName by remember(profile.bankName) { mutableStateOf(profile.bankName) }
    var accountNumber by remember(profile.bankAccountNumber) { mutableStateOf(profile.bankAccountNumber) }
    var ifscCode by remember(profile.bankIfscCode) { mutableStateOf(profile.bankIfscCode) }
    var upiId by remember(profile.upiId) { mutableStateOf(profile.upiId) }
    var upiLink by remember(profile.upiLink) { mutableStateOf(profile.upiLink) }
    var localError by remember { mutableStateOf<String?>(null) }

    val earningBookings = remember(uiState.bookings) {
        uiState.bookings.filter { it.isEarningCounted }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Wallet Balance Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = PanditGoldSoft, modifier = Modifier.size(24.dp))
                    Text(
                        text = if (isHindi) "पंडित जी वॉलेट बैलेंस" else "Pandit Ji Wallet Balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = PanditPureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "₹${uiState.totalConfirmedEarnings}",
                    style = MaterialTheme.typography.displaySmall,
                    color = PanditGoldSoft,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = PanditPureWhite.copy(alpha = 0.2f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    WalletStat(
                        label = if (isHindi) "पूर्ण पूजा (पेआउट योग्य)" else "Completed",
                        value = "₹${uiState.completedPayoutEarnings}"
                    )
                    WalletStat(
                        label = if (isHindi) "पेंडिंग अनुरोध" else "Pending Value",
                        value = "₹${uiState.pendingApprovalEarnings}"
                    )
                    WalletStat(
                        label = if (isHindi) "कुल पूजा" else "Total Pujas",
                        value = "${earningBookings.size}"
                    )
                }
            }
        }

        // Banking Details + UPI ID / Number / Link Form
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "बैंक व UPI भुगतान विवरण" else "Banking & UPI Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (profile.bankVerified) PanditEmeraldSoft else PanditGoldSoft
                    ) {
                        Text(
                            text = if (profile.bankVerified) {
                                if (isHindi) "सत्यापित" else "Verified"
                            } else {
                                if (isHindi) "समीक्षा बाकी" else "Review Pending"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (profile.bankVerified) PanditEmerald else PanditBurntOrangeDark,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PanditEmeraldSoft,
                    border = BorderStroke(1.dp, PanditEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = PanditEmerald, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isHindi) {
                                "बैंक खाता और UPI लिंक पूरी तरह एन्क्रिप्टेड व निजी संग्रह में सुरक्षित रहता है — ग्राहकों को नहीं दिखता।"
                            } else {
                                "Stored strictly in private payout settings — never exposed on your public Pandit profile."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PanditInkDark
                        )
                    }
                }

                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it; localError = null },
                    label = { Text(if (isHindi) "खाताधारक का नाम" else "Account Holder Name") },
                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_bank_holder_input")
                )
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it; localError = null },
                    label = { Text(if (isHindi) "बैंक का नाम (उदा. SBI, HDFC)" else "Bank Name (e.g. SBI, HDFC)") },
                    leadingIcon = { Icon(Icons.Outlined.AccountBalance, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_bank_name_input")
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.filter(Char::isDigit).take(24); localError = null },
                    label = { Text(if (isHindi) "बैंक खाता संख्या (Account No.)" else "Bank Account Number") },
                    leadingIcon = { Icon(Icons.Outlined.Numbers, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_bank_account_input")
                )
                OutlinedTextField(
                    value = ifscCode,
                    onValueChange = { ifscCode = it.uppercase().take(11); localError = null },
                    label = { Text(if (isHindi) "IFSC कोड (11 अक्षर)" else "IFSC Code (11 chars)") },
                    leadingIcon = { Icon(Icons.Outlined.QrCode2, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_bank_ifsc_input")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = if (isHindi) "UPI नंबर / UPI ID या UPI लिंक" else "UPI Number / UPI ID or UPI Link",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )

                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it.trim(); localError = null },
                    label = { Text(if (isHindi) "UPI ID / मोबाइल UPI नंबर" else "UPI ID / Mobile UPI Number") },
                    placeholder = { Text("9876543210@ybl or name@okaxis") },
                    leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_upi_id_input")
                )
                OutlinedTextField(
                    value = upiLink,
                    onValueChange = { upiLink = it.trim(); localError = null },
                    label = { Text(if (isHindi) "UPI भुगतान लिंक (वैकल्पिक)" else "UPI Payment Link (Optional)") },
                    placeholder = { Text("upi://pay?pa=name@upi&pn=PanditJi") },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_upi_link_input")
                )

                if (localError != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PanditDangerSoft,
                        border = BorderStroke(1.dp, PanditDangerRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = localError.orEmpty(),
                            color = PanditDangerRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val hasPartialBank = holderName.isNotBlank() || accountNumber.isNotBlank() || ifscCode.isNotBlank()
                        when {
                            !hasPartialBank && upiId.isBlank() && upiLink.isBlank() ->
                                localError = if (isHindi) "कृपया बैंक विवरण या UPI ID/लिंक में से कम से कम एक भरें।"
                                else "Please fill either Bank Account details or a UPI ID / Link."
                            hasPartialBank && (holderName.isBlank() || accountNumber.length < 6 || ifscCode.length < 11) ->
                                localError = if (isHindi) "बैंक विवरण पूरा भरें (नाम, सही खाता संख्या व 11 अक्षर IFSC)।"
                                else "Please complete Holder Name, valid Account Number, and 11-char IFSC."
                            else -> onSaveBankAndUpi(
                                holderName, bankName, accountNumber, ifscCode, upiId, upiLink
                            )
                        }
                    },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("wallet_save_bank_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isHindi) "बैंक व UPI विवरण सेव करें" else "Save Bank & UPI Details", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Earnings Breakdown Ledger
        Text(
            text = if (isHindi) "दक्षिणा अर्निंग इतिहास (${earningBookings.size})" else "Dakshina Earnings Ledger (${earningBookings.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
        if (earningBookings.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isHindi) "कन्फर्म या पूर्ण पूजाओं की दक्षिणा यहाँ दिखाई देगी।" else "Confirmed & completed Puja earnings will appear here automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            earningBookings.forEach { booking ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(booking.pujaType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${booking.customerName} • ${booking.preferredDate} • #${booking.bookingId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+₹${booking.dakshinaAmount}",
                                style = MaterialTheme.typography.titleMedium,
                                color = PanditEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = booking.status.label(isHindi),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (booking.isCompleted) PanditInfoBlue else PanditEmerald
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletStat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium, color = PanditPureWhite, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = PanditPureWhite.copy(alpha = 0.8f))
    }
}
