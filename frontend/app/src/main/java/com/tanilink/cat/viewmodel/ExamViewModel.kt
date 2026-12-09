package com.tanilink.cat.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tanilink.cat.data.CatApiClient
import com.tanilink.cat.data.ExamDatabaseHelper
import com.tanilink.cat.data.SampleData
import androidx.compose.ui.graphics.Color
import com.tanilink.cat.model.*
import com.tanilink.cat.proctoring.FaceStatus
import com.tanilink.cat.proctoring.ProctoringViolation
import com.tanilink.cat.proctoring.ViolationType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExamViewModel(application: Application) : AndroidViewModel(application) {

    private val dbHelper = ExamDatabaseHelper(application)
    private val prefs = application.getSharedPreferences("cat_session_prefs", Context.MODE_PRIVATE)

    private val _studentName = MutableStateFlow("Zam Zam")
    val studentName: StateFlow<String> = _studentName.asStateFlow()

    private val _nomorInduk = MutableStateFlow("")
    val nomorInduk: StateFlow<String> = _nomorInduk.asStateFlow()

    private val _selectedGrade = MutableStateFlow(5)
    val selectedGrade: StateFlow<Int> = _selectedGrade.asStateFlow()

    private val _selectedAvatar = MutableStateFlow<UserAvatar>(SampleData.avatars[0])
    val selectedAvatar: StateFlow<UserAvatar> = _selectedAvatar.asStateFlow()

    private val _customAvatarUrl = MutableStateFlow("")
    val customAvatarUrl: StateFlow<String> = _customAvatarUrl.asStateFlow()

    private val _jwtToken = MutableStateFlow("")
    val jwtToken: StateFlow<String> = _jwtToken.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _themeOption = MutableStateFlow(AppThemeOption.LIGHT)
    val themeOption: StateFlow<AppThemeOption> = _themeOption.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.EXAM_HOME)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _currentScreen = MutableStateFlow(ScreenState.HOME)
    val currentScreen: StateFlow<ScreenState> = _currentScreen.asStateFlow()

    private val _currentSubject = MutableStateFlow<ExamSubject?>(null)
    val currentSubject: StateFlow<ExamSubject?> = _currentSubject.asStateFlow()

    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _userAnswers = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val userAnswers: StateFlow<Map<Int, Int>> = _userAnswers.asStateFlow()

    private val _flaggedQuestions = MutableStateFlow<Set<Int>>(emptySet())
    val flaggedQuestions: StateFlow<Set<Int>> = _flaggedQuestions.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private val _elapsedTimeSeconds = MutableStateFlow(0L)
    val elapsedTimeSeconds: StateFlow<Long> = _elapsedTimeSeconds.asStateFlow()

    private val _lastExamResult = MutableStateFlow<ExamResult?>(null)
    val lastExamResult: StateFlow<ExamResult?> = _lastExamResult.asStateFlow()

    private val _examHistory = MutableStateFlow<List<ExamResult>>(emptyList())
    val examHistory: StateFlow<List<ExamResult>> = _examHistory.asStateFlow()

    // AI Proctoring States
    private val _faceStatus = MutableStateFlow(FaceStatus.OK)
    val faceStatus: StateFlow<FaceStatus> = _faceStatus.asStateFlow()

    private val _proctoringWarningText = MutableStateFlow("Fokus Terjaga")
    val proctoringWarningText: StateFlow<String> = _proctoringWarningText.asStateFlow()

    private val _proctoringLogs = MutableStateFlow<List<ProctoringViolation>>(emptyList())
    val proctoringLogs: StateFlow<List<ProctoringViolation>> = _proctoringLogs.asStateFlow()

    private val _violationCount = MutableStateFlow(0)
    val violationCount: StateFlow<Int> = _violationCount.asStateFlow()

    private val _isExamLocked = MutableStateFlow(false)
    val isExamLocked: StateFlow<Boolean> = _isExamLocked.asStateFlow()

    private val _lockReason = MutableStateFlow("")
    val lockReason: StateFlow<String> = _lockReason.asStateFlow()

    private val _remedyError = MutableStateFlow<String?>(null)
    val remedyError: StateFlow<String?> = _remedyError.asStateFlow()

    private val _isVerifyingRemedy = MutableStateFlow(false)
    val isVerifyingRemedy: StateFlow<Boolean> = _isVerifyingRemedy.asStateFlow()

    private val _backendSubjects = MutableStateFlow<List<ExamSubject>>(emptyList())
    val backendSubjects: StateFlow<List<ExamSubject>> = _backendSubjects.asStateFlow()

    private val _isSubjectsLoading = MutableStateFlow(true)
    val isSubjectsLoading: StateFlow<Boolean> = _isSubjectsLoading.asStateFlow()

    private val _isHistoryLoading = MutableStateFlow(false)
    val isHistoryLoading: StateFlow<Boolean> = _isHistoryLoading.asStateFlow()

    private var timerJob: Job? = null
    private var lastAnswerTimeMs = 0L

    init {
        CatApiClient.cacheDir = getApplication<Application>().cacheDir
        CatApiClient.init(getApplication())
        val savedLoggedIn = prefs.getBoolean("is_logged_in", false)
        if (savedLoggedIn) {
            val savedName = prefs.getString("student_name", "Zam Zam") ?: "Zam Zam"
            val savedIsAdmin = prefs.getBoolean("is_admin", false)
            val savedToken = prefs.getString("jwt_token", "") ?: ""
            val savedGrade = prefs.getInt("selected_grade", 5)
            val savedAvatarId = prefs.getString("avatar_id", "av1") ?: "av1"
            val savedNomorInduk = prefs.getString("nomor_induk", "") ?: ""
            val savedCustomAvatarUrl = prefs.getString("custom_avatar_url", "") ?: ""
            val restoredAvatar = if (savedAvatarId == "custom" && savedCustomAvatarUrl.isNotBlank()) {
                customAvatarUser()
            } else {
                SampleData.avatars.find { it.id == savedAvatarId } ?: SampleData.avatars[0]
            }

            _studentName.value = savedName
            _nomorInduk.value = savedNomorInduk
            _isAdmin.value = savedIsAdmin
            _jwtToken.value = savedToken
            _selectedGrade.value = savedGrade
            _selectedAvatar.value = restoredAvatar
            _customAvatarUrl.value = if (savedAvatarId == "custom") savedCustomAvatarUrl else ""
            _isLoggedIn.value = true
        }
        loadHistoryFromDatabase()
        fetchSubjectsFromBackend(_selectedGrade.value)
    }

    fun fetchSubjectsFromBackend(grade: Int = _selectedGrade.value) {
        viewModelScope.launch {
            _isSubjectsLoading.value = true
            val remoteSubjects = CatApiClient.getSubjects(grade)
            if (!remoteSubjects.isNullOrEmpty()) {
                _backendSubjects.value = remoteSubjects
            } else {
                _backendSubjects.value = emptyList()
            }
            _isSubjectsLoading.value = false
        }
        loadHistoryFromDatabase()
    }

    fun loadHistoryFromDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            _isHistoryLoading.value = true
            try {
                val username = prefs.getString("username", "") ?: ""
                val savedHistory = dbHelper.getExamResultsForStudent(_studentName.value)
                _examHistory.value = savedHistory

                // Sync with backend: remove local records that admin deleted from backend
                // backendEntries is null when offline/unreachable (keep local), emptyList() when all deleted (clear local)
                if (username.isNotBlank() && !_isAdmin.value) {
                    val backendEntries = CatApiClient.getExamHistoryFromBackend(username, _jwtToken.value, _studentName.value)
                    if (backendEntries != null) {
                        val deletedLocally = savedHistory.filter { local ->
                            val localSubjectId = local.subjectId
                            val localGrade = local.grade
                            backendEntries.none { (backendSubjectId, backendGrade) ->
                                backendSubjectId == localSubjectId && backendGrade == localGrade
                            }
                        }
                        if (deletedLocally.isNotEmpty()) {
                            deletedLocally.forEach { deleted ->
                                dbHelper.deleteExamResultBySubjectAndGrade(deleted.subjectId, deleted.grade)
                            }
                            val updatedHistory = dbHelper.getExamResultsForStudent(_studentName.value)
                            _examHistory.value = updatedHistory
                        }
                    }
                }
            } finally {
                _isHistoryLoading.value = false
            }
        }
    }

    fun login(
        name: String,
        avatar: UserAvatar,
        token: String,
        isAdminUser: Boolean = false,
        username: String = "",
        nomorInduk: String = "",
        serverAvatar: String = "",
        grade: Int = 1
    ) {
        val (resolvedAvatar, customUrl) = resolveAvatar(serverAvatar, avatar)

        _studentName.value = name
        _nomorInduk.value = nomorInduk
        _selectedAvatar.value = resolvedAvatar
        _customAvatarUrl.value = customUrl
        _jwtToken.value = token
        _isAdmin.value = isAdminUser
        _isLoggedIn.value = true
        if (grade in 1..6) {
            _selectedGrade.value = grade
        }
        _currentScreen.value = ScreenState.HOME

        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putString("student_name", name)
            .putString("nomor_induk", nomorInduk)
            .putBoolean("is_admin", isAdminUser)
            .putString("jwt_token", token)
            .putString("avatar_id", resolvedAvatar.id)
            .putString("custom_avatar_url", customUrl)
            .putString("username", username)
            .putInt("selected_grade", _selectedGrade.value)
            .apply()

        loadHistoryFromDatabase()
        fetchSubjectsFromBackend(_selectedGrade.value)
    }

    fun logout() {
        _isLoggedIn.value = false
        _isAdmin.value = false
        _jwtToken.value = ""
        _studentName.value = ""
        _nomorInduk.value = ""
        _customAvatarUrl.value = ""
        _examHistory.value = emptyList()

        prefs.edit()
            .putBoolean("is_logged_in", false)
            .remove("jwt_token")
            .remove("student_name")
            .remove("nomor_induk")
            .remove("custom_avatar_url")
            .apply()
    }

    fun deleteExamResult(result: ExamResult) {
        if (!_isAdmin.value) return // Only Admin can delete history
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.deleteExamResultByTimestamp(result.timestamp)
            _examHistory.update { current -> current.filter { it.timestamp != result.timestamp } }
        }
    }

    fun clearAllHistory() {
        if (!_isAdmin.value) return // Only Admin can clear history
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.deleteAllExamResults()
            _examHistory.value = emptyList()
        }
    }

    fun updateStudentProfile(name: String, grade: Int, avatar: UserAvatar) {
        _studentName.value = name
        _selectedGrade.value = grade
        _selectedAvatar.value = avatar

        val username = prefs.getString("username", "") ?: ""
        val editor = prefs.edit()
            .putString("student_name", name)
            .putInt("selected_grade", grade)
            .putString("avatar_id", avatar.id)

        if (avatar.id != "custom") {
            _customAvatarUrl.value = ""
            editor.putString("custom_avatar_url", "")
        }
        editor.apply()

        fetchSubjectsFromBackend(grade)

        // Sync profil ke backend MySQL
        if (username.isNotEmpty()) {
            viewModelScope.launch {
                val avatarValue = if (avatar.id == "custom" && _customAvatarUrl.value.isNotBlank()) {
                    _customAvatarUrl.value
                } else {
                    avatar.id
                }
                CatApiClient.updateProfile(
                    username = username,
                    name = name,
                    avatarId = avatarValue,
                    grade = grade
                )
            }
        }
    }

    fun changePassword(currentPass: String, newPass: String, onResult: (Boolean, String) -> Unit) {
        val username = prefs.getString("username", "") ?: ""
        if (username.isEmpty()) {
            onResult(false, "Sesi login tidak valid. Silakan login ulang.")
            return
        }
        viewModelScope.launch {
            val (success, msg) = CatApiClient.changePassword(username, currentPass, newPass)
            onResult(success, msg)
        }
    }

    fun uploadCustomAvatar(base64Data: String, onResult: (Boolean, String) -> Unit) {
        val username = prefs.getString("username", "") ?: ""
        if (username.isEmpty()) {
            onResult(false, "Sesi login tidak valid.")
            return
        }
        viewModelScope.launch {
            val (uploadedUrl, errorMessage) = CatApiClient.uploadAvatarBase64(username, base64Data)
            if (uploadedUrl != null) {
                // Cache raw base64 bytes locally so image displays offline immediately
                try {
                    val rawBase64 = if (base64Data.contains("base64,")) base64Data.substringAfter("base64,") else base64Data
                    val bytes = android.util.Base64.decode(rawBase64, android.util.Base64.DEFAULT)
                    CatApiClient.saveCachedImage(uploadedUrl, bytes)
                } catch (_: Exception) {}

                _selectedAvatar.value = customAvatarUser()
                _customAvatarUrl.value = uploadedUrl
                prefs.edit()
                    .putString("avatar_id", "custom")
                    .putString("custom_avatar_url", uploadedUrl)
                    .apply()
                onResult(true, "Foto profil berhasil diunggah!")
            } else {
                onResult(false, errorMessage.ifBlank { "Gagal mengunggah foto profil ke server." })
            }
        }
    }

    private fun customAvatarUser() = UserAvatar(
        id = "custom",
        name = "Foto Profil Saya",
        iconName = "Person",
        backgroundColor = Color(0xFF818CF8)
    )

    private fun resolveAvatar(serverAvatar: String, fallbackAvatar: UserAvatar): Pair<UserAvatar, String> {
        val raw = serverAvatar.trim()
        if (raw.isBlank()) {
            return Pair(fallbackAvatar, "")
        }

        val lower = raw.lowercase()
        val isCustom = lower.startsWith("http://") ||
                lower.startsWith("https://") ||
                lower.startsWith("data:") ||
                lower.startsWith("/storage") ||
                lower.startsWith("storage/") ||
                lower.startsWith("/avatars/") ||
                lower.startsWith("avatars/") ||
                lower.endsWith(".jpg") ||
                lower.endsWith(".jpeg") ||
                lower.endsWith(".png") ||
                lower.endsWith(".webp")

        if (isCustom) {
            return Pair(customAvatarUser(), raw)
        }

        val presetMapping = mapOf(
            "rabbit" to "av1",
            "bear" to "av2",
            "robot" to "av3",
            "astronaut" to "av4",
            "champion" to "av5"
        )
        val avatarId = presetMapping[lower] ?: presetMapping[raw] ?: raw
        val presetAvatar = SampleData.avatars.find { it.id == avatarId } ?: fallbackAvatar
        return Pair(presetAvatar, "")
    }

    fun setThemeOption(option: AppThemeOption) {
        _themeOption.value = option
    }

    fun selectGrade(grade: Int) {
        _selectedGrade.value = grade
        prefs.edit().putInt("selected_grade", grade).apply()
        fetchSubjectsFromBackend(grade)
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
        // Refresh history from backend whenever the user opens the history tab
        if (tab == MainTab.HISTORY) {
            loadHistoryFromDatabase()
        }
    }

    fun startExam(subject: ExamSubject) {
        _currentSubject.value = subject
        _currentQuestionIndex.value = 0
        _userAnswers.value = emptyMap()
        _flaggedQuestions.value = emptySet()
        _proctoringLogs.value = emptyList()
        _violationCount.value = 0
        _isExamLocked.value = false
        _lockReason.value = ""
        _remedyError.value = null
        _faceStatus.value = FaceStatus.OK
        _proctoringWarningText.value = "Fokus Terjaga"

        _questions.value = emptyList()

        val totalSeconds = subject.durationMinutes * 60L
        _remainingSeconds.value = totalSeconds
        _elapsedTimeSeconds.value = 0L
        lastAnswerTimeMs = System.currentTimeMillis()

        _currentScreen.value = ScreenState.EXAM
        startTimer()

        // Fetch questions directly from backend API database
        viewModelScope.launch {
            val remoteQuestions = CatApiClient.getQuestions(
                subjectId   = subject.id,
                grade       = _selectedGrade.value,
                maxQuestions = subject.maxQuestions
            )
            if (!remoteQuestions.isNullOrEmpty()) {
                _questions.value = remoteQuestions
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_remainingSeconds.value > 0 && _currentScreen.value == ScreenState.EXAM) {
                delay(1000L)
                if (!_isExamLocked.value) {
                    _remainingSeconds.update { it - 1 }
                    _elapsedTimeSeconds.update { it + 1 }
                }
            }
            if (_remainingSeconds.value <= 0 && _currentScreen.value == ScreenState.EXAM && !_isExamLocked.value) {
                submitExam()
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
    }

    private fun resumeTimer() {
        startTimer()
    }

    fun verifyAndResetRemedyCode(code: String) {
        val subject = _currentSubject.value ?: return
        val trimmed = code.trim()
        if (trimmed.isEmpty()) {
            _remedyError.value = "Masukkan kode remedi terlebih dahulu!"
            return
        }

        _isVerifyingRemedy.value = true
        _remedyError.value = null

        viewModelScope.launch {
            val localMatch = subject.remedyCode.isNotBlank() && trimmed.equals(subject.remedyCode.trim(), ignoreCase = true)
            val remoteMatch = CatApiClient.verifyRemedyCode(subject.id, trimmed)

            if (localMatch || remoteMatch) {
                _violationCount.value = 0
                _isExamLocked.value = false
                _lockReason.value = ""
                _remedyError.value = null
                resumeTimer()
            } else {
                _remedyError.value = "Kode remedi salah! Silakan tanyakan kode yang benar kepada pengawas."
            }
            _isVerifyingRemedy.value = false
        }
    }

    private var lastFaceViolationTimeMs = 0L

    fun updateFaceStatus(status: FaceStatus, warningText: String) {
        _faceStatus.value = status
        _proctoringWarningText.value = warningText

        if (_isExamLocked.value) return // Don't record violations while locked

        if (status != FaceStatus.OK && _currentScreen.value == ScreenState.EXAM) {
            val currentTime = System.currentTimeMillis()
            val type = when (status) {
                FaceStatus.NO_FACE -> ViolationType.NO_FACE
                FaceStatus.MULTIPLE_FACES -> ViolationType.MULTIPLE_FACES
                else -> ViolationType.LOOKING_AWAY
            }
            addProctoringViolation(type, warningText)

            // Sanction: Increment violation count every 3s of persistent violation
            if (currentTime - lastFaceViolationTimeMs >= 3000L) {
                lastFaceViolationTimeMs = currentTime
                _violationCount.update { it + 1 }

                // Check maximum violation limit
                val maxAllowed = _currentSubject.value?.maxViolations ?: 3
                if (_violationCount.value >= maxAllowed) {
                    pauseTimer()
                    _isExamLocked.value = true
                    _lockReason.value = "Pelanggaran mencapai batas maksimal (${_violationCount.value}/$maxAllowed)!"
                }
            }
        }
    }

    fun notifyAppSwitchTab() {
        if (_isExamLocked.value) return

        if (_currentScreen.value == ScreenState.EXAM) {
            _violationCount.update { it + 1 }
            addProctoringViolation(ViolationType.SWITCH_TAB, "Pindah aplikasi / keluar layar terdeteksi!")

            val maxAllowed = _currentSubject.value?.maxViolations ?: 3
            if (_violationCount.value >= maxAllowed) {
                pauseTimer()
                _isExamLocked.value = true
                _lockReason.value = "Pindah aplikasi terdeteksi! Pelanggaran mencapai batas ($maxAllowed kali)."
            }
        }
    }

    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        val currentTime = System.currentTimeMillis()
        val durationMs = currentTime - lastAnswerTimeMs
        lastAnswerTimeMs = currentTime

        // Rapid answering detection (< 2000 ms)
        if (durationMs < 2000L && durationMs > 0L) {
            addProctoringViolation(ViolationType.RAPID_ANSWERING, "Deteksi kecepatan jawab terlalu kilat pada Soal ${questionIndex + 1} (${durationMs}ms).")
        }

        _userAnswers.update { current ->
            current.toMutableMap().apply { put(questionIndex, optionIndex) }
        }
    }

    private fun addProctoringViolation(type: ViolationType, desc: String) {
        val violation = ProctoringViolation(type = type, description = desc)
        _proctoringLogs.update { listOf(violation) + it }

        // Send violation report to backend API in real-time for live admin proctoring monitor
        val username = prefs.getString("username", "")?.ifBlank { _studentName.value.lowercase().replace(" ", "") }
            ?: _studentName.value.lowercase().replace(" ", "")
        val token = _jwtToken.value.ifBlank { null }
        val qIndex = _currentQuestionIndex.value

        viewModelScope.launch(Dispatchers.IO) {
            CatApiClient.logViolation(
                username = username,
                violationType = type.name,
                description = desc,
                questionIndex = qIndex,
                token = token
            )
        }
    }

    fun toggleFlag(questionIndex: Int) {
        _flaggedQuestions.update { current ->
            val mutable = current.toMutableSet()
            if (mutable.contains(questionIndex)) {
                mutable.remove(questionIndex)
            } else {
                mutable.add(questionIndex)
            }
            mutable
        }
    }

    fun goToQuestion(index: Int) {
        if (index in 0 until _questions.value.size) {
            _currentQuestionIndex.value = index
        }
    }

    fun nextQuestion() {
        if (_currentQuestionIndex.value < _questions.value.size - 1) {
            _currentQuestionIndex.value += 1
        }
    }

    fun previousQuestion() {
        if (_currentQuestionIndex.value > 0) {
            _currentQuestionIndex.value -= 1
        }
    }

    fun submitExam() {
        timerJob?.cancel()
        val subject = _currentSubject.value ?: return
        val currentQuestions = _questions.value
        val answers = _userAnswers.value

        var correctCount = 0
        var wrongCount = 0
        var unansweredCount = 0

        currentQuestions.forEachIndexed { index, question ->
            val selectedOption = answers[index]
            if (selectedOption == null) {
                unansweredCount++
            } else if (selectedOption == question.correctAnswerIndex) {
                correctCount++
            } else {
                wrongCount++
            }
        }

        val totalQ = currentQuestions.size
        val score = if (totalQ > 0) ((correctCount.toDouble() / totalQ.toDouble()) * 100).toInt() else 0

        val result = ExamResult(
            subjectId = subject.id,
            subjectTitle = subject.title,
            grade = _selectedGrade.value,
            score = score,
            correctCount = correctCount,
            wrongCount = wrongCount,
            unansweredCount = unansweredCount,
            totalQuestions = totalQ,
            timeSpentSeconds = _elapsedTimeSeconds.value,
            userAnswers = answers,
            flaggedQuestions = _flaggedQuestions.value,
            questions = currentQuestions
        )

        _lastExamResult.value = result
        _examHistory.update { listOf(result) + it }

        // Save permanently to SQLite Database & Backend MySQL
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.saveExamResult(_studentName.value, result)
            val username = prefs.getString("username", "") ?: ""
            CatApiClient.submitExamResult(
                subjectId = subject.id,
                grade = _selectedGrade.value,
                score = score,
                correctCount = correctCount,
                wrongCount = wrongCount,
                unansweredCount = unansweredCount,
                totalQuestions = totalQ,
                timeSpentSeconds = _elapsedTimeSeconds.value,
                studentName = _studentName.value,
                username = username,
                jwtToken = _jwtToken.value
            )
        }

        _currentScreen.value = ScreenState.RESULT
    }

    fun openReview(result: ExamResult? = null) {
        if (result != null) {
            _lastExamResult.value = result
        }
        if (_lastExamResult.value != null) {
            _currentScreen.value = ScreenState.REVIEW
        }
    }

    fun navigateToHome() {
        timerJob?.cancel()
        _currentScreen.value = ScreenState.HOME
    }
}
