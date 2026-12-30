package me.calebjones.spacelaunchnow.di

import me.calebjones.spacelaunchnow.data.model.DataBackend
import me.calebjones.spacelaunchnow.data.repository.NoSimulationSimPathRepository
import me.calebjones.spacelaunchnow.data.repository.SimPathRepository
import me.calebjones.spacelaunchnow.data.repository.terminus.TerminusSimPathRepositoryImpl
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Launch simulation flight path (Tasks#2300): only Terminus computes one; Launch Library has none.
 * Koin singles are lazy, so the `ViewingApi` is only built on the Terminus backend.
 *
 * A function, not a `val`, for the reason given at [launchRepositoryModule].
 */
fun simPathRepositoryModule(): Module = module {
    single<SimPathRepository> {
        when (get<DataBackend>()) {
            DataBackend.LL -> NoSimulationSimPathRepository()
            DataBackend.TERMINUS -> TerminusSimPathRepositoryImpl(viewingApi = get())
        }
    }
}
