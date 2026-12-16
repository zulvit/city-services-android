package ru.course.cityservices.data

import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.domain.CatalogPort
import ru.course.cityservices.domain.CityService

internal class CatalogRepository(private val api: CityApi) : CatalogPort {
    override suspend fun services(): List<CityService> =
        api.getServices().map { CityService(it.id, it.title, it.description, it.category) }
}
