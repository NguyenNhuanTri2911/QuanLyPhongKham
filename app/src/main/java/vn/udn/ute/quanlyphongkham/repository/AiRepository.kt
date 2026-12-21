package vn.udn.ute.quanlyphongkham.repository

import vn.udn.ute.quanlyphongkham.database.SqlServerManager
import vn.udn.ute.quanlyphongkham.model.AiAnalysisResult
import vn.udn.ute.quanlyphongkham.model.AiTrainingRule
import vn.udn.ute.quanlyphongkham.model.BacSi
import vn.udn.ute.quanlyphongkham.model.TuVanAI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Repository xử lý Trợ lý Y tế AI:
 * - Đọc bộ luật tri thức từ bảng dbo.AiTrainingRules trên SQL Server
 * - Chấm điểm từ khóa triệu chứng & phân loại mức độ ưu tiên (1-5)
 * - Gợi ý bác sĩ theo chuyên khoa từ bảng dbo.BacSi
 * - Lưu lịch sử tư vấn vào bảng dbo.TuVanAI trên SQL Server
 */
object AiRepository {

    private const val MIN_SCORE_THRESHOLD = 16

    private val nonMedicalFillers = setOf(
        "alo", "hello", "hi", "hey", "test", "testing", "abc", "abcd", "xyz",
        "ok", "okay", "oke", "uk", "khong", "khong co gi", "xin chao", "chao",
        "chao ban", "asd", "asdf", "qwe", "qwerty", "zxcv", "123", "1234", "12345",
        "dau", "nhuc", "moi", "benh", "kham", "om", "thuoc", "uong", "nguoi"
    )

