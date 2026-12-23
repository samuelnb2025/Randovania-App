package org.randovania.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private var romUri: Uri? = null
    private var patchUri: Uri? = null
    private var outputUri: Uri? = null
    private var operationMessageVisible = false
    private var patchInProgress = false
    private val filePickerButtons = mutableListOf<Button>()
    private lateinit var romSelection: TextView
    private lateinit var patchSelection: TextView
    private lateinit var outputSelection: TextView
    private lateinit var status: TextView
    private lateinit var runButton: Button

    private val chooseRom = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        romUri = uri
        romSelection.text = uri?.let(::displayName) ?: "Nenhuma ROM selecionada"
        operationMessageVisible = false
        updateRunButton()
    }

    private val choosePatch =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            patchUri = uri
            patchSelection.text = uri?.let(::displayName) ?: "Nenhum arquivo de seed selecionado"
            operationMessageVisible = false
            updateRunButton()
        }

    private val chooseOutput =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            outputUri = uri
            outputSelection.text = uri?.let(::displayName) ?: "Escolha onde salvar o resultado"
            operationMessageVisible = false
            updateRunButton()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = color(BACKGROUND)
        window.navigationBarColor = color(BACKGROUND)
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(BACKGROUND))
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                view.setPadding(dp(20), bars.top, dp(20), bars.bottom)
                insets
            }
        }

        val scroll = ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(18), 0, dp(20))
        }
        scroll.addView(content, ViewGroup.LayoutParams(-1, -2))
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(buildBrandHeader(), matchWidth())
        content.addView(
            label("PREPARAÇÃO DA SEED", 11f, ACCENT, bold = true).apply {
                letterSpacing = 0.12f
            },
            spaced(30),
        )
        content.addView(label("Pronto para jogar?", 29f, TEXT_PRIMARY, bold = true), matchWidth())
        content.addView(
            label(
                "Aplique uma seed do Randovania à sua ROM de Metroid, direto no celular.",
                15f,
                TEXT_SECONDARY,
            ),
            spaced(8),
        )

        content.addView(buildInfoCard(), spaced(24))

        content.addView(buildFileCard(
            step = "01",
            title = "ROM original",
            description = "Selecione sua cópia limpa do jogo para GBA.",
            selection = { romSelection = it },
            action = { chooseRom.launch(arrayOf("*/*")) },
            accessibilityLabel = "Selecionar ROM original",
        ), spaced(14))

        content.addView(buildFileCard(
            step = "02",
            title = "Arquivo da seed",
            description = "Escolha o JSON de patch exportado pelo Randovania.",
            selection = { patchSelection = it },
            action = { choosePatch.launch(arrayOf("application/json", "text/*", "*/*")) },
            accessibilityLabel = "Selecionar arquivo JSON da seed",
        ), spaced(14))

        content.addView(buildFileCard(
            step = "03",
            title = "ROM patcheada",
            description = "Defina o nome e o local do arquivo final.",
            selection = { outputSelection = it },
            action = { chooseOutput.launch("randovania-patched.gba") },
            accessibilityLabel = "Escolher onde salvar a ROM patcheada",
        ), spaced(14))

        content.addView(buildStatusCard(), spaced(14))
        content.addView(
            label(
                "O app não inclui jogos nem gera seeds. Use uma ROM obtida legalmente.",
                12f,
                TEXT_MUTED,
            ),
            spaced(18),
        )

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(10))
        }
        runButton = Button(this).apply {
            text = "Aplicar patch"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            minHeight = dp(54)
            setTextColor(color(BACKGROUND))
            background = rounded(ACCENT, 16)
            contentDescription = "Aplicar o patch à ROM"
            setOnClickListener { applyPatch() }
        }
        footer.addView(runButton, matchWidth())
        footer.addView(
            label("Processamento local • seus arquivos permanecem no dispositivo", 11f, TEXT_MUTED)
                .apply { gravity = Gravity.CENTER },
            spaced(9),
        )
        page.addView(footer, matchWidth())

        setContentView(page)
        updateRunButton()
    }

    private fun buildBrandHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = TextView(this).apply {
            text = "R"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(color(ACCENT))
            background = rounded(CARD_HIGHLIGHT, 14)
        }
        header.addView(mark, LinearLayout.LayoutParams(dp(48), dp(48)))

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        brand.addView(label("RANDOVANIA", 15f, TEXT_PRIMARY, bold = true), matchWidth())
        brand.addView(
            label("METROID RANDOMIZER", 10f, TEXT_MUTED, bold = true).apply {
                letterSpacing = 0.1f
            },
            spaced(3),
        )
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginStart = dp(12)
        })

        val offline = label("OFFLINE", 10f, ACCENT, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(11), dp(7), dp(11), dp(7))
            background = rounded(CARD_HIGHLIGHT, 40)
            contentDescription = "O patch é processado localmente"
        }
        header.addView(offline)
        return header
    }

    private fun buildInfoCard(): View {
        val card = card()
        card.addView(label("JOGO SUPORTADO", 10f, TEXT_MUTED, bold = true), matchWidth())
        card.addView(
            label("Metroid Fusion  ·  Zero Mission (em desenvolvimento)", 16f, TEXT_PRIMARY, bold = true),
            spaced(7),
        )
        card.addView(
            label("A ROM e o arquivo de patch devem pertencer ao mesmo jogo.", 13f, TEXT_SECONDARY),
            spaced(4),
        )
        return card
    }

    private fun buildFileCard(
        step: String,
        title: String,
        description: String,
        selection: (TextView) -> Unit,
        action: () -> Unit,
        accessibilityLabel: String,
    ): View {
        val card = card()
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(label(step, 11f, ACCENT, bold = true).apply {
            gravity = Gravity.CENTER
            background = rounded(CARD_HIGHLIGHT, 10)
            setPadding(dp(9), dp(6), dp(9), dp(6))
        })
        heading.addView(label(title, 17f, TEXT_PRIMARY, bold = true), LinearLayout.LayoutParams(
            0,
            -2,
            1f,
        ).apply { marginStart = dp(10) })
        card.addView(heading, matchWidth())
        card.addView(label(description, 13f, TEXT_SECONDARY), spaced(8))

        val selected = label("Nenhum arquivo selecionado", 13f, TEXT_MUTED).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(BACKGROUND, 10)
            contentDescription = "$title selecionado"
        }
        selection(selected)
        card.addView(selected, spaced(12))

        val select = Button(this).apply {
            text = when (step) {
                "01" -> "Selecionar ROM"
                "02" -> "Selecionar arquivo JSON"
                else -> "Escolher destino"
            }
            textSize = 14f
            isAllCaps = false
            minHeight = dp(48)
            setTextColor(color(ACCENT))
            background = rounded(CARD_HIGHLIGHT, 10, strokeColor = BORDER)
            contentDescription = accessibilityLabel
            setOnClickListener { action() }
        }
        card.addView(select, spaced(10))
        filePickerButtons.add(select)
        return card
    }

    private fun buildStatusCard(): View {
        val card = card().apply {
            setBackgroundColor(color(CARD_HIGHLIGHT))
        }
        card.addView(label("STATUS", 10f, ACCENT, bold = true), matchWidth())
        status = label(
            "Selecione os três arquivos para habilitar a aplicação do patch.",
            13f,
            TEXT_SECONDARY,
        )
        card.addView(status, spaced(6))
        return card
    }

    private fun applyPatch() {
        if (patchInProgress) return
        val selectedRom = romUri ?: return
        val selectedPatch = patchUri ?: return
        val selectedOutput = outputUri ?: return
        patchInProgress = true
        operationMessageVisible = true
        runButton.isEnabled = false
        filePickerButtons.forEach { it.isEnabled = false }
        status.text = "Aplicando patch… mantenha o app aberto."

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

                check(outputFile.isFile) { "O patcher terminou sem criar o arquivo de saída." }
                contentResolver.openOutputStream(selectedOutput)?.use { stream ->
                    outputFile.inputStream().use { input -> input.copyTo(stream) }
                } ?: error("Não foi possível gravar no destino escolhido.")

                runOnUiThread {
                    status.text = "Patch aplicado. ROM salva como ${displayName(selectedOutput)}."
                }
            } catch (exception: Exception) {
                runOnUiThread {
                    status.text =
                        "Falha ao aplicar o patch: ${exception.message ?: exception.javaClass.simpleName}"
                }
            } finally {
                runOnUiThread {
                    patchInProgress = false
                    filePickerButtons.forEach { it.isEnabled = true }
                    updateRunButton()
                }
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

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) {
                val nameColumn = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameColumn >= 0) return it.getString(nameColumn)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Arquivo selecionado"
    }

    private fun updateRunButton() {
        if (!::runButton.isInitialized) return
        val ready = romUri != null && patchUri != null && outputUri != null
        runButton.isEnabled = ready && !patchInProgress
        runButton.alpha = if (ready && !patchInProgress) 1f else 0.45f
        if (::status.isInitialized && !operationMessageVisible) {
            status.text = if (ready) {
                "Tudo pronto. O patch será aplicado localmente no dispositivo."
            } else {
                val remaining = listOf(romUri, patchUri, outputUri).count { it == null }
                "Falta selecionar ${if (remaining == 1) "1 arquivo" else "$remaining arquivos"}."
            }
        }
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(CARD, 16, strokeColor = BORDER)
    }

    private fun label(
        value: String,
        size: Float,
        textColor: Int,
        bold: Boolean = false,
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color(textColor))
        if (bold) typeface = Typeface.DEFAULT_BOLD
        includeFontPadding = true
    }

    private fun rounded(
        fillColor: Int,
        radius: Int,
        strokeColor: Int? = null,
    ) = GradientDrawable().apply {
        setColor(color(fillColor))
        cornerRadius = dp(radius).toFloat()
        strokeColor?.let { setStroke(dp(1), color(it)) }
    }

    private fun color(rgb: Int) = Color.rgb(
        Color.red(rgb),
        Color.green(rgb),
        Color.blue(rgb),
    )

    private fun matchWidth() = LinearLayout.LayoutParams(-1, -2)

    private fun spaced(top: Int = 12) = matchWidth().apply { topMargin = dp(top) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private companion object {
        const val BACKGROUND = 0xFF111317.toInt()
        const val CARD = 0xFF1C2027.toInt()
        const val CARD_HIGHLIGHT = 0xFF252B35.toInt()
        const val BORDER = 0xFF343B46.toInt()
        const val TEXT_PRIMARY = 0xFFF1F4F8.toInt()
        const val TEXT_SECONDARY = 0xFFB4BFCC.toInt()
        const val TEXT_MUTED = 0xFF83909F.toInt()
        const val ACCENT = 0xFF65D7CB.toInt()
    }
}
