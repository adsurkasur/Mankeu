package com.mankeu.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mankeu.R
import com.mankeu.data.ProductRecord
import com.mankeu.domain.MoneyEvent
import com.mankeu.domain.ProductCost
import com.mankeu.domain.ProductCosting
import com.mankeu.domain.ProductSpec
import com.mankeu.domain.ItemKind
import com.mankeu.domain.ProductStock
import com.mankeu.domain.StockItem
import com.mankeu.domain.StockMovementType
import com.mankeu.domain.TransactionCalculation
import com.mankeu.presentation.LocalMankeuSemanticColors
import com.mankeu.presentation.components.DateField
import com.mankeu.presentation.components.EmptyCard
import com.mankeu.presentation.components.DeleteEventSheet
import com.mankeu.presentation.components.MankeuSheet
import com.mankeu.presentation.components.form.MoneyInput
import com.mankeu.presentation.components.form.QuantityStepper
import com.mankeu.presentation.components.form.ResultBar
import com.mankeu.presentation.components.sanitizeDecimal
import com.mankeu.presentation.guide.HelpArticle
import com.mankeu.presentation.toRupiah
import java.math.BigDecimal
import java.time.LocalDate

/**
 * The Produk tab (spec #5 #9): each product with HPP and profit per sale unit and its stock, the
 * short Produksi and Hitung stok sheets, then the materials as "Bahan & barang".
 */
@Composable
fun ProductsScreen(
    products: List<ProductRecord>,
    materials: List<StockItem>,
    hasBusiness: Boolean,
    unitName: String?,
    onManageScope: () -> Unit,
    onOpenProduct: (String?) -> Unit,
    onOpenHistory: (String) -> Unit,
    onProduce: (String, BigDecimal, LocalDate) -> Unit,
    onCountStock: (String, BigDecimal, LocalDate) -> Unit,
    onCreateStockItem: (String, String, Long, BigDecimal, BigDecimal, Boolean) -> Unit,
    onRecordStockMovement: (String, StockMovementType, BigDecimal, String) -> Unit,
    onBuyMaterial: (String, BigDecimal) -> Unit = { _, _ -> },
    expanded: Boolean = false,
    multiUnit: Boolean = false,
    onBuyTrade: (String, BigDecimal, Long, LocalDate, () -> Unit) -> Unit = { _, _, _, _, _ -> },
) {
    var produceId by rememberSaveable { mutableStateOf<String?>(null) }
    var purchaseId by rememberSaveable { mutableStateOf<String?>(null) }
    var countId by rememberSaveable { mutableStateOf<String?>(null) }
    var addingMaterial by rememberSaveable { mutableStateOf(false) }
    var materialId by rememberSaveable { mutableStateOf<String?>(null) }
    val prices = materials.associate { it.id to it.basePriceRupiah }

    products.firstOrNull { it.product.id == purchaseId }?.let { record -> TradePurchaseSheet(record, onDismiss = { purchaseId = null }) { quantity, amount, date -> onBuyTrade(record.product.id, quantity, amount, date) { purchaseId = null } } }
    products.firstOrNull { it.product.id == produceId }?.let { ProductionSheet(it, materials, onDismiss = { produceId = null }) { batches, date -> onProduce(it.product.id, batches, date); produceId = null } }
    products.firstOrNull { it.product.id == countId }?.let { CountStockSheet(it, onDismiss = { countId = null }) { counted, date -> onCountStock(it.product.id, counted, date); countId = null } }
    MaterialSheets(
        items = materials,
        unitName = unitName,
        adding = addingMaterial,
        movementItemId = materialId,
        onCloseAdd = { addingMaterial = false },
        onCloseMovement = { materialId = null },
        onCreateStockItem = onCreateStockItem,
        onRecordStockMovement = onRecordStockMovement,
        onBuyMaterial = onBuyMaterial,
        multiUnit = multiUnit,
    )

    LazyColumn(
        contentPadding = PaddingValues(horizontal = if (expanded) 24.dp else 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!hasBusiness) {
            item(key = "empty_business") {
                EmptyCard(
                    stringResource(R.string.setup_business_title),
                    stringResource(R.string.setup_business_body),
                    stringResource(R.string.scope_add_business),
                    onManageScope,
                    learn = HelpArticle.START_SCOPE,
                )
            }
            return@LazyColumn
        }
        if (products.isEmpty()) {
            item(key = "empty_products") {
                EmptyCard(
                    stringResource(R.string.products_empty_title),
                    stringResource(R.string.products_empty_body),
                    stringResource(R.string.products_add),
                    { onOpenProduct(null) },
                )
            }
        } else {
            item(key = "add_product_button") {
                Button(onClick = { onOpenProduct(null) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.products_add))
                }
            }
        }
        items(products, key = { it.product.id }) { record ->
            val cost = remember(record.spec, prices) { ProductCosting.cost(record.spec, prices) }
            ProductCard(
                record = record,
                cost = cost,
                onOpen = { onOpenProduct(record.product.id) },
                onProduce = { produceId = record.product.id },
                onBuy = { purchaseId = record.product.id },
                onCount = { countId = record.product.id },
                onHistory = { onOpenHistory(record.product.id) },
            )
        }
        materialItems(materials, onAddItem = { addingMaterial = true }, onOpenItem = { materialId = it })
    }
}

