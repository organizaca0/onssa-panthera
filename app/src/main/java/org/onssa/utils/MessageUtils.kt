package org.onssa.utils

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import org.onssa.model.Message
import org.onssa.model.MessageStatus
import java.util.UUID

object MessageStorage {
    fun saveMessage(context: Context, contactId: String, message: Message) {
        try {
            val sharedPreferences = context.getSharedPreferences("app_messages", Context.MODE_PRIVATE)
            val messagesJson = sharedPreferences.getString("messages_$contactId", "[]")
            val jsonArray = JSONArray(messagesJson)

            val newMessageJson = JSONObject().apply {
                put("id", message.id)
                put("text", message.text)
                put("isFromMe", message.isFromMe)
                put("timestamp", message.timestamp)
                put("status", message.status.name)
            }

            jsonArray.put(newMessageJson)

            with(sharedPreferences.edit()) {
                putString("messages_$contactId", jsonArray.toString())
                apply()
            }
        } catch (e: Exception) {
            Log.e("MessageStorage", "Error saving message", e)
        }
    }

    fun getMessages(context: Context, contactId: String): List<Message> {
        val messages = mutableListOf<Message>()
        try {
            val sharedPreferences = context.getSharedPreferences("app_messages", Context.MODE_PRIVATE)
            val messagesJson = sharedPreferences.getString("messages_$contactId", "[]")
            val jsonArray = JSONArray(messagesJson)

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                messages.add(
                    Message(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        text = obj.optString("text", ""),
                        isFromMe = obj.optBoolean("isFromMe"),
                        timestamp = obj.optString("timestamp", ""),
                        status = try {
                            MessageStatus.valueOf(obj.optString("status", "Inflight"))
                        } catch (e: Exception) {
                            MessageStatus.Inflight
                        }
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("MessageStorage", "Error getting messages", e)
        }
        return messages
    }

    fun deleteMessages(context: Context, contactId: String) {
        try {
            val sharedPreferences = context.getSharedPreferences("app_messages", Context.MODE_PRIVATE)
            with(sharedPreferences.edit()) {
                remove("messages_$contactId")
                apply()
            }
        } catch (e: Exception) {
            Log.e("MessageStorage", "Error deleting messages", e)
        }
    }
}
