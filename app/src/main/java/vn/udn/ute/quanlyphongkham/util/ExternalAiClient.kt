package vn.udn.ute.quanlyphongkham.util

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ExternalAiTriageResponse(
    val departmentName: String,
    val priority: Int,
    val confidence: Int,
    val summary: String,
    val advice: String,
    val isMedicalSymptom: Boolean = true
)

data class ExternalAiCallResult(
    val response: ExternalAiTriageResponse? = null,
    val errorMessage: String? = null
)

/**
 * Kết nối trực tiếp tới các API AI trực tuyến (Groq Llama 3.3 70B, Google Gemini kèm fallback model, hoặc OpenAI-Compatible).
 * Chạy trên Background Thread; nếu chưa có key hoặc mất mạng sẽ trả lỗi nhẹ để fallback về HealthMate AI nội bộ.
 */
object ExternalAiClient {

    fun analyzeSymptomOnline(
        provider: String,
        apiKey: String,
        modelName: String,
        customEndpoint: String,
        symptomText: String,
        availableDepartments: List<String>
    ): ExternalAiCallResult {
        if (apiKey.isBlank()) {
            return ExternalAiCallResult(errorMessage = "Chưa nhập API Key.")
        }
        return when (provider) {
            AiSettingsManager.PROVIDER_GEMINI -> {
                val primary = analyzeWithGemini(apiKey, modelName, symptomText, availableDepartments)
                if (primary.response != null || modelName.equals("gemini-2.0-flash", ignoreCase = true)) {
                    primary
                } else {
                    analyzeWithGemini(apiKey, "gemini-2.0-flash", symptomText, availableDepartments)
                }
            }
            AiSettingsManager.PROVIDER_OPENAI_COMPAT -> analyzeWithOpenAiCompatible(
                endpointUrl = customEndpoint.ifBlank { "https://openrouter.ai/api/v1/chat/completions" },
                apiKey = apiKey,
                modelName = modelName.ifBlank { "openai/gpt-4o-mini" },
                symptomText = symptomText,
                availableDepartments = availableDepartments
            )
            else -> analyzeWithOpenAiCompatible(
                endpointUrl = "https://api.groq.com/openai/v1/chat/completions",
                apiKey = apiKey,
                modelName = modelName.ifBlank { "llama-3.3-70b-versatile" },
                symptomText = symptomText,
                availableDepartments = availableDepartments
            )
        }
    }

    private fun buildMedicalPrompt(symptomText: String, availableDepartments: List<String>): String {
        val deptListText = availableDepartments.joinToString(", ")
        return """
            Bạn là bác sĩ điều phối phân loại triệu chứng (Medical Triage AI) của phòng khám HealthMate.
            Danh sách chuyên khoa hiện có của phòng khám: [$deptListText].
            Người bệnh nhập nội dung: "$symptomText".

            Quy tắc bắt buộc:
            1. Nếu nội dung vô nghĩa (ký tự ngẫu nhiên, tiếng lóng sai chính tả không rõ bộ phận như "đau đuýt"), toàn số, lời chào, hoặc chỉ nói chung chung "đau" không rõ vị trí -> đặt "isMedicalSymptom": false và "departmentName": "INVALID".
            2. Chỉ chọn đúng 1 chuyên khoa phù hợp nhất về mặt y khoa trong [$deptListText] (VD: đau hậu môn/trĩ/ruột thừa/chấn thương -> Ngoại khoa; đau dạ dày/ợ chua -> Tiêu hóa; mờ mắt/đau mắt -> Mắt...).

            Trả về DUY NHẤT một JSON hợp lệ (không bọc ```json) gồm 6 trường:
            {
              "isMedicalSymptom": <true hoặc false>,
              "departmentName": "<tên CHÍNH XÁC một chuyên khoa trong danh sách trên, hoặc 'INVALID'>",
              "priority": <số nguyên 1..5 với 5=Cấp cứu, 4=Khẩn cấp, 3=Cần khám sớm, 2=Khám định kỳ, 1=Theo dõi>,
              "confidence": <số nguyên 75..99, hoặc 0 nếu INVALID>,
              "summary": "<nhận định sơ bộ ngắn gọn tiếng Việt (tối đa 18 từ) -> Tên khoa>",
              "advice": "<3 gạch đầu dòng '• ...' lời khuyên sơ cứu/chăm sóc hoặc yêu cầu mô tả lại triệu chứng>"
            }
        """.trimIndent()
    }

