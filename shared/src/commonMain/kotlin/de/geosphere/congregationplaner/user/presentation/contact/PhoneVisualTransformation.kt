package de.geosphere.congregationplaner.user.presentation.contact

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import de.geosphere.congregationplaner.user.domain.model.formatPhoneNumber

/**
 * Shows a phone number while typing as it will be saved ([formatPhoneNumber]); the entered text itself stays unchanged
 * so that the cursor does not jump.
 */
internal object PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val shown = phoneDisplay(raw)
        if (shown == raw) return TransformedText(text, OffsetMapping.Identity)
        val rawToShown = rawToShownOffsets(raw, shown)
        return TransformedText(
            AnnotatedString(shown),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = rawToShown[offset.coerceIn(0, raw.length)]

                override fun transformedToOriginal(offset: Int): Int =
                    rawToShown.indexOfLast { it <= offset.coerceIn(0, shown.length) }.coerceAtLeast(0)
            },
        )
    }
}

/** The display for [raw]: the formatted number if it only adds blanks to [raw], otherwise [raw] itself. */
internal fun phoneDisplay(raw: String): String {
    val formatted = formatPhoneNumber(raw)
    return formatted.takeIf { it.length >= raw.length && it.replace(" ", "") == raw.replace(" ", "") } ?: raw
}

/** For every position in [raw] (0..length) the position in [shown], which is [raw] with inserted blanks. */
internal fun rawToShownOffsets(raw: String, shown: String): IntArray {
    val offsets = IntArray(raw.length + 1)
    var j = 0
    for (i in raw.indices) {
        while (j < shown.length && shown[j] != raw[i]) j++
        offsets[i] = j
        j++
    }
    offsets[raw.length] = shown.length
    return offsets
}
