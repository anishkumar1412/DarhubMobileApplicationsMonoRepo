package com.darhub.krishikart.ui.view

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.darhub.krishikart.MainActivity
import com.darhub.krishikart.R
import com.darhub.krishikart.databinding.ActivitySplashBinding
import com.darhub.krishikart.ui.auth.LoginActivity
import com.darhub.krishikart.ui.util.SessionManager

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val videoPath = "android.resource://" + packageName + "/" + R.raw.krishikart
        val uri = Uri.parse(videoPath)
        binding.videoView.setVideoURI(uri)

        // Navigate to MainActivity when video finishes
        binding.videoView.setOnCompletionListener {
            startNextActivity()
        }

        // Fallback in case of video playback error
        binding.videoView.setOnErrorListener { _, _, _ ->
            startNextActivity()
            true
        }

        // Wait until it's ready, then make background transparent to show video, and start
        binding.videoView.setOnPreparedListener { mp ->
            mp.start()
            // Optional: Make background null after starting to prevent flashing
            binding.videoView.background = null
        }
    }

    private fun startNextActivity() {
        val sessionManager = SessionManager(this)
        val intent = if (sessionManager.isLoggedIn()) {
            Intent(this, MainActivity::class.java)
        } else {
            Intent(this, LoginActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
