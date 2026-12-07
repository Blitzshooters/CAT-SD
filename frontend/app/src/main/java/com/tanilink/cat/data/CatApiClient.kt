package com.tanilink.cat.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.Color
import com.tanilink.cat.model.ExamSubject
import com.tanilink.cat.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object CatApiClient {

    var cacheDir: File? = null

    fun getCacheFile(key: String): File? {
        val dir = cacheDir ?: return null
        val cleanKey = key.replace("[^a-zA-Z0-9]".toRegex(), "_").takeLast(64)
        return File(dir, "img_$cleanKey.cache")
    }

    fun saveCachedImage(key: String, bytes: ByteArray) {
        val file = getCacheFile(key) ?: return
        try {
            file.writeBytes(bytes)
        } catch (_: Exception) {}
    }

    data class LoginResult(
        val name: String,
        val token: String,
        val isAdmin: Boolean,
        val nomorInduk: String,
        val avatar: String,
        val grade: Int = 1
    )

    // 10.0.2.2 connects to host computer localhost from Android Emulator.
    // 127.0.0.1 for local tests or adb reverse tcp:8000 tcp:8000 (USB device)
    // Custom LAN URL can be configured by user in Settings
    private const val PREFS_NAME = "cat_session_prefs"
    private const val KEY_CUSTOM_LAN_URL = "custom_lan_url"
    private const val BASE_URL_LOCAL = "http://127.0.0.1:8000/api"
    const val DEFAULT_LAN_URL = "http://192.168.1.7:8000/api"
    private const val BASE_URL_EMULATOR = "http://10.0.2.2:8000/api"

    private var prefs: SharedPreferences? = null
    var customLanUrl: String = DEFAULT_LAN_URL
        private set
    var currentBaseUrl: String = DEFAULT_LAN_URL

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        val saved = prefs?.getString(KEY_CUSTOM_LAN_URL, null)
        if (!saved.isNullOrBlank()) {
            customLanUrl = normalizeApiUrl(saved)
            currentBaseUrl = customLanUrl
        }
    }

    fun normalizeApiUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return DEFAULT_LAN_URL
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        val withoutTrailingSlash = withScheme.trimEnd('/')
        return if (withoutTrailingSlash.endsWith("/api", ignoreCase = true)) {
            withoutTrailingSlash
        } else {
            "$withoutTrailingSlash/api"
        }
    }

    fun getDisplayLanUrl(): String = customLanUrl.removeSuffix("/api")

    fun setLanUrl(rawUrl: String): String {
        val normalized = normalizeApiUrl(rawUrl)
        customLanUrl = normalized
        currentBaseUrl = normalized
        prefs?.edit()?.putString(KEY_CUSTOM_LAN_URL, normalized)?.apply()
        return normalized
    }

    fun resetLanUrl() {
        customLanUrl = DEFAULT_LAN_URL
        currentBaseUrl = DEFAULT_LAN_URL
        prefs?.edit()?.remove(KEY_CUSTOM_LAN_URL)?.apply()
    }

    private fun getCandidateUrls(): List<String> =
        listOf(currentBaseUrl, customLanUrl, BASE_URL_LOCAL, BASE_URL_EMULATOR).distinct()

    /**
     * Login ke backend — returns LoginResult atau null jika gagal
     */
    suspend fun login(username: String, password: String): LoginResult? = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/auth/login")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }

                val body = JSONObject().apply {
                    put("username", username.trim())
                    put("password", password)
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

                if (conn.responseCode == 200) {
                    currentBaseUrl = baseUrl
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    if (json.optBoolean("success")) {
                        val token = json.getString("token")
                        val userObj = json.getJSONObject("user")
                        val name = userObj.optString("name", username)
                        val isAdmin = userObj.optBoolean("is_admin", false)
                        val nomorInduk = userObj.optString("nomor_induk", "")
                        val avatar = userObj.optString("avatar", "")
                        val grade = userObj.optInt("grade", 1)
                        return@withContext LoginResult(name, token, isAdmin, nomorInduk, avatar, grade)
                    }
                }
            } catch (_: Exception) {
                // Coba URL berikutnya
            }
        }
        null
    }

    suspend fun getSubjects(grade: Int): List<ExamSubject>? = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/subjects?grade=$grade")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 3000
                    readTimeout = 4000
                    setRequestProperty("Accept", "application/json")
                }

                if (conn.responseCode == 200) {
                    currentBaseUrl = baseUrl
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    if (json.optBoolean("success")) {
                        val array = json.getJSONArray("subjects")
                        val list = mutableListOf<ExamSubject>()
                        for (i in 0 until array.length()) {
                            val item = array.getJSONObject(i)
                            list.add(
                                ExamSubject(
                                    id = item.optString("id", i.toString()),
                                    title = item.optString("title", "Ujian"),
                                    iconName = item.optString("icon_name", "school"),
                                    primaryColor = when (i % 4) {
                                        0 -> Color(0xFF4F46E5)
                                        1 -> Color(0xFF0284C7)
                                        2 -> Color(0xFF16A34A)
                                        else -> Color(0xFFDC2626)
                                    },
                                    secondaryColor = when (i % 4) {
                                        0 -> Color(0xFFEEF2FF)
                                        1 -> Color(0xFFE0F2FE)
                                        2 -> Color(0xFFDCFCE7)
                                        else -> Color(0xFFFEE2E2)
                                    },
                                    questionCount = item.optInt("question_count", 20),
                                    maxQuestions = item.optInt("max_questions", 20),
                                    durationMinutes = item.optInt("duration_minutes", 45),
                                    description = item.optString("description", ""),
                                    maxViolations = item.optInt("max_violations", 3),
                                    remedyCode = item.optString("remedy_code", "REMEDI$grade"),
                                    gradeLevel = item.optInt("grade", grade)
                                )
                            )
                        }
                        return@withContext list
                    }
                }
            } catch (_: Exception) {
                // Try next URL or fallback
            }
        }
        null
    }

    suspend fun getQuestions(subjectId: String, grade: Int, maxQuestions: Int = 20): List<Question>? = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/subjects/$subjectId/questions?limit=$maxQuestions")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 3000
                    readTimeout = 4000
                    setRequestProperty("Accept", "application/json")
                }

                if (conn.responseCode == 200) {
                    currentBaseUrl = baseUrl
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    if (json.optBoolean("success")) {
                        val array = json.getJSONArray("questions")
                        val list = mutableListOf<Question>()
                        for (i in 0 until array.length()) {
                            val qObj = array.getJSONObject(i)

                            val optsArray = qObj.getJSONArray("options")
                            val optionsList = mutableListOf<String>()
                            for (o in 0 until optsArray.length()) {
                                optionsList.add(optsArray.getString(o))
                            }

                            val optImagesList = mutableListOf<String?>()
                            val optImagesJson = qObj.optJSONArray("option_images")
                            if (optImagesJson != null) {
                                for (o in 0 until optImagesJson.length()) {
                                    val imgRaw = if (!optImagesJson.isNull(o)) optImagesJson.optString(o, "").trim() else ""
                                    val resolved = if (imgRaw.isNotBlank() && !imgRaw.equals("null", ignoreCase = true)) resolveImageUrl(baseUrl, imgRaw) else null
                                    optImagesList.add(if (!resolved.isNullOrBlank()) resolved else null)
                                }
                            } else {
                                repeat(optionsList.size) { optImagesList.add(null) }
                            }

                            val qImgRaw = if (!qObj.isNull("question_image")) qObj.optString("question_image", "").trim() else ""
                            val resolvedQImg = if (qImgRaw.isNotBlank() && !qImgRaw.equals("null", ignoreCase = true)) resolveImageUrl(baseUrl, qImgRaw) else null
                            val qImg = if (!resolvedQImg.isNullOrBlank() && !resolvedQImg.endsWith("/null")) resolvedQImg else null

                            list.add(
                                Question(
                                    id = qObj.optInt("id", i + 1),
                                    prompt = qObj.getString("prompt"),
                                    options = optionsList,
                                    correctAnswerIndex = qObj.getInt("correct_answer_index"),
                                    explanation = qObj.optString("explanation", ""),
                                    subjectId = subjectId,
                                    gradeLevel = grade,
                                    imageUrl = qImg,
                                    optionImages = optImagesList
                                )
                            )
                        }
                        return@withContext list
                    }
                }
            } catch (_: Exception) {
                // Try next
            }
        }
        null
    }

    /**
     * Update profil pengguna ke backend (name, avatar, grade)
     * POST /api/user/profile
     */
    suspend fun updateProfile(
        username: String,
        name: String,
        avatarId: String,
        grade: Int
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL("$currentBaseUrl/user/profile")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 4000
                readTimeout = 5000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            val body = JSONObject().apply {
                put("username", username)
                put("name", name)
                put("avatar", avatarId)
                put("grade", grade)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            conn.responseCode in 200..299
        } catch (_: Exception) {
            false
        }
    }

    suspend fun changePassword(
        username: String,
        currentPass: String,
        newPass: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/user/change-password")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 6000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }
                val body = JSONObject().apply {
                    put("username", username)
                    put("current_password", currentPass)
                    put("new_password", newPass)
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val responseText = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                val json = JSONObject(responseText)
                val success = json.optBoolean("success", false)
                val msg = json.optString("message", if (success) "Password berhasil diubah!" else "Gagal mengubah password")
                if (conn.responseCode in 200..299 || conn.responseCode == 400 || conn.responseCode == 422) {
                    currentBaseUrl = baseUrl
                    return@withContext Pair(success, msg)
                }
            } catch (_: Exception) {
            }
        }
        Pair(false, "Tidak dapat terhubung ke server backend.")
    }

    suspend fun uploadAvatarBase64(
        username: String,
        base64Data: String
    ): Pair<String?, String> = withContext(Dispatchers.IO) {
        var lastError = "Tidak dapat terhubung ke server backend."
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/user/upload-avatar")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }
                val body = JSONObject().apply {
                    put("username", username)
                    put("avatar_base64", base64Data)
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val responseText = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (responseText.isNotBlank()) {
                    val json = JSONObject(responseText)
                    val message = json.optString("message", "")
                    if (conn.responseCode in 200..299 && json.optBoolean("success")) {
                        currentBaseUrl = baseUrl
                        val avatarUrl = json.optString("avatar_url", "")
                        return@withContext Pair(avatarUrl.ifBlank { null }, "")
                    }
                    if (message.isNotBlank()) {
                        lastError = message
                    }
                }
            } catch (_: Exception) {
                // Try next URL
            }
        }
        Pair(null, lastError)
    }

    suspend fun verifyRemedyCode(subjectId: String, code: String): Boolean = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/exam/verify-remedy")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 3000
                    readTimeout = 4000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }

                val body = JSONObject().apply {
                    put("subject_id", subjectId.toIntOrNull() ?: 1)
                    put("code", code.trim())
                }

                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

                if (conn.responseCode == 200) {
                    val res = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(res)
                    return@withContext json.optBoolean("success", false)
                }
            } catch (_: Exception) {
            }
        }
        false
    }

    /**
     * Kirim log pelanggaran AI proctoring ke backend real-time
     */
    suspend fun logViolation(
        username: String,
        violationType: String,
        description: String,
        questionIndex: Int? = null,
        token: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/proctoring/log")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 3000
                    readTimeout = 3000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    if (!token.isNullOrBlank()) {
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                }

                val body = JSONObject().apply {
                    put("username", username)
                    put("violation_type", violationType)
                    put("description", description)
                    if (questionIndex != null) {
                        put("question_index", questionIndex)
                    }
                    put("timestamp_ms", System.currentTimeMillis())
                }

                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

                if (conn.responseCode in 200..299) {
                    currentBaseUrl = baseUrl
                    return@withContext true
                }
            } catch (_: Exception) {
            }
        }
        false
    }

    /**
     * Verifikasi kode otorisasi penggantian tingkat kelas ke backend
     */
    suspend fun verifyClassChangeCode(code: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return@withContext false

        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/class-code/verify")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 3000
                    readTimeout = 4000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }

                val body = JSONObject().apply {
                    put("code", trimmed)
                }

                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

                if (conn.responseCode in 200..299) {
                    currentBaseUrl = baseUrl
                    val res = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(res)
                    return@withContext json.optBoolean("success", false)
                }
            } catch (_: Exception) {
            }
        }

        // Fallback jika server tidak terjangkau: cek kode default
        trimmed.equals("unpkediri", ignoreCase = true)
    }

    suspend fun submitExamResult(
        subjectId: String,
        grade: Int,
        score: Int,
        correctCount: Int,
        wrongCount: Int,
        unansweredCount: Int,
        totalQuestions: Int,
        timeSpentSeconds: Long,
        studentName: String,
        username: String = "",
        jwtToken: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val url = URL("$baseUrl/exam/submit")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 4000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    if (jwtToken.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer $jwtToken")
                    }
                }

                val body = JSONObject().apply {
                    put("subject_id", subjectId.toIntOrNull() ?: 1)
                    put("grade", grade)
                    put("score", score)
                    put("correct_count", correctCount)
                    put("wrong_count", wrongCount)
                    put("unanswered_count", unansweredCount)
                    put("total_questions", totalQuestions)
                    put("time_spent_seconds", timeSpentSeconds)
                    put("student_name", studentName.trim())
                    if (username.isNotBlank()) {
                        put("username", username.trim())
                    } else {
                        put("username", studentName.lowercase().replace(" ", ""))
                    }
                }

                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                if (conn.responseCode in 200..299) {
                    currentBaseUrl = baseUrl
                    return@withContext true
                }
            } catch (_: Exception) {
                // Coba URL berikutnya
            }
        }
        false
    }

    /**
     * Fetch exam history from backend for a given username.
     * Returns list of (subjectId, grade) pairs that currently exist in backend.
     * Returns null if backend is unreachable.
     */
    suspend fun getExamHistoryFromBackend(
        username: String,
        jwtToken: String = "",
        studentName: String = ""
    ): List<Pair<String, Int>>? = withContext(Dispatchers.IO) {
        val urlsToTry = getCandidateUrls()
        for (baseUrl in urlsToTry) {
            try {
                val queryParams = StringBuilder("username=${username.trim()}")
                if (studentName.isNotBlank()) {
                    queryParams.append("&student_name=").append(java.net.URLEncoder.encode(studentName.trim(), "UTF-8"))
                }
                val url = URL("$baseUrl/exam/history?$queryParams")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4000
                    readTimeout = 5000
                    setRequestProperty("Accept", "application/json")
                    if (jwtToken.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer $jwtToken")
                    }
                }

                if (conn.responseCode == 200) {
                    currentBaseUrl = baseUrl
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    if (json.optBoolean("success")) {
                        val historyArray = json.optJSONArray("history") ?: JSONArray()
                        val list = mutableListOf<Pair<String, Int>>()
                        for (i in 0 until historyArray.length()) {
                            val item = historyArray.getJSONObject(i)
                            val subjectId = item.optString("subject_id", "")
                            val grade = item.optInt("grade", 0)
                            if (subjectId.isNotBlank() && grade > 0) {
                                list.add(Pair(subjectId, grade))
                            }
                        }
                        return@withContext list
                    }
                }
            } catch (_: Exception) {
                // Try next URL
            }
        }
        null
    }

    fun resolveImageUrl(baseUrl: String, path: String?): String? {
        if (path.isNullOrBlank() || path.equals("null", ignoreCase = true)) return null
        if (path.startsWith("data:")) return path
        if (path.startsWith("http://") || path.startsWith("https://")) return path

        val host = baseUrl.substringBefore("/api")
        val cleanPath = path.removePrefix("/")
        if (cleanPath.isBlank() || cleanPath.equals("null", ignoreCase = true)) return null
        return "$host/$cleanPath"
    }

    suspend fun loadBitmap(urlOrBase64: String): Bitmap? = withContext(Dispatchers.IO) {
        if (urlOrBase64.isBlank() || urlOrBase64.equals("null", ignoreCase = true) || urlOrBase64.endsWith("/null")) return@withContext null
        try {
            if (urlOrBase64.startsWith("data:image")) {
                val base64Data = urlOrBase64.substringAfter("base64,")
                val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)
                return@withContext BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            }

            // Check disk cache first for offline access
            val cacheFile = getCacheFile(urlOrBase64)
            if (cacheFile != null && cacheFile.exists() && cacheFile.length() > 0) {
                try {
                    val cachedBitmap = BitmapFactory.decodeFile(cacheFile.absolutePath)
                    if (cachedBitmap != null) {
                        return@withContext cachedBitmap
                    }
                } catch (_: Exception) {}
            }

            // Build candidate URLs to attempt loading image
            val candidateUrls = mutableListOf<String>()
            val trimmedUrl = urlOrBase64.trim()
            candidateUrls.add(trimmedUrl)

            // Normalize path portion for storage / avatars
            val pathPortion = when {
                trimmedUrl.contains("/storage/") -> "/storage/" + trimmedUrl.substringAfter("/storage/")
                trimmedUrl.startsWith("/storage/") -> trimmedUrl
                trimmedUrl.startsWith("storage/") -> "/$trimmedUrl"
                trimmedUrl.startsWith("/avatars/") -> "/storage$trimmedUrl"
                trimmedUrl.startsWith("avatars/") -> "/storage/$trimmedUrl"
                trimmedUrl.startsWith("/") -> trimmedUrl
                else -> null
            }

            if (pathPortion != null) {
                val cleanPath = pathPortion.removePrefix("/")
                val hosts = listOf(
                    currentBaseUrl.substringBefore("/api"),
                    "http://127.0.0.1:8000",
                    "http://192.168.1.4:8000",
                    "http://192.168.1.2:8000",
                    "http://10.0.2.2:8000"
                ).distinct()

                for (h in hosts) {
                    val fullUrl = "$h/$cleanPath"
                    if (!candidateUrls.contains(fullUrl)) {
                        candidateUrls.add(fullUrl)
                    }
                }
            }

            // If the URL already contained a host (e.g. http://127.0.0.1:8000/storage/...), also try other hosts
            if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
                val pathAfterDomain = trimmedUrl.substringAfter("://").substringAfter("/", "")
                if (pathAfterDomain.isNotBlank()) {
                    val hosts = listOf(
                        currentBaseUrl.substringBefore("/api"),
                        "http://127.0.0.1:8000",
                        "http://192.168.1.4:8000",
                        "http://192.168.1.2:8000",
                        "http://10.0.2.2:8000"
                    ).distinct()

                    for (h in hosts) {
                        val fullUrl = "$h/$pathAfterDomain"
                        if (!candidateUrls.contains(fullUrl)) {
                            candidateUrls.add(fullUrl)
                        }
                    }
                }
            }

            for (candidate in candidateUrls) {
                try {
                    val conn = (URL(candidate).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 3500
                        readTimeout = 4500
                        instanceFollowRedirects = true
                    }

                    if (conn.responseCode in 200..299) {
                        val bytes = conn.inputStream.use { it.readBytes() }
                        if (bytes.isNotEmpty()) {
                            // Save to disk cache for offline use
                            cacheFile?.let { f ->
                                try {
                                    f.writeBytes(bytes)
                                } catch (_: Exception) {}
                            }
                            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bitmap != null) {
                                return@withContext bitmap
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Try next candidate URL
                }
            }
        } catch (_: Exception) {
        }
        null
    }
}
