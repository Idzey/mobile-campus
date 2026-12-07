package com.example.internalstorage

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.internalstorage.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val storage by lazy { NoteStorage(applicationContext) }
    private var resultText: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            insets
        }
        resultText = savedInstanceState?.getString("result")
        resultText?.let { binding.textResult.text = it }
        updateFileInfo()
        binding.buttonSave.setOnClickListener {
            val text = binding.editContent.text?.toString().orEmpty()
            performIo {
                withContext(Dispatchers.IO) { storage.write(text) }
                updateFileInfo()
                message(getString(R.string.saved, text.toByteArray(Charsets.UTF_8).size))
            }
        }
        binding.buttonRead.setOnClickListener {
            performIo {
                val text = withContext(Dispatchers.IO) { storage.read() }
                resultText = text.ifEmpty { getString(R.string.empty_file) }
                binding.textResult.text = resultText
                updateFileInfo()
                message(getString(R.string.loaded))
            }
        }
        binding.buttonClear.setOnClickListener { binding.editContent.text?.clear() }
    }

    private fun performIo(action: suspend () -> Unit) {
        lifecycleScope.launch {
            binding.buttonSave.isEnabled = false
            binding.buttonRead.isEnabled = false
            try {
                action()
            } catch (_: FileNotFoundException) {
                message(getString(R.string.missing))
            } catch (_: IOException) {
                message(getString(R.string.io_error))
            } finally {
                binding.buttonSave.isEnabled = true
                binding.buttonRead.isEnabled = true
            }
        }
    }

    private fun updateFileInfo() {
        val file = storage.file
        binding.textFileInfo.text = if (file.exists()) {
            getString(R.string.file_info, file.length(), file.absolutePath)
        } else getString(R.string.no_file)
    }

    private fun message(text: String) = Snackbar.make(binding.root, text, Snackbar.LENGTH_LONG).show()

    override fun onSaveInstanceState(outState: Bundle) {
        resultText?.let { outState.putString("result", it) }
        super.onSaveInstanceState(outState)
    }
}
