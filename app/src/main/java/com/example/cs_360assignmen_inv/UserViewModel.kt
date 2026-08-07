package com.example.cs_360assignmen_inv

import androidx.lifecycle.*
import kotlinx.coroutines.launch

/**
 * ViewModel for user authentication and account creation.
 */
class UserViewModel(private val repository: UserRepository) : ViewModel() {

    private val _loginResult = MutableLiveData<User?>()
    val loginResult: LiveData<User?> = _loginResult

    private val _registrationResult = MutableLiveData<Boolean>()
    val registrationResult: LiveData<Boolean> = _registrationResult

    private val _usernameTaken = MutableLiveData<Boolean>()
    val usernameTaken: LiveData<Boolean> = _usernameTaken

    private val _ssoResult = MutableLiveData<User?>()
    val ssoResult: LiveData<User?> = _ssoResult

    /**
     * Attempts to log in the user. Posts the authenticated [User] on success, null otherwise.
     */
    fun login(username: String, password: String) = viewModelScope.launch {
        _loginResult.postValue(repository.authenticate(username, password))
    }

    /**
     * Registers a new user, hashing the password with a fresh per-user salt.
     */
    fun register(username: String, password: String) = viewModelScope.launch {
        if (repository.isUsernameTaken(username)) {
            _usernameTaken.postValue(true)
        } else {
            _registrationResult.postValue(repository.registerUser(username, password) != null)
        }
    }

    /**
     * Finds or creates the local account for a completed Google Sign-In and
     * posts it as a successful login. [ssoSubject] is the provider's stable
     * per-account id (Google's `sub` claim) — see [UserRepository.findOrCreateSsoUser].
     */
    fun signInWithGoogle(ssoSubject: String, email: String?, displayName: String?) = viewModelScope.launch {
        _ssoResult.postValue(repository.findOrCreateSsoUser(ssoSubject, email, displayName))
    }
}

/**
 * Factory for creating UserViewModel.
 */
class UserViewModelFactory(private val repository: UserRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(UserViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return UserViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
