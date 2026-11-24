package com.example.mobilemorozova.presentation.splash

import android.content.SharedPreferences
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobilemorozova.domain.NetworkRepository
import com.example.mobilemorozova.domain.OnboardingRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class SplashDestination { NO_INTERNET, ONBOARDING, LOGIN, MAIN }

class SplashViewModel(
    private val networkRepository: NetworkRepository,
    private val onboardingRepository: OnboardingRepository,
    private val sessionPreferences: SharedPreferences
) : ViewModel() {

    private val _destination = MutableLiveData<SplashDestination>()
    val destination: LiveData<SplashDestination> = _destination

    init {
        viewModelScope.launch {
            delay(SPLASH_DELAY_MS)
            _destination.value = when {
                !networkRepository.hasInternet() -> SplashDestination.NO_INTERNET
                !onboardingRepository.isOnboardingDone() -> SplashDestination.ONBOARDING
                !isTokenValid() -> SplashDestination.LOGIN
                else -> SplashDestination.MAIN
            }
        }
    }

    // Проверяем сохранённую сессию Supabase, чтобы пользователь не входил заново при каждом запуске.
    private fun isTokenValid(): Boolean =
        !sessionPreferences.getString("access_token", null).isNullOrBlank() &&
        !sessionPreferences.getString("refresh_token", null).isNullOrBlank() &&
        !sessionPreferences.getString("user_id", null).isNullOrBlank()

    companion object {
        private const val SPLASH_DELAY_MS = 2500L
    }
}