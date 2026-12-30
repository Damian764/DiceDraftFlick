package com.dicedraft.flick.engine

object Lang {
    @Volatile var polish = false

    /** True when the phone itself is set to Polish. */
    @Volatile var phonePolish = false

    /** [choice] is "en", "pl", or anything else to follow the phone. */
    fun use(choice: String) {
        polish = choice == "pl" || (choice != "en" && phonePolish)
    }
}

/** [text] in the chosen language. It doubles as the key, and as a format string when [args] are given. */
fun tr(text: String, vararg args: Any?): String {
    val pattern = if (Lang.polish) Polish.text[text] ?: text else text
    return if (args.isEmpty()) pattern else pattern.format(*args)
}
