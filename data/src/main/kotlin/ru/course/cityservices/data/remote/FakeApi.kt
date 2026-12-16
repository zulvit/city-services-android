package ru.course.cityservices.data.remote

import java.io.IOException
import kotlinx.coroutines.delay

/**
 * Учебный транспорт. Воспроизводимые сбои включаются явно и не зависят
 * от порядка вызовов. Потеря ответа моделируется после фиксации на сервере.
 */
internal class FakeApi(
    private val ledger: ServerLedger,
    private val now: () -> Long = System::currentTimeMillis,
    private val afterCommit: () -> Unit = {},
) : CityApi {
    @Volatile
    var offline: Boolean = false

    override suspend fun login(username: String, password: String): UserDto? {
        delay(300)
        return if (username.trim() == "RUT" && password == "RUT") {
            UserDto(1, "RUT", "RUT MIIT")
        } else null
    }

    override suspend fun getServices() = catalog

    override suspend fun createRequest(body: SubmitDto): RequestDto {
        delay(220)
        checkConnection()
        val result = ledger.register(body, now())
        afterCommit()
        return result
    }

    override suspend fun getRequests(ownerId: String): List<RequestDto> {
        delay(180)
        checkConnection()
        return ledger.advance(ownerId)
    }

    private fun checkConnection() {
        if (offline) throw IOException("Имитатор отключён")
    }

    private companion object {
        val catalog = listOf(
            ServiceDto(
                1, "Уборка снега",
                "Укажите, где нужно убрать снег или наледь. Уточните, перекрыт ли проход к дому или остановке.",
                "Дороги",
            ),
            ServiceDto(
                2, "Освещение",
                "Сообщите, где не горит или мигает фонарь. Если на опоре есть номер, укажите его.",
                "Дворы",
            ),
            ServiceDto(
                3, "Дорожное покрытие",
                "Опишите яму, просадку или повреждение асфальта. Укажите ориентир и направление движения.",
                "Дороги",
            ),
            ServiceDto(
                4, "Вывоз мусора",
                "Укажите площадку с переполненными контейнерами и расскажите, как давно не вывозили мусор.",
                "Дворы",
            ),
            ServiceDto(
                5, "Водоснабжение",
                "Сообщите об утечке или отключении воды. Уточните, когда вы заметили проблему.",
                "Коммуникации",
            ),
            ServiceDto(
                6, "Благоустройство",
                "Предложите улучшение двора или парка. Опишите, где нужна скамейка, урна или ремонт дорожки.",
                "Дворы",
            ),
            ServiceDto(
                7, "Парковки",
                "Сообщите о повреждённой разметке, знаках или препятствии на въезде на парковку.",
                "Транспорт",
            ),
            ServiceDto(
                8, "Зелёные насаждения",
                "Опишите повреждённое дерево, куст или клумбу. Укажите ближайший дом или заметный ориентир.",
                "Дворы",
            ),
            ServiceDto(
                9, "Уборка двора",
                "Расскажите, где скопились листья, грязь или мусор. Укажите ближайший подъезд или площадку.",
                "Дворы",
            ),
            ServiceDto(
                10, "Общественный транспорт",
                "Укажите номер маршрута, остановку и время поездки. Опишите, что произошло.",
                "Транспорт",
            ),
        )
    }
}
