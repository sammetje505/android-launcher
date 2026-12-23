package com.minimalist.launcher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.minimalist.launcher.nativecore.NativeCore

interface ContactRepository {
    val contacts: LiveData<List<ContactInfo>>
    fun searchContacts(query: String): List<ContactInfo>
    fun getContactByPhone(phoneNumber: String): ContactInfo?
    fun refreshContacts()
}

class ContactRepositoryImpl(private val context: Context) : ContactRepository {

    private val _contacts = MutableLiveData<List<ContactInfo>>(emptyList())
    override val contacts: LiveData<List<ContactInfo>> = _contacts
    private val mainHandler = Handler(Looper.getMainLooper())

    init {
        if (hasPermission()) {
            loadContactsAsync()
        }
    }

    private fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun refreshContacts() {
        if (!hasPermission()) {
            _contacts.value = emptyList()
            return
        }
        loadContactsAsync()
    }

    override fun searchContacts(query: String): List<ContactInfo> {
        if (query.isBlank()) return emptyList()
        val contacts = _contacts.value ?: return emptyList()
        val ranked = NativeCore.searchIndices(query, contacts.map { it.name }, 8)
            .toMutableList()
        if (query.any { it.isDigit() }) {
            contacts.forEachIndexed { index, contact ->
                if (contact.phoneNumber.contains(query) && index !in ranked) {
                    ranked.add(index)
                }
            }
        }
        return ranked.distinct().take(8).mapNotNull { contacts.getOrNull(it) }
    }

    override fun getContactByPhone(phoneNumber: String): ContactInfo? {
        return _contacts.value?.find { it.phoneNumber == phoneNumber }
    }

    private fun loadContactsAsync() {
        Thread({
            val contacts = mutableListOf<ContactInfo>()
            try {
                val projection = arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.Contacts.HAS_PHONE_NUMBER
                )
                val cursor = context.contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${ContactsContract.Contacts.DISPLAY_NAME} ASC"
                )

                cursor?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(
                            c.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
                        ) ?: ""
                        val name = c.getString(
                            c.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)
                        ) ?: ""
                        val hasPhone = c.getInt(
                            c.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                        ) > 0

                        if (hasPhone) {
                            val phoneCursor = context.contentResolver.query(
                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                arrayOf(id),
                                null
                            )
                            phoneCursor?.use { pc ->
                                while (pc.moveToNext()) {
                                    val phone = pc.getString(
                                        pc.getColumnIndexOrThrow(
                                            ContactsContract.CommonDataKinds.Phone.NUMBER
                                        )
                                    ) ?: ""
                                    val firstChar =
                                        name.firstOrNull()?.uppercase()?.first() ?: '#'
                                    val letter =
                                        if (firstChar.isLetter()) firstChar else '#'
                                    contacts.add(
                                        ContactInfo(
                                            name = name,
                                            phoneNumber = phone,
                                            photoUri = null,
                                            firstLetter = letter
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // Permission revoked or provider unavailable
            }

            val sorted = contacts.sortedBy { it.name.lowercase() }
            mainHandler.post { _contacts.value = sorted }
        }, "ContactLoader").start()
    }
}
