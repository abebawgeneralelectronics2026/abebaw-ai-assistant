
package com.abebaw.ai.phonecontrol

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private lateinit var taskInput: EditText
    private lateinit var preview: TextView
    private lateinit var chatMessages: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var approveButton: Button
    private lateinit var askButton: Button
    private lateinit var thinkingText: TextView

    
    private var reviewedTask = ""
private val preferences by lazy {
    getSharedPreferences("ABEB_AW_AI_MEMORY", Context.MODE_PRIVATE)
}

    private val executor = Executors.newSingleThreadExecutor()

    private val workerUrl =
        "https://abeb-aw-ai-brain.jacksonabebe98.workers.dev/"

    private val gold = Color.rgb(212, 175, 55)
    private val white = Color.WHITE
    private val backgroundColor = Color.rgb(16, 21, 34)

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            setBackgroundColor(backgroundColor)
        }

        val pageScroll = ScrollView(this)
        pageScroll.addView(
    root,
    ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
)

        fun addText(
            value: String,
            size: Float,
            color: Int
        ): TextView {
            return TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(10), dp(8), dp(10))
            }
        }

        root.addView(
            addText("ABEB AW AI", 30f, gold).apply {
                typeface = Typeface.DEFAULT_BOLD
            }
        )

        root.addView(addText("YOUR AI ASSISTANT", 16f, white))

        root.addView(
            addText(
                "Your assistant. Your choices. Your control.",
                14f,
                white
            )
        )

        root.addView(
            addText("CHAT", 23f, gold).apply {
                typeface = Typeface.DEFAULT_BOLD
            }
        )

        chatScroll = ScrollView(this).apply {
            isFillViewport = true
            background = roundedBackground(
                Color.rgb(27, 35, 51),
                16
            )
        }

        chatMessages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        chatScroll.addView(
            chatMessages,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(
            chatScroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(330)
            ).apply {
                bottomMargin = dp(12)
            }
        )

        thinkingText = addText(
            "ABEB AW AI is thinking...",
            14f,
            gold
        ).apply {
            gravity = Gravity.START
            visibility = View.GONE
        }

        root.addView(thinkingText)

        taskInput = EditText(this).apply {
            hint = "Write your message..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            textSize = 16f
            minLines = 2
            maxLines = 5
            gravity = Gravity.TOP
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedBackground(
                Color.rgb(38, 48, 68),
                14
            )
        }

        root.addView(
            taskInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        )

        askButton = Button(this).apply {
            text = "SEND MESSAGE"
            setOnClickListener {
                sendMessage()
            }
        }

        root.addView(askButton)

        val clearChatButton = Button(this).apply {
            text = "CLEAR CHAT HISTORY"

            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Clear conversation?")
                    .setMessage(
                        "Clear the messages in this chat session?"
                    )
                    .setNegativeButton("CANCEL", null)
                    .setPositiveButton("CLEAR") { _, _ ->
            chatHistory.clear()
saveChatHistory()
renderChatHistory()

                        Toast.makeText(
                            this@MainActivity,
                            "Chat history cleared.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .show()
            }
        }

        root.addView(clearChatButton)

        root.addView(
            addText("TASK APPROVAL", 21f, gold)
        )

        val reviewButton = Button(this).apply {
            text = "REVIEW TASK"

            setOnClickListener {
                val task = taskInput.text.toString().trim()

                if (task.isEmpty()) {
                    Toast.makeText(
                        this@MainActivity,
                        "Please describe a task first.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    reviewedTask = task

                    preview.text =
                        "TASK REVIEW\n\nYour request:\n$task\n\n" +
                        "Demonstration only. No phone action will be performed."

                    approveButton.isEnabled = true
                }
            }
        }

        root.addView(reviewButton)

        preview = addText(
            "Your task plan will appear here after review.",
            15f,
            white
        )

        root.addView(preview)

        approveButton = Button(this).apply {
            text = "APPROVE DEMO"
            isEnabled = false

            setOnClickListener {
                if (reviewedTask.isNotEmpty()) {
                    confirmApproval()
                }
            }
        }

        root.addView(approveButton)

        val cancelButton = Button(this).apply {
            text = "CANCEL"

            setOnClickListener {
                reviewedTask = ""
                taskInput.setText("")

                preview.text =
                    "Task cancelled. No phone action was performed."

                approveButton.isEnabled = false
            }
        }

        root.addView(cancelButton)

        root.addView(
            addText(
                "SAFE PROTOTYPE\n" +
                "AI chat is online. Phone actions are not enabled.",
                14f,
                gold
            )
        )

        setContentView(pageScroll)

loadChatHistory()
renderChatHistory()
    }
private fun saveChatHistory() {
    val jsonArray = JSONArray()

    chatHistory.forEach { (speaker, message) ->
        val item = JSONObject()
        item.put("speaker", speaker)
        item.put("message", message)
        jsonArray.put(item)
    }

    preferences.edit()
        .putString("saved_messages", jsonArray.toString())
        .apply()
}pprivate fun loadChatHistory() {
    chatHistory.clear()

    val saved = preferences.getString("saved_messages", null)
        ?: return

    try {
        val jsonArray = JSONArray(saved)

        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.getJSONObject(i)

            val speaker = item.getString("speaker")
            val message = item.getString("message")

            chatHistory.add(speaker to message)
        }
    } catch (error: Exception) {
        chatHistory.clear()
    }
}
    rivate fun loadChatHistory() {
    chatHistory.clear()

    val saved = preferences.getString("saved_messages", null)
        ?: return

    try {
        val jsonArray = JSONArray(saved)

        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.getJSONObject(i)

            val speaker = item.getString("speaker")
            val message = item.getString("message")

            chatHistory.add(speaker to message)
        }
    } catch (error: Exception) {
        chatHistory.clear()
    }
}
    private fun renderChatHistory() {
        chatMessages.removeAllViews()

        if (chatHistory.isEmpty()) {
            val welcome = TextView(this).apply {
                text =
                    "Welcome to ABEB AW AI!\n\nHow can I help you today?"

                textSize = 16f
                setTextColor(white)
                gravity = Gravity.CENTER

                setPadding(
                    dp(12),
                    dp(35),
                    dp(12),
                    dp(35)
                )
            }

            chatMessages.addView(welcome)
            return
        }

        chatHistory.forEach { (speaker, message) ->

            val isUser = speaker == "YOU"

            val bubble = TextView(this).apply {
                text = message
                textSize = 16f
                setTextColor(white)

                setPadding(
                    dp(14),
                    dp(12),
                    dp(14),
                    dp(12)
                )

                background = roundedBackground(
                    if (isUser) {
                        Color.rgb(65, 83, 112)
                    } else {
                        Color.rgb(45, 54, 69)
                    },
                    16
                )

                maxWidth = dp(290)
            }

            val label = TextView(this).apply {
                text = if (isUser) "YOU" else "ABEB AW AI"
                textSize = 12f

                setTextColor(
                    if (isUser) gold else white
                )

                typeface = Typeface.DEFAULT_BOLD

                setPadding(
                    dp(5),
                    dp(5),
                    dp(5),
                    dp(5)
                )

                gravity = if (isUser) {
                    Gravity.END
                } else {
                    Gravity.START
                }
            }

            val messageGroup = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL

                gravity = if (isUser) {
                    Gravity.END
                } else {
                    Gravity.START
                }

                addView(
                    label,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )

                addView(
                    bubble,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            chatMessages.addView(
                messageGroup,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            )
        }

        chatScroll.post {
            chatScroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }

    private fun sendMessage() {
        val message = taskInput.text.toString().trim()

        if (message.isEmpty()) {
            Toast.makeText(
                this,
                "Please write a message first.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        chatHistory.add("YOU" to message)
renderChatHistory()
saveChatHistory()

        val conversation = chatHistory
            .takeLast(12)
            .joinToString("\n\n") { (speaker, text) ->
                "$speaker:\n$text"
            } +
            "\n\nContinue this conversation. Answer the latest YOU message " +
            "using earlier messages as context."

        askButton.isEnabled = false
        askButton.text = "SENDING..."
        thinkingText.visibility = View.VISIBLE

        executor.execute {
            try {
                val connection =
                    URL(workerUrl).openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 120000
                connection.doOutput = true

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                val requestBody = JSONObject().apply {
                    put("message", conversation)
                }

                connection.outputStream
                    .bufferedWriter(Charsets.UTF_8)
                    .use {
                        it.write(requestBody.toString())
                    }

                val status = connection.responseCode

                val responseStream =
                    if (status in 200..299) {
                        connection.inputStream
                    } else {
                        connection.errorStream
                    }

                val responseText =
                    responseStream.bufferedReader().use {
                        it.readText()
                    }

                connection.disconnect()

                val responseJson = JSONObject(responseText)

                if (status !in 200..299) {
                    throw Exception(
                        responseJson.optString(
                            "error",
                            "AI server error: HTTP $status"
                        )
                    )
                }

                val reply = responseJson.optString("reply", "")

                if (reply.isBlank()) {
                    throw Exception(
                        "The AI returned an empty response."
                    )
                }

                runOnUiThread {chatHistory.add("ABEB AW AI" to reply)

while (chatHistory.size > 24) {
    chatHistory.removeAt(0)
}

saveChatHistory()
renderChatHistory()

                    taskInput.setText("")

                    thinkingText.visibility = View.GONE
                    askButton.isEnabled = true
                    askButton.text = "SEND MESSAGE"
                }

            } catch (error: Exception) {

                runOnUiThread {

                    if (
                        chatHistory.isNotEmpty() &&
                        chatHistory.last() == ("YOU" to message)
                    ) {
                        chatHistory.removeAt(
                            chatHistory.lastIndex
                        )
                        saveChatHistory()
                    }

                    renderChatHistory()

                    thinkingText.visibility = View.GONE
                    askButton.isEnabled = true
                    askButton.text = "SEND MESSAGE"

                    Toast.makeText(
                        this,
                        error.message
                            ?: "Connection error. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun isSensitiveTask(task: String): Boolean {
        val words = listOf(
            "delete",
            "remove",
            "erase",
            "format",
            "reset",
            "password",
            "security",
            "settings",
            "uninstall",
            "payment",
            "transfer",
            "money"
        )

        return words.any {
            task.lowercase().contains(it)
        }
    }

    private fun confirmApproval() {
        AlertDialog.Builder(this)
            .setTitle("Confirm your approval")
            .setMessage(
                "Do you approve this demonstration request?\n\n" +
                reviewedTask +
                "\n\nNo phone action will be performed."
            )
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("APPROVE") { _, _ ->

                if (isSensitiveTask(reviewedTask)) {
                    confirmSensitiveTask()
                } else {
                    recordDemoApproval()
                }
            }
            .show()
    }

    private fun confirmSensitiveTask() {
        AlertDialog.Builder(this)
            .setTitle("Extra confirmation required")
            .setMessage(
                "This request may involve a sensitive action.\n\n" +
                "Are you sure you want to approve this demonstration?\n\n" +
                "No real action will be performed."
            )
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("CONFIRM") { _, _ ->
                recordDemoApproval()
            }
            .show()
    }

    private fun recordDemoApproval() {
        preview.text =
            "Demo approval recorded.\n\nNo phone action was performed."

        approveButton.isEnabled = false

        Toast.makeText(
            this,
            "Demo approval recorded.",
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
