package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.PartyType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.KhataBalancePill
import com.example.ui.components.KhataPullToRefreshBox
import com.example.ui.components.KhataSearchField
import com.example.ui.components.LocalBottomBarScrollConnection
import com.example.ui.components.PartyAvatar
import com.example.ui.components.SummaryMetricStrip
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassTabBar
import com.example.ui.components.glass.GlassTabItem
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import com.example.ui.theme.springScaleEntrance
import com.example.ui.theme.springScrollReveal
import com.example.ui.theme.staggeredReveal
import com.example.util.AttachmentStorage
import com.example.util.ContactPickerUtils
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import com.example.util.ValidationUtils
import kotlin.math.abs

private enum class PartySortOrder(val label: String) {
    RECENT("Recent"),
    HIGHEST_DUE("Highest Balance"),
    NAME_ASC("Name A–Z")
}

@Composable
fun CustomersScreen(
    activeParties: List<PartyWithSummary>,
    archivedParties: List<PartyWithSummary>,
    onOpenParty: (Long) -> Unit,
    onSaveParty: (PartyEntity, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    fixedPartyType: PartyType? = null,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {}
) {
    val strings = LocalKhataStrings.current
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    val haptic = LocalHapticFeedback.current
    val bottomBarScrollConnection = LocalBottomBarScrollConnection.current

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var internalSelectedType by rememberSaveable(fixedPartyType) { mutableStateOf(fixedPartyType ?: PartyType.CUSTOMER) }
    val selectedType = fixedPartyType ?: internalSelectedType
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortOrder by rememberSaveable { mutableStateOf(PartySortOrder.RECENT) }
    var showAddPartyDialog by remember { mutableStateOf(false) }
    var prefillPartyFromContact by remember { mutableStateOf<PartyEntity?>(null) }
    var contactError by remember { mutableStateOf<String?>(null) }

    val quickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            val picked = ContactPickerUtils.extractContactFromUri(context, uri)
            if (picked != null) {
                prefillPartyFromContact = PartyEntity(
                    name = picked.name,
                    phone = picked.phone,
                    type = selectedType.name
                )
                showAddPartyDialog = true
            } else {
                contactError = "Could not read the selected contact. You can add the account manually."
            }
        }
    }

    val sourceList = if (showArchived) archivedParties else activeParties
    val filteredList = remember(sourceList, selectedType, searchQuery, sortOrder) {
        val q = searchQuery.trim().lowercase()
        sourceList
            .filter { it.party.type == selectedType.name }
            .filter {
                q.isEmpty() ||
                    it.party.name.lowercase().contains(q) ||
                    it.party.phone.lowercase().contains(q) ||
                    it.party.category.lowercase().contains(q)
            }
            .let { list ->
                when (sortOrder) {
                    PartySortOrder.RECENT -> list.sortedByDescending { it.lastTransactionTimestamp ?: it.party.updatedAt }
                    PartySortOrder.HIGHEST_DUE -> list.sortedByDescending { abs(it.netBalancePaise) }
                    PartySortOrder.NAME_ASC -> list.sortedBy { it.party.name.lowercase() }
                }
            }
    }

    val totalReceivable = remember(filteredList) { filteredList.filter { it.netBalancePaise > 0 }.sumOf { it.netBalancePaise } }
    val totalPayable = remember(filteredList) { filteredList.filter { it.netBalancePaise < 0 }.sumOf { abs(it.netBalancePaise) } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(if (selectedType == PartyType.SUPPLIER) "suppliers_screen" else "customers_screen")
            .padding(horizontal = KhataTokens.ScreenHorizontalPadding)
    ) {
        Spacer(Modifier.height(KhataTokens.SpacingMd))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredReveal(0),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedType == PartyType.CUSTOMER) strings.customers else strings.suppliers,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "${filteredList.size} ${if (searchQuery.isNotBlank()) "matching" else if (showArchived) "archived" else "active"} account${if (filteredList.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        contactError = null
                        runCatching {
                            quickContactLauncher.launch(ContactPickerUtils.buildPickPhoneContactIntent())
                        }.onFailure {
                            contactError = "No contacts app is available. You can add the account manually."
                        }
                    },
                    icon = Icons.Outlined.Contacts,
                    contentDescription = "Add from Phone Contacts",
                    checked = true,
                    modifier = Modifier.testTag("pick_contact_quick_button")
                )
                GlassButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        contactError = null
                        prefillPartyFromContact = null
                        showAddPartyDialog = true
                    },
                    variant = GlassButtonVariant.PRIMARY,
                    leadingIcon = Icons.Default.PersonAdd,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("add_party_button")
                ) {
                    Text(
                        text = if (selectedType == PartyType.CUSTOMER) "Add Customer" else "Add Supplier",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        contactError?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = KhataTokens.SpacingSm)
            )
        }

        if (fixedPartyType == null) {
            Spacer(Modifier.height(KhataTokens.SpacingMd))
            GlassTabBar(
                tabs = listOf(
                    GlassTabItem(
                        label = "${strings.customers} (${sourceList.count { it.party.type == PartyType.CUSTOMER.name }})",
                        testTag = "tab_customers"
                    ),
                    GlassTabItem(
                        label = "${strings.suppliers} (${sourceList.count { it.party.type == PartyType.SUPPLIER.name }})",
                        testTag = "tab_suppliers"
                    )
                ),
                selectedIndex = if (selectedType == PartyType.CUSTOMER) 0 else 1,
                onSelect = { idx ->
                    internalSelectedType = if (idx == 0) PartyType.CUSTOMER else PartyType.SUPPLIER
                }
            )
        }

        Spacer(Modifier.height(KhataTokens.SpacingMd))

        // Summary Bar
        SummaryMetricStrip(
            leftLabel = strings.youWillGet,
            leftPaise = totalReceivable,
            leftColor = khataColors.receivable,
            rightLabel = strings.youWillGive,
            rightPaise = totalPayable,
            rightColor = khataColors.payable,
            animateOnFirstLoad = true,
            modifier = Modifier.staggeredReveal(1)
        )

        Spacer(Modifier.height(KhataTokens.ItemSpacing))

        // Search bar with clear button
        KhataSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = strings.searchHint,
            modifier = Modifier
                .staggeredReveal(2)
                .testTag("party_search_input")
        )

        Spacer(Modifier.height(KhataTokens.SpacingSm))

        // Sort & Archive Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredReveal(3)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PartySortOrder.entries.forEach { order ->
                FilterChip(
                    selected = sortOrder == order,
                    onClick = { sortOrder = order },
                    label = { Text(order.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
            FilterChip(
                selected = showArchived,
                onClick = { showArchived = !showArchived },
                leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("Archived", style = MaterialTheme.typography.labelSmall) }
            )
        }

        Spacer(Modifier.height(KhataTokens.SpacingXs + KhataTokens.SpacingXxs))

        KhataPullToRefreshBox(
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f)
        ) {
            AnimatedContent(
                targetState = filteredList.isEmpty(),
                transitionSpec = { KhataMotion.contentTransform(animPrefs) },
                label = "partyListEmptyState"
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyStateView(
                        icon = if (selectedType == PartyType.SUPPLIER) Icons.Outlined.Storefront else Icons.Outlined.PeopleOutline,
                        title = when {
                            searchQuery.isNotBlank() -> "No matching accounts"
                            showArchived -> "No archived accounts"
                            else -> "No ${selectedType.name.lowercase()}s found"
                        },
                        subtitle = when {
                            searchQuery.isNotBlank() -> "Try another name, mobile number, or category."
                            showArchived -> "Archived accounts appear here and can be restored anytime."
                            else -> strings.noPartiesYet
                        },
                        actionLabel = when {
                            searchQuery.isNotBlank() -> "Clear Search"
                            showArchived -> "Show Active Accounts"
                            else -> "Add ${if (selectedType == PartyType.CUSTOMER) "Customer" else "Supplier"}"
                        },
                        onAction = {
                            when {
                                searchQuery.isNotBlank() -> {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                }
                                showArchived -> showArchived = false
                                else -> showAddPartyDialog = true
                            }
                        },
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(bottomBarScrollConnection),
                        contentPadding = PaddingValues(top = KhataTokens.SpacingXs, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
                    ) {
                        itemsIndexed(
                            items = filteredList,
                            key = { _, item -> item.party.id },
                            contentType = { _, _ -> "party_row" }
                        ) { index, item ->
                            val bal = item.netBalancePaise
                            val balColor = when {
                                bal > 0L -> khataColors.receivable
                                bal < 0L -> khataColors.payable
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val balContainer = when {
                                bal > 0L -> khataColors.receivableContainer
                                bal < 0L -> khataColors.payableContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val balLabel = when {
                                bal > 0L -> strings.youWillGet
                                bal < 0L -> strings.youWillGive
                                else -> strings.settled
                            }
                            val formattedDate = remember(item.lastTransactionTimestamp, item.party.category) {
                                item.lastTransactionTimestamp?.let { DateUtils.formatShortDate(it) }
                                    ?: item.party.category
                            }
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = KhataMotion.listFadeInSpec(animPrefs),
                                        fadeOutSpec = KhataMotion.listFadeOutSpec(animPrefs),
                                        placementSpec = KhataMotion.listPlacementSpec(animPrefs)
                                    )
                                    .testTag("party_row_${item.party.id}"),
                                cornerRadius = KhataTokens.CardRadius,
                                contentPadding = KhataTokens.CompactCardPadding,
                                onClick = { onOpenParty(item.party.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PartyAvatar(
                                        name = item.party.name,
                                        imagePath = item.party.profileImagePath,
                                        isSupplier = item.party.type == PartyType.SUPPLIER.name
                                    )
                                    Spacer(Modifier.width(KhataTokens.SpacingMd))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.party.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(KhataTokens.SpacingXxs))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (item.party.phone.isNotBlank()) {
                                                Icon(
                                                    Icons.Outlined.Phone,
                                                    contentDescription = "Phone number",
                                                    modifier = Modifier.size(12.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = item.party.phone,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.width(KhataTokens.SpacingXs + KhataTokens.SpacingXxs))
                                            }
                                            Text(
                                                text = formattedDate,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        val creditLimit = item.party.creditLimitPaise
                                        if (creditLimit > 0L && bal > 0L) {
                                            val isOver = bal > creditLimit
                                            val isNear = bal >= (creditLimit * 8L) / 10L
                                            if (isOver || isNear) {
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = if (isOver) {
                                                        "Over limit (${MoneyUtils.formatRupees(creditLimit)})"
                                                    } else {
                                                        "Near limit (${MoneyUtils.formatRupees(creditLimit)})"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isOver) khataColors.payable else khataColors.warning,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(KhataTokens.SpacingSm))
                                    KhataBalancePill(
                                        amountPaise = abs(bal),
                                        label = balLabel,
                                        accentColor = balColor,
                                        containerColor = balContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPartyDialog) {
        PartyEditorDialog(
            initialParty = prefillPartyFromContact,
            defaultType = selectedType,
            onDismiss = {
                showAddPartyDialog = false
                prefillPartyFromContact = null
            },
            onSave = { party, onResult ->
                onSaveParty(
                    party,
                    {
                        onResult(null)
                        showAddPartyDialog = false
                        prefillPartyFromContact = null
                        showArchived = false
                        searchQuery = ""
                        focusManager.clearFocus()
                    },
                    { err -> onResult(err) }
                )
            }
        )
    }
}

@Composable
fun PartyEditorDialog(
    initialParty: PartyEntity?,
    defaultType: PartyType = PartyType.CUSTOMER,
    onDismiss: () -> Unit,
    onSave: (PartyEntity, onResult: (errorMessage: String?) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var name by remember { mutableStateOf(initialParty?.name ?: "") }
    var phone by remember { mutableStateOf(initialParty?.phone ?: "") }
    var partyType by remember {
        mutableStateOf(
            initialParty?.type?.let { runCatching { PartyType.valueOf(it) }.getOrNull() } ?: defaultType
        )
    }
    var address by remember { mutableStateOf(initialParty?.address ?: "") }
    var category by remember { mutableStateOf(initialParty?.category ?: "Regular") }
    var openingStr by remember {
        mutableStateOf(
            initialParty?.openingBalancePaise?.takeIf { it != 0L }
                ?.let { MoneyUtils.paiseToPlainRupees(abs(it)) } ?: ""
        )
    }
    var openingIsReceivable by remember {
        mutableStateOf((initialParty?.openingBalancePaise ?: 0L) >= 0L)
    }
    var creditLimitStr by remember {
        mutableStateOf(
            initialParty?.creditLimitPaise?.takeIf { it > 0L }
                ?.let { MoneyUtils.paiseToPlainRupees(it) } ?: ""
        )
    }
    var profileImagePath by remember { mutableStateOf(initialParty?.profileImagePath) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            AttachmentStorage.copyUriToInternalStorage(context, uri, "party")?.let {
                profileImagePath = it
            }
        }
    }

    val contactPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            val picked = ContactPickerUtils.extractContactFromUri(context, uri)
            if (picked != null) {
                name = picked.name
                if (picked.phone.isNotBlank()) phone = picked.phone
                errorMsg = null
            } else {
                errorMsg = "Could not read selected contact details."
            }
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialParty == null || initialParty.id == 0L) "Add ${if (partyType == PartyType.CUSTOMER) "Customer" else "Supplier"}"
                else "Edit Account"
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
            ) {
                GlassTabBar(
                    tabs = listOf(
                        GlassTabItem("Customer"),
                        GlassTabItem("Supplier")
                    ),
                    selectedIndex = if (partyType == PartyType.CUSTOMER) 0 else 1,
                    onSelect = { idx ->
                        partyType = if (idx == 0) PartyType.CUSTOMER else PartyType.SUPPLIER
                    }
                )

                GlassButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        runCatching {
                            contactPicker.launch(ContactPickerUtils.buildPickPhoneContactIntent())
                        }.onFailure {
                            errorMsg = "No contacts app available on this device."
                        }
                    },
                    variant = GlassButtonVariant.TINTED,
                    leadingIcon = Icons.Outlined.Contacts,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_from_contacts_button")
                ) {
                    Text("Pick from Phone Contacts")
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Full Name *") },
                    isError = errorMsg != null && name.isBlank(),
                    singleLine = true,
                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("Mobile Number (Optional)") },
                    isError = errorMsg != null && ValidationUtils.validateOptionalPhone(phone) != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_phone_input")
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address / Shop Location") },
                    singleLine = true,
                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g. Retail, Wholesale)") },
                    singleLine = true,
                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = openingStr,
                    onValueChange = { openingStr = it; errorMsg = null },
                    label = { Text("Opening Balance (₹)") },
                    isError = errorMsg != null && openingStr.isNotBlank() && MoneyUtils.parseRupeesToPaise(openingStr) == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_opening_input")
                )

                if (openingStr.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)) {
                        FilterChip(
                            selected = openingIsReceivable,
                            onClick = { openingIsReceivable = true },
                            label = { Text("You'll Get (+)") }
                        )
                        FilterChip(
                            selected = !openingIsReceivable,
                            onClick = { openingIsReceivable = false },
                            label = { Text("You'll Give (-)") }
                        )
                    }
                }

                OutlinedTextField(
                    value = creditLimitStr,
                    onValueChange = { creditLimitStr = it; errorMsg = null },
                    label = { Text("Credit Limit ₹ (Optional, 0 = none)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_credit_limit_input")
                )

                GlassButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    variant = GlassButtonVariant.OUTLINE,
                    leadingIcon = Icons.Outlined.Image,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (profileImagePath != null) "Change Profile Photo" else "Add Profile Photo (Optional)")
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            GlassButton(
                enabled = !isSaving,
                variant = GlassButtonVariant.PRIMARY,
                leadingIcon = Icons.Default.Add,
                onClick = {
                    if (isSaving) return@GlassButton
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        errorMsg = "Please enter a name."
                        return@GlassButton
                    }
                    ValidationUtils.validateOptionalPhone(phone)?.let { phoneErr ->
                        errorMsg = phoneErr
                        return@GlassButton
                    }
                    val absOpening = if (openingStr.isBlank()) 0L else {
                        MoneyUtils.parseRupeesToPaise(openingStr)
                            ?: run {
                                errorMsg = "Enter a valid opening balance amount."
                                return@GlassButton
                            }
                    }
                    val limitPaise = if (creditLimitStr.isBlank()) 0L else {
                        MoneyUtils.parseRupeesToPaise(creditLimitStr)?.takeIf { it >= 0L }
                            ?: run {
                                errorMsg = "Enter a valid non-negative credit limit."
                                return@GlassButton
                            }
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isSaving = true
                    errorMsg = null
                    val signedOpening = if (openingIsReceivable) abs(absOpening) else -abs(absOpening)
                    val entity = (initialParty ?: PartyEntity(name = trimmedName)).copy(
                        name = trimmedName,
                        phone = phone.trim(),
                        type = partyType.name,
                        address = address.trim(),
                        category = category.trim().ifBlank { "General" },
                        openingBalancePaise = signedOpening,
                        creditLimitPaise = limitPaise,
                        profileImagePath = profileImagePath
                    )
                    onSave(entity) { err ->
                        isSaving = false
                        if (err != null) {
                            errorMsg = err
                        }
                    }
                },
                modifier = Modifier.testTag("save_party_confirm_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
