package com.statussaver.whatsapp.domain

sealed interface Result<out T> {
    data class Success<T>(val value: T) : Result<T>
    data object Failure : Result<Nothing>
}
