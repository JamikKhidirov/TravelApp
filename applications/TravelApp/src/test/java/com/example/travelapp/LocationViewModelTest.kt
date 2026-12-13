package com.example.travelapp


import android.location.Location
import androidx.lifecycle.SavedStateHandle
import com.example.location.domain.LocationClient
import com.example.network.LocationViewModel
import com.example.telegram.sender.LocationSender
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Test

import org.junit.Assert.*
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner


@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class LocationViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var locationClient: LocationClient
    private lateinit var locationSender: LocationSender
    private lateinit var viewModel: LocationViewModel

    private fun location(lat: Double, lon: Double) = Location("test").apply {
        latitude = lat
        longitude = lon
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        locationClient = mockk()
        locationSender = mockk(relaxed = true)
        viewModel = LocationViewModel(locationClient, locationSender) // или с chatId
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `startTracking collects locations and sends to bot`() = runTest {
        val locations = flowOf(
            location(1.0, 2.0),
            location(3.0, 4.0)
        )
        every { locationClient.getLocationUpdates(any()) } returns locations
        coEvery { locationSender.sendLocationToBot(any(), any(), any()) } returns Result.success(Unit)

        viewModel.startTracking()
        advanceUntilIdle()

        // ВАЖНО: match вместо eq — иначе MockK сравнивает hashCode строки
        coVerify(exactly = 2) {
            locationSender.sendLocationToBot(
                any(),
                any(),
                match { it == "test_chat" }
            )
        }

        val last = viewModel.lastLocation.value
        assertNotNull(last)
        assertEquals(3.0, last!!.latitude, 0.0001)
        assertEquals(4.0, last.longitude, 0.0001)
    }

    @Test
    fun `startTracking twice does not create second collector`() = runTest {
        val locations = flow {
            emit(location(1.0, 2.0))
            awaitCancellation()
        }
        every { locationClient.getLocationUpdates(any()) } returns locations
        coEvery { locationSender.sendLocationToBot(any(), any(), any()) } returns Result.success(Unit)

        viewModel.startTracking()
        advanceUntilIdle()
        viewModel.startTracking()
        advanceUntilIdle()

        coVerify(exactly = 1) {
            locationSender.sendLocationToBot(any(), any(), any())
        }
    }

    @Test
    fun `send failure is emitted in sendResult`() = runTest {
        val locations = flowOf(location(1.0, 2.0))
        every { locationClient.getLocationUpdates(any()) } returns locations
        coEvery { locationSender.sendLocationToBot(any(), any(), any()) } returns
                Result.failure(Exception("network"))

        val results = mutableListOf<Result<Unit>>()
        // UnconfinedTestDispatcher — чтобы collect подписался СРАЗУ
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.sendResult.collect { results.add(it) }
        }

        viewModel.startTracking()
        advanceUntilIdle()
        job.cancel()

        assertEquals(1, results.size)
        assertTrue(results[0].isFailure)
        assertEquals("network", results[0].exceptionOrNull()?.message)
    }

    @Test
    fun `error in location flow is caught and does not crash`() = runTest {
        val locations = flow<Location> { throw RuntimeException("GPS off") }
        every { locationClient.getLocationUpdates(any()) } returns locations

        viewModel.startTracking()
        advanceUntilIdle()

        coVerify(exactly = 0) { locationSender.sendLocationToBot(any(), any(), any()) }
    }

    @Test
    fun `stopTracking cancels collection`() = runTest {
        val locations = flow {
            emit(location(1.0, 2.0))
            awaitCancellation()
        }
        every { locationClient.getLocationUpdates(any()) } returns locations
        coEvery { locationSender.sendLocationToBot(any(), any(), any()) } returns Result.success(Unit)

        viewModel.startTracking()
        advanceUntilIdle()
        viewModel.stopTracking()
        advanceUntilIdle()

        coVerify(exactly = 1) { locationSender.sendLocationToBot(any(), any(), any()) }
    }
}