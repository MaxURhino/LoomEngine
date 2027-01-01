package net.maxurhino.loom_engine.backend.utils

class AddAllList<E> : ArrayList<E>() {
    fun addAll(vararg elements: E) {
        for (e in elements) {
            add(e)
        }
    }
}

fun <E> addAllListOf(): AddAllList<E> = AddAllList()
fun <E> addAllListOf(vararg elements: E): AddAllList<E> = AddAllList<E>().apply { addAll(*elements) }