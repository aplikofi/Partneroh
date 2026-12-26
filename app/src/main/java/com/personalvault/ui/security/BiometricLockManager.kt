package com.personalvault.ui.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

/**
 * Native Android BiometricPrompt & Device Credential authenticator (API 28+, zero external library).
 */
object BiometricLockManager {

    @Volatile
    private var suppressNextRelockFlag: Boolean = false

    fun suppressNextRelock() {
        suppressNextRelockFlag = true
    }

    fun consumeSuppressNextRelock(): Boolean {
        val current = suppressNextRelockFlag
        suppressNextRelockFlag = false
        return current
    }

    fun canAuthenticate(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            if (bm != null) {
                val res = bm.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                return res == BiometricManager.BIOMETRIC_SUCCESS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val bm = context.getSystemService(BiometricManager::class.java)
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            @Suppress("DEPRECATION")
            val bioOk = bm?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
            return bioOk || (km?.isDeviceSecure == true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            return km?.isDeviceSecure == true
        }
        return false
    }

    fun authenticate(
        activity: Activity,
        title: String,
        subtitle: String,
        description: String? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Biometric authentication requires Android 9 or higher")
            return
        }

        if (!canAuthenticate(activity)) {
            onError("Set up a fingerprint or screen lock in Android Settings first")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val cancellationSignal = CancellationSignal()

        val builder = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)
        if (!description.isNullOrBlank()) {
            builder.setDescription(description)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        } else {
            builder.setNegativeButton("Cancel", executor) { _, _ ->
                onError("Authentication cancelled")
            }
        }

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onError(errString?.toString() ?: "Authentication cancelled")
            }

            override fun onAuthenticationFailed() {
                // System keeps prompt open and lets user retry fingerprint
            }
        }

        builder.build().authenticate(cancellationSignal, executor, callback)
    }
}

