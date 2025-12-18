package com.ruitzei.logger

interface AppLogger {
    fun error(msg: String, throwable: Throwable? = null)
    fun info(message: String)
    fun warn(message: String)
}