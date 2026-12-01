package com.meditrack.app.ui.help

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.meditrack.app.R
import com.meditrack.app.databinding.ActivityHelpBinding

class HelpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHelpBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHelpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnEmergency.setOnClickListener { callEmergency() }
        binding.btnEmail.setOnClickListener { emailSupport() }
    }

    private fun callEmergency() {
        val number = getString(R.string.emergency_number)
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_phone_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun emailSupport() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${getString(R.string.support_email)}")
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.help_email_subject))
            putExtra(Intent.EXTRA_TEXT, getString(R.string.help_email_body))
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_email_app, Toast.LENGTH_SHORT).show()
        }
    }
}
