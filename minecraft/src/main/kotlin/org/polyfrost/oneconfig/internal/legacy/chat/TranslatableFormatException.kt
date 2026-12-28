package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import java.util.Locale

open class TranslatableFormatException : IllegalArgumentException {

    constructor(component: TranslatableContents, message: String) : super(String.format(Locale.ROOT, "Error parsing: %s: %s", component, message))

    constructor(component: TranslatableContents, index: Int) : super(String.format(Locale.ROOT, "Invalid index %d requested for %s", index, component))

    constructor(component: TranslatableContents, t: Throwable) : super(String.format(Locale.ROOT, "Error while parsing: %s", component), t)

    private companion object {
        private const val serialVersionUID = 1L
    }
}
*///?}
