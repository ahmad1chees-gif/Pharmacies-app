package com.example.ui.modules.pos

/**
 * Demo-only barcode lookup catalog mapped to the seeded [com.example.simulation.model.SimMedicine] IDs.
 *
 * Architectural boundary:
 * - Kept outside `simulation/` and Room/SQLite v1 so existing simulation models and frozen schemas remain untouched.
 * - Uses deterministic illustrative EAN-13 codes (valid check digits, non-commercial demo prefix).
 * - Never auto-creates products when an unknown barcode is scanned.
 */
object DemoBarcodeCatalog {

    private val medicineToBarcode: Map<String, String> = linkedMapOf(
        "med_01" to "6281000000014",
        "med_02" to "6281000000021",
        "med_03" to "6281000000038",
        "med_04" to "6281000000045",
        "med_05" to "6281000000052",
        "med_06" to "6281000000069",
        "med_07" to "6281000000076",
        "med_08" to "6281000000083",
        "med_09" to "6281000000090",
        "med_10" to "6281000000106"
    )

    private val barcodeToMedicine: Map<String, String> =
        medicineToBarcode.entries.associate { (medicineId, barcode) -> barcode to medicineId }

    val allDemoBarcodes: Map<String, String>
        get() = medicineToBarcode

    fun normalize(raw: String): String =
        raw.replace("\r", "")
            .replace("\n", "")
            .replace("\t", "")
            .trim()

    fun barcodeFor(medicineId: String): String? =
        medicineToBarcode[medicineId]

    fun medicineIdFor(rawInput: String): String? {
        val code = normalize(rawInput)
        if (code.isEmpty()) return null
        return barcodeToMedicine[code]
    }
}

/**
 * Synchronous, event-based coordinator for USB/Bluetooth HID keyboard scanners and manual barcode entry.
 *
 * Design guarantee:
 * - Zero fixed time-based debounce: two independent scans of the SAME barcode immediately back-to-back
 *   both submit cleanly and increment quantity twice.
 * - Single-scan duplicate suppression: once a pending buffer is consumed by Enter, Tab, trailing newline/tab,
 *   IME Done/Search, or button click, the buffer is cleared synchronously BEFORE invoking [onSubmit],
 *   so any follow-up duplicate event (KeyUp, Tab after Enter, onDone after KeyDown, etc.) sees an empty buffer
 *   and is ignored without dropping a subsequent real scan.
 */
class BarcodeScanCoordinator {
    private var pendingBuffer: String = ""
    private var lastSuppressedKeyCode: Int? = null

    val currentBuffer: String
        get() = pendingBuffer

    /**
     * Updates the pending buffer from text input. If the text contains a scanner terminator
     * (`\n`, `\r`, or `\t`), the buffer is consumed synchronously once and returned for submission.
     *
     * @return the normalized barcode to submit, or `null` if no terminator was present or buffer was empty.
     */
    fun onTextChanged(rawValue: String): String? {
        val hasTerminator = rawValue.contains('\n') || rawValue.contains('\r') || rawValue.contains('\t')
        if (!hasTerminator) {
            pendingBuffer = rawValue
            return null
        }
        val code = DemoBarcodeCatalog.normalize(rawValue)
        pendingBuffer = ""
        return code.ifEmpty { null }
    }

    /**
     * Attempts to consume the current pending buffer due to an explicit submit trigger
     * (KeyDown Enter/Tab, IME action, or submit button).
     *
     * If [keyCode] is provided on a KeyDown event, remembers it so the matching KeyUp can be absorbed
     * without re-triggering submission or focus traversal.
     *
     * @return the normalized barcode to submit, or `null` if the buffer was already consumed/empty.
     */
    fun consumeForSubmit(
        isKeyRepeat: Boolean = false,
        keyCode: Int? = null
    ): String? {
        if (isKeyRepeat) return null
        if (keyCode != null) {
            lastSuppressedKeyCode = keyCode
        }
        val code = DemoBarcodeCatalog.normalize(pendingBuffer)
        pendingBuffer = ""
        return code.ifEmpty { null }
    }

    /**
     * Returns `true` if a KeyUp corresponds to a submit key we just consumed on KeyDown.
     */
    fun shouldConsumeKeyUp(keyCode: Int): Boolean {
        val match = lastSuppressedKeyCode == keyCode
        if (match) {
            lastSuppressedKeyCode = null
        }
        return match
    }

    fun clear() {
        pendingBuffer = ""
        lastSuppressedKeyCode = null
    }
}
