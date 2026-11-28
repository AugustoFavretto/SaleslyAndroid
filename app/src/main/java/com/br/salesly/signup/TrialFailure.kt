package com.br.salesly.signup

class TrialFailure(val field: String?, override val message: String) : Exception(message)
