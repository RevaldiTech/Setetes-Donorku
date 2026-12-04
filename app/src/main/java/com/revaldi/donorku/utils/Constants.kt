package com.revaldi.donorku.utils

object Constants {
    const val COLLECTION_PENDONOR = "pendonor"
    const val COLLECTION_USERS = "users"
    
    // Default Donor Interval: 3 Months (90 Days)
    const val DONOR_INTERVAL_DAYS = 90L
    const val DONOR_INTERVAL_MONTHS = 3
    
    // Notification Constants
    const val NOTIFICATION_CHANNEL_ID = "setetes_donor_reminder_channel"
    const val NOTIFICATION_CHANNEL_NAME = "Pengingat Donor SETETES"
    const val NOTIFICATION_ID = 1001

    // Intent Extras
    const val EXTRA_PENDONOR_ID = "extra_pendonor_id"
    const val EXTRA_PENDONOR_DATA = "extra_pendonor_data"
}