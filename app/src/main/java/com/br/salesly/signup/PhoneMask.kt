package com.br.salesly.signup

object PhoneMask {
    fun digits(value: String) = value.filter { it in '0'..'9' }.take(11)
    fun format(value: String): String {
        val digits = digits(value)
        if (digits.length <= 2) return digits
        val local = digits.drop(2)
        if (local.length <= 4) return "(${digits.take(2)}) $local"
        val split = if (digits.length <= 10) 4 else 5
        return "(${digits.take(2)}) ${local.take(split)}-${local.drop(split)}"
    }
}
