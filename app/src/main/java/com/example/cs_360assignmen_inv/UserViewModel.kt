package com.example.cs_360assignmen_inv

import androidx.lifecycle.*
import kotlinx.coroutines.launch

/**
 * ViewModel for user authentication and account creation.
 */
class UserViewModel(private val repository: UserRepository) : ViewModel() {

    private val _loginResult = MutableLiveData<Boolean>()
    val loginResult: LiveData<Boolean> = _loginResult

    private val _registrationResult = MutableLiveData<Boolean>()
    val registrationResult: LiveData<Boolean> = _registrationResult

    private val _usernameTaken = MutableLiveData<Boolean>()
    val usernameTaken: LiveData<Boolean> = _usernameTaken

    /**
     * Attempts to log in the user.
     */
    fun login(username: String, password: String) = viewModelScope.launch {
        val success = repository.authenticate(username, password)
        _loginResult.postValue(success)
    }

    /**
     * Registers a new user.
     */
    fun register(username: String, password: String) = viewModelScope.launch {
        if (repository.isUsernameTaken(username)) {
            _usernameTaken.postValue(true)
        } else {
            val success = repository.registerUser(User(username = username, password = password))
            _registrationResult.postValue(success)
        }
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
