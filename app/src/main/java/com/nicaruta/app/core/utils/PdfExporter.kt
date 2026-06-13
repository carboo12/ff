package com.nicaruta.app.core.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.nicaruta.app.data.Shipment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExporter {

    fun generateAndSavePdf(context: Context, shipment: Shipment) {
        val pdfDocument = PdfDocument()
        
        // 595 x 842 represent standard A4 page dimensions at 72 DPI
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
        }

        // Draw Header background banner (NicaNavy blue #0061A4)
        paint.color = Color.parseColor("#0061A4")
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, 595f, 130f, paint)

        // Header Title
        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 22f
        canvas.drawText("NICARUTA", 40f, 55f, textPaint)

        // Header Subtitle
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 12f
        canvas.drawText("Red Digital de Logística de Nicaragua", 40f, 78f, textPaint)
        
        textPaint.color = Color.parseColor("#93C5FD")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 14f
        canvas.drawText("COMPROBANTE DE ENVÍO Y TRANSACCIÓN", 40f, 105f, textPaint)

        // Draw Gold Line Accent (#EAB308 - NicaGold)
        paint.color = Color.parseColor("#EAB308")
        canvas.drawRect(0f, 130f, 595f, 135f, paint)

        // Date & Ref Section
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        val generatedDateStr = sdf.format(Date())
        
        val recordDateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(shipment.createdAt))

        textPaint.color = Color.parseColor("#475569")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 10f
        canvas.drawText("Fecha de emisión: $generatedDateStr", 40f, 165f, textPaint)
        canvas.drawText("Código de Seguimiento:", 380f, 165f, textPaint)
        
        textPaint.color = Color.parseColor("#0061A4")
        textPaint.textSize = 15f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(shipment.verificationCode, 380f, 185f, textPaint)

        // Block: Detalles del Cliente
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(40f, 210f, 555f, 310f, 8f, 8f, paint)

        textPaint.color = Color.parseColor("#0F172A")
        textPaint.textSize = 12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("INFORMACIÓN DE PARTES", 55f, 235f, textPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 11f
        canvas.drawText("Remitente: ${shipment.senderName}", 55f, 260f, textPaint)
        canvas.drawText("Destinatario: ${shipment.recipientName}", 55f, 285f, textPaint)

        // Block: Detalles del Envío
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(40f, 330f, 555f, 500f, 8f, 8f, paint)

        textPaint.color = Color.parseColor("#0F172A")
        textPaint.textSize = 12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DETALLES DE RUTA Y CARGA", 55f, 355f, textPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 11f
        canvas.drawText("Origen del despacho: ${shipment.originAddress}", 55f, 380f, textPaint)
        canvas.drawText("Destino programado: ${shipment.destinationAddress}", 55f, 405f, textPaint)
        canvas.drawText("Descripción del paquete: ${shipment.packageName}", 55f, 430f, textPaint)
        canvas.drawText("Socio Conductor: ${shipment.carrierName ?: "Por asignar"}", 55f, 455f, textPaint)
        canvas.drawText("Fecha de Registro: $recordDateStr", 55f, 480f, textPaint)

        // Block: Detalles de Transacción Financiera
        paint.color = Color.parseColor("#EFF6FF")
        paint.strokeWidth = 1f
        canvas.drawRoundRect(40f, 520f, 555f, 650f, 8f, 8f, paint)

        textPaint.color = Color.parseColor("#1E3A8A")
        textPaint.textSize = 12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("INFORMACIÓN DE PAGO (PAGADITO COMPROBADO)", 55f, 545f, textPaint)

        textPaint.color = Color.parseColor("#1E293B")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 11f
        canvas.drawText("ID Transacción Pagadito: ${shipment.paymentTransactionId ?: "N/D"}", 55f, 570f, textPaint)
        canvas.drawText("Estado del Pago: ${shipment.paymentStatus}", 55f, 595f, textPaint)
        
        textPaint.color = Color.parseColor("#0284C7")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 14f
        canvas.drawText("Importe Total Cobrado: C$ ${"%,.2f".format(shipment.priceCordobas)} NIO", 55f, 625f, textPaint)

        // Block: Estado del Despacho y Firma
        textPaint.color = Color.parseColor("#475569")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 11f
        canvas.drawText("Estado del Servicio:", 40f, 680f, textPaint)
        
        val statusText = when (shipment.status) {
            "CREATED_PAID" -> "PAGADO / EN ESPERA"
            "ASSIGNED" -> "ASIGNADO A CONDUCTOR"
            "IN_TRANSIT" -> "EN TRÁNSITO LOGÍSTICO"
            "DELIVERED" -> "ENTREGADO CON ÉXITO"
            "CANCELADO" -> "CANCELADO"
            else -> shipment.status
        }
        textPaint.color = if (shipment.status == "DELIVERED") Color.parseColor("#15803D") else Color.parseColor("#0F172A")
        textPaint.textSize = 13f
        canvas.drawText(statusText, 40f, 705f, textPaint)

        // Signature
        if (shipment.signatureBase64 != null) {
            textPaint.color = Color.parseColor("#475569")
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 11f
            canvas.drawText("Confirmación Recibido (Firma):", 300f, 680f, textPaint)
            
            textPaint.color = Color.parseColor("#0F766E")
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            textPaint.textSize = 12f
            canvas.drawText(shipment.signatureBase64, 300f, 705f, textPaint)
        }

        // Footer decorative divider
        paint.color = Color.parseColor("#E2E8F0")
        canvas.drawLine(40f, 750f, 555f, 750f, paint)

        // Footer Legal text
        textPaint.color = Color.parseColor("#64748B")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 9f
        canvas.drawText("Este documento sirve como comprobante fiscal y logístico emitido por NicaRuta.", 40f, 775f, textPaint)
        canvas.drawText("Soporte Técnico: soporte@nicaruta.com | Managua, Nicaragua.", 40f, 792f, textPaint)

        pdfDocument.finishPage(page)

        // Save PDF to downloads folder
        try {
            val fileName = "Comprobante_NicaRuta_${shipment.verificationCode}.pdf"
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Save using MediaStore for clean storage accessibility on modern Android versions
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NicaRuta")
                }

                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri).use { outputStream ->
                        if (outputStream != null) {
                            pdfDocument.writeTo(outputStream)
                            Toast.makeText(context, "PDF guardado en Descargas/NicaRuta con éxito", Toast.LENGTH_LONG).show()
                        } else {
                            throw Exception("Failed to open output stream")
                        }
                    }
                } else {
                    throw Exception("Failed to insert MediaStore download record")
                }
            } else {
                // Fallback for older Android versions
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val nicaRutaDir = File(downloadsDir, "NicaRuta")
                if (!nicaRutaDir.exists()) {
                    nicaRutaDir.mkdirs()
                }
                val outputFile = File(nicaRutaDir, fileName)
                FileOutputStream(outputFile).use { fos ->
                    pdfDocument.writeTo(fos)
                }
                Toast.makeText(context, "PDF guardado en: ${outputFile.absolutePath}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // In case of any Sandboxed security exceptions, fallback to private cache directory
            try {
                val cacheFile = File(context.cacheDir, "Comprobante_NicaRuta_${shipment.id}.pdf")
                FileOutputStream(cacheFile).use { fos ->
                    pdfDocument.writeTo(fos)
                }
                Toast.makeText(context, "Guardado en almacenamiento local: ${cacheFile.name}", Toast.LENGTH_LONG).show()
            } catch (inner: Exception) {
                inner.printStackTrace()
                Toast.makeText(context, "Error al guardar comprobante PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        } finally {
            pdfDocument.close()
        }
    }
}
