plugins {
    id("org.polyfrost.quality")
    id("org.polyfrost.release")
}

polyfrost {
    format {
        ratchetFrom = "origin/v1"
    }
}

repositories {
    mavenCentral()
}
