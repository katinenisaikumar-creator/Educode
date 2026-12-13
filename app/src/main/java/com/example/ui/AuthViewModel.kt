package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthResult
import com.example.data.StudentRepository
import com.example.data.model.EducationEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.remote.FirestoreSyncRepository
import com.example.util.EducationCatalog
import com.example.util.StudentCodeGenerator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RegistrationDraft(
    val role: UserRole = UserRole.STUDENT,
    val phone: String = "",
    val email: String = "",
    val otpVerified: Boolean = false,
    val currentLevel: String = "BTech",
    val schoolClass: String = "",
    val interYear: Int = 1,
    val btechSemester: Int = 1,
    val educations: List<EducationEntity> = emptyList(),
    val fatherName: String = "",
    val motherName: String = "",
    val parentPhone: String = "",
    val fullName: String = "",
    val dob: String = "",
    val gender: String = "Male",
    val address: String = "",
    val appPin: String = "1234",
    val generatedCode: String = ""
)

sealed interface AuthBootstrapState {
    data object Unauthenticated : AuthBootstrapState
    data object CheckingProfile : AuthBootstrapState
    data class NeedsRegistration(
        val uid: String,
        val prefillEmail: String,
        val prefillName: String,
        val prefillPhone: String,
        val isGoogleSignedIn: Boolean
    ) : AuthBootstrapState
    data class Authenticated(val user: UserEntity) : AuthBootstrapState
}

