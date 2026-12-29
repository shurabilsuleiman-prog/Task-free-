package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure Kotlin audio quality report for Voice Tasks.
 */
data class VoiceQualityReport(
    val isAcceptable: Boolean,
    val durationSeconds: Int,
    val peakAmplitude: Int,
    val fileSizeBytes: Long,
    val feedbackEn: String,
    val feedbackHa: String
)

/**
 * Pure Kotlin structured payload model for Easy Tasks & interactive quizzes/games.
 */
data class EasyTaskInteractiveData(
    val questionEn: String = "",
    val questionHa: String = "",
    val optionsEn: List<String> = emptyList(),
    val optionsHa: List<String> = emptyList(),
    val correctOptionIndex: Int = -1, // -1 for open/survey feedback
    val voiceSentenceHa: String = "",
    val voiceSentenceEn: String = "",
    val listenAudioScriptHa: String = "",
    val listenAudioScriptEn: String = "",
    val pictureHintEmoji: String = "",
    val matchingPairs: List<Pair<String, String>> = emptyList(), // Left (Hausa/Word) -> Right (English/Icon)
    val differenceHintEn: String = "",
    val differenceHintHa: String = ""
)

/**
 * Zero-external-dependency parser/serializer so Easy Task interactive payloads
 * run identically on Android devices and JVM unit tests.
 */
object EasyTaskPayloadParser {
    private const val FIELD_SEP = "\n"
    private const val ITEM_SEP = "|"
    private const val PAIR_SEP = "::"

    fun encode(data: EasyTaskInteractiveData): String {
        val lines = mutableListOf<String>()
        if (data.questionEn.isNotBlank()) lines += "q_en=${sanitize(data.questionEn)}"
        if (data.questionHa.isNotBlank()) lines += "q_ha=${sanitize(data.questionHa)}"
        if (data.optionsEn.isNotEmpty()) lines += "opt_en=${data.optionsEn.joinToString(ITEM_SEP) { sanitize(it) }}"
        if (data.optionsHa.isNotEmpty()) lines += "opt_ha=${data.optionsHa.joinToString(ITEM_SEP) { sanitize(it) }}"
        if (data.correctOptionIndex >= 0) lines += "ans_idx=${data.correctOptionIndex}"
        if (data.voiceSentenceHa.isNotBlank()) lines += "voice_ha=${sanitize(data.voiceSentenceHa)}"
        if (data.voiceSentenceEn.isNotBlank()) lines += "voice_en=${sanitize(data.voiceSentenceEn)}"
        if (data.listenAudioScriptHa.isNotBlank()) lines += "listen_ha=${sanitize(data.listenAudioScriptHa)}"
        if (data.listenAudioScriptEn.isNotBlank()) lines += "listen_en=${sanitize(data.listenAudioScriptEn)}"
        if (data.pictureHintEmoji.isNotBlank()) lines += "emoji=${sanitize(data.pictureHintEmoji)}"
        if (data.matchingPairs.isNotEmpty()) {
            lines += "pairs=${data.matchingPairs.joinToString(ITEM_SEP) { "${sanitize(it.first)}$PAIR_SEP${sanitize(it.second)}" }}"
        }
        if (data.differenceHintEn.isNotBlank()) lines += "diff_en=${sanitize(data.differenceHintEn)}"
        if (data.differenceHintHa.isNotBlank()) lines += "diff_ha=${sanitize(data.differenceHintHa)}"
        return lines.joinToString(FIELD_SEP)
    }

    fun parse(raw: String?): EasyTaskInteractiveData {
        if (raw.isNullOrBlank()) return EasyTaskInteractiveData()
        val map = mutableMapOf<String, String>()
        raw.split(FIELD_SEP).forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                map[key] = value
            }
        }
        val pairs = map["pairs"]?.split(ITEM_SEP)?.mapNotNull { token ->
            val parts = token.split(PAIR_SEP)
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        } ?: emptyList()

        return EasyTaskInteractiveData(
            questionEn = map["q_en"].orEmpty(),
            questionHa = map["q_ha"].orEmpty(),
            optionsEn = map["opt_en"]?.split(ITEM_SEP)?.filter { it.isNotBlank() } ?: emptyList(),
            optionsHa = map["opt_ha"]?.split(ITEM_SEP)?.filter { it.isNotBlank() } ?: emptyList(),
            correctOptionIndex = map["ans_idx"]?.toIntOrNull() ?: -1,
            voiceSentenceHa = map["voice_ha"].orEmpty(),
            voiceSentenceEn = map["voice_en"].orEmpty(),
            listenAudioScriptHa = map["listen_ha"].orEmpty(),
            listenAudioScriptEn = map["listen_en"].orEmpty(),
            pictureHintEmoji = map["emoji"].orEmpty(),
            matchingPairs = pairs,
            differenceHintEn = map["diff_en"].orEmpty(),
            differenceHintHa = map["diff_ha"].orEmpty()
        )
    }

    private fun sanitize(input: String): String =
        input.replace("\n", " ").replace("=", ":").trim()
}

