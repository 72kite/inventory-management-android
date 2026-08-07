package com.example.cs_360assignmen_inv

import com.google.mlkit.vision.barcode.common.Barcode

/**
 * Shared between [AddItemActivity]'s "scan to fill SKU" and
 * [InventoryGridActivity]'s "scan to restock". Narrowed to the symbologies a
 * retail/inventory SKU is realistically printed as, rather than every format
 * ML Kit can decode. Note ML Kit has no GS1 DataBar (RSS-14/RSS Expanded)
 * support, unlike the ZXing-based scanner this replaced — an accepted gap
 * since none of this project's sample SKUs use that symbology.
 */
object BarcodeFormats {
    val INVENTORY: IntArray = intArrayOf(
        Barcode.FORMAT_CODE_39,
        Barcode.FORMAT_CODE_93,
        Barcode.FORMAT_CODE_128,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_CODABAR,
        Barcode.FORMAT_ITF,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E,
        Barcode.FORMAT_QR_CODE,
        Barcode.FORMAT_DATA_MATRIX
    )
}
