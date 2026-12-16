package ru.course.cityservices.analytic

/** Локальный счётчик действий. Ни параметров форм, ни идентификаторов пользователя. */
class AnalyticsTracker(private val clock: () -> Long = System::currentTimeMillis) {
    private val buffer = ArrayDeque<Pair<String, Long>>()

    fun track(event: String) {
        if (buffer.size == 50) buffer.removeFirst()
        buffer.addLast(event to clock())
    }

    fun recentEvents(): List<Pair<String, Long>> = buffer.toList()
}
