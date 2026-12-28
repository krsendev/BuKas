package com.bukas.app.core

object BukasNativeBridge {
    init {
        System.loadLibrary("bukas_core")
    }

    external fun nativeInit(dbPath: String): String
    external fun nativeCall(requestJson: String): String
}
