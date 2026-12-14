package com.deonj.booklet.data.lookup

object Isbn {

    fun normalize(value: String?): String? {
        if (value.isNullOrBlank()) return null
        val isbn = value.uppercase().filter { it.isDigit() || it == 'X' }
        return when {
            isbn.length == 10 -> {
                if (!validIsbn10(isbn)) return null
                val core = "978" + isbn.take(9)
                core + checkDigit13(core)
            }
            isbn.length == 13 && isbn.all { it.isDigit() } -> {
                if (checkDigit13(isbn.take(12)) != isbn[12]) null else isbn
            }
            else -> null
        }
    }

    fun looksLike(value: String): Boolean =
        value.isNotBlank() &&
                value.all { it.isDigit() || it == 'X' || it == 'x' || it == '-' || it == ' ' } &&
                normalize(value) != null

    private fun validIsbn10(isbn: String): Boolean {
        if (!isbn.take(9).all { it.isDigit() } || !(isbn[9].isDigit() || isbn[9] == 'X')) return false
        var total = 0
        for (i in 0 until 9) total += (10 - i) * isbn[i].digitToInt()
        total += if (isbn[9] == 'X') 10 else isbn[9].digitToInt()
        return total % 11 == 0
    }

    private fun checkDigit13(first12: String): Char {
        var total = 0
        first12.forEachIndexed { i, c -> total += c.digitToInt() * if (i % 2 == 0) 1 else 3 }
        return ((10 - total % 10) % 10).digitToChar()
    }
}