    private fun parseAiJsonOutput(
        textOut: String,
        availableDepartments: List<String>,
        fallbackTitle: String
    ): ExternalAiCallResult {
        if (textOut.isEmpty()) {
            return ExternalAiCallResult(errorMessage = "AI không trả về nội dung phân tích.")
        }
        val cleanedJson = textOut
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val parsed = JSONObject(cleanedJson)
        val isMedical = parsed.optBoolean("isMedicalSymptom", true)
        val rawDept = parsed.optString("departmentName", "").replace("Khoa ", "").trim()
        if (!isMedical || rawDept.equals("INVALID", ignoreCase = true) || rawDept.isBlank()) {
            return ExternalAiCallResult(
                response = ExternalAiTriageResponse(
                    departmentName = "",
                    priority = 1,
                    confidence = 0,
                    summary = "Chưa nhận diện được triệu chứng y khoa hợp lệ",
                    advice = parsed.optString(
                        "advice",
                        "• Nội dung bạn nhập chưa mô tả rõ triệu chứng bệnh lý cụ thể.\n• Vui lòng ghi rõ vị trí đau và biểu hiện (VD: đau đầu, đau dạ dày, đau hậu môn, mờ mắt...) để AI phân tích chính xác."
                    ),
                    isMedicalSymptom = false
                )
            )
        }

        val matchedDept = availableDepartments.firstOrNull {
            VietnameseTelex.removeAccents(it) == VietnameseTelex.removeAccents(rawDept)
        } ?: availableDepartments.firstOrNull {
            VietnameseTelex.removeAccents(it).contains(VietnameseTelex.removeAccents(rawDept)) ||
                VietnameseTelex.removeAccents(rawDept).contains(VietnameseTelex.removeAccents(it))
        } ?: ""

        if (matchedDept.isEmpty()) {
            return ExternalAiCallResult(
                response = ExternalAiTriageResponse(
                    departmentName = "",
                    priority = 1,
                    confidence = 0,
                    summary = "Chưa xác định được chuyên khoa phù hợp",
                    advice = "• Vui lòng mô tả cụ thể hơn các triệu chứng bạn đang gặp phải.",
                    isMedicalSymptom = false
                )
            )
        }

        val priority = parsed.optInt("priority", 3).coerceIn(1, 5)
        val confidence = parsed.optInt("confidence", 90).coerceIn(70, 99)
        val summary = parsed.optString("summary", "$fallbackTitle → $matchedDept")
        val advice = parsed.optString(
            "advice",
            "• Theo dõi sát biểu hiện và đặt lịch khám chuyên khoa $matchedDept để bác sĩ kiểm tra trực tiếp."
        )

        return ExternalAiCallResult(
            response = ExternalAiTriageResponse(
                departmentName = matchedDept,
                priority = priority,
                confidence = confidence,
                summary = summary,
                advice = advice,
                isMedicalSymptom = true
            )
        )
    }

    private fun analyzeWithOpenAiCompatible(
        endpointUrl: String,
        apiKey: String,
        modelName: String,
        symptomText: String,
        availableDepartments: List<String>
    ): ExternalAiCallResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 15000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }

            val prompt = buildMedicalPrompt(symptomText, availableDepartments)
            val payload = JSONObject().apply {
                put("model", modelName)
                put("temperature", 0.1)
                put("response_format", JSONObject().put("type", "json_object"))
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", "You are a precise Vietnamese medical triage assistant. Output JSON only.")
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    })
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val rawBody = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (status !in 200..299) {
                return ExternalAiCallResult(errorMessage = "AI API trả mã lỗi $status")
            }

            val rootJson = JSONObject(rawBody)
            val textOut = rootJson.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()

            parseAiJsonOutput(textOut, availableDepartments, "Phân tích $modelName")
        } catch (e: Exception) {
            ExternalAiCallResult(errorMessage = "Lỗi kết nối AI ngoài: ${e.message ?: "Không xác định"}")
        } finally {
            conn?.disconnect()
        }
    }

    fun analyzeWithGemini(
        apiKey: String,
        modelName: String,
        symptomText: String,
        availableDepartments: List<String>
    ): ExternalAiCallResult {
        if (apiKey.isBlank()) {
            return ExternalAiCallResult(errorMessage = "Chưa nhập Gemini API Key.")
        }

        var conn: HttpURLConnection? = null
        return try {
            val safeModel = modelName.trim().ifBlank { "gemini-2.5-flash" }
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent?key=$apiKey"
            val url = URL(endpoint)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 15000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val prompt = buildMedicalPrompt(symptomText, availableDepartments)
            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", prompt))
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.1)
                    put("responseMimeType", "application/json")
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val rawBody = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }

            if (status !in 200..299) {
                return ExternalAiCallResult(errorMessage = "Gemini API trả mã lỗi $status")
            }

            val rootJson = JSONObject(rawBody)
            val candidates = rootJson.optJSONArray("candidates")
            val textOut = candidates
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .trim()

            parseAiJsonOutput(textOut, availableDepartments, "Phân tích Gemini AI")
        } catch (e: Exception) {
            ExternalAiCallResult(errorMessage = "Lỗi kết nối AI ngoài: ${e.message ?: "Không xác định"}")
        } finally {
            conn?.disconnect()
        }
    }
}

