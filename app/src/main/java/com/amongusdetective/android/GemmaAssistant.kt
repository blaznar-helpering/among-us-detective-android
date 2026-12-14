package com.amongusdetective.android

import android.content.Context
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import java.util.concurrent.Executors

/**
 * Optional, fully on-device text assistant. It only receives text supplied by the app;
 * it does not receive screenshots and is explicitly forbidden from inferring game roles.
 */
object GemmaAssistant {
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
                require(model.isFile && model.length() > 100_000_000L) {
                    "Model file is missing or incomplete. Import the Gemma 3 270M .litertlm file first."
                }
                val created = Engine(EngineConfig(modelPath = model.absolutePath, cacheDir = context.cacheDir.absolutePath))
                created.initialize()
                val chat = created.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "You are the offline investigation assistant in Among Us Detective. " +
                            "Only analyse the text observations and notes supplied by the user. " +
                            "Never infer, guess, label, rank, or reveal anyone's hidden game role or whether anyone is an impostor. " +
                            "Do not claim to see screenshots, players, rooms, or events. " +
                            "Separate recorded facts from hypotheses, state uncertainty, and suggest neutral follow-up questions. " +
                            "Do not convert uncertain observations into facts."
                        ),
                        samplerConfig = SamplerConfig(topK = 20, topP = 0.9, temperature = 0.2)
                    )
                )
                engine = created
                conversation = chat
                ready = true
                listener.onResult("Gemma 3 270M is ready. Offline text analysis is enabled; role detection is not available.")
            } catch (error: Throwable) {
                ready = false
                listener.onResult("Gemma could not start: " + (error.message ?: error.javaClass.simpleName))
            }
        }
    }

    @JvmStatic fun ask(question: String, listener: Listener) {
        executor.execute {
            try {
                val chat = conversation
                if (!ready || chat == null) {
                    listener.onResult("Import and load the Gemma model first.")
                    return@execute
                }
                val safeQuestion = question.trim().take(6000)
                if (safeQuestion.isEmpty()) {
                    listener.onResult("Enter a question or paste case observations first.")
                    return@execute
                }
                val response = chat.sendMessage(safeQuestion)
                listener.onResult(response.toString())
            } catch (error: Throwable) {
                listener.onResult("Gemma analysis failed: " + (error.message ?: error.javaClass.simpleName))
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