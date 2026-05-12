package com.kishore.otpguard

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.WindowManager
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

class AuthActivity : AppCompatActivity() {

    private lateinit var otp: String
    private lateinit var app: String
    private lateinit var msg: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        otp = intent.getStringExtra("OTP") ?: "Unknown"
        app = intent.getStringExtra("APP") ?: "Unknown"
        msg = intent.getStringExtra("MSG") ?: ""

        // If no PIN set yet, force user to create one first
        if (!PinManager.isPinSet(this)) {
            showCreatePinDialog()
        } else {
            startBiometricAuth()
        }
    }

    // ─── Biometric Auth ───────────────────────────────────────────

    private fun startBiometricAuth() {
        val executor = ContextCompat.getMainExecutor(this)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                showOTP()
            }
            override fun onAuthenticationFailed() {
                Toast.makeText(this@AuthActivity,
                    "Biometric failed — try again or use PIN",
                    Toast.LENGTH_SHORT).show()
            }
            override fun onAuthenticationError(code: Int, errMsg: CharSequence) {
                // User cancelled biometric — offer PIN fallback
                showPinFallback()
            }
        }

        val prompt = BiometricPrompt(this, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("OTP Received from $app")
            .setSubtitle("Use fingerprint or face to view OTP")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .setNegativeButtonText("Use PIN instead")  // cancel = go to PIN
            .build()

        val biometricManager = BiometricManager.from(this)
        when (biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
        )) {
            BiometricManager.BIOMETRIC_SUCCESS -> prompt.authenticate(info)
            else -> showPinFallback() // no biometric available, go straight to PIN
        }
    }

    // ─── PIN Fallback ─────────────────────────────────────────────

    private fun showPinFallback() {
        if (PinManager.isLockedOut(this)) {
            AlertDialog.Builder(this)
                .setTitle("Too many attempts")
                .setMessage("You have entered the wrong PIN 3 times. Access is locked.")
                .setPositiveButton("OK") { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return
        }

        val attempts = PinManager.getFailedAttempts(this)
        val remaining = 3 - attempts

        val input = EditText(this).apply {
            hint = "Enter your OTPGuard PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setPadding(48, 32, 48, 32)
        }

        AlertDialog.Builder(this)
            .setTitle("Enter PIN")
            .setMessage("Attempts remaining: $remaining")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->
                val entered = input.text.toString()
                if (PinManager.verifyPin(this, entered)) {
                    showOTP()
                } else {
                    val newRemaining = 3 - PinManager.getFailedAttempts(this)
                    if (PinManager.isLockedOut(this)) {
                        Toast.makeText(this, "Locked out!", Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(this,
                            "Wrong PIN — $newRemaining attempts left",
                            Toast.LENGTH_SHORT).show()
                        showPinFallback()
                    }
                }
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    // ─── First time PIN setup ─────────────────────────────────────

    private fun showCreatePinDialog() {
        val input = EditText(this).apply {
            hint = "Create a 4-6 digit PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setPadding(48, 32, 48, 32)
        }

        AlertDialog.Builder(this)
            .setTitle("Set up your backup PIN")
            .setMessage("This PIN will be used if biometric authentication is unavailable.")
            .setView(input)
            .setPositiveButton("Save PIN") { _, _ ->
                val pin = input.text.toString()
                if (pin.length < 4) {
                    Toast.makeText(this, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show()
                    showCreatePinDialog()
                } else {
                    PinManager.savePin(this, pin)
                    Toast.makeText(this, "PIN saved! Now authenticate.", Toast.LENGTH_SHORT).show()
                    startBiometricAuth()
                }
            }
            .setCancelable(false)
            .show()
    }

    // ─── Show OTP after successful auth ──────────────────────────

    private fun showOTP() {
        AlertDialog.Builder(this)
            .setTitle("OTP from $app")
            .setMessage("Code: $otp\n\n$msg")
            .setPositiveButton("Copy & Close") { _, _ ->
                val cb = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("OTP", otp))
                Toast.makeText(this, "Copied!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .setNegativeButton("Close") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }
}