/** "HPP Rp6.000/bungkus · untung Rp2.000" per unit, or why there is no HPP yet; shared with the plan rows. */
@Composable
internal fun hppLines(cost: ProductCost, spec: ProductSpec? = null): List<String> = when {
    cost.complete && spec?.kind == ItemKind.SERVICE && cost.hppPerBaseUnitRupiah == 0L -> spec.saleUnits.map { stringResource(R.string.product_service_line, it.priceRupiah.toRupiah(), it.name) }
    !cost.complete && !cost.hasRecipe -> listOf(stringResource(if (spec?.kind == ItemKind.TRADED) R.string.product_no_purchase else R.string.product_no_recipe))
    !cost.complete -> listOf(stringResource(R.string.product_hpp_incomplete, cost.unpricedLines.joinToString(", ")))
    else -> cost.perSaleUnit.map { stringResource(R.string.product_hpp_line, it.hppRupiah.toRupiah(), it.unit.name, it.profitRupiah.toRupiah()) }
}

@Composable
private fun ProductCard(record: ProductRecord, cost: ProductCost, onOpen: () -> Unit, onProduce: () -> Unit, onBuy: () -> Unit, onCount: () -> Unit, onHistory: () -> Unit) {
    val semantic = LocalMankeuSemanticColors.current
    val spec = record.spec
    val stock = record.stock
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(record.product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            // Not filled in yet is a to-do, not an error: the sale still counts, the profit just says "perkiraan".
            hppLines(cost, spec).forEach {
                Text(it, color = if (cost.complete) MaterialTheme.colorScheme.onSurface else semantic.warning)
            }
            if (!record.product.tracksStock) return@Column
            val biggest = spec.saleUnits.filter { it.content > BigDecimal.ONE }.maxByOrNull { it.content }
            // "(0 dus + 0 bungkus)" says nothing: the split only shows once a whole big unit is on hand.
            val split = biggest?.let { unit -> ProductStock.split(stock, unit.content).takeIf { it.first.signum() > 0 }?.let { unit to it } }
                ?.let { (unit, parts) ->
                    " " + stringResource(R.string.product_stock_split, parts.first.toQuantityText(), unit.name, parts.second.toQuantityText(), spec.baseUnit)
                }.orEmpty()
            Text(
                stringResource(R.string.product_stock_line, stock.toQuantityText(), spec.baseUnit) + split,
                fontWeight = FontWeight.Bold,
            )
            if (stock.signum() < 0) {
                Text(stringResource(R.string.product_stock_negative_hint), color = semantic.danger, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (spec.kind == ItemKind.MADE) {
                    FilledTonalButton(onClick = onProduce, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.product_produce)) }
                } else if (spec.kind == ItemKind.TRADED) {
                    FilledTonalButton(onClick = onBuy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.trade_buy)) }
                }
                FilledTonalButton(onClick = onCount, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.product_count_stock)) }
            }
            TextButton(onClick = onHistory) { Text(stringResource(R.string.product_stock_history)) }
        }
    }
}

