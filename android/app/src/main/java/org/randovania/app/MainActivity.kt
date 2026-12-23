package org.randovania.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.security.SecureRandom
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val progressHandler = Handler(Looper.getMainLooper())
    private var romUri: Uri? = null
    private var outputUri: Uri? = null
    private var generatedPatchFile: File? = null
    private var operationMessageVisible = false
    private var patchInProgress = false
    private var seedGenerationInProgress = false
    private var presetsReady = false
    private var selectedPreset: PresetOption? = null
    private val presets = mutableListOf<PresetOption>()
    private val filePickerButtons = mutableListOf<Button>()
    private lateinit var presetSpinner: Spinner
    private lateinit var seedNumberInput: EditText
    private lateinit var randomSeedButton: Button
    private lateinit var generateButton: Button
    private lateinit var romSelection: TextView
    private lateinit var outputSelection: TextView
    private lateinit var status: TextView
    private lateinit var runButton: Button
    private lateinit var seedSummary: TextView

    private val chooseRom = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        romUri = uri
        romSelection.text = uri?.let(::displayName) ?: "Nenhuma ROM selecionada"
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
        content.addView(buildSeedCard(), spaced(14))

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
            title = "ROM patcheada",
            description = "Defina o nome e o local do arquivo final.",
            selection = { outputSelection = it },
            action = { chooseOutput.launch("randovania-patched.gba") },
            accessibilityLabel = "Escolher onde salvar a ROM patcheada",
        ), spaced(14))

        content.addView(buildStatusCard(), spaced(14))
        content.addView(
            label(
                "A geração da seed e o patch são feitos localmente. Use uma ROM obtida legalmente.",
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
        loadPresets()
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
        card.addView(label("Metroid Fusion", 16f, TEXT_PRIMARY, bold = true), spaced(7))
        card.addView(
            label("Gere uma seed offline com um preset oficial do Randovania.", 13f, TEXT_SECONDARY),
            spaced(4),
        )
        return card
    }

    private fun buildSeedCard(): View {
        val card = card()
        card.addView(label("PRESET", 10f, TEXT_MUTED, bold = true), matchWidth())
        card.addView(
            label("Configure sua seed", 18f, TEXT_PRIMARY, bold = true),
            spaced(6),
        )
        card.addView(
            label("Escolha um preset e informe o número da seed.", 13f, TEXT_SECONDARY),
            spaced(4),
        )

        presetSpinner = Spinner(this).apply {
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = rounded(BACKGROUND, 10, strokeColor = BORDER)
            isEnabled = false
            contentDescription = "Preset de Metroid Fusion"
        }
        card.addView(presetSpinner, spaced(12))

        val seedRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        seedNumberInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
            textSize = 16f
            setTextColor(color(TEXT_PRIMARY))
            setHintTextColor(color(TEXT_MUTED))
            hint = "Número da seed"
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(BACKGROUND, 10, strokeColor = BORDER)
            setText(SecureRandom().nextInt(Int.MAX_VALUE).toString())
            contentDescription = "Número da seed"
        }
        seedRow.addView(seedNumberInput, LinearLayout.LayoutParams(0, dp(50), 1f))
        randomSeedButton = Button(this).apply {
            text = "Aleatória"
            textSize = 13f
            isAllCaps = false
            minHeight = dp(48)
            setTextColor(color(ACCENT))
            background = rounded(CARD_HIGHLIGHT, 10, strokeColor = BORDER)
            setOnClickListener {
                seedNumberInput.setText(SecureRandom().nextInt(Int.MAX_VALUE).toString())
            }
        }
        seedRow.addView(randomSeedButton, LinearLayout.LayoutParams(-2, dp(50)).apply {
            marginStart = dp(8)
        })
        card.addView(seedRow, spaced(10))

        seedSummary = label("Nenhuma seed gerada.", 12f, TEXT_MUTED)
        card.addView(seedSummary, spaced(8))
        generateButton = Button(this).apply {
            text = "Gerar seed offline"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            minHeight = dp(50)
            setTextColor(color(BACKGROUND))
            background = rounded(ACCENT, 12)
            contentDescription = "Gerar seed de Metroid Fusion offline"
            setOnClickListener { generateSeed() }
        }
        card.addView(generateButton, spaced(10))
        seedNumberInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                invalidateGeneratedSeed()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        presetSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long,
            ) {
                selectedPreset = presets.getOrNull(position)
                invalidateGeneratedSeed()
            }
        }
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
            "Carregando os presets oficiais de Metroid Fusion…",
            13f,
            TEXT_SECONDARY,
        )
        card.addView(status, spaced(6))
        return card
    }

    private fun loadPresets() {
        executor.execute {
            try {
                startPython()
                val result = Python.getInstance().getModule("android_randovania")
                    .callAttr("list_fusion_presets", File(filesDir, "randovania-data").absolutePath)
                    .toString()
                val jsonPresets = JSONArray(result)
                val loaded = (0 until jsonPresets.length()).map { index ->
                    val item = jsonPresets.getJSONObject(index)
                    PresetOption(item.getString("filename"), item.getString("name"))
                }
                runOnUiThread {
                    presets.clear()
                    presets.addAll(loaded)
                    presetsReady = presets.isNotEmpty()
                    val adapter = object : ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        presets.map { it.name },
                    ) {
                        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                            return (super.getView(position, convertView, parent) as TextView).apply {
                                setTextColor(color(TEXT_PRIMARY))
                            }
                        }

                        override fun getDropDownView(
                            position: Int,
                            convertView: View?,
                            parent: ViewGroup,
                        ): View {
                            return (super.getDropDownView(position, convertView, parent) as TextView).apply {
                                setTextColor(color(TEXT_PRIMARY))
                                setBackgroundColor(color(CARD))
                                setPadding(dp(12), dp(12), dp(12), dp(12))
                            }
                        }
                    }
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    presetSpinner.adapter = adapter
                    presetSpinner.isEnabled = presetsReady
                    selectedPreset = presets.firstOrNull()
                    updateRunButton()
                }
            } catch (exception: Exception) {
                runOnUiThread {
                    presetsReady = false
                    status.text =
                        "Falha ao carregar os presets: ${exception.message ?: exception.javaClass.simpleName}"
                    operationMessageVisible = true
                    updateRunButton()
                }
            }
        }
    }

    private fun generateSeed() {
        if (seedGenerationInProgress || patchInProgress) return
        val preset = selectedPreset ?: return
        val seed = seedNumberInput.text.toString().toLongOrNull()
        if (seed == null || seed !in 0..2_147_483_646L) {
            seedSummary.text = "Informe um número entre 0 e 2147483646."
            return
        }

        invalidateGeneratedSeed()
        seedGenerationInProgress = true
        operationMessageVisible = true
        status.text = "Iniciando o gerador local…"
        generateButton.text = "Gerando…"
        updateRunButton()
        progressHandler.post(generationProgress)

        executor.execute {
            try {
                startPython()
                val output = File(filesDir, "seeds/fusion-$seed.json")
                val result = Python.getInstance().getModule("android_randovania")
                    .callAttr(
                        "generate_fusion_seed",
                        File(filesDir, "randovania-data").absolutePath,
                        preset.filename,
                        seed,
                        output.absolutePath,
                    ).toString()
                val generated = JSONObject(result)
                check(output.isFile) { "O gerador terminou sem criar os dados do patch." }
                runOnUiThread {
                    generatedPatchFile = output
                    seedSummary.text =
                        "Seed ${generated.getString("seed_number")} · ${generated.getString("seed_hash")} · " +
                            generated.getString("word_hash")
                    operationMessageVisible = false
                }
            } catch (exception: Exception) {
                runOnUiThread {
                    generatedPatchFile = null
                    seedSummary.text =
                        "Falha ao gerar a seed: ${exception.message ?: exception.javaClass.simpleName}"
                    operationMessageVisible = true
                    status.text = seedSummary.text
                }
            } finally {
                runOnUiThread {
                    seedGenerationInProgress = false
                    generateButton.text = "Gerar seed offline"
                    progressHandler.removeCallbacks(generationProgress)
                    updateRunButton()
                }
            }
        }
    }

    private val generationProgress = object : Runnable {
        override fun run() {
            if (!seedGenerationInProgress) return
            status.text = Python.getInstance().getModule("android_randovania")
                .callAttr("get_progress").toString()
            progressHandler.postDelayed(this, 700)
        }
    }

    private fun startPython() {
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }
    }

    private fun invalidateGeneratedSeed() {
        if (!::seedSummary.isInitialized || seedGenerationInProgress) return
        generatedPatchFile = null
        seedSummary.text = "Gere novamente para aplicar as opções atuais."
        operationMessageVisible = false
        updateRunButton()
    }

    private fun applyPatch() {
        if (patchInProgress) return
        val selectedRom = romUri ?: return
        val selectedPatch = generatedPatchFile ?: return
        val selectedOutput = outputUri ?: return
        patchInProgress = true
        operationMessageVisible = true
        updateRunButton()
        runButton.isEnabled = false
        filePickerButtons.forEach { it.isEnabled = false }
        generateButton.isEnabled = false
        status.text = "Aplicando patch… mantenha o app aberto."

        executor.execute {
            try {
                val romFile = copyToCache(selectedRom, "input-rom.gba")
                val outputFile = File(cacheDir, "patched-rom.gba")
                outputFile.delete()

                startPython()
                Python.getInstance().getModule("android_patcher").callAttr(
                    "patch_rom",
                    romFile.absolutePath,
                    outputFile.absolutePath,
                    selectedPatch.absolutePath,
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
                    generateButton.isEnabled = presetsReady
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
        val ready = romUri != null && generatedPatchFile != null && outputUri != null
        val busy = patchInProgress || seedGenerationInProgress
        runButton.isEnabled = ready && !busy
        runButton.alpha = if (ready && !busy) 1f else 0.45f
        generateButton.isEnabled = presetsReady && !busy
        presetSpinner.isEnabled = presetsReady && !busy
        seedNumberInput.isEnabled = presetsReady && !busy
        randomSeedButton.isEnabled = presetsReady && !busy
        if (::status.isInitialized && !operationMessageVisible) {
            status.text = if (ready) {
                "Tudo pronto. O patch será aplicado localmente no dispositivo."
            } else if (!presetsReady) {
                "Aguardando os presets de Metroid Fusion."
            } else if (generatedPatchFile == null) {
                "Escolha um preset e gere a seed antes de aplicar o patch."
            } else {
                val missing = buildList {
                    if (romUri == null) add("ROM")
                    if (outputUri == null) add("destino")
                }
                "Selecione ${missing.joinToString(" e ")} para continuar."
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
        progressHandler.removeCallbacks(generationProgress)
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

private data class PresetOption(
    val filename: String,
    val name: String,
)
