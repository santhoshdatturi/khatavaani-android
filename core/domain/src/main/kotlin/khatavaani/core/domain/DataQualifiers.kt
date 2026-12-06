package khatavaani.core.domain

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CloudData

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class LocalData
