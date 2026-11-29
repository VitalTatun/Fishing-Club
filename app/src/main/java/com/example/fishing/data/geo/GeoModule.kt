package com.example.fishing.data.geo

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class GeoModule {

    @Binds
    @Singleton
    abstract fun bindMySpotsSource(impl: DefaultMySpotsSource): MySpotsSource

    @Binds
    @Singleton
    abstract fun bindPlaceSearch(impl: DefaultPlaceSearch): PlaceSearch
}
