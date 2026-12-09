package com.example.ashavaani.domain

/** Languages the app ships strings and keywords for. */
enum class AppLanguage(val code: String) {
    MR("mr"),
    HI("hi"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }

        /** Device language when supported, otherwise English. */
        fun fromDeviceLanguage(tag: String?): AppLanguage =
            fromCode(tag?.substringBefore('-')?.lowercase()) ?: EN
    }
}
