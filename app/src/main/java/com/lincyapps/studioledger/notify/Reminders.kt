package com.lincyapps.studioledger.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lincyapps.studioledger.data.AppData

/** STUB: replaced by the reminders implementation. */
object Reminders {
    fun createChannel(context: Context) {}
    fun rescheduleAll(context: Context, data: AppData) {}
}

class ReminderReceiver : BroadcastReceiver() { override fun onReceive(context: Context, intent: Intent) {} }
class BootReceiver : BroadcastReceiver() { override fun onReceive(context: Context, intent: Intent) {} }
