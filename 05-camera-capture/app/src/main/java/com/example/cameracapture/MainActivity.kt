package com.example.cameracapture

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.cameracapture.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val preferences by lazy { getSharedPreferences("camera", MODE_PRIVATE) }
    private val photoDirectory get() = File(filesDir, "photos")
    private var pendingName: String? = null

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingName?.let { File(photoDirectory, it) }
        pendingName = null
        preferences.edit().remove("pending").apply()
        if (success && file != null && file.length() > 0) {
            preferences.edit().putString("last_photo", file.name).apply()
            showPhoto(file)
            message(R.string.saved)
        } else {
            file?.delete()
            message(if (success) R.string.capture_error else R.string.cancelled)
        }
        binding.buttonCapture.isEnabled = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        pendingName = savedInstanceState?.getString("pending") ?: preferences.getString("pending", null)
        preferences.getString("last_photo", null)?.let { name ->
            val file = File(photoDirectory, name)
            if (file.exists()) showPhoto(file)
        }
        binding.buttonCapture.setOnClickListener { capture() }
    }

    private fun capture() {
        try {
            if (!photoDirectory.exists() && !photoDirectory.mkdirs()) throw IOException("Cannot create photos directory")

            pendingName?.let { File(photoDirectory, it).delete() }
            val file = File.createTempFile("photo_", ".jpg", photoDirectory)
            pendingName = file.name
            preferences.edit().putString("pending", file.name).apply()
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            binding.buttonCapture.isEnabled = false
            takePicture.launch(uri)
        } catch (_: ActivityNotFoundException) {
            captureFailed(R.string.no_camera)
        } catch (_: IOException) {
            captureFailed(R.string.capture_error)
        } catch (_: SecurityException) {
            captureFailed(R.string.capture_error)
        }
    }

    private fun captureFailed(messageId: Int) {
        pendingName?.let { File(photoDirectory, it).delete() }
        pendingName = null
        preferences.edit().remove("pending").apply()
        binding.buttonCapture.isEnabled = true
        message(messageId)
    }

    private fun showPhoto(file: File) {
        lifecycleScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) { PhotoDecoder.decode(file) }
                binding.imagePhoto.setImageBitmap(bitmap)
                binding.textEmpty.visibility = View.GONE
                binding.buttonCapture.setText(R.string.retake)
                binding.textPhotoInfo.text = getString(R.string.photo_info, file.name, file.length(), file.absolutePath)
            } catch (_: IOException) {
                message(R.string.preview_error)
            }
        }
    }

    private fun message(id: Int) = Snackbar.make(binding.root, id, Snackbar.LENGTH_LONG).show()

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pending", pendingName)
        super.onSaveInstanceState(outState)
    }
}