@Composable
internal fun TradePurchaseSheet(
    record: ProductRecord,
    onDismiss: () -> Unit,
    /** The recorded purchase being corrected; null records a new one. */
    existing: MoneyEvent? = null,
    onDelete: (() -> Unit)? = null,
    onSave: (BigDecimal, Long, LocalDate) -> Unit,
) {
    // Starts empty: a prefilled 1 turned a typed 24 into 124.
    var quantity by rememberSaveable(record.product.id) { mutableStateOf(existing?.quantityText?.replace('.', ',').orEmpty()) }
    var amount by rememberSaveable(record.product.id) { mutableStateOf(existing?.amountRupiah) }
    var date by rememberSaveable(record.product.id) { mutableStateOf((existing?.date ?: LocalDate.now()).toString()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var quantityTouched by rememberSaveable(record.product.id) { mutableStateOf(false) }
    var amountTouched by rememberSaveable(record.product.id) { mutableStateOf(false) }
    var quantityFocused by remember { mutableStateOf(false) }
    var amountFocused by remember { mutableStateOf(false) }
    val quantityFocus = remember { FocusRequester() }
    val amountFocus = remember { FocusRequester() }
    val parsed = TransactionCalculation.parseQuantity(quantity)
    val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull()
    MankeuSheet(
        title = stringResource(R.string.trade_buy_title, record.product.name), onDismiss = onDismiss,
        confirmBlockedReason = when {
            parsed == null -> stringResource(R.string.form_need_quantity)
            amount == null || amount!! <= 0 -> stringResource(R.string.trade_need_amount)
            parsedDate == null -> stringResource(R.string.form_need_date)
            else -> null
        },
        onInvalidConfirm = {
            if (parsed == null) { quantityTouched = true; quantityFocus.requestFocus() }
            else if (amount == null || amount!! <= 0) { amountTouched = true; amountFocus.requestFocus() }
        },
        onConfirm = { onSave(requireNotNull(parsed), requireNotNull(amount), requireNotNull(parsedDate)) },
        startAction = if (existing == null || onDelete == null) null else ({
            TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.action_delete), color = LocalMankeuSemanticColors.current.danger) }
        }),
    ) {
        QuantityStepper(value = quantity, onValueChange = { quantity = it }, label = stringResource(R.string.trade_quantity, record.product.unit), isError = quantityTouched && parsed == null,
            fieldModifier = Modifier.focusRequester(quantityFocus).onFocusChanged { if (quantityFocused && !it.isFocused) quantityTouched = true; quantityFocused = it.isFocused })
        if (quantityTouched && parsed == null) Text(stringResource(R.string.form_need_quantity), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        MoneyInput(label = stringResource(R.string.trade_total), value = amount, onValueChange = { amount = it }, isError = amountTouched && (amount == null || amount!! <= 0),
            fieldModifier = Modifier.focusRequester(amountFocus).onFocusChanged { if (amountFocused && !it.isFocused) amountTouched = true; amountFocused = it.isFocused },
            supportingText = when {
                amountTouched && (amount == null || amount!! <= 0) -> ({ Text(stringResource(R.string.trade_need_amount)) })
                // The price per piece shows a mistyped total at once.
                parsed != null && (amount ?: 0) > 0 -> ({ Text(stringResource(R.string.purchase_material_detail, amount!!.toBigDecimal().divide(parsed, 0, java.math.RoundingMode.HALF_UP).toLong().toRupiah(), record.product.unit)) })
                else -> null
            })
        DateField(value = date, label = stringResource(R.string.entry_date), onValueChange = { date = it })
    }
    if (confirmDelete && existing != null && onDelete != null) {
        DeleteEventSheet(existing, onDismiss = { confirmDelete = false }) { confirmDelete = false; onDelete() }
    }
}

