package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.local.AppSettings
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class PairedPrinterDevice(
    val name: String,
    val address: String
)

object ThermalPrinterHelper {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun listPairedPrinters(context: Context): List<PairedPrinterDevice> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = manager?.adapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        return runCatching {
            adapter.bondedDevices.orEmpty().map { d: BluetoothDevice ->
                PairedPrinterDevice(
                    name = d.name?.takeIf(String::isNotBlank) ?: "Bluetooth Printer",
                    address = d.address
                )
            }.sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun formatInvoiceReceiptText(
        settings: AppSettings,
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        widthMm: Int = 58
    ): String {
        val cols = if (widthMm >= 80) 48 else 32
        val sep = "-".repeat(cols)
        val dbl = "=".repeat(cols)
        val sb = StringBuilder()

        fun center(text: String): String {
            val t = text.take(cols)
            val pad = ((cols - t.length) / 2).coerceAtLeast(0)
            return " ".repeat(pad) + t
        }

        fun pair(left: String, right: String): String {
            val maxLeft = (cols - right.length - 1).coerceAtLeast(4)
            val l = left.take(maxLeft)
            val spaces = (cols - l.length - right.length).coerceAtLeast(1)
            return l + " ".repeat(spaces) + right
        }

        sb.appendLine(center(settings.businessName.ifBlank { "Apna Hisaab" }))
        if (settings.businessAddress.isNotBlank()) sb.appendLine(center(settings.businessAddress))
        if (settings.businessPhone.isNotBlank()) sb.appendLine(center("Ph: ${settings.businessPhone}"))
        if (settings.businessGstin.isNotBlank()) sb.appendLine(center("GSTIN: ${settings.businessGstin}"))
        sb.appendLine(dbl)
        sb.appendLine(pair("Bill: ${invoice.invoiceNumber}", DateUtils.formatShortDate(invoice.issueDate)))
        sb.appendLine("To: ${invoice.partyName}")
        if (invoice.customerGstin.isNotBlank()) sb.appendLine("GSTIN: ${invoice.customerGstin}")
        sb.appendLine(sep)
        for (item in items) {
            val hsn = if (item.hsnSacCode.isNotBlank()) " [${item.hsnSacCode}]" else ""
            sb.appendLine((item.description + hsn).take(cols))
            val qtyStr = "${MoneyUtils.formatMilliUnits(item.quantityMilliUnits)} x ${MoneyUtils.paiseToPlainRupees(item.unitPricePaise)}"
            val totalStr = MoneyUtils.paiseToPlainRupees(item.lineTotalPaise)
            sb.appendLine(pair("  $qtyStr", totalStr))
        }
        sb.appendLine(sep)
        sb.appendLine(pair("Subtotal", MoneyUtils.paiseToPlainRupees(invoice.subtotalPaise)))
        if (invoice.isGst && invoice.taxPaise > 0L) {
            if (invoice.isInterState) {
                sb.appendLine(pair("IGST", MoneyUtils.paiseToPlainRupees(invoice.taxPaise)))
            } else {
                val cgst = invoice.taxPaise / 2L
                val sgst = invoice.taxPaise - cgst
                sb.appendLine(pair("CGST", MoneyUtils.paiseToPlainRupees(cgst)))
                sb.appendLine(pair("SGST", MoneyUtils.paiseToPlainRupees(sgst)))
            }
        }
        if (invoice.discountPaise > 0L) {
            sb.appendLine(pair("Discount", "-${MoneyUtils.paiseToPlainRupees(invoice.discountPaise)}"))
        }
        sb.appendLine(dbl)
        sb.appendLine(pair("GRAND TOTAL", "Rs.${MoneyUtils.paiseToPlainRupees(invoice.grandTotalPaise)}"))
        sb.appendLine(pair("Paid", "Rs.${MoneyUtils.paiseToPlainRupees(invoice.paidAmountPaise)}"))
        val due = (invoice.grandTotalPaise - invoice.paidAmountPaise).coerceAtLeast(0L)
        if (due > 0L) sb.appendLine(pair("Balance Due", "Rs.${MoneyUtils.paiseToPlainRupees(due)}"))
        sb.appendLine(sep)
        sb.appendLine(center("Thank you! Visit again."))
        sb.appendLine()
        sb.appendLine()
        sb.appendLine()
        return sb.toString()
    }

    fun buildEscPosBytes(receiptText: String): ByteArray {
        val out = ByteArrayOutputStream()
        // Initialize printer
        out.write(byteArrayOf(0x1B, 0x40))
        // Default alignment left + ASCII-safe bytes
        val asciiSafe = receiptText
            .replace("₹", "Rs.")
            .replace("•", "-")
            .toByteArray(Charsets.US_ASCII)
        out.write(asciiSafe)
        // Line feed + partial cut
        out.write(byteArrayOf(0x0A, 0x0A, 0x0A))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    @SuppressLint("MissingPermission")
    suspend fun printTextToDevice(
        context: Context,
        deviceAddress: String,
        receiptText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission(context)) {
            return@withContext Result.failure(SecurityException("Bluetooth permission is required."))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth unavailable on this device."))
        val adapter = manager.adapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth adapter not found."))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Turn on Bluetooth to print."))
        }
        runCatching {
            val device = adapter.getRemoteDevice(deviceAddress)
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.use { s ->
                adapter.cancelDiscovery()
                s.connect()
                val stream = s.outputStream
                stream.write(buildEscPosBytes(receiptText))
                stream.flush()
            }
        }
    }
}
