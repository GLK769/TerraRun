package com.example.my_app.chatbot

object ChatBotEngine {

    private val welcomeMessages = listOf(
        "Hey 👋 What’s on your mind today?",
        "Yo 😎 Ready to chat?",
        "Hi there! 🤖 Let’s talk.",
        "Welcome back 🔥",
        "What’s cooking today? 🍳",
        "Tell me something interesting 👀",
        "Need help with something?",
        "Let’s get started 💪",
        "I’m listening… 👂",
        "What are we solving today?"
    )

    fun getWelcomeMessage(): String {
        return welcomeMessages.random()
    }
}