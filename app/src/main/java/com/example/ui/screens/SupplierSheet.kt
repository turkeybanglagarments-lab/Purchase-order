package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.SupplierEntity
import com.example.ui.components.ConfigureFullBrightnessDialogWindow
import com.example.ui.components.Futuristic3dBackground
import com.example.ui.components.Futuristic3dCard
import com.example.ui.components.NeonGlassOrbButton
import com.example.ui.components.NeonGlossyIconTile
import com.example.ui.components.NeonGlossyPillButton
import com.example.ui.components.NeonSettingsCapsuleField
import com.example.ui.theme.LocalFuturisticPalette

@Composable
fun SupplierSheet(
    suppliers: List<SupplierEntity>,
    onDismiss: () -> Unit,
    onSaveSupplier: (SupplierEntity) -> Unit,
    onDeleteSupplier: (Long) -> Unit
) {
    val palette = LocalFuturisticPalette.current

    var searchQuery by remember { mutableStateOf("") }
    var editingSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var showForm by remember { mutableStateOf(suppliers.isEmpty()) }
    var pendingDelete by remember { mutableStateOf<SupplierEntity?>(null) }

    var name by remember(editingSupplier, showForm) { mutableStateOf(editingSupplier?.name ?: "") }
    var contactPerson by remember(editingSupplier, showForm) { mutableStateOf(editingSupplier?.contactPerson ?: "") }
    var phone by remember(editingSupplier, showForm) { mutableStateOf(editingSupplier?.phone ?: "") }
    var email by remember(editingSupplier, showForm) { mutableStateOf(editingSupplier?.email ?: "") }
    var address by remember(editingSupplier, showForm) { mutableStateOf(editingSupplier?.address ?: "") }
    var category by remember(editingSupplier, showForm) { mutableStateOf(editingSupplier?.category ?: "") }

    val filteredSuppliers = remember(suppliers, searchQuery) {
        if (searchQuery.isBlank()) suppliers
        else suppliers.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.phone.contains(searchQuery, ignoreCase = true) ||
                it.contactPerson.contains(searchQuery, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullBrightnessDialogWindow(isDarkMode = palette.isDark)
        BackHandler { onDismiss() }

        Futuristic3dBackground(showBottomPedestal = true) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            NeonGlossyIconTile(
                                icon = Icons.Rounded.Storefront,
                                contentDescription = null,
                                accentColor = palette.glowSecondary,
                                size = 46.dp,
                                iconSize = 25.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "SUPPLIER DIRECTORY",
                                    style = TextStyle(
                                        brush = Brush.horizontalGradient(
                                            if (palette.isDark) {
                                                listOf(Color.White, palette.glowPrimary, palette.glowMagenta)
                                            } else {
                                                listOf(Color(0xFF0A1D4E), Color(0xFF7C3AED))
                                            }
                                        ),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        letterSpacing = 0.6.sp
                                    )
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.success,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Permanent records • Add or edit anytime",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.success,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!showForm) {
                                NeonGlossyPillButton(
                                    text = "Add New",
                                    icon = Icons.Rounded.Add,
                                    startColor = palette.glowSecondary,
                                    endColor = palette.glowMagenta,
                                    cornerRadius = 18.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    onClick = {
                                        editingSupplier = null
                                        showForm = true
                                    },
                                    modifier = Modifier
                                        .widthIn(min = 110.dp, max = 135.dp)
                                        .testTag("open_add_supplier_form_button")
                                )
                            }
                            NeonGlassOrbButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close Supplier Module",
                                accentColor = palette.glowPrimary,
                                orbSize = 38.dp,
                                iconSize = 20.dp,
                                onClick = onDismiss
                            )
                        }
                    }

                    // Collapsible Add/Edit Supplier Form
                    AnimatedVisibility(visible = showForm) {
                        Futuristic3dCard(
                            modifier = Modifier.fillMaxWidth(),
                            glowAccent = palette.glowSecondary,
                            secondaryAccent = palette.glowMagenta,
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (editingSupplier == null) "Add Permanent Supplier" else "Edit Supplier",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.glowPrimary
                                )
                                if (suppliers.isNotEmpty()) {
                                    TextButton(onClick = {
                                        editingSupplier = null
                                        showForm = false
                                    }) {
                                        Text("Cancel", color = palette.glowMagenta, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeonSettingsCapsuleField(
                                    label = "Supplier / Company Name *",
                                    value = name,
                                    onValueChange = { name = it },
                                    icon = Icons.Rounded.Storefront,
                                    iconTint = palette.glowPrimary,
                                    compact = true,
                                    inputModifier = Modifier.testTag("supplier_name_input")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonSettingsCapsuleField(
                                        label = "Contact Person",
                                        value = contactPerson,
                                        onValueChange = { contactPerson = it },
                                        icon = Icons.Rounded.Person,
                                        iconTint = palette.glowSecondary,
                                        compact = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NeonSettingsCapsuleField(
                                        label = "Phone",
                                        value = phone,
                                        onValueChange = { phone = it },
                                        icon = Icons.Rounded.Phone,
                                        iconTint = palette.glowPrimary,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        compact = true,
                                        inputModifier = Modifier.testTag("supplier_phone_input"),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonSettingsCapsuleField(
                                        label = "Email",
                                        value = email,
                                        onValueChange = { email = it },
                                        icon = Icons.Rounded.Email,
                                        iconTint = palette.glowPrimary,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        compact = true,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    NeonSettingsCapsuleField(
                                        label = "Category",
                                        value = category,
                                        onValueChange = { category = it },
                                        icon = Icons.Rounded.Category,
                                        iconTint = palette.glowMagenta,
                                        placeholder = "Beverage",
                                        compact = true,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }

                                NeonSettingsCapsuleField(
                                    label = "Address",
                                    value = address,
                                    onValueChange = { address = it },
                                    icon = Icons.Rounded.LocationOn,
                                    iconTint = palette.glowSecondary,
                                    compact = true
                                )

                                NeonGlossyPillButton(
                                    text = if (editingSupplier == null) "Save Supplier Permanently" else "Update Supplier",
                                    icon = Icons.Rounded.Save,
                                    startColor = palette.glowSecondary,
                                    endColor = palette.glowMagenta,
                                    enabled = name.isNotBlank(),
                                    onClick = {
                                        if (name.isNotBlank()) {
                                            onSaveSupplier(
                                                SupplierEntity(
                                                    id = editingSupplier?.id ?: 0L,
                                                    name = name.trim(),
                                                    contactPerson = contactPerson.trim(),
                                                    phone = phone.trim(),
                                                    email = email.trim(),
                                                    address = address.trim(),
                                                    category = category.trim(),
                                                    paymentTerm = editingSupplier?.paymentTerm.orEmpty(),
                                                    createdAt = editingSupplier?.createdAt ?: System.currentTimeMillis()
                                                )
                                            )
                                            editingSupplier = null
                                            showForm = false
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("save_supplier_button")
                                )
                            }
                        }
                    }

                    if (suppliers.isNotEmpty()) {
                        NeonSettingsCapsuleField(
                            label = "Search Suppliers",
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            icon = Icons.Rounded.Search,
                            iconTint = palette.glowPrimary,
                            placeholder = "Search by name, phone, or contact...",
                            compact = true
                        )
                    }

                    if (filteredSuppliers.isEmpty() && !showForm) {
                        Futuristic3dCard(
                            modifier = Modifier.fillMaxWidth(),
                            glowAccent = palette.glowSecondary
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                NeonGlossyIconTile(
                                    icon = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    accentColor = palette.glowSecondary,
                                    size = 52.dp,
                                    iconSize = 28.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No suppliers saved yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap 'Add New' to store permanent supplier details.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.subtleText
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredSuppliers, key = { it.id }) { supplier ->
                                Futuristic3dCard(
                                    glowAccent = palette.glowPrimary,
                                    secondaryAccent = palette.glowSecondary
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = supplier.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val sub = listOfNotNull(
                                                supplier.contactPerson.takeIf { it.isNotBlank() },
                                                supplier.phone.takeIf { it.isNotBlank() },
                                                supplier.category.takeIf { it.isNotBlank() }
                                            ).joinToString(" • ")
                                            if (sub.isNotBlank()) {
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.glowPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            if (supplier.address.isNotBlank()) {
                                                Text(
                                                    text = supplier.address,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.subtleText
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    editingSupplier = supplier
                                                    showForm = true
                                                },
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit Supplier",
                                                    tint = palette.glowPrimary
                                                )
                                            }
                                            IconButton(
                                                onClick = { pendingDelete = supplier },
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete Supplier",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { supplier ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = palette.glassSurface,
            title = { Text("Delete Supplier?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove '${supplier.name}' from your permanent supplier directory?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSupplier(supplier.id)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
