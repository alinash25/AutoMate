package com.example.automate.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Підміняє Dispatchers.Main тестовим диспетчером.
 *
 * Потрібно для тестів ViewModel, які використовують viewModelScope.
 * [dispatcher] передається у `runTest(...)`, щоб тест і Main працювали на
 * одному планувальнику, інакше `advanceUntilIdle()` не просуває корутини
 * ViewModel.
 *
 * Тип поля — `TestDispatcher` (публічний інтерфейс), а не `StandardTestDispatcher`:
 * останнє у kotlinx-coroutines-test є фабричною функцією, а не типом, тому
 * як анотацію типу його використати не можна.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
