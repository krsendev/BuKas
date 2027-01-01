package com.bukas.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

data class FormattedRupiahInput(
    val text: String,
    val origToTrans: IntArray,
    val transToOrig: IntArray
)

object RupiahInputFormatter {
    fun format(orig: String): FormattedRupiahInput {
        if (orig.isEmpty()) {
            return FormattedRupiahInput("", intArrayOf(0), intArrayOf(0))
        }
        val isNeg = orig.startsWith("-")
        val prefix = if (isNeg) "-Rp " else "Rp "
        val bodyStart = if (isNeg) 1 else 0
        val body = orig.substring(bodyStart)

        val sb = StringBuilder(prefix)
        val origToTrans = IntArray(orig.length + 1)
        val transMap = ArrayList<Int>(prefix.length + body.length + body.length / 3 + 1)

        // Map prefix indices safely to start of body (or 1 when negative sign exists)
        for (i in 0 until prefix.length) {
            transMap.add(if (isNeg && i == 0) 0 else bodyStart)
        }
        if (isNeg) {
            origToTrans[0] = 0
        }

        val n = body.length
        for (i in 0 until n) {
            if (i > 0 && (n - i) % 3 == 0 && body[i].isDigit() && body[i - 1].isDigit()) {
                transMap.add(bodyStart + i)
                sb.append('.')
            }
            origToTrans[bodyStart + i] = sb.length
            transMap.add(bodyStart + i)
            sb.append(body[i])
        }
        val outText = sb.toString()
        origToTrans[orig.length] = outText.length
        transMap.add(orig.length)

        // Ensure strict monotonicity on edge cases
        for (i in 1 until origToTrans.size) {
            if (origToTrans[i] < origToTrans[i - 1]) origToTrans[i] = origToTrans[i - 1]
        }
        val transToOrig = IntArray(outText.length + 1) { idx ->
            transMap.getOrElse(idx) { orig.length }.coerceIn(0, orig.length)
        }
        for (i in 1 until transToOrig.size) {
            if (transToOrig[i] < transToOrig[i - 1]) transToOrig[i] = transToOrig[i - 1]
        }
        return FormattedRupiahInput(outText, origToTrans, transToOrig)
    }
}

object RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = RupiahInputFormatter.format(text.text)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return formatted.origToTrans[offset.coerceIn(0, formatted.origToTrans.lastIndex)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return formatted.transToOrig[offset.coerceIn(0, formatted.transToOrig.lastIndex)]
            }
        }
        return TransformedText(AnnotatedString(formatted.text), mapping)
    }
}
