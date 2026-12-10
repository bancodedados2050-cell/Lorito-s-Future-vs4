package com.example.data

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

data class OfficialFinancialConfig(
    val nubankInstitution: String = "Nu Pagamentos S.A.",
    val nubankBankCode: String = "0260",
    val nubankAgency: String = "0001",
    val nubankAccount: String = "46574696-6",
    val wiseLabel: String = "Wise Brasil (Transferência / Pix)",
    val recipientName: String = "Rodrigo Elias de Brito",
    val officialPixLink: String = "https://nubank.com.br/cobrar/rq99k/6b035dd7-f6ec-4807-8ccf-38ed2dab3093",
    val supportEmail: String = "77negocios.online.2050@gmail.com",
    val platformFeePercent: Int = 10,
)

object QrGenerator {
    fun createQrBitmap(content: String, sizePx: Int = 360): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 2,
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(
                        x,
                        y,
                        if (matrix[x, y]) AndroidColor.rgb(4, 8, 20) else AndroidColor.WHITE,
                    )
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }
}
