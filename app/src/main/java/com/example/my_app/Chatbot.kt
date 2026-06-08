package com.example.my_app

import android.content.Context
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.my_app.chatbot.ChatAdapter
import com.example.my_app.chatbot.ChatBotEngine
import com.example.my_app.chatbot.ChatMessage
import com.example.my_app.chatbot.ChatType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class Chatbot : BaseActivity() {

    private lateinit var chatAdapter: ChatAdapter
    private val messages = mutableListOf<ChatMessage>()

    private lateinit var rvChat: RecyclerView
    private lateinit var btnSend: ImageView
    private lateinit var btnBack: ImageView
    private lateinit var etMessage : EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chatbot)

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val userId = sharedPref.getString("USER_ID", null) ?: intent.getStringExtra("USER_ID") ?: "test_user_1"
        val db = FirebaseFirestore.getInstance()

        rvChat = findViewById(R.id.rvchat)
        btnSend = findViewById(R.id.btnSend)
        btnBack = findViewById(R.id.btnBack)
        etMessage = findViewById(R.id.etMessage)

        chatAdapter = ChatAdapter(messages)
        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true // Keyboard khulne pe list upar dhakele
        rvChat.layoutManager = layoutManager
        rvChat.adapter = chatAdapter

        // 🔥 STEP 1: Pehle purani history load karo
        loadChatHistory(userId, db)

        btnSend.setOnClickListener {
            val text = etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                addUserMessage(text)
                etMessage.setText("")

                val chatData = hashMapOf(
                    "query" to text,
                    "status" to "pending",
                    "type" to "general_chat",
                    "timestamp" to Timestamp.now()
                )

                db.collection("users").document(userId)
                    .collection("chats").add(chatData)
                    .addOnSuccessListener { docRef ->
                        val chatId = docRef.id
                        db.collection("users").document(userId)
                            .collection("chats").document(chatId)
                            .addSnapshotListener { snapshot, _ ->
                                if (snapshot != null && snapshot.exists()) {
                                    val status = snapshot.getString("status")
                                    val response = snapshot.getString("response")
                                    if (status == "completed" && response != null) {
                                        addBotMessage(response)
                                    }
                                }
                            }
                    }
            }
        }

        btnBack.setOnClickListener { finish() }
    }

    // 🔥 STEP 2: History load karne ka function
    private fun loadChatHistory(userId: String, db: FirebaseFirestore) {
        db.collection("users").document(userId)
            .collection("chats")
            .orderBy("timestamp", Query.Direction.ASCENDING) // Purane msg pehle, naye baad mein
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    // Agar koi history nahi hai, tabhi welcome message dikhao
                    val welcome = ChatBotEngine.getWelcomeMessage()
                    messages.add(ChatMessage(welcome, ChatType.SYSTEM))
                } else {
                    for (doc in snapshot) {
                        val query = doc.getString("query")
                        val response = doc.getString("response")

                        if (!query.isNullOrEmpty()) {
                            messages.add(ChatMessage(query, ChatType.USER))
                        }
                        if (!response.isNullOrEmpty()) {
                            messages.add(ChatMessage(response, ChatType.BOT))
                        }
                    }
                }
                chatAdapter.notifyDataSetChanged()
                rvChat.scrollToPosition(messages.size - 1) // Sabse niche scroll kar do
            }
    }

    private fun addUserMessage(text: String) {
        messages.add(ChatMessage(text, ChatType.USER))
        chatAdapter.notifyItemInserted(messages.size - 1)
        rvChat.scrollToPosition(messages.size - 1)
    }

    private fun addBotMessage(text: String) {
        messages.add(ChatMessage(text, ChatType.BOT))
        chatAdapter.notifyItemInserted(messages.size - 1)
        rvChat.scrollToPosition(messages.size - 1)
    }
}