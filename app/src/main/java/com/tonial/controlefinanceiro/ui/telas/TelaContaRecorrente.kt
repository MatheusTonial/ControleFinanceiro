package com.tonial.controlefinanceiro.ui.telas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tonial.controlefinanceiro.entity.Categorias
import com.tonial.controlefinanceiro.entity.TipoCategoria
import com.tonial.controlefinanceiro.model.ContaRecorrenteViewModel
import com.tonial.controlefinanceiro.ui.theme.ControleFinanceiroTheme
import java.math.BigDecimal
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.tonial.controlefinanceiro.ui.theme.primaryText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaContaRecorrente(
    modifier: Modifier = Modifier,
    viewModel: ContaRecorrenteViewModel,
    categorias: List<Categorias>,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    lancamentoId: Long? = null,
) {
    LaunchedEffect(lancamentoId) {
        if (lancamentoId != null) {
            viewModel.loadConta(lancamentoId)
        } else {
            viewModel.limpaConta()
        }
    }

    TelaContaRecorrenteContent(
        modifier = modifier,
        descricao = viewModel.descricao,
        onDescricaoChange = { viewModel.onDescricaoChange(it) },
        valor = viewModel.valor,
        onValorChange = { viewModel.onValorChange(it) },
        data = viewModel.data,
        onDataChange = { viewModel.onDataChange(it) },
        categoriaId = viewModel.categoriaId,
        onCategoriaIdChange = { viewModel.onCategoriaIdChange(it) },
        categorias = categorias,
        onSaveClick = onSaveClick,
        onBackClick = onBackClick,
        isEditMode = lancamentoId != null
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaContaRecorrenteContent(
    modifier: Modifier = Modifier,
    descricao: String,
    onDescricaoChange: (String) -> Unit,
    valor: Double,
    onValorChange: (Double) -> Unit,
    data: LocalDate,
    onDataChange: (LocalDate) -> Unit,
    categoriaId: Long?,
    onCategoriaIdChange: (Long) -> Unit,
    categorias: List<Categorias>,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    isEditMode: Boolean
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (!isEditMode) "Nova Conta Recorrente" else "Editar Conta Recorrente") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        val focusRequester = remember { FocusRequester() }
        var showDatePicker by remember { mutableStateOf(false) }
        var expanded by remember { mutableStateOf(false) }

        // Cores robustas para evitar qualquer elemento branco sobre o fundo creme
        val darkTextColor = MaterialTheme.colorScheme.onSurface
        val darkLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        
        val textFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = darkTextColor,
            unfocusedTextColor = darkTextColor,
            focusedLabelColor = MaterialTheme.colorScheme.primaryText,
            unfocusedLabelColor = darkLabelColor,
            focusedBorderColor = MaterialTheme.colorScheme.primaryText,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            unfocusedTrailingIconColor = darkLabelColor,
            focusedTrailingIconColor = MaterialTheme.colorScheme.primaryText,
            unfocusedLeadingIconColor = darkLabelColor,
            focusedLeadingIconColor = MaterialTheme.colorScheme.primaryText,
            unfocusedPrefixColor = darkLabelColor,
            unfocusedSuffixColor = darkLabelColor,
            unfocusedPlaceholderColor = darkTextColor.copy(alpha = 0.5f),
            focusedPlaceholderColor = darkTextColor.copy(alpha = 0.5f),
            unfocusedSupportingTextColor = darkLabelColor,
            focusedSupportingTextColor = darkLabelColor
        )

        var selectedCategoryText by remember(categoriaId, categorias) {
            mutableStateOf(categorias.find { it._id == categoriaId }?.descricao ?: "")
        }

        var valorDigits by remember(valor) {
            mutableStateOf(if (valor == 0.0) "" else (valor * 100).toLong().toString())
        }

        if (showDatePicker) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = data.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    Button(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                val selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                                onDataChange(selectedDate)
                            }
                            showDatePicker = false
                        }
                    ) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    Button(onClick = { showDatePicker = false }) { Text("Cancelar") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        Column(
            modifier = modifier
                .padding(paddingValues)
                .padding(8.dp)
        ) {
            OutlinedTextField(
                value = descricao,
                onValueChange = onDescricaoChange,
                label = { Text("Descrição") },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                colors = textFieldColors
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = valorDigits,
                    onValueChange = { newDigits ->
                        val filteredDigits = newDigits.filter { it.isDigit() }
                        if (filteredDigits.length <= 15) {
                            valorDigits = filteredDigits
                            val newValue = filteredDigits.toLongOrNull()?.div(100.0) ?: 0.0
                            onValorChange(newValue)
                        }
                    },
                    label = { Text("Valor") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = CurrencyVisualTransformationRecorrente(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
                    colors = textFieldColors
                )
                OutlinedTextField(
                    value = data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    onValueChange = { },
                    enabled = false,
                    label = { Text("Data") },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showDatePicker = true },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = darkTextColor,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = darkLabelColor,
                    )
                )
            }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                OutlinedTextField(
                    value = selectedCategoryText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Categoria") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    colors = textFieldColors
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    categorias.forEach { categoria ->
                        DropdownMenuItem(
                            text = { Text(categoria.descricao, color = darkTextColor) },
                            onClick = {
                                onCategoriaIdChange(categoria._id)
                                selectedCategoryText = categoria.descricao
                                expanded = false
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onSaveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Salvar")
            }
        }
    }
}

private class CurrencyVisualTransformationRecorrente : VisualTransformation {
    private val currencyFormat = DecimalFormat.getCurrencyInstance(Locale("pt", "BR"))

    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val value = digits.toBigDecimalOrNull()?.divide(BigDecimal(100)) ?: BigDecimal.ZERO
        val formattedText = currencyFormat.format(value)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return formattedText.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                return digits.length
            }
        }

        return TransformedText(AnnotatedString(formattedText), offsetMapping)
    }
}

@Preview(showBackground = true)
@Composable
fun TelaContaRecorrentePreview() {
    val mockCategorias = listOf(
        Categorias(1, "Mercado", TipoCategoria.Perda, 0),
        Categorias(2, "Alimentação", TipoCategoria.Perda, 1),
        Categorias(3, "Lazer", TipoCategoria.Perda, 5)
    )

    ControleFinanceiroTheme {
        TelaContaRecorrenteContent(
            descricao = "Compra de teste",
            onDescricaoChange = {},
            valor = 123.45,
            onValorChange = {},
            data = LocalDate.now(),
            onDataChange = {},
            categoriaId = 1,
            onCategoriaIdChange = {},
            categorias = mockCategorias,
            onSaveClick = {},
            onBackClick = {},
            isEditMode = false
        )
    }
}
