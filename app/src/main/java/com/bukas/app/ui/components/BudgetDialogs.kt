package com.bukas.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bukas.app.core.CategoryBudgetStatusDto
import com.bukas.app.core.Formatters
import com.bukas.app.ui.theme.BukasThemeDefaults

@Composable
fun ManageBudgetsDialog(
    budgets: List<CategoryBudgetStatusDto>,
    onDismiss: () -> Unit,
    onSaveBudget: (category: String, monthlyLimit: Long) -> Unit,
    onDeleteBudget: (category: String) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    var category by remember { mutableStateOf("Makan & Minum") }
    var limitText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = ext.cardBg,
        title = { Text("Atur anggaran bulanan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Makan & Minum", "Belanja", "Transport", "Tagihan", "Hiburan", "Lainnya").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                val existing = budgets.firstOrNull { it.category.equals(cat, ignoreCase = true) }
                                if (existing != null) limitText = existing.monthlyLimit.toString()
                            },
                            label = { Text(cat) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { c -> c.isDigit() } },
                    label = { Text("Batas $category (Rp/bln)") },
                    visualTransformation = RupiahVisualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = limitText.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onSaveBudget(category, amt)
                            limitText = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan batas", fontWeight = FontWeight.Bold)
                }

                if (budgets.isNotEmpty()) {
                    HorizontalDivider(color = ext.border)
                    budgets.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.category, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${Formatters.rupiah(b.monthlyLimit)} / bln",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                            }
                            IconButton(
                                onClick = { onDeleteBudget(b.category) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(AppIcons.Delete, contentDescription = "Hapus anggaran", tint = ext.mutedText, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Selesai") }
        }
    )
}
