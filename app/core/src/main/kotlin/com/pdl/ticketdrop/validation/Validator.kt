package com.pdl.ticketdrop.validation

fun interface Validator<T> {
    fun validate(target: T)
}
