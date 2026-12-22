package org.randovania.app

import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private var romUri: Uri? = null
    private var patchUri: Uri? = null
    private var outputUri: Uri? = null
    private lateinit var status: TextView
    private lateinit var romButton: Button
    private lateinit var patchButton: Button
    private lateinit var outputButton: Button
    private lateinit var runButton: Button

    private val chooseRom = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        romUri = uri
        romButton.text = uri?.lastPathSegment?.substringAfterLast('/') ?: "Selecionar ROM"
        updateRunButton()
    }

    private val choosePatch = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        patchUri = uri
        patchButton.text = uri?.lastPathSegment?.substringAfterLast('/') ?: "Selecionar JSON"
        updateRunButton()
    }

    private val chooseOutput = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument(
            "application/octet-stream"
        )
    ) { uri ->
        outputUri = uri
        outputButton.text = if (uri == null) "Escolher destino da ROM" else "Destino escolhido"
        updateRunButton()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                view.setPadding(dp(20), bars.top + dp(16), dp(20), bars.bottom + dp(16))
                insets
            }
        }

        content.addView(TextView(this).apply {
            text = "Patch de ROM MARS"
            textSize = 24f
        }, matchWidth())
        content.addView(TextView(this).apply {
            text = "Escolha uma ROM original, o JSON de patch e onde salvar a ROM gerada."
            textSize = 16f
        }, spaced())

        romButton = addButton(content, "Selecionar ROM") {
            chooseRom.launch(arrayOf("*/*"))
        }
        patchButton = addButton(content, "Selecionar JSON") {
            choosePatch.launch(arrayOf("application/json", "text/*", "*/*"))
        }
        outputButton = addButton(content, "Escolher destino da ROM") {
            chooseOutput.launch("randovania-patched.gba")
        }
        runButton = addButton(content, "Aplicar patch") {
            applyPatch()
        }
        runButton.isEnabled = false
        status = TextView(this).apply {
            text = "O APK não inclui ROMs. Selecione seus próprios arquivos."
            textSize = 14f
        }
        content.addView(status, spaced())
        setContentView(content)
    }

    private fun applyPatch() {
        val selectedRom = romUri ?: return
        val selectedPatch = patchUri ?: return
        val selectedOutput = outputUri ?: return
        runButton.isEnabled = false
        status.text = "Aplicando patch..."

        executor.execute {
            try {
                val romFile = copyToCache(selectedRom, "input-rom.gba")
                val patchFile = copyToCache(selectedPatch, "patch-data.json")
                val outputFile = File(cacheDir, "patched-rom.gba")
                outputFile.delete()

                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(this))
                }
                Python.getInstance().getModule("android_patcher").callAttr(
                    "patch_rom",
                    romFile.absolutePath,
                    outputFile.absolutePath,
                    patchFile.absolutePath,
                )

                if (!outputFile.isFile) {
                    error("O patcher terminou sem criar o arquivo de saída.")
                }
                contentResolver.openOutputStream(selectedOutput)?.use { stream ->
                    outputFile.inputStream().use { input -> input.copyTo(stream) }
                } ?: error("Não foi possível gravar no destino escolhido.")

                runOnUiThread { status.text = "ROM patcheada salva com sucesso." }
            } catch (exception: Exception) {
                runOnUiThread {
                    status.text = "Falha ao aplicar o patch: ${exception.message ?: exception.javaClass.simpleName}"
                }
            } finally {
                runOnUiThread { updateRunButton() }
            }
        }
    }

    private fun copyToCache(uri: Uri, fileName: String): File {
        val destination = File(cacheDir, fileName)
        contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Não foi possível ler o arquivo selecionado.")
        return destination
    }

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setOnClickListener { action() }
            parent.addView(this, spaced())
        }
    }

    private fun updateRunButton() {
        if (::runButton.isInitialized) {
            runButton.isEnabled = romUri != null && patchUri != null && outputUri != null
        }
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    private fun spaced() = matchWidth().apply { topMargin = dp(12) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
