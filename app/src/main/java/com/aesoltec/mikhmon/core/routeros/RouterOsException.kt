package com.aesoltec.mikhmon.core.routeros

/** Erreur renvoyée par RouterOS ou par le transport. */
class RouterOsException(
    message: String,
    val category: String? = null,
    cause: Throwable? = null,
    /** Vrai si la connexion socket est perdue ou n'a pas pu s'établir. */
    val isConnectionError: Boolean = false,
) : Exception(message, cause)
