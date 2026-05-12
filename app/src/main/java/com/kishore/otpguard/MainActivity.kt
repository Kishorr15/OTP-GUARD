package com.kishore.otpguard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager

class MainActivity : AppCompatActivity() {

    private lateinit var masterSwitch: Switch
    private lateinit var statusBadge: TextView
    private lateinit var toggleSubtitle: TextView
    private lateinit var notifIcon: TextView
    private lateinit var notifStatus: TextView
    private lateinit var grantNotifBtn: Button
    private lateinit var bioIcon: TextView
    private lateinit var bioStatus: TextView
    private lateinit var pinIcon: TextView
    private lateinit var pinStatus: TextView
    private lateinit var setPinBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        masterSwitch = findViewById(R.id.masterSwitch)
        statusBadge = findViewById(R.id.statusBadge)
        toggleSubtitle = findViewById(R.id.toggleSubtitle)
        notifIcon = findViewById(R.id.notifIcon)
        notifStatus = findViewById(R.id.notifStatus)
        grantNotifBtn = findViewById(R.id.grantNotifBtn)
        bioIcon = findViewById(R.id.bioIcon)
        bioStatus = findViewById(R.id.bioStatus)
        pinIcon = findViewById(R.id.pinIcon)
        pinStatus = findViewById(R.id.pinStatus)
        setPinBtn = findViewById(R.id.setPinBtn)

        val prefs = getSharedPreferences("otp_guard_prefs", MODE_PRIVATE)
        masterSwitch.isChecked = prefs.getBoolean("enabled", true)

        masterSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("enabled", isChecked).apply()
            if (isChecked) {
                statusBadge.text = "● ACTIVE"
                toggleSubtitle.text = "Intercepting all OTP notifications"
            } else {
                statusBadge.text = "● INACTIVE"
                toggleSubtitle.text = "Protection is turned off"
            }
        }

        grantNotifBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        setPinBtn.setOnClickListener {
            showSetPinDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        // Notification access
        if (hasNotificationAccess()) {
            notifIcon.text = "✓"
            notifIcon.setTextColor(0xFF4CAF50.toInt())
            notifStatus.text = "Granted"
            notifStatus.setTextColor(0xFF4CAF50.toInt())
            grantNotifBtn.visibility = android.view.View.GONE
        } else {
            notifIcon.text = "✗"
            notifIcon.setTextColor(0xFFF44336.toInt())
            notifStatus.text = "Not granted — tap Grant"
            notifStatus.setTextColor(0xFFF44336.toInt())
            grantNotifBtn.visibility = android.view.View.VISIBLE
        }

        // Biometric
        val bioManager = BiometricManager.from(this)
        when (bioManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
        )) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                bioIcon.text = "✓"
                bioIcon.setTextColor(0xFF4CAF50.toInt())
                bioStatus.text = "Fingerprint + Face available"
                bioStatus.setTextColor(0xFF4CAF50.toInt())
            }
            else -> {
                bioIcon.text = "✗"
                bioIcon.setTextColor(0xFFF44336.toInt())
                bioStatus.text = "No biometric enrolled"
                bioStatus.setTextColor(0xFFF44336.toInt())
            }
        }

        // PIN
        if (PinManager.isPinSet(this)) {
            pinIcon.text = "✓"
            pinIcon.setTextColor(0xFF4CAF50.toInt())
            pinStatus.text = "Set — tap to change"
            pinStatus.setTextColor(0xFF4CAF50.toInt())
            setPinBtn.text = "Change"
        } else {
            pinIcon.text = "!"
            pinIcon.setTextColor(0xFFFF9800.toInt())
            pinStatus.text = "Not set"
            pinStatus.setTextColor(0xFFFF9800.toInt())
            setPinBtn.text = "Set PIN"
        }
    }

    private fun showSetPinDialog() {
        val input = EditText(this).apply {
            hint = "Enter 4-6 digit PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("Set Backup PIN")
            .setMessage("Used when biometric is unavailable")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val pin = input.text.toString()
                if (pin.length < 4) {
                    Toast.makeText(this, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show()
                } else {
                    PinManager.savePin(this, pin)
                    Toast.makeText(this, "PIN saved!", Toast.LENGTH_SHORT).show()
                    updateStatus()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun hasNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, "enabled_notification_listeners"
        )
        return enabled?.contains(packageName) == true
    }
}