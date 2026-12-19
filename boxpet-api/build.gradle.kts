plugins {
    `java-library`
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:" + (findProperty("paperVersion") ?: "1.21.1") + "-R0.1-SNAPSHOT")
}
