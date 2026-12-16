package ru.course.cityservices.domain

object RequestValidator {
    const val MIN_COMMENT_LENGTH = 10
    const val MAX_COMMENT_LENGTH = 1000
    const val MAX_ADDRESS_LENGTH = 250

    fun validateComment(comment: String): String? = when (comment.trim().length) {
        0 -> "Комментарий не заполнен"
        in 1 until MIN_COMMENT_LENGTH -> "Комментарий слишком короткий (минимум 10 символов)"
        in MIN_COMMENT_LENGTH..MAX_COMMENT_LENGTH -> null
        else -> "Комментарий длиннее $MAX_COMMENT_LENGTH символов"
    }

    fun validateAddress(address: String): String? = when {
        address.isBlank() -> "Адрес не заполнен"
        address.trim().length > MAX_ADDRESS_LENGTH -> "Адрес длиннее $MAX_ADDRESS_LENGTH символов"
        else -> null
    }

    fun validate(comment: String, address: String): List<String> =
        listOfNotNull(validateComment(comment), validateAddress(address))
}
