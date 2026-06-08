package com.example.my_app.chatbot

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.my_app.R

class ChatAdapter(
    private val messages: List<ChatMessage>
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    override fun getItemViewType(position: Int): Int {
        return messages[position].type.ordinal
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            ChatType.USER.ordinal -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.cb_usermsg_text, parent, false)
                UserVH(view)
            }
            ChatType.BOT.ordinal -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.cb_botmsg_text, parent, false)
                BotVH(view)
            }
            else -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.cb_welcome, parent, false)
                SystemVH(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = messages[position].message

        when (holder) {
            is UserVH -> holder.txt.text = msg
            is BotVH -> holder.txt.text = msg
            is SystemVH -> holder.txt.text = msg
        }
    }

    override fun getItemCount(): Int = messages.size

    class UserVH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txt: TextView = itemView.findViewById(R.id.txtUser)
    }

    class BotVH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txt: TextView = itemView.findViewById(R.id.txtBot)
    }

    class SystemVH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txt: TextView = itemView.findViewById(R.id.txtWelcomeMsg)
    }
}