    private val fallbackRules = mutableListOf(
        AiTrainingRule(
            "R_DB_001", "Đau đầu dữ dội + cứng gáy + sốt cao / đột quỵ → Thần kinh", "dau_dau_cung_gay",
            "đau đầu dữ dội, cứng gáy, cổ cứng, sợ ánh sáng, yếu nửa người, liệt nửa người, méo miệng, nói đớ, ngất xỉu, co giật, động kinh, đột quỵ, tai biến",
            "Thần kinh", 96, 5,
            "• CẢNH BÁO CẤP CỨU: Nếu kèm yếu liệt, méo miệng hoặc cứng gáy sốt cao, hãy đến ngay cấp cứu hoặc gọi 115\n• Nằm nghỉ ngơi tuyệt đối nơi yên tĩnh, tránh ánh sáng mạnh\n• Không tự ý uống thuốc giảm đau mạnh trước khi bác sĩ kiểm tra"
        ),
        AiTrainingRule(
            "R_DB_002", "Tức ngực + khó thở + tim đập nhanh + huyết áp → Tim mạch", "tuc_nguc_vai_trai",
            "đau thắt ngực, tức ngực, đau ngực, ép ngực, lan vai trái, vã mồ hôi lạnh, tim đập nhanh, đánh trống ngực, hồi hộp, loạn nhịp tim, cao huyết áp, tăng huyết áp, tụt huyết áp, huyết áp cao, suy tim, hở van tim, mạch vành, nhồi máu cơ tim, thiếu máu cơ tim",
            "Tim mạch", 98, 5,
            "• CẢNH BÁO KHẨN CẤP: Ngồi hoặc nằm nghỉ ngơi ngay, nới lỏng cổ áo, tránh gắng sức\n• Đo ngay huyết áp và nhịp tim; gọi 115 nếu đau thắt ngực kéo dài trên 10 phút\n• Khám chuyên khoa Tim mạch để đo điện tâm đồ (ECG) và siêu âm tim"
        ),
        AiTrainingRule(
            "R_DB_003", "Đau đầu nhẹ + mất ngủ + chóng mặt + tiền đình → Thần kinh", "dau_dau_mat_ngu",
            "đau đầu, nhức đầu, đau nửa đầu, tiền đình, rối loạn tiền đình, chóng mặt, hoa mắt chóng mặt, quay cuồng, mất ngủ, khó ngủ, ngủ không sâu giấc, stress, căng thẳng thần kinh, lo âu, trầm cảm, tê bì chân tay, run tay, hay quên, suy nhược thần kinh, đau dây thần kinh",
            "Thần kinh", 91, 3,
            "• Nghỉ ngơi nơi thoáng mát, hạn chế dùng cà phê, thiết bị điện tử trước khi ngủ 1 giờ\n• Đứng lên ngồi xuống từ từ để tránh tụt huyết áp tư thế gây chóng mặt\n• Đặt lịch khám khoa Thần kinh để đánh giá giấc ngủ và tuần hoàn não"
        ),
        AiTrainingRule(
            "R_DB_004", "Ho + đau họng + viêm xoang + ù tai + sổ mũi → Tai Mũi Họng", "ho_dau_hong_tmh",
            "ho, ho có đờm, ho khan, ho kéo dài, đau họng, rát họng, viêm họng, nuốt vướng, nuốt đau, viêm amidan, sổ mũi, nghẹt mũi, chảy nước mũi, hắt hơi, viêm mũi dị ứng, viêm xoang, đau nhức mũi trán, ù tai, đau tai, viêm tai giữa, chảy mủ tai, nghe kém, chảy máu cam, khàn tiếng, mất tiếng",
            "Tai Mũi Họng", 92, 3,
            "• Súc miệng và rửa mũi bằng nước muối sinh lý ấm 2–3 lần/ngày\n• Đeo khẩu trang, giữ ấm vùng cổ, uống nhiều nước ấm và tránh đồ uống lạnh\n• Khám chuyên khoa Tai Mũi Họng để nội soi họng – xoang – tai chính xác"
        ),
        AiTrainingRule(
            "R_DB_005", "Đau bụng + dạ dày + ợ chua + tiêu hóa → Tiêu hóa", "dau_thuong_vi_o_chua",
            "đau bụng, đau thượng vị, đau dạ dày, viêm dạ dày, viêm loét dạ dày, đau bao tử, ợ hơi, ợ chua, trào ngược, trào ngược dạ dày, buồn nôn, nôn ói, ói mửa, tiêu chảy, ngộ độc thực phẩm, đi ngoài phân lỏng, táo bón, đầy hơi, chướng bụng, khó tiêu, ăn không tiêu, đi cầu ra máu, bệnh trĩ, đau gan, viêm gan, men gan cao, vàng da, đại tràng, viêm đại tràng",
            "Tiêu hóa", 92, 3,
            "• Ăn uống chia nhỏ bữa, ưu tiên thức ăn mềm ấm, tránh đồ cay nóng, chua, rượu bia và cà phê\n• Không nằm ngay sau khi ăn trong vòng 2 giờ\n• Khám chuyên khoa Tiêu hóa để siêu âm ổ bụng hoặc nội soi kiểm tra"
        ),
        AiTrainingRule(
            "R_DB_006", "Đau xương khớp + vai gáy + cột sống + gout → Cơ Xương Khớp", "viem_khop_vai_gay",
            "đau nhức xương khớp, đau xương khớp, viêm khớp, sưng khớp, cứng khớp, cứng khớp buổi sáng, đau đầu gối, đau khớp gối, đau mỏi vai gáy, cổ vai gáy, đau lưng, đau thắt lưng, thoát vị đĩa đệm, đau thần kinh tọa, thoái hóa khớp, thoái hóa cột sống, gout, gút, loãng xương, đau gót chân, chuột rút, căng cơ, đau cơ",
            "Cơ Xương Khớp", 91, 3,
            "• Hạn chế mang vác nặng, giữ tư thế ngồi làm việc thẳng lưng và nghỉ giải lao mỗi 45 phút\n• Chườm ấm vùng cơ khớp đau mỏi (tránh xoa bóp mạnh nếu khớp đang sưng nóng)\n• Khám chuyên khoa Cơ Xương Khớp để chụp X-quang hoặc đo mật độ xương"
        ),
        AiTrainingRule(
            "R_DB_007", "Chấn thương + hậu môn trực tràng + ruột thừa + sỏi → Ngoại khoa", "chan_thuong_ngoai_khoa",
            "gãy xương, gãy tay, gãy chân, trật khớp, bong gân nặng, té ngã, tai nạn, vết thương hở, chảy máu không cầm, khâu vết thương, bỏng nặng, áp xe, u bướu, khối u, hạch to, đau bụng dưới phải, đau hố chậu phải, viêm ruột thừa, đau ruột thừa, sỏi thận, sỏi mật, thoát vị bẹn, tiểu ra máu, sa búi trĩ, búi trĩ, trĩ nội, trĩ ngoại, đau hậu môn, đau vùng hậu môn, rát hậu môn, ngứa hậu môn, chảy máu hậu môn, nứt kẽ hậu môn, áp xe hậu môn, rò hậu môn, lòi dom, đau đít, đau tinh hoàn",
            "Ngoại khoa", 94, 4,
            "• Sơ cứu hoặc vệ sinh nhẹ vùng tổn thương bằng nước ấm/dung dịch sát khuẩn dịu nhẹ, tránh rặn mạnh hoặc tự ý đắp lá\n• Tuyệt đối không tự nắn chỉnh khớp hay tự ý cắt/bôi thuốc không rõ nguồn gốc\n• Khám ngay chuyên khoa Ngoại khoa để bác sĩ thăm khám trực tiếp và xử lý kịp thời"
        ),
        AiTrainingRule(
            "R_DB_008", "Khám thai + kinh nguyệt + đau bụng dưới nữ → Sản phụ khoa", "san_phu_khoa",
            "mang thai, có bầu, thai kỳ, siêu âm thai, khám thai, trễ kinh, chậm kinh, rối loạn kinh nguyệt, kinh nguyệt không đều, đau bụng kinh, rong kinh, băng huyết, đau bụng dưới, khí hư, huyết trắng, ngứa vùng kín, viêm phụ khoa, khám phụ khoa, sau sinh, tắc tia sữa, u nang buồng trứng, u xơ tử cung",
            "Sản phụ khoa", 93, 4,
            "• Theo dõi kỹ chu kỳ kinh nguyệt hoặc cử động thai, tránh vận động nặng\n• Giữ vệ sinh vùng kín sạch sẽ bằng dung dịch dịu nhẹ, không tự ý thụt rửa sâu\n• Đặt lịch khám với bác sĩ chuyên khoa Sản phụ khoa để siêu âm và kiểm tra"
        ),
        AiTrainingRule(
            "R_DB_009", "Ngứa da + nổi mẩn + dị ứng + mụn + nấm → Da liễu", "man_do_ngua_da",
            "nổi mẩn đỏ, nổi mẩn, mẩn ngứa, ngứa da, phát ban, mề đay, dị ứng da, viêm da, viêm da cơ địa, chàm, eczema, tổ đỉa, vảy nến, zona, giời leo, thủy đậu, mụn trứng cá, mụn viêm, rụng tóc, hói đầu, nấm da, nấm móng, lang ben, hắc lào, bong tróc da, khô nứt da",
            "Da liễu", 91, 2,
            "• Tránh cào gãi làm trầy xước và bội nhiễm vùng da tổn thương\n• Ngưng mỹ phẩm/chất tẩy rửa nghi gây kích ứng; giữ da sạch thoáng\n• Không tự ý bôi thuốc chứa Corticoid kéo dài, hãy khám bác sĩ Da liễu"
        ),
        AiTrainingRule(
            "R_DB_010", "Mờ mắt + đau mắt đỏ + cộm mắt + khúc xạ → Mắt", "mo_mat_nhuc_mat",
            "mờ mắt, mắt mờ, nhìn mờ, nhức mắt, đau mắt, đau nhức hốc mắt, đỏ mắt, đau mắt đỏ, viêm kết mạc, chảy nước mắt, ghèn mắt, ngứa mắt, cộm mắt, dị vật mắt, nhìn đôi, giảm thị lực, cận thị, viễn thị, loạn thị, lẹo mắt, chắp mắt, khô mắt, glocom, đục thủy tinh thể",
            "Mắt", 93, 4,
            "• Không dụi mắt bằng tay, tháo kính áp tròng nếu đang đeo\n• Rửa mắt nhẹ nhàng bằng nước muối sinh lý chuyên dụng nhỏ mắt (NaCl 0.9%)\n• Đến khám chuyên khoa Mắt để đo thị lực và soi đáy mắt"
        ),
        AiTrainingRule(
            "R_DB_011", "Trẻ em / bé sốt cao + ho + quấy khóc + biếng ăn → Nhi khoa", "benh_ly_nhi_khoa",
            "trẻ sốt, bé sốt, con sốt, trẻ bị sốt, bé bị sốt, trẻ ho, bé ho, bé nôn trớ, trẻ tiêu chảy, bé tiêu chảy, bé biếng ăn, trẻ biếng ăn, quấy khóc, tay chân miệng, phát ban ở trẻ, trẻ sơ sinh, trẻ nhỏ sốt",
            "Nhi khoa", 95, 5,
            "• Theo dõi thân nhiệt bé mỗi 2 giờ, nới rộng quần áo, lau ấm và bù điện giải Oresol\n• Đưa trẻ đến khám bác sĩ Nhi khoa ngay nếu sốt trên 39°C, co giật, thở nhanh hoặc li bì\n• Không tự ý cho trẻ uống kháng sinh khi chưa có chỉ định của bác sĩ"
        ),
        AiTrainingRule(
            "R_DB_012", "Sốt + cảm cúm + hô hấp dưới + tiểu đường + tổng quát → Nội khoa", "noi_tong_quat",
            "sốt, sốt cao, sốt nhẹ, cảm cúm, cảm lạnh, sốt xuất huyết, viêm phổi, viêm phế quản, hen suyễn, khó thở, ớn lạnh, đau mỏi người, mệt mỏi, suy nhược, uể oải, tiểu đường, đái tháo đường, đường huyết cao, mỡ máu cao, khát nước nhiều, tiểu nhiều, tiểu đêm, tiểu buốt, tiểu rắt, sụt cân nhanh, khám tổng quát, xét nghiệm máu",
            "Nội khoa", 90, 3,
            "• Nghỉ ngơi đầy đủ, bù nước điện giải ấm và đo thân nhiệt định kỳ\n• Nếu sốt cao trên 38.5°C kéo dài quá 48 giờ hoặc khó thở tăng dần, cần đi khám ngay\n• Đặt lịch khám tại khoa Nội khoa để bác sĩ thăm khám lâm sàng và chỉ định xét nghiệm"
        ),
        AiTrainingRule(
            "R_DB_013", "Đau răng + sưng lợi + sâu răng + nhiệt miệng → Tai Mũi Họng", "rang_mieng",
            "đau răng, nhức răng, sâu răng, răng khôn, sưng nướu, sưng lợi, viêm nướu, chảy máu chân răng, nhiệt miệng, lở miệng, hôi miệng",
            "Tai Mũi Họng", 87, 2,
            "• Súc miệng nhẹ bằng nước muối ấm, chườm mát bên ngoài má nếu bị sưng\n• Tránh nhai đồ quá cứng, quá nóng hoặc quá lạnh bên hàm bị đau\n• Đến cơ sở y tế để bác sĩ kiểm tra vùng răng hàm – khoang miệng"
        )
    )