/** The short Produksi sheet; also opened from Beranda's Produksi button (U4). */
@Composable
internal fun ProductionSheet(record: ProductRecord, materials: List<StockItem>, onDismiss: () -> Unit, onSave: (BigDecimal, LocalDate) -> Unit) {
    var batches by rememberSaveable(record.product.id) { mutableStateOf("1") }
    var date by rememberSaveable(record.product.id) { mutableStateOf(LocalDate.now().toString()) }
    val parsed = TransactionCalculation.parseQuantity(batches)
    val quantityFocus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    var touched by rememberSaveable(record.product.id) { mutableStateOf(false) }
    MankeuSheet(
        title = stringResource(R.string.production_title, record.product.name),
        onDismiss = onDismiss,
        confirmBlockedReason = if (parsed == null) stringResource(R.string.form_need_quantity) else null,
        onInvalidConfirm = { touched = true; quantityFocus.requestFocus() },
        onConfirm = { parsed?.let { onSave(it, LocalDate.parse(date)) } },
    ) {
        // − 1 + (audit L10): batches are nearly always 1–3; still typeable, decimals allowed.
        QuantityStepper(
            // Without a recipe one batch is one piece: ask for pieces, not for batches.
            value = batches, onValueChange = { batches = it },
            label = if (record.recipe.isEmpty() && record.spec.batchYield.compareTo(BigDecimal.ONE) == 0) stringResource(R.string.production_pieces, record.product.unit) else stringResource(R.string.production_batches),
            isError = touched && parsed == null,
            fieldModifier = Modifier.focusRequester(quantityFocus).onFocusChanged { focus ->
                if (focused && !focus.isFocused) touched = true
                focused = focus.isFocused
            },
        )
        if (touched && parsed == null) Text(stringResource(R.string.form_need_quantity), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        DateField(value = date, label = stringResource(R.string.entry_date), onValueChange = { date = it })
        // The live result above Simpan (P2 §7). U-2: the recipe's materials leave their stock (quantity per batch × batches).
        parsed?.let {
            val used = record.spec.recipe.mapNotNull { line ->
                val material = materials.firstOrNull { m -> m.id == line.materialId } ?: return@mapNotNull null
                line.quantity?.let { q -> "${material.name} ${(q * it).toQuantityText()} ${material.unit}" }
            }
            ResultBar(
                text = stringResource(R.string.production_result, (it * (record.spec.batchYield - record.spec.batchLoss)).toQuantityText(), record.product.unit),
                detail = used.takeIf { u -> u.isNotEmpty() }?.let { u -> stringResource(R.string.production_materials, u.joinToString(", ")) },
            )
        }
    }
}

@Composable
internal fun CountStockSheet(record: ProductRecord, onDismiss: () -> Unit, onSave: (BigDecimal, LocalDate) -> Unit) {
    var counted by rememberSaveable(record.product.id) { mutableStateOf(record.stock.takeIf { it.signum() >= 0 }?.toQuantityText().orEmpty()) }
    var date by rememberSaveable(record.product.id) { mutableStateOf(LocalDate.now().toString()) }
    // Zero is a real count (sold out); parseQuantity would refuse it.
    val parsed = counted.replace(',', '.').toBigDecimalOrNull()?.takeIf { it.signum() >= 0 }
    val quantityFocus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    var touched by rememberSaveable(record.product.id) { mutableStateOf(false) }
    MankeuSheet(
        title = stringResource(R.string.count_stock_title, record.product.name),
        onDismiss = onDismiss,
        confirmBlockedReason = if (parsed == null) stringResource(R.string.form_need_count) else null,
        onInvalidConfirm = { touched = true; quantityFocus.requestFocus() },
        onConfirm = { parsed?.let { onSave(it, LocalDate.parse(date)) } },
    ) {
        OutlinedTextField(
            value = counted, onValueChange = { counted = sanitizeDecimal(it) },
            label = { Text(stringResource(R.string.count_stock_field, record.product.unit)) },
            singleLine = true,
            isError = touched && parsed == null,
            supportingText = if (touched && parsed == null) ({ Text(stringResource(R.string.form_need_count)) }) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().focusRequester(quantityFocus).onFocusChanged { focus ->
                if (focused && !focus.isFocused) touched = true
                focused = focus.isFocused
            },
        )
        DateField(value = date, label = stringResource(R.string.entry_date), onValueChange = { date = it })
    }
}
