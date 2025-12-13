package com.ruitzei.logger

interface AppLogger {
    fun info(message: String)
    fun error(msg: String, ex: Throwable? = null)
}