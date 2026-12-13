package com.bmsoft.tajerlite.utils

import android.content.Context
import android.net.Uri
import com.bmsoft.tajerlite.data.Customer
import com.bmsoft.tajerlite.data.Product
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.data.Transaction
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExcelHelper {
    fun exportCustomers(context: Context, customers: List<Customer>): File {
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet("العملاء")
        val header = sheet.createRow(0)
        header.createCell(0).setCellValue("الاسم")
        header.createCell(1).setCellValue("الهاتف")
        header.createCell(2).setCellValue("الرصيد")
        header.createCell(3).setCellValue("السقف التأميني")

        customers.forEachIndexed { i, c ->
            val row = sheet.createRow(i + 1)
            row.createCell(0).setCellValue(c.name)
            row.createCell(1).setCellValue(c.phone)
            row.createCell(2).setCellValue(c.balance)
            row.createCell(3).setCellValue(c.creditLimit)
        }
        val file = File(context.cacheDir, "customers_export.xlsx")
        file.outputStream().use { wb.write(it) }
        wb.close()
        return file
    }

    fun exportSuppliers(context: Context, suppliers: List<Supplier>): File {
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet("الموردين")
        val header = sheet.createRow(0)
        header.createCell(0).setCellValue("الاسم")
        header.createCell(1).setCellValue("الهاتف")
        header.createCell(2).setCellValue("الرصيد")

        suppliers.forEachIndexed { i, s ->
            val row = sheet.createRow(i + 1)
            row.createCell(0).setCellValue(s.name)
            row.createCell(1).setCellValue(s.phone)
            row.createCell(2).setCellValue(s.balance)
        }
        val file = File(context.cacheDir, "suppliers_export.xlsx")
        file.outputStream().use { wb.write(it) }
        wb.close()
        return file
    }

    fun exportProducts(context: Context, products: List<Product>): File {
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet("المخزون")
        val header = sheet.createRow(0)
        header.createCell(0).setCellValue("الصنف")
        header.createCell(1).setCellValue("الباركود")
        header.createCell(2).setCellValue("سعر التكلفة")
        header.createCell(3).setCellValue("سعر البيع")
        header.createCell(4).setCellValue("الكمية")
        header.createCell(5).setCellValue("الوزن بالطن للوحدة")
        header.createCell(6).setCellValue("كمية السيارة")

        products.forEachIndexed { i, p ->
            val row = sheet.createRow(i + 1)
            row.createCell(0).setCellValue(p.name)
            row.createCell(1).setCellValue(p.barcode)
            row.createCell(2).setCellValue(p.costPrice)
            row.createCell(3).setCellValue(p.price)
            row.createCell(4).setCellValue(p.quantity.toDouble())
            row.createCell(5).setCellValue(p.weightPerUnit)
            row.createCell(6).setCellValue(p.carQuantity.toDouble())
        }
        val file = File(context.cacheDir, "products_export.xlsx")
        file.outputStream().use { wb.write(it) }
        wb.close()
        return file
    }

    fun exportTransactions(context: Context, transactions: List<Transaction>): File {
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet("العمليات")
        val header = sheet.createRow(0)
        header.createCell(0).setCellValue("التاريخ")
        header.createCell(1).setCellValue("المرجع")
        header.createCell(2).setCellValue("النوع")
        header.createCell(3).setCellValue("الطرف")
        header.createCell(4).setCellValue("الصنف")
        header.createCell(5).setCellValue("الكمية")
        header.createCell(6).setCellValue("المبلغ")
        header.createCell(7).setCellValue("الخصم")
        header.createCell(8).setCellValue("الضريبة")
        header.createCell(9).setCellValue("الدفع")
        header.createCell(10).setCellValue("ملاحظة")

        val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        transactions.forEachIndexed { i, tx ->
            val row = sheet.createRow(i + 1)
            row.createCell(0).setCellValue(dateFormat.format(Date(tx.date)))
            row.createCell(1).setCellValue(tx.invoiceRef)
            row.createCell(2).setCellValue(
                when (tx.type) {
                    "sale" -> "بيع"
                    "purchase" -> "شراء"
                    "sale_return" -> "مرتجع بيع"
                    "purchase_return" -> "مرتجع شراء"
                    "payment" -> "دفعة عميل"
                    "supplier_payment" -> "دفعة مورد"
                    "customer_disbursement" -> "سند صرف لعميل"
                    "adjustment" -> "تسوية جرد"
                    else -> tx.type
                }
            )
            row.createCell(3).setCellValue(tx.partyName)
            row.createCell(4).setCellValue(tx.productName ?: "")
            row.createCell(5).setCellValue(tx.quantity.toDouble())
            row.createCell(6).setCellValue(tx.amount)
            row.createCell(7).setCellValue(tx.discount)
            row.createCell(8).setCellValue(tx.taxAmount)
            row.createCell(9).setCellValue(tx.paymentMethod)
            row.createCell(10).setCellValue(tx.note)
        }
        val file = File(context.cacheDir, "transactions_export.xlsx")
        file.outputStream().use { wb.write(it) }
        wb.close()
        return file
    }

    fun importCustomers(context: Context, uri: Uri): List<Customer> {
        val list = mutableListOf<Customer>()
        val formatter = DataFormatter()
        context.contentResolver.openInputStream(uri)?.use { stream: InputStream ->
            val wb = WorkbookFactory.create(stream)
            val sheet = wb.getSheetAt(0)
            for (i in 1..sheet.lastRowNum) {
                val row = sheet.getRow(i) ?: continue
                val name = formatter.formatCellValue(row.getCell(0)).trim()
                if (name.isBlank()) continue
                val phone = formatter.formatCellValue(row.getCell(1)).trim()
                val balance = readDoubleCell(row.getCell(2), formatter)
                val creditLimit = readDoubleCell(row.getCell(3), formatter).coerceAtLeast(0.0)
                list.add(
                    Customer(
                        name = name,
                        phone = phone,
                        balance = balance,
                        creditLimit = creditLimit
                    )
                )
            }
            wb.close()
        }
        return list
    }

    fun importSuppliers(context: Context, uri: Uri): List<Supplier> {
        val list = mutableListOf<Supplier>()
        val formatter = DataFormatter()
        context.contentResolver.openInputStream(uri)?.use { stream: InputStream ->
            val wb = WorkbookFactory.create(stream)
            val sheet = wb.getSheetAt(0)
            for (i in 1..sheet.lastRowNum) {
                val row = sheet.getRow(i) ?: continue
                val name = formatter.formatCellValue(row.getCell(0)).trim()
                if (name.isBlank()) continue
                val phone = formatter.formatCellValue(row.getCell(1)).trim()
                val balance = readDoubleCell(row.getCell(2), formatter)
                list.add(
                    Supplier(
                        name = name,
                        phone = phone,
                        balance = balance
                    )
                )
            }
            wb.close()
        }
        return list
    }

    fun importProducts(context: Context, uri: Uri): List<Product> {
        val list = mutableListOf<Product>()
        val formatter = DataFormatter()
        context.contentResolver.openInputStream(uri)?.use { stream: InputStream ->
            val wb = WorkbookFactory.create(stream)
            val sheet = wb.getSheetAt(0)
            for (i in 1..sheet.lastRowNum) {
                val row = sheet.getRow(i) ?: continue
                val name = formatter.formatCellValue(row.getCell(0)).trim()
                if (name.isBlank()) continue
                val barcode = formatter.formatCellValue(row.getCell(1)).trim()
                val cost = readDoubleCell(row.getCell(2), formatter).coerceAtLeast(0.0)
                val price = readDoubleCell(row.getCell(3), formatter).coerceAtLeast(0.0)
                val qty = readDoubleCell(row.getCell(4), formatter).toInt().coerceAtLeast(0)
                val weight = readDoubleCell(row.getCell(5), formatter).coerceAtLeast(0.0)
                val carQty = readDoubleCell(row.getCell(6), formatter).toInt().coerceAtLeast(0)
                list.add(
                    Product(
                        name = name,
                        barcode = barcode,
                        costPrice = cost,
                        price = price,
                        quantity = qty,
                        weightPerUnit = weight,
                        carQuantity = carQty
                    )
                )
            }
            wb.close()
        }
        return list
    }

    private fun readDoubleCell(cell: Cell?, formatter: DataFormatter): Double = when {
        cell == null -> 0.0
        cell.cellType == CellType.NUMERIC -> cell.numericCellValue
        else -> formatter.formatCellValue(cell).toDoubleOrNull() ?: 0.0
    }
}
