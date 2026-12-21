package vn.udn.ute.quanlyphongkham.util

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import java.text.Normalizer

/**
 * Bộ gõ Tiếng Việt Telex tích hợp sẵn cho EditText.
 * Giữ nguyên 100% cơ chế nhận phím mặc định của Android EditText và chỉ tự động ghép dấu
 * khi người dùng gõ tổ hợp Telex (dd->đ, aa->â, aw->ă, ee->ê, oo->ô, ow->ơ, uw->ư, s, f, r, x, j, z).
 */
object VietnameseTelex {

    private val vowelTable = mapOf(
        'a' to charArrayOf('a', 'á', 'à', 'ả', 'ã', 'ạ'),
        'ă' to charArrayOf('ă', 'ắ', 'ằ', 'ẳ', 'ẵ', 'ặ'),
        'â' to charArrayOf('â', 'ấ', 'ầ', 'ẩ', 'ẫ', 'ậ'),
        'e' to charArrayOf('e', 'é', 'è', 'ẻ', 'ẽ', 'ẹ'),
        'ê' to charArrayOf('ê', 'ế', 'ề', 'ể', 'ễ', 'ệ'),
        'i' to charArrayOf('i', 'í', 'ì', 'ỉ', 'ĩ', 'ị'),
        'o' to charArrayOf('o', 'ó', 'ò', 'ỏ', 'õ', 'ọ'),
        'ô' to charArrayOf('ô', 'ố', 'ồ', 'ổ', 'ỗ', 'ộ'),
        'ơ' to charArrayOf('ơ', 'ớ', 'ờ', 'ở', 'ỡ', 'ợ'),
        'u' to charArrayOf('u', 'ú', 'ù', 'ủ', 'ũ', 'ụ'),
        'ư' to charArrayOf('ư', 'ứ', 'ừ', 'ử', 'ữ', 'ự'),
        'y' to charArrayOf('y', 'ý', 'ỳ', 'ỷ', 'ỹ', 'ỵ')
    )

    private val toneKeys = mapOf(
        's' to 1, // sắc
        'f' to 2, // huyền
        'r' to 3, // hỏi
        'x' to 4, // ngã
        'j' to 5, // nặng
        'z' to 0  // xóa dấu
    )

