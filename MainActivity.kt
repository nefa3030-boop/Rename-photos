package ir.shamsirenamer

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import ir.shamsirenamer.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // لیست جداگانه برای عکس و ویدیو
    private val selectedImages = mutableListOf<Uri>()
    private val selectedVideos = mutableListOf<Uri>()

    // انتخاب چند عکس
    private val pickImages = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedImages.clear()
            selectedImages.addAll(uris)
            updateStatus()
        }
    }

    // انتخاب چند ویدیو
    private val pickVideos = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedVideos.clear()
            selectedVideos.addAll(uris)
            updateStatus()
        }
    }

    // درخواست مجوز عکس
    private val requestImagePermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it }) pickImages.launch("image/*")
        else Toast.makeText(this, "مجوز دسترسی به عکس‌ها داده نشد", Toast.LENGTH_LONG).show()
    }

    // درخواست مجوز ویدیو
    private val requestVideoPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it }) pickVideos.launch("video/*")
        else Toast.makeText(this, "مجوز دسترسی به ویدیوها داده نشد", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnDateType.setOnClickListener {
            Toast.makeText(this, "تاریخ شمسی (جلالی) انتخاب شده", Toast.LENGTH_SHORT).show()
        }

        // دکمه انتخاب عکس
        binding.btnSelectImages.setOnClickListener {
            checkAndPickImages()
        }

        // دکمه انتخاب ویدیو
        binding.btnSelectVideos.setOnClickListener {
            checkAndPickVideos()
        }

        // دکمه اصلی
        binding.btnRename.setOnClickListener {
            val total = selectedImages.size + selectedVideos.size
            if (total == 0) {
                Toast.makeText(this, "ابتدا عکس یا ویدیو انتخاب کنید", Toast.LENGTH_SHORT).show()
            } else {
                startRenaming()
            }
        }
    }

    private fun checkAndPickImages() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                val ok = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
                if (ok) pickImages.launch("image/*")
                else requestImagePermission.launch(arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val ok = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
                if (ok) pickImages.launch("image/*")
                else requestImagePermission.launch(arrayOf(Manifest.permission.READ_MEDIA_IMAGES))
            }
            else -> pickImages.launch("image/*")
        }
    }

    private fun checkAndPickVideos() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                val ok = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
                if (ok) pickVideos.launch("video/*")
                else requestVideoPermission.launch(arrayOf(
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val ok = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
                if (ok) pickVideos.launch("video/*")
                else requestVideoPermission.launch(arrayOf(Manifest.permission.READ_MEDIA_VIDEO))
            }
            else -> pickVideos.launch("video/*")
        }
    }

    private fun updateStatus() {
        val imgCount = selectedImages.size
        val vidCount = selectedVideos.size
        val parts = mutableListOf<String>()
        if (imgCount > 0) parts.add("$imgCount عکس")
        if (vidCount > 0) parts.add("$vidCount ویدیو")
        binding.tvStatus.text = if (parts.isEmpty()) "هیچ فایلی انتخاب نشده"
                                 else "${parts.joinToString(" و ")} انتخاب شده"
    }

    private fun startRenaming() {
        val usePersian = binding.cbPersianDigits.isChecked
        val addTime = binding.cbAddTime.isChecked

        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.tvLog.text = ""
            binding.tvStatus.text = "در حال تغییر نام..."

            val results = withContext(Dispatchers.IO) {
                val all = mutableListOf<RenameResult>()
                selectedImages.forEach { uri ->
                    all.add(FileRenamer.renameFile(this@MainActivity, uri, usePersian, addTime, isVideo = false))
                }
                selectedVideos.forEach { uri ->
                    all.add(FileRenamer.renameFile(this@MainActivity, uri, usePersian, addTime, isVideo = true))
                }
                all
            }

            binding.progressBar.visibility = View.GONE

            val success = results.count { it.success }
            val failed = results.count { !it.success }

            val log = buildString {
                appendLine("✅ موفق: $success  |  ❌ ناموفق: $failed")
                appendLine("─────────────────────────")
                results.forEach { r ->
                    if (r.success) {
                        appendLine("✅ ${r.originalName}")
                        appendLine("   ➜ ${r.newName}")
                    } else {
                        appendLine("❌ ${r.originalName}")
                        appendLine("   خطا: ${r.error}")
                    }
                }
            }

            binding.tvLog.text = log
            binding.tvStatus.text = "تمام شد — موفق: $success | ناموفق: $failed"

            if (success > 0) {
                selectedImages.clear()
                selectedVideos.clear()
            }

            Toast.makeText(this@MainActivity, "تغییر نام انجام شد: $success موفق", Toast.LENGTH_LONG).show()
        }
    }
}
