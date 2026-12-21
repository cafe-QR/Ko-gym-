package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.data.GymProfile
import com.example.data.MembershipPlan
import com.example.data.WhatsAppHelper
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SlateTextSecondary
import com.example.viewmodel.GymUiState

@Composable
fun SettingsScreen(
    state: GymUiState,
    userEmail: String?,
    onSaveProfile: (GymProfile) -> Unit,
    onUpdateWebsite: (GymProfile) -> Unit,
    onShowPayloadPreview: (GymProfile) -> Unit,
    onAddPlan: () -> Unit,
    onEditPlan: (MembershipPlan) -> Unit,
    onDeletePlan: (MembershipPlan) -> Unit,
    onOpenImportCsv: () -> Unit,
    onExportMembersCsv: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val baseProfile = state.profile

    var gymName by remember { mutableStateOf(baseProfile.gymName) }
    var tagline by remember { mutableStateOf(baseProfile.tagline) }
    var phone by remember { mutableStateOf(baseProfile.phone) }
    var address by remember { mutableStateOf(baseProfile.address) }
    var city by remember { mutableStateOf(baseProfile.city) }
    var currency by remember { mutableStateOf(baseProfile.currencySymbol.ifBlank { "$" }) }
    var instagram by remember { mutableStateOf(baseProfile.instagramHandle) }
    var websiteUrl by remember { mutableStateOf(baseProfile.websiteUrl) }
    var webhookUrl by remember { mutableStateOf(baseProfile.webhookUrl) }
    var webhookSecret by remember { mutableStateOf(baseProfile.webhookSecret) }
    var showSecret by remember { mutableStateOf(false) }

    LaunchedEffect(
        baseProfile.gymName,
        baseProfile.tagline,
        baseProfile.phone,
        baseProfile.address,
        baseProfile.city,
        baseProfile.currencySymbol,
        baseProfile.instagramHandle,
        baseProfile.websiteUrl,
        baseProfile.webhookUrl,
        baseProfile.webhookSecret
    ) {
        gymName = baseProfile.gymName
        tagline = baseProfile.tagline
        phone = baseProfile.phone
        address = baseProfile.address
        city = baseProfile.city
        currency = baseProfile.currencySymbol.ifBlank { "$" }
        instagram = baseProfile.instagramHandle
        websiteUrl = baseProfile.websiteUrl
        webhookUrl = baseProfile.webhookUrl
        webhookSecret = baseProfile.webhookSecret
    }

    fun draftProfile() = baseProfile.copy(
        gymName = gymName.trim().ifEmpty { "KO-GYM~" },
        tagline = tagline.trim(),
        phone = phone.trim(),
        address = address.trim(),
        city = city.trim(),
        currencySymbol = currency.trim().ifEmpty { "$" },
        instagramHandle = instagram.trim(),
        websiteUrl = websiteUrl.trim(),
        webhookUrl = webhookUrl.trim(),
        webhookSecret = webhookSecret.trim()
    )

    val currencies = listOf("$", "₹", "£", "€", "AED")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings & Customization",
                    style = MaterialTheme.typography.headlineMedium.copy(color = NavyDeep)
                )
                Text(
                    text = "Brand your gym, manage plans & sync to your website",
                    style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                )
            }
        }

        // 1. Gym Identity & Instagram Card
        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(OrangeSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FitnessCenter, null, tint = OrangeAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("Gym Profile & Instagram", style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                    }

                    OutlinedTextField(
                        value = gymName,
                        onValueChange = { gymName = it },
                        label = { Text("Gym Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_gym_name_input")
                    )
                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { tagline = it },
                        label = { Text("Tagline / Motto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Desk Phone") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Street Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = instagram,
                            onValueChange = { instagram = it },
                            label = { Text("Instagram (@handle or URL)") },
                            leadingIcon = { Icon(Icons.Rounded.CameraAlt, null, tint = OrangeAccent) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_instagram_input")
                        )
                        if (instagram.isNotBlank()) {
                            IconButton(
                                onClick = { WhatsAppHelper.openExternalUrl(context, instagram, isInstagram = true) }
                            ) {
                                Icon(Icons.Rounded.OpenInNew, "Open Instagram", tint = NavyDeep)
                            }
                        }
                    }

                    Text("Currency", style = MaterialTheme.typography.labelLarge.copy(color = NavyDeep))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currencies.forEach { sym ->
                            FilterChip(
                                selected = currency == sym,
                                onClick = { currency = sym },
                                label = { Text(sym) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OrangeSoft,
                                    selectedLabelColor = OrangeAccent
                                )
                            )
                        }
                    }

                    Button(
                        onClick = { onSaveProfile(draftProfile()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Gym Settings")
                    }
                }
            }
        }

        // 2. Connect Website & Update to Website Card
        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, OrangeAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NavyDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Language, null, tint = OrangeAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Connect Website", style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                            Text(
                                "Custom URL + JSON webhook sync",
                                style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = websiteUrl,
                            onValueChange = { websiteUrl = it },
                            label = { Text("Website URL") },
                            placeholder = { Text("https://yourgym.com") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_website_url_input")
                        )
                        if (websiteUrl.isNotBlank()) {
                            IconButton(
                                onClick = { WhatsAppHelper.openExternalUrl(context, websiteUrl) }
                            ) {
                                Icon(Icons.Rounded.OpenInNew, "Open website", tint = NavyDeep)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = webhookUrl,
                        onValueChange = { webhookUrl = it },
                        label = { Text("JSON Webhook Endpoint (HTTPS)") },
                        placeholder = { Text("https://yourgym.com/api/kogym-sync") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_webhook_url_input")
                    )

                    OutlinedTextField(
                        value = webhookSecret,
                        onValueChange = { webhookSecret = it },
                        label = { Text("Secret / Bearer Token (optional)") },
                        singleLine = true,
                        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            TextButton(onClick = { showSecret = !showSecret }) {
                                Text(if (showSecret) "Hide" else "Show", color = SlateTextSecondary)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.profile.lastSyncStatus.isNotBlank() || state.profile.lastWebsiteSyncAt != null) {
                        Surface(
                            color = EmeraldSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = state.profile.lastSyncStatus.ifBlank { "Ready to sync" },
                                    style = MaterialTheme.typography.labelLarge.copy(color = EmeraldActive)
                                )
                                state.profile.lastWebsiteSyncAt?.let { ts ->
                                    Text(
                                        text = "Last synced: ${Formatters.dateTime(ts)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NavyDeep)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onUpdateWebsite(draftProfile()) },
                        enabled = !state.isSyncingWebsite,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("update_to_website_button")
                    ) {
                        if (state.isSyncingWebsite) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Syncing…")
                        } else {
                            Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Update to Website", style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                        }
                    }

                    OutlinedButton(
                        onClick = { onShowPayloadPreview(draftProfile()) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Code, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Preview JSON Payload", color = NavyDeep)
                    }
                }
            }
        }

        // 3. Membership Plans Manager
        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Membership Plans", style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                        Button(
                            onClick = onAddPlan,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    if (state.plans.isEmpty()) {
                        Text("No plans configured yet.", color = SlateTextSecondary)
                    } else {
                        state.plans.forEachIndexed { idx, plan ->
                            if (idx > 0) HorizontalDivider(color = SlateBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.titleMedium.copy(color = NavyDeep)
                                        )
                                        if (!plan.active) {
                                            Surface(color = SlateSurfaceVariant, shape = RoundedCornerShape(50.dp)) {
                                                Text(
                                                    "Hidden",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = SlateTextSecondary),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${Formatters.money(plan.price, state.currency)} · ${plan.durationDays} days" +
                                            if (plan.description.isNotBlank()) " · ${plan.description}" else "",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                                    )
                                }
                                IconButton(onClick = { onEditPlan(plan) }) {
                                    Icon(Icons.Rounded.Edit, "Edit plan", tint = NavyDeep, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeletePlan(plan) }) {
                                    Icon(Icons.Rounded.Delete, "Delete plan", tint = RoseAlert, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Data Import / Export & Account
        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data & Account", style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenImportCsv,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, null, tint = OrangeAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import CSV", color = NavyDeep)
                        }
                        OutlinedButton(
                            onClick = onExportMembersCsv,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV", color = NavyDeep)
                        }
                    }
                    HorizontalDivider(color = SlateBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Signed in with Google", style = MaterialTheme.typography.titleSmall.copy(color = NavyDeep))
                            Text(
                                text = userEmail ?: "Owner Account",
                                style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                            )
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(Icons.Rounded.Logout, null, tint = RoseAlert, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sign Out", color = RoseAlert, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
