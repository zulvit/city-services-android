package ru.course.cityservices

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

class CityJourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun waitFor(matcher: SemanticsMatcher) {
        ui.waitUntil(12_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitText(text: String) = waitFor(hasText(text))

    private fun press(label: String) {
        waitText(label)
        ui.onNodeWithText(label).performScrollTo().performClick()
    }

    private fun enter(tag: String, value: String) {
        ui.onNodeWithTag(tag).performTextReplacement(value)
    }

    private fun tab(name: String) {
        waitFor(hasTestTag("tab-$name"))
        ui.onNodeWithTag("tab-$name").performClick()
    }

    private fun logout() {
        tab("PROFILE")
        press("Выйти из профиля")
        waitText("Выйти")
        ui.onNodeWithText("Выйти").performClick()
        waitText("Добро пожаловать")
    }

    private fun local(email: String) {
        press("Локальный вход")
        enter("login", "Иван")
        enter("secret", email)
        press("Открыть профиль")
        waitText("Каталог услуг")
    }

    @Before
    fun signedOut() {
        waitFor(hasText("Добро пожаловать") or hasTestTag("tab-PROFILE") or hasContentDescription("Назад"))
        if (ui.onAllNodesWithContentDescription("Назад").fetchSemanticsNodes().isNotEmpty()) {
            ui.onNodeWithContentDescription("Назад").performClick()
        }
        if (ui.onAllNodesWithTag("tab-PROFILE").fetchSemanticsNodes().isNotEmpty()) logout()
    }

    @Test
    fun loginErrorsAndFilteredSearch() {
        press("Войти")
        waitText("Введите логин и пароль")
        enter("login", "RUT")
        enter("secret", "bad")
        press("Войти")
        waitText("Неверное имя пользователя или пароль")
        enter("secret", "RUT")
        press("Войти")
        waitText("Каталог услуг")
        enter("search", "фонарь")
        ui.onNodeWithTag("service-2").assertExists()
        ui.onNodeWithTag("service-1").assertDoesNotExist()
        ui.onNodeWithText("Дороги").performClick()
        waitText("Ничего не найдено")
        press("Сбросить фильтры")
        ui.onNodeWithTag("service-1").assertExists()
        tab("HISTORY")
        waitText("Мои заявки")
        ui.onAllNodesWithText("Создана").onFirst().performClick()
        ui.onAllNodesWithText("Выполнена").assertCountEquals(1)
    }

    @Test
    fun validationRecreationSubmissionAndReadReceipt() {
        local("form-${System.nanoTime()}@example.org")
        ui.onNodeWithTag("service-2").performClick()
        press("Отправить заявку")
        waitText("Адрес не заполнен")
        waitText("Комментарий не заполнен")
        val address = "ул. Образцова, 9"
        val comment = "У главного входа в университет третий вечер не горит фонарь."
        enter("address", address)
        enter("comment", comment)
        ui.activityRule.scenario.recreate()
        waitText("Новая заявка")
        ui.onNodeWithTag("address").assertTextContains(address)
        ui.onNodeWithTag("comment").assertTextContains(comment)
        capture("filled")
        press("Отправить заявку")
        waitText("Ход заявки")
        ui.onNodeWithText(address).assertExists()
        ui.onNodeWithContentDescription("Назад").performClick()
        waitText("Мои заявки")
        ui.onAllNodesWithText(comment).assertCountEquals(1)
        tab("NOTICES")
        waitText("Заявка сохранена")
        ui.onNodeWithTag("notice").performClick()
        waitText("Моя заявка")
        ui.onNodeWithContentDescription("Назад").performClick()
        waitText("Уведомления")
        ui.onNodeWithContentDescription("Прочитать все").assertDoesNotExist()
    }

    @Test
    fun offlineRetryAndProfileIsolation() {
        val first = "first-${System.nanoTime()}@example.org"
        local(first)
        tab("PROFILE")
        ui.onNodeWithTag("offline").performClick()
        waitText("Нет связи · Заявки сохраняются на устройстве")
        tab("HOME")
        ui.onNodeWithTag("service-1").performClick()
        enter("address", "ул. Лесная, 16")
        val comment = "Снег перекрыл проход от подъезда к остановке."
        enter("comment", comment)
        press("Сохранить в очередь")
        waitText("В очереди")
        capture("offline")
        press("Настроить связь")
        ui.onNodeWithTag("offline").performClick()
        ui.waitUntil(10_000) { ui.onAllNodes(hasTestTag("offline") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tab("HISTORY")
        waitText(comment)
        ui.onAllNodesWithText(comment).assertCountEquals(1)
        ui.onAllNodesWithText("Создана").assertCountEquals(2)
        ui.onNodeWithContentDescription("Обновить статусы").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithText("Принята").fetchSemanticsNodes().size == 2 }
        logout()
        local("second-${System.nanoTime()}@example.org")
        tab("HISTORY")
        waitText("Заявок пока нет")
        ui.onNodeWithText(comment).assertDoesNotExist()
        logout()
        local(first)
        tab("HISTORY")
        waitText(comment)
        ui.onAllNodesWithText(comment).assertCountEquals(1)
    }

    // Необязательные снимки с эмулятора для отчёта. По умолчанию тесты не пишут файлы.
    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("screens") != "true") return
        ui.waitForIdle()
        // Системная клавиатура завершает анимацию независимо от Compose.
        android.os.SystemClock.sleep(650)
        val runner = InstrumentationRegistry.getInstrumentation()
        val screenshot = runner.uiAutomation.takeScreenshot()
        File(runner.targetContext.cacheDir, "$name.png").outputStream().use {
            screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        screenshot.recycle()
    }
}
