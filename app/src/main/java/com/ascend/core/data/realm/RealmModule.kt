package com.ascend.core.data.realm

import com.ascend.core.designsystem.realm.RealmPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RealmModule {
    @Binds
    abstract fun bindRealmPreferences(impl: DataStoreRealmPreferences): RealmPreferences
}
