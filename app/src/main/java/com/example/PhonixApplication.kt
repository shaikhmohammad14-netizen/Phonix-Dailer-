package com.example

import android.app.Application
import com.example.data.callhistory.CallHistoryRepository
import com.example.data.contacts.ContactsRepository
import com.example.data.preferences.DataStoreUserPreferencesRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.platform.notifications.CallNotificationManager
import com.example.telecom.DefaultDialerManager
import com.example.telecom.PhoneAccountRepository
import com.example.telecom.TelecomRepository

class PhonixApplication : Application() {
    lateinit var userPreferencesRepository: UserPreferencesRepository
        private set

    lateinit var defaultDialerManager: DefaultDialerManager
        private set

    lateinit var phoneAccountRepository: PhoneAccountRepository
        private set

    lateinit var telecomRepository: TelecomRepository
        private set

    lateinit var contactsRepository: ContactsRepository
        private set

    lateinit var callHistoryRepository: CallHistoryRepository
        private set

    lateinit var callNotificationManager: CallNotificationManager
        private set

    override fun onCreate() {
        super.onCreate()
        userPreferencesRepository = DataStoreUserPreferencesRepository(applicationContext)
        defaultDialerManager = DefaultDialerManager(applicationContext)
        phoneAccountRepository = PhoneAccountRepository(applicationContext)
        telecomRepository = TelecomRepository(applicationContext, phoneAccountRepository)
        contactsRepository = ContactsRepository(applicationContext)
        callHistoryRepository = CallHistoryRepository(
            context = applicationContext,
            defaultDialerManager = defaultDialerManager,
            phoneAccountRepository = phoneAccountRepository,
        )
        callNotificationManager = CallNotificationManager(applicationContext).also {
            runCatching { it.ensureChannels() }
        }
    }
}
