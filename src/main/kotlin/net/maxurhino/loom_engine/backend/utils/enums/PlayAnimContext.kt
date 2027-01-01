package net.maxurhino.loom_engine.backend.utils.enums

enum class PlayAnimContext(name: String?) {
    NONE(null),
    SING("sing"),
    DANCE("dance"),
    MISS("miss"),
    LOCK("lock");

    companion object {
        @JvmStatic
        public fun fromString(str: String?): PlayAnimContext? {
            return PlayAnimContext.entries.find { it.name.equals(str, true) }
        }
    }
}