    private val fallbackHistory = mutableListOf<TuVanAI>()

    /**
     * Lấy toàn bộ bộ quy tắc AI từ bảng dbo.AiTrainingRules trên SQL Server.
     */
    fun getAllRules(): List<AiTrainingRule> {
        val sql = "SELECT * FROM dbo.AiTrainingRules ORDER BY priority DESC"
        val dbRules = SqlServerManager.executeQuery(sql) { rs ->
            AiTrainingRule(
                ruleId = rs.getString("rule_id") ?: "",
                ruleName = rs.getString("rule_name") ?: "",
                symptomId = rs.getString("symptom_id") ?: "",
                symptomKeywords = rs.getString("symptom_keywords") ?: "",
                departmentName = rs.getString("department_name") ?: "Nội khoa",
                confidence = rs.getInt("confidence"),
                priority = rs.getInt("priority"),
                advice = rs.getString("advice") ?: ""
            )
        }
        return dbRules.ifEmpty { fallbackRules }
    }

    fun addRule(ruleName: String, keywords: String, departmentName: String, priority: Int, advice: String): Boolean {
        val newId = "R_CUSTOM_${fallbackRules.size + 1}"
        val cleanDept = departmentName.replace("Khoa ", "").trim()
        val sql = """
            INSERT INTO dbo.AiTrainingRules (rule_id, rule_name, symptom_id, symptom_keywords, department_name, confidence, priority, advice)
            VALUES (?, ?, ?, ?, ?, 90, ?, ?)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(
            sql,
            listOf(newId, ruleName, newId.lowercase(), keywords, cleanDept, priority, advice)
        )
        if (affected == 0) {
            fallbackRules.add(
                0,
                AiTrainingRule(
                    ruleId = newId,
                    ruleName = ruleName,
                    symptomId = newId.lowercase(),
                    symptomKeywords = keywords,
                    departmentName = cleanDept,
                    confidence = 90,
                    priority = priority,
                    advice = advice
                )
            )
        }
        return true
    }

    /**
     * Kiểm tra chuỗi nhập có phải mô tả hợp lệ (không phải ký tự rác, toàn số, chuỗi lặp hay câu chào).
     */
    fun isValidSymptomInput(rawText: String): Boolean {
        val cleaned = rawText.trim().replace("\\s+".toRegex(), " ")
        if (cleaned.length < 3) return false

        val lettersOnly = cleaned.filter { it.isLetter() }
        if (lettersOnly.length < 2) return false

        val unaccented = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(cleaned)
        if (unaccented in nonMedicalFillers) return false

        // Loại bỏ chuỗi lặp ký tự kiểu "aaaaa", "kkkkkk" hoặc chỉ gồm <= 2 ký tự lặp lại
        if (Regex("(.)\\1{3,}").containsMatchIn(unaccented.replace(" ", ""))) return false
        val distinctChars = unaccented.replace(" ", "").toSet()
        if (unaccented.replace(" ", "").length >= 4 && distinctChars.size <= 2) return false

        // Yêu cầu ít nhất 1 từ có chứa nguyên âm và không phải chuỗi phụ âm gõ bừa (4+ phụ âm liên tiếp)
        val vowelPattern = Regex("[aeiouyàáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹ]")
        val consonantMashPattern = Regex("[bcdfghjklmnpqrstvwxz]{4,}")
        val words = cleaned.lowercase().split(Regex("[\\s.,;!?/]+")).filter { it.isNotEmpty() }
        return words.any { w ->
            val unaccentedWord = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(w)
            w.length >= 2 && vowelPattern.containsMatchIn(w) && !consonantMashPattern.containsMatchIn(unaccentedWord)
        }
    }

    private fun buildUnrecognizedResult(reasonHint: String): AiAnalysisResult {
        return AiAnalysisResult(
            ruleName = "Chưa nhận diện được triệu chứng y khoa hợp lệ",
            recommendedDepartment = "",
            confidence = 0,
            priority = 1,
            advice = reasonHint,
            matchedKeywords = emptyList(),
            suggestedDoctors = emptyList(),
            engineSource = "HealthMate Triage AI v2 (Kiểm lọc đầu vào)",
            isRecognized = false
        )
    }

    private fun containsWholePhrase(text: String, phrase: String): Boolean {
        if (phrase.isBlank()) return false
        return Regex("(^|\\s|[.,;!?/()])${Regex.escape(phrase)}($|\\s|[.,;!?/()])").containsMatchIn(text)
    }

    /**
     * Phân tích triệu chứng chính xác:
     * - Kiểm lọc đầu vào vô nghĩa trước khi chấm điểm
     * - Tách tầng có dấu / giữ dấu mũ (ă, â, đ, ê, ô, ơ, ư) / không dấu theo ranh giới từ
     * - Chọn chuyên khoa theo điểm khớp thực tế (không cộng thiên lệch priority vào điểm chọn khoa)
     */
    fun analyzeSymptoms(symptomText: String, patientPhone: String): AiAnalysisResult {
        if (!isValidSymptomInput(symptomText)) {
            return buildUnrecognizedResult(
                "• Nội dung bạn vừa nhập chưa phải mô tả triệu chứng sức khỏe hợp lệ (VD: ký tự ngẫu nhiên, toàn số hoặc lời chào).\n" +
                    "• Vui lòng mô tả cụ thể biểu hiện bạn đang gặp (VD: \"đau đầu chóng mặt\", \"đau thượng vị ợ chua\", \"ho kéo dài đau họng\")."
            )
        }

        val normalizedInput = symptomText.lowercase().replace("\\s+".toRegex(), " ").trim()
        val toneStrippedInput = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeToneMarksOnly(symptomText)
        val unaccentedInput = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(symptomText)
        val inputHasAccents = normalizedInput != unaccentedInput
        val toneStrippedWords = toneStrippedInput.split(Regex("[\\s.,;!?/()]+")).filter { it.isNotEmpty() }.toSet()
        val inputWords = unaccentedInput.split(Regex("[\\s.,;!?/()]+")).filter { it.isNotEmpty() }.toSet()
        val rules = getAllRules()

        var bestRule: AiTrainingRule? = null
        var bestScore = 0
        var bestMatchedKeywords = listOf<String>()

        for (rule in rules) {
            val keywords = rule.symptomKeywords
                .split(",")
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }

            val matched = mutableListOf<String>()
            var score = 0

            for (kw in keywords) {
                val toneStrippedKw = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeToneMarksOnly(kw)
                val toneKwWords = toneStrippedKw.split(" ").filter { it.isNotEmpty() }
                val unaccentedKw = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(kw)
                val kwWords = unaccentedKw.split(" ").filter { it.isNotEmpty() }

                val exactPhraseAccented = containsWholePhrase(normalizedInput, kw)
                val exactPhraseToneStripped = containsWholePhrase(toneStrippedInput, toneStrippedKw)
                val exactPhraseUnaccented = !inputHasAccents && containsWholePhrase(unaccentedInput, unaccentedKw)

                when {
                    exactPhraseAccented -> {
                        matched.add(kw)
                        score += when {
                            kwWords.size >= 3 -> 60
                            kwWords.size == 2 -> 42
                            else -> 22
                        }
                    }
                    exactPhraseToneStripped -> {
                        matched.add(kw)
                        score += when {
                            kwWords.size >= 3 -> 50
                            kwWords.size == 2 -> 35
                            else -> 18
                        }
                    }
                    exactPhraseUnaccented -> {
                        matched.add(kw)
                        score += when {
                            kwWords.size >= 3 -> 36
                            kwWords.size == 2 -> 24
                            else -> 10
                        }
                    }
                    toneKwWords.size >= 2 -> {
                        // Chỉ ghép từ rời rạc khi người dùng có đủ các từ phân biệt dấu mũ/móc (tránh "đau" ăn nhầm "đầu")
                        val distinctToneTokens = toneKwWords.filter { it.length >= 2 }.distinct()
                        val distinctUnaccentedTokens = kwWords.filter { it.length >= 2 }.distinct()
                        val toneMatched = distinctToneTokens.size >= 2 &&
                            distinctToneTokens.all { tok -> toneStrippedWords.contains(tok) }
                        val unaccentedMatched = !inputHasAccents &&
                            distinctUnaccentedTokens.size >= 2 &&
                            inputWords.size >= distinctUnaccentedTokens.size &&
                            distinctUnaccentedTokens.all { tok -> inputWords.contains(tok) }
                        if (toneMatched || unaccentedMatched) {
                            matched.add(kw)
                            score += 18
                        }
                    }
                }
            }

            if (matched.isNotEmpty()) {
                val isBetter = score > bestScore ||
                    (score == bestScore && bestRule != null && rule.priority > bestRule.priority)
                if (isBetter) {
                    bestScore = score
                    bestRule = rule
                    bestMatchedKeywords = matched.distinct()
                }
            }
        }

        if (bestRule == null || bestScore < MIN_SCORE_THRESHOLD) {
            return buildUnrecognizedResult(
                "• Hệ thống chưa tìm thấy triệu chứng y khoa rõ ràng trong câu mô tả \"$symptomText\".\n" +
                    "• Gợi ý: Hãy nêu rõ vị trí đau (đầu, ngực, bụng, mắt, tai, khớp...) hoặc biểu hiện chính (sốt, ho, ngứa da, mất ngủ...), hoặc bấm ⚙️ để bật Gemini AI phân tích câu phức tạp."
            )
        }

        val cleanDept = bestRule.departmentName.replace("Khoa ", "").trim()
        val suggestedDoctors = findDoctorsForDepartment(cleanDept)
        val calculatedConfidence = minOf(98, maxOf(bestRule.confidence, 78 + bestMatchedKeywords.size * 5))

        if (patientPhone.isNotBlank()) {
            saveHistory(
                TuVanAI(
                    soDienThoaiBn = patientPhone,
                    trieuChungNhap = symptomText,
                    chuyenKhoaGoiY = cleanDept,
                    doTinCay = calculatedConfidence,
                    mucDoUuTien = bestRule.priority,
                    loiKhuyen = bestRule.advice
                )
            )
        }

        return AiAnalysisResult(
            ruleName = bestRule.ruleName,
            recommendedDepartment = cleanDept,
            confidence = calculatedConfidence,
            priority = bestRule.priority,
            advice = bestRule.advice,
            matchedKeywords = bestMatchedKeywords,
            suggestedDoctors = suggestedDoctors,
            engineSource = "HealthMate Triage AI v2 (Đã tối ưu)",
            isRecognized = true
        )
    }

    fun buildResultFromExternalAi(
        symptomText: String,
        patientPhone: String,
        external: vn.udn.ute.quanlyphongkham.util.ExternalAiTriageResponse
    ): AiAnalysisResult {
        if (!external.isMedicalSymptom || external.departmentName.isBlank()) {
            return buildUnrecognizedResult(external.advice)
        }

        val cleanDept = external.departmentName.replace("Khoa ", "").trim()
        val suggestedDoctors = findDoctorsForDepartment(cleanDept)

        if (patientPhone.isNotBlank()) {
            saveHistory(
                TuVanAI(
                    soDienThoaiBn = patientPhone,
                    trieuChungNhap = symptomText,
                    chuyenKhoaGoiY = cleanDept,
                    doTinCay = external.confidence,
                    mucDoUuTien = external.priority,
                    loiKhuyen = external.advice
                )
            )
        }

        return AiAnalysisResult(
            ruleName = external.summary,
            recommendedDepartment = cleanDept,
            confidence = external.confidence,
            priority = external.priority,
            advice = external.advice,
            matchedKeywords = emptyList(),
            suggestedDoctors = suggestedDoctors,
            engineSource = "Gemini AI trực tuyến",
            isRecognized = true
        )
    }

    private fun findDoctorsForDepartment(cleanDept: String): List<BacSi> {
        return PatientRepository.getDoctorsByDepartment(cleanDept).take(3)
    }

    fun getAllHistory(): List<TuVanAI> = fallbackHistory.toList()

    /**
     * Lưu bản ghi tư vấn AI vào bảng dbo.TuVanAI trên SQL Server.
     */
    fun saveHistory(item: TuVanAI) {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val sql = """
            INSERT INTO dbo.TuVanAI 
            (so_dien_thoai_bn, trieu_chung_nhap, chuyen_khoa_goi_y, do_tin_cay, muc_do_uu_tien, loi_khuyen, ngay_tu_van)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(
            sql,
            listOf(
                item.soDienThoaiBn,
                item.trieuChungNhap,
                item.chuyenKhoaGoiY,
                item.doTinCay,
                item.mucDoUuTien,
                item.loiKhuyen,
                now
            )
        )
        if (affected == 0) {
            fallbackHistory.add(0, item.copy(maTuVan = fallbackHistory.size + 1, ngayTuVan = now))
        }
    }

    /**
     * Lấy danh sách lịch sử tư vấn AI của bệnh nhân từ bảng dbo.TuVanAI.
     */
    fun getHistoryByPhone(phone: String): List<TuVanAI> {
        val sql = "SELECT TOP 10 * FROM dbo.TuVanAI WHERE so_dien_thoai_bn = ? ORDER BY ma_tu_van DESC"
        val list = SqlServerManager.executeQuery(sql, listOf(phone)) { rs ->
            TuVanAI(
                maTuVan = rs.getInt("ma_tu_van"),
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                trieuChungNhap = rs.getString("trieu_chung_nhap") ?: "",
                chuyenKhoaGoiY = rs.getString("chuyen_khoa_goi_y") ?: "",
                doTinCay = rs.getInt("do_tin_cay"),
                mucDoUuTien = rs.getInt("muc_do_uu_tien"),
                loiKhuyen = rs.getString("loi_khuyen") ?: "",
                ngayTuVan = rs.getString("ngay_tu_van") ?: ""
            )
        }
        return list.ifEmpty { fallbackHistory.filter { it.soDienThoaiBn == phone } }
    }
}

