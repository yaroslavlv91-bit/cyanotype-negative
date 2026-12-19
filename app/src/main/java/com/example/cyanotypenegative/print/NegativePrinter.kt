package com.example.cyanotypenegative.print

import android.app.Activity
import android.graphics.Bitmap
import androidx.print.PrintHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NegativePrinter {

    fun printBitmap(activity: Activity, bitmap: Bitmap) {
        val printer = PrintHelper(activity).apply {
            scaleMode = PrintHelper.SCALE_MODE_FIT
            colorMode = PrintHelper.COLOR_MODE_COLOR
            orientation = if (bitmap.width > bitmap.height) {
                PrintHelper.ORIENTATION_LANDSCAPE
            } else {
                PrintHelper.ORIENTATION_PORTRAIT
            }
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        printer.printBitmap("Cyanotype_Negative_$stamp", bitmap)
    }
}
