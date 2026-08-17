package com.example.infantcryprediction

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import be.tarsos.dsp.AudioDispatcher
import be.tarsos.dsp.io.TarsosDSPAudioFormat
import be.tarsos.dsp.io.UniversalAudioInputStream
import be.tarsos.dsp.mfcc.MFCC
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class InfantCryPredictionActivity : AppCompatActivity() {

    private lateinit var resultLabelText: TextView
    private lateinit var confidenceText: TextView
    private lateinit var predictionIcon: ImageView
    private lateinit var resultCard: CardView
    private lateinit var probabilitiesLayout: LinearLayout
    private lateinit var recommendationsLayout: LinearLayout
    private lateinit var selectButton: Button
    private lateinit var loadingPanel: View

    // Recommendation steps TextViews
    private lateinit var step1Text: TextView
    private lateinit var step2Text: TextView
    private lateinit var step3Text: TextView
    private lateinit var step4Text: TextView

    private lateinit var tflite: Interpreter

    private val SAMPLE_RATE = 16000
    private val DURATION = 3 // seconds
    private val N_MFCC = 40

    // Original Classes mapping (Do not change order)
    private val CLASSES = arrayOf(
        "belly_pain", "burping", "cold_hot",
        "discomfort", "hungry", "lonely", "scared", "tired"
    )

    // User-friendly names for display
    private val CLASS_DISPLAY_NAMES = mapOf(
        "belly_pain" to "Belly Pain",
        "burping" to "Needs Burping",
        "cold_hot" to "Cold or Hot",
        "discomfort" to "General Discomfort",
        "hungry" to "Hungry",
        "lonely" to "Lonely",
        "scared" to "Scared",
        "tired" to "Tired"
    )

    // 4-Step Recommendations for ALL Classes
    private val RECOMMENDATIONS_MAP = mapOf(
        "belly_pain" to listOf(
            "Tummy Massage: Gently rub the baby's abdomen in a clockwise circular motion.",
            "Bicycle Legs: Lay the baby back and move their legs in a soft bicycling motion to release trapped gas.",
            "Warm Compress: Place a warm (not hot) damp towel across their tummy for comfort.",
            "Upright Hold: Hold the baby vertically against your chest to relieve abdominal pressure."
        ),
        "burping" to listOf(
            "Upright Position: Sit the baby upright on your lap, supporting their chest and jaw.",
            "Over the Shoulder: Hold the baby high against your shoulder, supporting their bottom.",
            "Gentle Back Pats: Pat or rub the back gently in upward movements.",
            "Lap Position: Lay the baby face-down across your knees while keeping their head slightly raised."
        ),
        "cold_hot" to listOf(
            "Check Nape/Chest: Touch the back of their neck or chest to gauge their actual body temperature.",
            "Adjust Layer Count: Add a light blanket if cold, or remove heavy swaddles if warm.",
            "Room Temperature: Maintain nursery temperature between 20°C–22°C (68°F–72°F).",
            "Monitor Sweat/Shiver: Check hands and feet; sweat indicates overheating, shivering indicates chills."
        ),
        "discomfort" to listOf(
            "Check the Diaper: Ensure the diaper isn't wet, dirty, or pinned too tightly.",
            "Check Clothing: Inspect for tight elastic, itchy tags, or twisted clothing folds.",
            "Relocate Comfortably: Change the baby's sitting or lying position to relieve strain.",
            "Calming Movement: Gently rock or sway the baby to soothe mild irritations."
        ),
        "hungry" to listOf(
            "Check Feeding Cues: Look for rooting, lip-smacking, or sucking on hands.",
            "Prepare Feed: Prepare breast milk or formula at a comfortable warm temperature.",
            "Position Support: Hold the baby at a semi-upright angle to prevent air swallowing during feeding.",
            "Mid-Feed Burp: Pause halfway through the feed to burp and prevent tummy fullness."
        ),
        "lonely" to listOf(
            "Physical Contact: Hold the baby skin-to-skin or cuddle them close to your chest.",
            "Soothing Voice: Talk or hum gently to reassure them of your presence.",
            "Eye Contact: Hold the baby 8–12 inches away and make direct, warm eye contact.",
            "Gentle Rocking: Walk around the room slowly while holding them securely."
        ),
        "scared" to listOf(
            "Swaddle Securely: Wrap the baby snugly in a soft blanket to recreate womb security.",
            "Reduce Stimulation: Dim harsh lights and eliminate loud or sudden noises.",
            "White Noise: Play soft white noise, shushing sounds, or gentle rainfall audio.",
            "Firm & Gentle Embrace: Hold them firmly against your heart so they can hear your heartbeat."
        ),
        "tired" to listOf(
            "Dim Lights: Darken the room to signal that it is sleep time.",
            "Swaddle & Pacify: Swaddle them comfortably and offer a pacifier if helpful.",
            "Rhythmic Swaying: Rock them gently in a quiet, distraction-free environment.",
            "Cradle to Bed: Place them gently into the crib when drowsy but still awake."
        )
    )

    private val pickAudioLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri -> processAudio(uri) }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_infant_cry_prediction)

        initializeViews()

        // Load TFLite model
        try {
            tflite = Interpreter(loadModelFile("infant_cry_cnn_model.tflite"))
            Log.d("TFLite", "Model loaded successfully.")
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load model", Toast.LENGTH_LONG).show()
            Log.e("TFLite", "Model load error", e)
        }

        selectButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/wav"
            }
            pickAudioLauncher.launch(intent)
        }
    }

    private fun initializeViews() {
        resultLabelText = findViewById(R.id.resultLabelText)
        confidenceText = findViewById(R.id.confidenceText)
        predictionIcon = findViewById(R.id.predictionIcon)
        resultCard = findViewById(R.id.resultCard)
        probabilitiesLayout = findViewById(R.id.probabilitiesLayout)
        recommendationsLayout = findViewById(R.id.recommendationsLayout)
        selectButton = findViewById(R.id.selectAudioBtn)
        loadingPanel = findViewById(R.id.loadingPanel)

        step1Text = findViewById(R.id.step1Text)
        step2Text = findViewById(R.id.step2Text)
        step3Text = findViewById(R.id.step3Text)
        step4Text = findViewById(R.id.step4Text)

        // Hide result initially
        resultCard.visibility = View.GONE
    }

    private fun loadModelFile(modelName: String): MappedByteBuffer {
        val fileDescriptor = assets.openFd(modelName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength
        )
    }

    private fun getFileFromUri(uri: Uri): File {
        val inputStream = contentResolver.openInputStream(uri)!!
        val file = File(cacheDir, "temp_audio.wav")
        if (file.exists()) file.delete() // Clean previous temp file
        file.outputStream().use { output -> inputStream.copyTo(output) }
        return file
    }

    private fun createDispatcherFromWav(file: File, bufferSize: Int, overlap: Int): AudioDispatcher {
        val inputStream: InputStream = FileInputStream(file)
        val format = TarsosDSPAudioFormat(
            SAMPLE_RATE.toFloat(), 16, 1, true, false
        )
        val audioStream = UniversalAudioInputStream(inputStream, format)
        return AudioDispatcher(audioStream, bufferSize, overlap)
    }

    private fun extractMFCC(uri: Uri): Array<Array<Array<FloatArray>>>? {
        return try {
            val file = getFileFromUri(uri)
            val nFft = 2048
            val hopLength = 512
            val bufferSize = nFft
            val overlap = bufferSize - hopLength

            val dispatcher = createDispatcherFromWav(file, bufferSize, overlap)
            val mfccProcessor = MFCC(bufferSize, SAMPLE_RATE.toFloat(), N_MFCC, 40, 300f, 8000f)
            val mfccFrames = mutableListOf<FloatArray>()

            dispatcher.addAudioProcessor(mfccProcessor)
            dispatcher.addAudioProcessor(object : be.tarsos.dsp.AudioProcessor {
                override fun process(audioEvent: be.tarsos.dsp.AudioEvent?): Boolean {
                    mfccFrames.add(mfccProcessor.mfcc.clone())
                    return true
                }
                override fun processingFinished() {}
            })

            dispatcher.run()

            val timeSteps = 94
            val input = Array(1) { Array(timeSteps) { Array(N_MFCC) { FloatArray(1) } } }

            if (mfccFrames.isEmpty()) return null

            val globalMean = floatArrayOf(
                -341.0796f, 110.24725f, -72.51344f, 20.345177f, -16.537836f, -21.749636f, 10.029f,
                -19.340443f, -4.57914f, -2.2792573f, -15.747027f, 4.00271f, -7.943174f, -3.2443383f,
                1.9149246f, -7.219635f, 0.6139488f, -3.3268595f, -7.2382274f, 1.3439863f, -6.743072f,
                -2.1256201f, -1.9632047f, -4.724895f, -0.5607576f, -3.3662288f, -2.1437023f, 0.68573135f,
                -3.832742f, 0.945025f, -1.2135497f, -1.698178f, 0.83204985f, -2.468477f, -0.7263557f,
                -0.540318f, -2.9424837f, 0.7301946f, -2.203383f, -0.7561275f
            )

            val globalStd = floatArrayOf(
                162.24918f, 61.827362f, 54.03257f, 30.62218f, 20.077364f, 21.176504f, 20.239172f,
                16.163366f, 13.137727f, 11.461419f, 13.262474f, 12.68713f, 12.47937f, 13.641428f,
                14.191953f, 14.416529f, 14.005947f, 12.453339f, 11.957166f, 11.817872f, 11.571813f,
                10.165561f, 9.104617f, 9.194841f, 9.254516f, 9.41247f, 10.031967f, 11.029361f,
                10.924656f, 10.057021f, 7.955131f, 6.504078f, 6.871584f, 8.057717f, 9.002172f,
                9.108151f, 8.595722f, 7.5575495f, 6.057673f, 5.6862016f
            )

            val usedFrames = minOf(timeSteps, mfccFrames.size)
            for (t in 0 until usedFrames) {
                val frame = mfccFrames[t]
                for (f in 0 until N_MFCC) {
                    val norm = (frame[f] - globalMean[f]) / (globalStd[f] + 1e-10f)
                    input[0][t][f][0] = norm
                }
            }
            // Padding
            for (t in usedFrames until timeSteps) {
                for (f in 0 until N_MFCC) input[0][t][f][0] = 0f
            }

            input
        } catch (e: Exception) {
            Log.e("MFCC_ERROR", "Error extracting MFCC", e)
            null
        }
    }

    private fun processAudio(uri: Uri) {
        resultCard.visibility = View.GONE
        loadingPanel.visibility = View.VISIBLE

        Thread {
            try {
                val features = extractMFCC(uri)

                runOnUiThread {
                    loadingPanel.visibility = View.GONE
                    if (features != null) {
                        val output = Array(1) { FloatArray(CLASSES.size) }
                        tflite.run(features, output)

                        val probs = output[0]
                        val maxIndex = probs.indices.maxByOrNull { probs[it] } ?: -1
                        val rawLabel = if (maxIndex >= 0) CLASSES[maxIndex] else "Unknown"

                        updateUIWithPrediction(rawLabel, probs)
                    } else {
                        Toast.makeText(this, "Failed to analyze audio", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    loadingPanel.visibility = View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    Log.e("TFLITE_DEBUG", "Error running inference", e)
                }
            }
        }.start()
    }

    private fun updateUIWithPrediction(rawLabel: String, probabilities: FloatArray) {
        val displayName = CLASS_DISPLAY_NAMES[rawLabel] ?: "Unknown"
        val maxProb = probabilities.indices.maxByOrNull { probabilities[it] }?.let { probabilities[it] } ?: 0f
        val confidencePercent = (maxProb * 100).toInt()

        resultCard.visibility = View.VISIBLE
        resultLabelText.text = displayName
        confidenceText.text = "Confidence: $confidencePercent%"

        val iconRes = when (rawLabel) {
            "hungry" -> android.R.drawable.ic_dialog_alert
            "tired" -> android.R.drawable.ic_lock_power_off
            "belly_pain" -> android.R.drawable.ic_dialog_info
            "burping" -> android.R.drawable.ic_menu_rotate
            "discomfort" -> android.R.drawable.ic_menu_help
            else -> android.R.drawable.ic_menu_report_image
        }
        predictionIcon.setImageResource(iconRes)
        predictionIcon.setColorFilter(ContextCompat.getColor(this, R.color.cherryRosePrimary))

        // Display probability breakdown for ALL predictions
        probabilitiesLayout.visibility = View.VISIBLE
        displayProbabilityBreakdown(probabilities)

        // Display 4-step recommendations for ALL predictions
        setRecommendationsForClass(rawLabel)
    }

    private fun displayProbabilityBreakdown(probabilities: FloatArray) {
        probabilitiesLayout.removeAllViews()

        val titleView = layoutInflater.inflate(R.layout.layout_probability_title, probabilitiesLayout, false)
        probabilitiesLayout.addView(titleView)

        val sortedList = CLASSES.mapIndexed { index, name ->
            Pair(CLASS_DISPLAY_NAMES[name] ?: name, probabilities[index])
        }.sortedByDescending { it.second }

        for (item in sortedList) {
            val probPercent = (item.second * 100).toInt()

            val rowView = layoutInflater.inflate(R.layout.layout_probability_row, probabilitiesLayout, false)
            val nameText = rowView.findViewById<TextView>(R.id.probClassName)
            val bar = rowView.findViewById<ProgressBar>(R.id.probBar)
            val valueText = rowView.findViewById<TextView>(R.id.probValue)

            nameText.text = item.first
            bar.progress = probPercent
            valueText.text = "$probPercent%"

            probabilitiesLayout.addView(rowView)
        }
    }

    private fun setRecommendationsForClass(rawLabel: String) {
        val steps = RECOMMENDATIONS_MAP[rawLabel] ?: listOf(
            "Check basic needs like diaper, feeding, and temperature.",
            "Offer comfort through gentle rocking or swaddling.",
            "Maintain a calm environment with reduced noise.",
            "Consult a pediatrician if crying persists or seems unusual."
        )

        recommendationsLayout.visibility = View.VISIBLE
        step1Text.text = steps[0]
        step2Text.text = steps[1]
        step3Text.text = steps[2]
        step4Text.text = steps[3]
    }
}