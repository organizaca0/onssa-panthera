package org.onssa.utils

import android.content.Context
import android.util.Log
import org.onssa.model.Contact
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

fun saveContactToStorage(context: Context, contact: Contact) {
    try {
        val sharedPreferences = context.getSharedPreferences("app_contacts", Context.MODE_PRIVATE)
        val contactsJson = sharedPreferences.getString("contacts_list", "[]")
        val jsonArray = JSONArray(contactsJson)
        
        // Check if contact already exists to update it
        var foundIndex = -1
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            if (obj.optString("id") == contact.id) {
                foundIndex = i
                break
            }
        }

        val contactJson = JSONObject().apply {
            put("id", contact.id)
            put("name", contact.name)
            put("lastMessage", contact.lastMessage)
            put("timestamp", contact.timestamp)
            put("unreadCount", contact.unreadCount)
            put("isPinned", contact.isPinned)
        }
        
        if (foundIndex != -1) {
            jsonArray.put(foundIndex, contactJson)
        } else {
            jsonArray.put(contactJson)
        }

        with(sharedPreferences.edit()) {
            putString("contacts_list", jsonArray.toString())
            apply()
        }
    } catch (e: Exception) {
        Log.e("ContactUtils", "Error saving contact", e)
    }
}

fun getContactsFromStorage(context: Context): List<Contact> {
    val contacts = mutableListOf<Contact>()
    try {
        val sharedPreferences = context.getSharedPreferences("app_contacts", Context.MODE_PRIVATE)
        val contactsJson = sharedPreferences.getString("contacts_list", "[]")
        val jsonArray = JSONArray(contactsJson)

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            // Using optString/optInt to safely handle potential missing or null fields
            val timestamp = if (obj.has("timestamp") && !obj.isNull("timestamp")) {
                 obj.getString("timestamp")
            } else {
                 null
            }

            contacts.add(
                Contact(
                    id = obj.optString("id", "Unknown"),
                    name = obj.optString("name", "No Name"),
                    lastMessage = obj.optString("lastMessage", ""),
                    timestamp = timestamp,
                    unreadCount = obj.optInt("unreadCount", 0),
                    isPinned = obj.optBoolean("isPinned", false)
                )
            )
        }
    } catch (e: JSONException) {
        Log.e("ContactUtils", "Error parsing contacts JSON", e)
    } catch (e: Exception) {
        Log.e("ContactUtils", "Error getting contacts", e)
    }
    return contacts
}

fun deleteContact(context: Context, contactId: String) {
    try {
        val sharedPreferences = context.getSharedPreferences("app_contacts", Context.MODE_PRIVATE)
        val contactsJson = sharedPreferences.getString("contacts_list", "[]")
        val jsonArray = JSONArray(contactsJson)
        val newJsonArray = JSONArray()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            if (obj.optString("id") != contactId) {
                newJsonArray.put(obj)
            }
        }

        with(sharedPreferences.edit()) {
            putString("contacts_list", newJsonArray.toString())
            apply()
        }
    } catch (e: Exception) {
        Log.e("ContactUtils", "Error deleting contact", e)
    }
}

fun togglePinContact(context: Context, contactId: String): Boolean {
    try {
        val sharedPreferences = context.getSharedPreferences("app_contacts", Context.MODE_PRIVATE)
        val contactsJson = sharedPreferences.getString("contacts_list", "[]")
        val jsonArray = JSONArray(contactsJson)
        
        // Check current pinned count if we are pinning a new one
        var pinnedCount = 0
        var targetContactIndex = -1
        var isCurrentlyPinned = false

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            if (obj.optBoolean("isPinned", false)) {
                pinnedCount++
            }
            if (obj.optString("id") == contactId) {
                targetContactIndex = i
                isCurrentlyPinned = obj.optBoolean("isPinned", false)
            }
        }
        
        if (targetContactIndex == -1) return false // Contact not found

        if (!isCurrentlyPinned && pinnedCount >= 3) {
            return false // Cannot pin more than 3
        }

        val targetObj = jsonArray.getJSONObject(targetContactIndex)
        targetObj.put("isPinned", !isCurrentlyPinned)
        jsonArray.put(targetContactIndex, targetObj)

        with(sharedPreferences.edit()) {
            putString("contacts_list", jsonArray.toString())
            apply()
        }
        return true
    } catch (e: Exception) {
        Log.e("ContactUtils", "Error toggling pin", e)
        return false
    }
}

fun orderConversations(contacts: List<Contact>): List<Contact> {
    return contacts.sortedWith(
        compareByDescending<Contact> { it.isPinned }
            .thenByDescending { 
                // Parse timestamp if possible, or just use string comparison for simple date formats
                // Assuming "HH:mm" or similar simple format, string comparison might be enough 
                // if formats are consistent and sorted (e.g. ISO). 
                // For "10:30 AM", it's harder. 
                // Since we don't have a real Date object in Contact, we'll try a best effort 
                // or just use the string. Ideally, timestamp should be a long or ISO string.
                // Using the string directly for now as a placeholder.
                it.timestamp ?: "" 
            }
    )
}
