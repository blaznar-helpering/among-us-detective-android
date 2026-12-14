package com.amongusdetective.android

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import java.util.concurrent.Executors

/** Optional on-device multimodal assistant. Images are supplied only from the user's explicit screen-share session. */
object GemmaVisionAssistant {
    interface Listener { fun onResult(message: String) }
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var engine: Engine? = null
    @Volatile private var conversation: Conversation? = null
    @Volatile private var ready = false

    @JvmStatic fun isReady(): Boolean = ready

    @JvmStatic fun initialize(context: Context, modelPath: String, listener: Listener) {
        executor.execute {
            try {
                ready = false
                conversation?.close()
                engine?.close()
                conversation = null
                engine = null
                val model = File(modelPath)
                require(model.isFile && model.length() > 500_000_000L) {
                    "The selected file does not look like a complete Gemma 3n multimodal model."
                }
                val created = Engine(
                    EngineConfig(
                        modelPath = model.absolutePath,
                        cacheDir = context.cacheDir.absolutePath,
                        visionBackend = Backend.CPU()
                    )
                )
                created.initialize()
                val chat = created.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "You are the visual assistant for a fair-play Among Us investigation notebook. " +
                            "Describe only what is visibly present in the supplied screenshot. " +
                            "You may identify visible room labels, map features, player-like sprites, and visible colour labels, but state uncertainty. " +
                            "Never infer, guess, label, rank, or reveal hidden roles, impostors, or guilt. " +
                            "Do not invent player identities, positions, movements, or events. " +
                            "Distinguish direct visual observations from uncertain interpretations. " +
                            "If the image is unclear or a player cannot be distinguished, say so."
                        ),
                        samplerConfig = SamplerConfig(topK = 20, topP = 0.9, temperature = 0.2)
                    )
                )
                engine = created
                conversation = chat
                ready = true
                listener.onResult("Gemma 3n visual model loaded on-device. Screen images are analysed only when you request it.")
            } catch (error: Throwable) {
                ready = false
                listener.onResult("Visual model could not start: " + (error.message ?: error.javaClass.simpleName))
            }
        }
    }

    @JvmStatic fun askWithImage(imagePath: String, question: String, listener: Listener) {
        executor.execute {
            try {
                val chat = conversation
                val image = File(imagePath)
                if (!ready || chat == null) {
                    listener.onResult("Import and load the optional Gemma 3n visual model first.")
                    return@execute
                }
                if (!image.isFile || image.length() == 0L) {
                    listener.onResult("No recent screen frame is available. Start screen sharing and try again.")
                    return@execute
                }
                val prompt = question.trim().take(1200).ifEmpty {
                    "Describe the visible Among Us screen. Identify visible room text and colourblind labels. Separate certain observations from guesses."
                }
                val response = chat.sendMessage(
                    Contents.of(
                        Content.ImageFile(image.absolutePath),
                        Content.Text(prompt)
                    )
                )
                listener.onResult(response.toString())
            } catch (error: Throwable) {
                listener.onResult("Visual analysis failed: " + (error.message ?: error.javaClass.simpleName))
            }
        }
    }

    @JvmStatic fun close() {
        executor.execute {
            ready = false
            conversation?.close()
            engine?.close()
            conversation = null
            engine = null
        }
    }
}