/**
 * Pure Kotlin audio quality evaluator shared by VoiceRecorderManager and unit tests.
 */
object AudioQualityEvaluator {
    const val MIN_VOICE_DURATION_SECONDS = 3
    const val MIN_AUDIBLE_PEAK_AMPLITUDE = 250
    const val MIN_AUDIO_BYTES = 1024L

    fun evaluate(
        durationSeconds: Int,
        peakAmplitude: Int,
        fileSizeBytes: Long
    ): VoiceQualityReport {
        val longEnough = durationSeconds >= MIN_VOICE_DURATION_SECONDS
        val hasBytes = fileSizeBytes >= MIN_AUDIO_BYTES
        val audible = peakAmplitude >= MIN_AUDIBLE_PEAK_AMPLITUDE || peakAmplitude == -1
        val ok = longEnough && hasBytes && audible

        val feedbackEn = when {
            !longEnough -> "Recording too short (${durationSeconds}s). Please speak clearly for at least ${MIN_VOICE_DURATION_SECONDS}s."
            !hasBytes -> "Audio file was empty. Please check microphone and try again."
            !audible -> "Voice level was too quiet. Hold the phone closer and speak loudly."
            else -> "Clear audio verified (${durationSeconds}s). Ready to submit."
        }
        val feedbackHa = when {
            !longEnough -> "Muryar ta yi gajarta (${durationSeconds}s). A yi magana a sarari na akalla dakika ${MIN_VOICE_DURATION_SECONDS}."
            !hasBytes -> "Ba a ji komai ba. A duba makirufo a sake gwadawa."
            !audible -> "Muryar ba ta fito sosai ba. A matso da waya kusa a sake faɗa."
            else -> "An tabbatar da kyakkyawar murya (${durationSeconds}s). Shirye don aikawa."
        }

        return VoiceQualityReport(
            isAcceptable = ok,
            durationSeconds = durationSeconds,
            peakAmplitude = peakAmplitude,
            fileSizeBytes = fileSizeBytes,
            feedbackEn = feedbackEn,
            feedbackHa = feedbackHa
        )
    }
}

/**
 * Hausa & English Audio Accessibility Guide powered by Android TextToSpeech
 * with an offline gentle PCM chime fallback when device TTS voice packs are absent.
 */
class TaskFreeAudioPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val trackLock = Any()
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingUtterance: Pair<String, AppLanguage>? = null
    private var currentTrack: AudioTrack? = null
    @Volatile
    private var onSpeakingChanged: ((Boolean) -> Unit)? = null

    private fun notifySpeakingChanged(isSpeaking: Boolean) {
        val cb = onSpeakingChanged ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            cb(isSpeaking)
        } else {
            mainHandler.post { cb(isSpeaking) }
        }
    }

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                isTtsReady = (status == TextToSpeech.SUCCESS)
                if (isTtsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            notifySpeakingChanged(true)
                        }

                        override fun onDone(utteranceId: String?) {
                            notifySpeakingChanged(false)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            notifySpeakingChanged(false)
                        }
                    })
                    pendingUtterance?.let { (text, lang) ->
                        pendingUtterance = null
                        speakInternal(text, lang)
                    }
                }
            }
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        onStateChange: (Boolean) -> Unit = {}
    ) {
        onSpeakingChanged = onStateChange
        if (text.isBlank()) {
            notifySpeakingChanged(false)
            return
        }
        stopAudioTrackOnly()

        if (!isTtsReady || tts == null) {
            pendingUtterance = text to language
            playGentleVoiceCueTone()
            notifySpeakingChanged(true)
            return
        }
        speakInternal(text, language)
    }

    private fun speakInternal(text: String, language: AppLanguage) {
        val engine = tts ?: return
        val preferredLocale = if (language == AppLanguage.HAUSA) {
            Locale("ha", "NG")
        } else {
            Locale.ENGLISH
        }

        val langResult = runCatching { engine.setLanguage(preferredLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackLang = if (language == AppLanguage.HAUSA) Locale("ha") else Locale.US
            val secondTry = runCatching { engine.setLanguage(fallbackLang) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (secondTry == TextToSpeech.LANG_MISSING_DATA || secondTry == TextToSpeech.LANG_NOT_SUPPORTED) {
                runCatching { engine.setLanguage(Locale.ENGLISH) }
            }
        }

        runCatching { engine.setSpeechRate(0.92f) }
        val res = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tf_audio_${System.currentTimeMillis()}")
        }.getOrDefault(TextToSpeech.ERROR)

        if (res == TextToSpeech.ERROR) {
            playGentleVoiceCueTone()
            notifySpeakingChanged(false)
        } else {
            notifySpeakingChanged(true)
        }
    }

    private fun playGentleVoiceCueTone() {
        Thread {
            var localTrack: AudioTrack? = null
            runCatching {
                val sampleRate = 16000
                val durationMs = 260
                val numSamples = (sampleRate * durationMs) / 1000
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val freq = if (i < numSamples / 2) 523.25 else 659.25
                    val env = 1.0 - (i.toDouble() / numSamples)
                    samples[i] = (sin(2.0 * PI * freq * i / sampleRate) * Short.MAX_VALUE * 0.25 * env).toInt().toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                localTrack = track
                synchronized(trackLock) {
                    currentTrack = track
                }
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 40L)
            }.also {
                synchronized(trackLock) {
                    runCatching { localTrack?.release() }
                    if (currentTrack === localTrack) {
                        currentTrack = null
                    }
                }
                notifySpeakingChanged(false)
            }
        }.start()
    }

    private fun stopAudioTrackOnly() {
        val toStop = synchronized(trackLock) {
            val prev = currentTrack
            currentTrack = null
            prev
        }
        runCatching {
            toStop?.stop()
            toStop?.release()
        }
    }

    fun stop() {
        pendingUtterance = null
        runCatching { tts?.stop() }
        stopAudioTrackOnly()
        notifySpeakingChanged(false)
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isTtsReady = false
    }
}

/**
 * Privacy-safe Voice Task recorder writing strictly to private app internal filesDir.
 */
class VoiceRecorderManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFile: File? = null
    private var startMillis: Long = 0L
    private var maxPeakObserved: Int = 0

    fun startRecording(taskId: String): Result<File> {
        return runCatching {
            stopRecordingInternal()
            val dir = File(context.filesDir, "voice_proofs").apply { mkdirs() }
            val outFile = File(dir, "voice_${taskId}_${System.currentTimeMillis()}.m4a")
            currentFile = outFile
            maxPeakObserved = 0
            startMillis = System.currentTimeMillis()

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(64000)
            mr.setAudioSamplingRate(16000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            outFile
        }
    }

    fun sampleAmplitude(): Int {
        val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        if (amp > maxPeakObserved) maxPeakObserved = amp
        return amp
    }

    fun stopAndEvaluate(): Pair<File?, VoiceQualityReport> {
        val elapsedSec = ((System.currentTimeMillis() - startMillis) / 1000L).toInt().coerceAtLeast(0)
        stopRecordingInternal()
        val file = currentFile
        val size = file?.takeIf { it.exists() }?.length() ?: 0L
        val effectivePeak = if (maxPeakObserved > 0) maxPeakObserved else -1
        val report = AudioQualityEvaluator.evaluate(
            durationSeconds = elapsedSec,
            peakAmplitude = effectivePeak,
            fileSizeBytes = size
        )
        return file to report
    }

    fun playRecordedFile(file: File, onComplete: () -> Unit) {
        stopPlayback()
        val mainHandler = Handler(Looper.getMainLooper())
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    mainHandler.post { onComplete() }
                }
                prepare()
                start()
            }
            player = mp
        }.onFailure {
            mainHandler.post { onComplete() }
        }
    }

    fun stopPlayback() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }

    private fun stopRecordingInternal() {
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
    }

    fun release() {
        stopRecordingInternal()
        stopPlayback()
    }
}
