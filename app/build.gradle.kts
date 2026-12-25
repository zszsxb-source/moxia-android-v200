import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.moxia.studio"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.moxia.studio"
        minSdk = 24
        targetSdk = 34
        versionCode = 200
        versionName = "200.0"
    }

    signingConfigs {
        getByName("debug") {
            val fixedKeystore = file("moxia_release.jks")
            if (fixedKeystore.exists()) {
                storeFile = fixedKeystore
                storePassword = "moxia123456"
                keyAlias = "moxia"
                keyPassword = "moxia123456"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    androidResources {
        noCompress += listOf("wav", "ttf", "otf", "pak", "bin")
    }

    packaging {
        resources {
            excludes += listOf("META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.kotlin_module")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.webkit:webkit:1.11.0")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
}

tasks.register("generateOfflineResourcePacks") {
    doLast {
        val audioDir = file("src/main/assets/offline_packs/audio")
        audioDir.mkdirs()

        fun writeWavPack(outFile: File, durationSec: Int, mode: String) {
            if (outFile.exists() && outFile.length() > 20_000_000L) return
            val sampleRate = 44100
            val channels = 2
            val bitsPerSample = 16
            val totalSamples = sampleRate * durationSec
            val dataSize = totalSamples * channels * (bitsPerSample / 8)
            BufferedOutputStream(FileOutputStream(outFile), 65536).use { out ->
                fun writeStr(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
                fun writeIntLE(v: Int) {
                    out.write(v and 0xFF); out.write((v shr 8) and 0xFF)
                    out.write((v shr 16) and 0xFF); out.write((v shr 24) and 0xFF)
                }
                fun writeShortLE(v: Int) {
                    out.write(v and 0xFF); out.write((v shr 8) and 0xFF)
                }
                writeStr("RIFF")
                writeIntLE(36 + dataSize)
                writeStr("WAVE")
                writeStr("fmt ")
                writeIntLE(16)
                writeShortLE(1)
                writeShortLE(channels)
                writeIntLE(sampleRate)
                writeIntLE(sampleRate * channels * (bitsPerSample / 8))
                writeShortLE(channels * (bitsPerSample / 8))
                writeShortLE(bitsPerSample)
                writeStr("data")
                writeIntLE(dataSize)

                var b0 = 0.0; var b1 = 0.0; var seed = mode.hashCode().toLong() xor 0x5DEECE66DL
                val chunk = ByteArray(16384)
                var pos = 0
                for (i in 0 until totalSamples) {
                    seed = (seed * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1)
                    val white = ((seed ushr 16).toInt().toDouble() / 2147483648.0) - 1.0
                    val sample = when (mode) {
                        "rain" -> {
                            b0 = 0.996 * b0 + white * 0.032
                            b1 = 0.980 * b1 + white * 0.025
                            (b0 + b1 + white * 0.04) * 0.35
                        }
                        "wind" -> {
                            b0 = 0.994 * b0 + white * 0.022
                            val mod = 0.55 + 0.45 * sin(i.toDouble() / sampleRate * 0.65)
                            b0 * mod * 0.45
                        }
                        "fire" -> {
                            b0 = 0.995 * b0 + white * 0.030
                            val pop = if ((seed and 0xFFF) == 0L) white * 0.45 else 0.0
                            (b0 * 0.45 + pop) * 0.40
                        }
                        else -> {
                            b0 = 0.992 * b0 + white * 0.018
                            b0 * 0.32
                        }
                    }
                    val v = (sample.coerceIn(-0.95, 0.95) * 32767.0).toInt()
                    val lo = (v and 0xFF).toByte()
                    val hi = ((v shr 8) and 0xFF).toByte()
                    chunk[pos++] = lo; chunk[pos++] = hi
                    chunk[pos++] = lo; chunk[pos++] = hi
                    if (pos == chunk.size) {
                        out.write(chunk, 0, pos)
                        pos = 0
                    }
                }
                if (pos > 0) out.write(chunk, 0, pos)
            }
        }

        writeWavPack(File(audioDir, "rain_hq.wav"), 150, "rain")
        writeWavPack(File(audioDir, "wind_hq.wav"), 150, "wind")
        writeWavPack(File(audioDir, "fire_hq.wav"), 150, "fire")
        writeWavPack(File(audioDir, "soft_hq.wav"), 150, "soft")
        println("Moxia Offline Audio Packs generated (~106MB lossless stereo WAV).")
    }
}

tasks.named("preBuild") {
    dependsOn("generateOfflineResourcePacks")
}