class AuthViewModel(
    val repo: StudentRepository,
    private val cloudRepo: FirestoreSyncRepository
) : ViewModel() {

    private val _bootstrapState = MutableStateFlow<AuthBootstrapState>(AuthBootstrapState.Unauthenticated)
    val bootstrapState: StateFlow<AuthBootstrapState> = _bootstrapState.asStateFlow()

    private val _showRegister = MutableStateFlow(false)
    val showRegister: StateFlow<Boolean> = _showRegister.asStateFlow()

    private val _regStep = MutableStateFlow(1)
    val regStep: StateFlow<Int> = _regStep.asStateFlow()

    private val _regDraft = MutableStateFlow(RegistrationDraft())
    val regDraft: StateFlow<RegistrationDraft> = _regDraft.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _pendingOtpPhoneForLogin = MutableStateFlow<String?>(null)
    val pendingOtpPhoneForLogin: StateFlow<String?> = _pendingOtpPhoneForLogin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isPasswordResetFlow = MutableStateFlow(false)

    fun setPasswordResetFlow(active: Boolean) {
        _isPasswordResetFlow.value = active
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun setLoginError(msg: String?) {
        _loginError.value = msg
    }

    fun clearPendingOtpLogin() {
        _pendingOtpPhoneForLogin.value = null
    }

    fun startRegistration() {
        _loginError.value = null
        _regStep.value = 1
        _regDraft.value = RegistrationDraft()
        _showRegister.value = true
    }

    fun cancelRegistration() {
        _showRegister.value = false
        _regStep.value = 1
        _regDraft.value = RegistrationDraft()
    }

    fun updateRegStep(step: Int) {
        _regStep.value = step
    }

    fun updateRegDraft(draft: RegistrationDraft) {
        _regDraft.value = draft
    }

    fun onFirebaseUserChanged(firebaseUser: FirebaseUser?) {
        if (firebaseUser == null) {
            if (!_showRegister.value && !_isPasswordResetFlow.value) {
                _bootstrapState.value = AuthBootstrapState.Unauthenticated
            }
            return
        }

        if (_isPasswordResetFlow.value) {
            return
        }

        val uid = firebaseUser.uid
        val isGoogle = firebaseUser.providerData.any { it.providerId == "google.com" }

        // If user is mid-way through RegisterScreen (e.g. just verified Phone OTP on Step 1), keep them on RegisterScreen!
        if (_showRegister.value) {
            val current = _regDraft.value
            val phoneToKeep = current.phone.ifBlank { firebaseUser.phoneNumber.orEmpty() }
            val emailToKeep = current.email.ifBlank { firebaseUser.email.orEmpty() }
            val nameToKeep = current.fullName.ifBlank { firebaseUser.displayName.orEmpty() }
            _regDraft.value = current.copy(
                phone = phoneToKeep,
                email = emailToKeep,
                fullName = nameToKeep,
                otpVerified = current.otpVerified || !firebaseUser.phoneNumber.isNullOrBlank()
            )
            _bootstrapState.value = AuthBootstrapState.NeedsRegistration(
                uid = uid,
                prefillEmail = emailToKeep,
                prefillName = nameToKeep,
                prefillPhone = phoneToKeep,
                isGoogleSignedIn = isGoogle
            )
            return
        }

        viewModelScope.launch {
            _bootstrapState.value = AuthBootstrapState.CheckingProfile
            try {
                // 1. Always try hydrating from Cloud Firestore so logging in on another phone syncs everything
                val remoteResult = cloudRepo.fetchFullUserBundle(uid)
                val remoteBundle = remoteResult.getOrNull()
                if (remoteBundle != null) {
                    val hydrated = repo.hydrateFromRemoteBundle(remoteBundle)
                    _showRegister.value = false
                    _bootstrapState.value = AuthBootstrapState.Authenticated(hydrated)
                    return@launch
                }

                // 2. Fallback to local Room account matching this Firebase UID
                val localUser = repo.getUserById(uid)
                if (localUser != null) {
                    repo.setActiveSessionUserId(localUser.id)
                    val edus = repo.getEducationsForUser(localUser.id)
                    val subs = repo.getSubjectsForUser(localUser.id)
                    val certs = repo.getCertificatesForUser(localUser.id)
                    cloudRepo.createOrUpdateUserProfile(localUser, edus, subs, certs)
                    _showRegister.value = false
                    _bootstrapState.value = AuthBootstrapState.Authenticated(localUser)
                    return@launch
                }

                // 3. Brand-new Firebase user (Google or Phone OTP) -> direct into Registration with prefill
                val phone = firebaseUser.phoneNumber.orEmpty()
                val email = firebaseUser.email.orEmpty()
                val name = firebaseUser.displayName.orEmpty()
                _regDraft.value = RegistrationDraft(
                    phone = phone,
                    email = email,
                    fullName = name,
                    otpVerified = phone.isNotBlank()
                )
                _regStep.value = 1
                _showRegister.value = true
                _bootstrapState.value = AuthBootstrapState.NeedsRegistration(
                    uid = uid,
                    prefillEmail = email,
                    prefillName = name,
                    prefillPhone = phone,
                    isGoogleSignedIn = isGoogle
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val localFallback = repo.getUserById(uid)
                if (localFallback != null) {
                    repo.setActiveSessionUserId(localFallback.id)
                    _showRegister.value = false
                    _bootstrapState.value = AuthBootstrapState.Authenticated(localFallback)
                } else {
                    _loginError.value = "Could not load your cloud profile: ${e.localizedMessage ?: "Network error"}"
                    _bootstrapState.value = AuthBootstrapState.Unauthenticated
                }
            }
        }
    }

    fun loginWithIdentifierAndPassword(identifier: String, password: String) {
        viewModelScope.launch {
            _loginError.value = null
            val cleanId = identifier.trim().replace(" ", "")
            if (cleanId.isEmpty() || password.isEmpty()) {
                _loginError.value = "Please enter your Student ID / Phone Number and password."
                return@launch
            }
            val matchedLocal = repo.findUserForReset(cleanId)
            val fbUser = Firebase.auth.currentUser
            if (matchedLocal == null) {
                _loginError.value = "Account not found on this phone. Tap \"Sign in with Google\" or \"Log in with Phone OTP\" to sync your account across phones."
                return@launch
            }
            if (matchedLocal.password.isNotBlank() && matchedLocal.password != password) {
                _loginError.value = "Incorrect password! Please check your password or tap Forgot password."
                return@launch
            }
            if (fbUser != null && fbUser.uid == matchedLocal.id) {
                repo.setActiveSessionUserId(matchedLocal.id)
                _bootstrapState.value = AuthBootstrapState.Authenticated(matchedLocal)
            } else {
                // Establish real Firebase session via Phone SMS OTP for multi-user cloud sync
                if (matchedLocal.phone.filter(Char::isDigit).length >= 10) {
                    _pendingOtpPhoneForLogin.value = matchedLocal.phone
                } else {
                    _loginError.value = "Please verify with \"Sign in with Google\" to enable multi-user cloud sync."
                }
            }
        }
    }

    suspend fun generateUniqueStudentCode(): String {
        val localCodes = repo.generateUniqueStudentCode()
        var candidate = localCodes
        repeat(10) {
            if (!cloudRepo.isStudentCodeTakenInCloud(candidate)) return candidate
            candidate = StudentCodeGenerator.generateUniqueCode(setOf(candidate))
        }
        return candidate
    }

    fun completeRegistration(
        draft: RegistrationDraft,
        password: String,
        isOnline: Boolean,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        val fbUser = Firebase.auth.currentUser
        if (fbUser == null) {
            onError("Please verify with Firebase OTP or Sign in with Google first.")
            return
        }
        val effectiveLevel = EducationCatalog.formatCurrentLevelSummary(
            currentLevel = draft.currentLevel,
            schoolClass = draft.schoolClass,
            interYear = draft.interYear,
            btechSemester = draft.btechSemester
        )
        viewModelScope.launch {
            _isBusy.value = true
            try {
                when (
                    val res = repo.registerCompleteAccount(
                        role = draft.role,
                        studentCode = draft.generatedCode,
                        phone = draft.phone,
                        email = draft.email,
                        fullName = draft.fullName,
                        dob = draft.dob,
                        gender = draft.gender,
                        address = draft.address,
                        fatherName = draft.fatherName,
                        motherName = draft.motherName,
                        parentPhone = draft.parentPhone,
                        currentLevel = effectiveLevel,
                        password = password,
                        appPin = draft.appPin,
                        educations = draft.educations,
                        isOnline = isOnline,
                        overrideUserId = fbUser.uid
                    )
                ) {
                    is AuthResult.Success -> {
                        val user = res.user
                        val edus = repo.getEducationsForUser(user.id)
                        val subs = repo.getSubjectsForUser(user.id)
                        val cloudRes = cloudRepo.createOrUpdateUserProfile(user, edus, subs, emptyList())
                        if (cloudRes.isFailure && !isOnline) {
                            repo.enqueueSync(user.id, "USER_PROFILE", "Sync registered profile ${user.studentCode}")
                        }
                        _showRegister.value = false
                        _regStep.value = 1
                        _regDraft.value = RegistrationDraft()
                        _bootstrapState.value = AuthBootstrapState.Authenticated(user)
                        onSuccess()
                    }
                    is AuthResult.Error -> onError(res.message)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun completePasswordReset(
        newPassword: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        val fbUser = Firebase.auth.currentUser
        if (fbUser == null) {
            onError("Please verify your phone number via Firebase SMS OTP first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                if (repo.getUserById(fbUser.uid) == null) {
                    val bundle = cloudRepo.fetchFullUserBundle(fbUser.uid).getOrNull()
                    if (bundle != null) {
                        repo.hydrateFromRemoteBundle(bundle)
                    }
                }
                val localUser = repo.getUserById(fbUser.uid)
                if (localUser == null) {
                    _isPasswordResetFlow.value = false
                    onSuccess()
                    onFirebaseUserChanged(fbUser)
                    return@launch
                }
                repo.updatePassword(fbUser.uid, newPassword)
                _isPasswordResetFlow.value = false
                onSuccess()
                onFirebaseUserChanged(fbUser)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to update password.")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun resetStateOnSignOut() {
        _showRegister.value = false
        _regStep.value = 1
        _regDraft.value = RegistrationDraft()
        _pendingOtpPhoneForLogin.value = null
        _isPasswordResetFlow.value = false
        _loginError.value = null
        _bootstrapState.value = AuthBootstrapState.Unauthenticated
    }
}
