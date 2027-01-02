package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BusinessEntity
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassFAB
import com.example.ui.components.glass.GlassSurfaceTier
import com.example.ui.components.glass.GlassToolbar
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataTokens

@Composable
fun BusinessBooksScreen(
    businesses: List<BusinessEntity>,
    activeBusinessId: Long,
    onSelectBusiness: (BusinessEntity) -> Unit,
    onSaveBusiness: (BusinessEntity, Boolean) -> Unit,
    onDeleteBusiness: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalKhataStrings.current
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<BusinessEntity?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            GlassToolbar(
                title = strings.businessBooks,
                subtitle = "Separate ledgers, bills & stock per book",
                onBack = onBack,
                backTestTag = "business_books_back"
            )
        },
        floatingActionButton = {
            GlassFAB(
                onClick = { showEditor = true },
                icon = Icons.Filled.Add,
                contentDescription = strings.newBook,
                text = strings.newBook,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .testTag("add_business_book_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = KhataTokens.ScreenPadding)
                .testTag("business_books_screen"),
            verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
            contentPadding = PaddingValues(top = KhataTokens.SpacingSm, bottom = 120.dp)
        ) {
            items(businesses, key = { it.id }) { book ->
                val isActive = book.id == activeBusinessId
                GlassCard(
                    tier = if (isActive) GlassSurfaceTier.PROMINENT else GlassSurfaceTier.FROSTED,
                    onClick = { onSelectBusiness(book) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Outlined.CheckCircle else Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = book.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val meta = buildString {
                                if (isActive) append(strings.activeBook)
                                if (book.gstin.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(book.gstin)
                                }
                                if (book.phone.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(book.phone)
                                }
                                if (isEmpty()) append(strings.switchBook)
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!book.isDefault) {
                            IconButton(onClick = { pendingDelete = book }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove business book",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        var name by remember { mutableStateOf("") }
        var owner by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var gstin by remember { mutableStateOf("") }
        var upiId by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text("Create Business Book") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        label = { Text("Book / Shop Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = owner,
                        onValueChange = { owner = it },
                        label = { Text("Owner Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it.uppercase() },
                        label = { Text("GSTIN (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                GlassButton(onClick = {
                    if (name.isBlank()) {
                        error = "Book name is required."
                        return@GlassButton
                    }
                    onSaveBusiness(
                        BusinessEntity(
                            name = name.trim(),
                            ownerName = owner.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            gstin = gstin.trim().uppercase(),
                            upiId = upiId.trim()
                        ),
                        true
                    )
                    showEditor = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text(strings.cancel) }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove '${target.name}'?") },
            text = { Text("Only empty books can be removed. Existing ledger and other financial records will not be erased.") },
            confirmButton = {
                GlassButton(
                    onClick = {
                        onDeleteBusiness(target.id)
                        pendingDelete = null
                    },
                    variant = GlassButtonVariant.DANGER
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(strings.cancel) }
            }
        )
    }
}