    fun removeAccents(input: String): String {
        val temp = Normalizer.normalize(input, Normalizer.Form.NFD)
        return temp.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    /**
     * Chỉ bỏ dấu thanh (sắc, huyền, hỏi, ngã, nặng) nhưng vẫn giữ nguyên dấu mũ/móc (ă, â, đ, ê, ô, ơ, ư)
     * để tránh nhầm các từ khác nghĩa khi phân tích triệu chứng (VD: "đau" vs "đầu", "mắt" vs "mất").
     */
    fun removeToneMarksOnly(input: String): String {
        val nfd = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        val withoutTones = nfd.replace("[\\u0300\\u0301\\u0303\\u0309\\u0323]".toRegex(), "")
        return Normalizer.normalize(withoutTones, Normalizer.Form.NFC)
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    fun attach(editText: EditText) {
        editText.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false
            private var shouldProcess = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                shouldProcess = !isUpdating && count > before
            }

            override fun afterTextChanged(s: Editable?) {
                if (isUpdating || !shouldProcess || s == null || s.length < 2) return
                shouldProcess = false

                val cursor = editText.selectionStart
                if (cursor <= 1 || cursor > s.length) return

                val lastChar = s[cursor - 1].lowercaseChar()
                if (lastChar !in charArrayOf('d', 'a', 'e', 'o', 'w', 's', 'f', 'r', 'x', 'j', 'z')) {
                    return
                }

                var wordStart = cursor - 1
                while (wordStart > 0 && Character.isLetter(s[wordStart - 1])) {
                    wordStart--
                }
                val currentWord = s.subSequence(wordStart, cursor).toString()
                if (currentWord.length < 2) return

                val converted = convertTelexWord(currentWord)
                if (converted != currentWord) {
                    isUpdating = true
                    android.view.inputmethod.BaseInputConnection.removeComposingSpans(s)
                    s.replace(wordStart, cursor, converted)
                    val newCursor = (wordStart + converted.length).coerceIn(0, s.length)
                    editText.setSelection(newCursor)
                    isUpdating = false
                }
            }
        })
    }

    private fun isValidAfterVowelForHat(ch: Char): Boolean {
        val base = getBaseAndTone(ch)?.first ?: ch.lowercaseChar()
        return base in charArrayOf(
            'c', 'g', 'h', 'm', 'n', 'p', 't',
            'i', 'u', 'y', 'o', 'e'
        )
    }

    private fun getBaseAndTone(ch: Char): Pair<Char, Int>? {
        val lower = ch.lowercaseChar()
        for ((base, variants) in vowelTable) {
            val idx = variants.indexOf(lower)
            if (idx >= 0) {
                return Pair(base, idx)
            }
        }
        return null
    }

    private fun makeVowel(base: Char, tone: Int, isUpper: Boolean): Char {
        val variants = vowelTable[base] ?: return base
        val out = variants[tone.coerceIn(0, 5)]
        return if (isUpper) out.uppercaseChar() else out
    }

    fun convertTelexWord(word: String): String {
        if (word.length < 2) return word
        val lowerWord = word.lowercase()
        if (lowerWord[0] in charArrayOf('f', 'j', 'w', 'z')) return word
        if (lowerWord[0] == 'p' && lowerWord[1] != 'h') return word

        val lastChar = word.last()
        val lowerLast = lastChar.lowercaseChar()
        val prefix = word.dropLast(1)

        if (lowerLast == 'd') {
            if (prefix.endsWith("d", ignoreCase = true)) {
                val dChar = prefix.last()
                return prefix.dropLast(1) + (if (dChar.isUpperCase()) 'Đ' else 'đ')
            }
            if (prefix.endsWith("đ", ignoreCase = true)) {
                val dChar = prefix.last()
                return prefix.dropLast(1) + (if (dChar.isUpperCase()) "Dd" else "dd")
            }
            if (prefix.startsWith("d", ignoreCase = true) && prefix.length <= 5) {
                val dChar = prefix.first()
                return (if (dChar.isUpperCase()) 'Đ' else 'đ') + prefix.substring(1)
            }
        }

        if (lowerLast in charArrayOf('a', 'e', 'o')) {
            val targetBase = lowerLast
            val hatBase = when (targetBase) {
                'a' -> 'â'
                'e' -> 'ê'
                else -> 'ô'
            }
            val lastPrefixInfo = getBaseAndTone(prefix.last())
            if (lastPrefixInfo != null && lastPrefixInfo.first == hatBase) {
                val sb = StringBuilder(prefix)
                sb.setCharAt(prefix.lastIndex, makeVowel(targetBase, lastPrefixInfo.second, prefix.last().isUpperCase()))
                return sb.toString() + lastChar
            }
            for (i in prefix.indices.reversed()) {
                val info = getBaseAndTone(prefix[i])
                if (info != null && info.first == targetBase) {
                    val betweenValid = ((i + 1) until prefix.length).all { isValidAfterVowelForHat(prefix[it]) }
                    if (betweenValid) {
                        val sb = StringBuilder(prefix)
                        sb.setCharAt(i, makeVowel(hatBase, info.second, prefix[i].isUpperCase()))
                        return sb.toString()
                    }
                    break
                }
            }
        }

        if (lowerLast == 'w') {
            val lastPrefixInfo = getBaseAndTone(prefix.last())
            if (lastPrefixInfo != null && lastPrefixInfo.first in charArrayOf('ă', 'ơ', 'ư')) {
                val reverted = when (lastPrefixInfo.first) {
                    'ă' -> 'a'
                    'ơ' -> 'o'
                    else -> 'u'
                }
                val sb = StringBuilder(prefix)
                sb.setCharAt(prefix.lastIndex, makeVowel(reverted, lastPrefixInfo.second, prefix.last().isUpperCase()))
                return sb.toString() + lastChar
            }
            val sb = StringBuilder(prefix)
            for (i in 0 until sb.length - 1) {
                val info1 = getBaseAndTone(sb[i])
                val info2 = getBaseAndTone(sb[i + 1])
                if (info1 != null && info2 != null &&
                    (info1.first == 'u' || info1.first == 'ư') &&
                    (info2.first == 'o' || info2.first == 'ơ')
                ) {
                    sb.setCharAt(i, makeVowel('ư', info1.second, sb[i].isUpperCase()))
                    sb.setCharAt(i + 1, makeVowel('ơ', info2.second, sb[i + 1].isUpperCase()))
                    return sb.toString()
                }
            }
            for (i in sb.indices.reversed()) {
                val info = getBaseAndTone(sb[i]) ?: continue
                val newBase = when (info.first) {
                    'a' -> 'ă'
                    'o' -> 'ơ'
                    'u' -> 'ư'
                    else -> null
                }
                if (newBase != null) {
                    sb.setCharAt(i, makeVowel(newBase, info.second, sb[i].isUpperCase()))
                    return sb.toString()
                }
            }
        }

        val toneIndex = toneKeys[lowerLast] ?: return word
        val targetIndex = findTargetVowelIndex(prefix)
        if (targetIndex < 0) return word

        val currentTargetInfo = getBaseAndTone(prefix[targetIndex]) ?: return word
        val sb = StringBuilder(prefix)
        if (toneIndex != 0 && currentTargetInfo.second == toneIndex) {
            sb.setCharAt(targetIndex, makeVowel(currentTargetInfo.first, 0, prefix[targetIndex].isUpperCase()))
            return sb.toString() + lastChar
        }

        for (i in sb.indices) {
            val info = getBaseAndTone(sb[i]) ?: continue
            val newTone = if (i == targetIndex) toneIndex else 0
            sb.setCharAt(i, makeVowel(info.first, newTone, sb[i].isUpperCase()))
        }
        return sb.toString()
    }

    private fun findTargetVowelIndex(word: String): Int {
        val vowelPositions = mutableListOf<Int>()
        for (i in word.indices) {
            val c = word[i]
            val info = getBaseAndTone(c) ?: continue
            if (info.first == 'u' && i > 0 && word[i - 1].lowercaseChar() == 'q') continue
            if (info.first == 'i' && i > 0 && word[i - 1].lowercaseChar() == 'g' &&
                i + 1 < word.length && getBaseAndTone(word[i + 1]) != null
            ) continue
            vowelPositions.add(i)
        }
        if (vowelPositions.isEmpty()) return -1

        var specialPos = -1
        for (pos in vowelPositions) {
            val base = getBaseAndTone(word[pos])?.first ?: continue
            if (base in charArrayOf('ă', 'â', 'ê', 'ô', 'ơ', 'ư')) {
                specialPos = pos
            }
        }
        if (specialPos >= 0) return specialPos

        return when (vowelPositions.size) {
            1 -> vowelPositions[0]
            2 -> {
                val lastVowelPos = vowelPositions.last()
                if (lastVowelPos < word.length - 1) vowelPositions[1] else vowelPositions[0]
            }
            else -> vowelPositions[1]
        }
    }
}
