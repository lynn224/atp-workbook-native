package com.lynn224.wgoffline.ui

import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.lynn224.wgoffline.R
import com.lynn224.wgoffline.core.GenerationConfig
import com.lynn224.wgoffline.core.OoxmlStreamer
import com.lynn224.wgoffline.core.PhotoEntry
import com.lynn224.wgoffline.core.WorkflowType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.zip.ZipInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var spinnerWorkflow: Spinner
    private lateinit var etSiteId: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var tvStatus: TextView

    private var selectedZipUri: Uri? = null
    private val loadedPhotos = mutableListOf<PhotoEntry>()

    private val pickZipLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedZipUri = uri
            parseZipPhotos(uri)
        }
    }

    private val saveXlsxLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            runGeneration(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spinnerWorkflow = findViewById(R.id.spinnerWorkflow)
        etSiteId = findViewById(R.id.etSiteId)
        progressBar = findViewById(R.id.progressBar)
        tvStatus = findViewById(R.id.tvStatus)

        val workflows = WorkflowType.values().map { it.displayName }
        spinnerWorkflow.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, workflows)

        findViewById<Button>(R.id.btnSelectZip).setOnClickListener {
            pickZipLauncher.launch(arrayOf("application/zip"))
        }

        findViewById<Button>(R.id.btnGenerate).setOnClickListener {
            val siteId = etSiteId.text.toString().ifBlank { "ATP_SITE" }
            saveXlsxLauncher.launch("ATP_${siteId}.xlsx")
        }
    }

    private fun parseZipPhotos(uri: Uri) {
        tvStatus.text = "Membaca isi ZIP..."
        progressBar.progress = 0
        loadedPhotos.clear()
        val selectedWf = WorkflowType.values()[spinnerWorkflow.selectedItemPosition]

        CoroutineScope(Dispatchers.IO).launch {
            contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream.buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val lower = entry.name.lowercase()
                        if (!entry.isDirectory && (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png"))) {
                            val fileName = entry.name.substringAfterLast('/')
                            loadedPhotos.add(
                                PhotoEntry(
                                    fileName = fileName,
                                    entryPath = entry.name,
                                    workflow = selectedWf,
                                    label = fileName.substringBeforeLast('.'),
                                    bytes = zis.readBytes()
                                )
                            )
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            withContext(Dispatchers.Main) {
                progressBar.progress = 100
                tvStatus.text = "Siap: ${loadedPhotos.size} foto terdeteksi dari ZIP."
            }
        }
    }

    private fun runGeneration(outputUri: Uri) {
        val siteId = etSiteId.text.toString().ifBlank { "ATP_SITE" }
        val selectedWf = WorkflowType.values()[spinnerWorkflow.selectedItemPosition]
        val config = GenerationConfig(siteId, selectedWf, loadedPhotos)

        progressBar.progress = 0
        tvStatus.text = "Memulai proses generate..."

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val templateStream = assets.open("atp_default_template.xlsx")
                contentResolver.openOutputStream(outputUri)?.use { outStream ->
                    OoxmlStreamer.generateWorkbook(templateStream, outStream, config) { pct, msg ->
                        runOnUiThread {
                            progressBar.progress = pct
                            tvStatus.text = "$msg ($pct%)"
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvStatus.text = "Error: ${e.message ?: "Pastikan atp_default_template.xlsx ada di assets/"}"
                }
            }
        }
    }
}
