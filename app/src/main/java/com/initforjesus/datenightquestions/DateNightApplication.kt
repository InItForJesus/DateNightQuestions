package com.initforjesus.datenightquestions

import android.app.Application
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras

class DateNightApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/** The app's [AppContainer], for use inside a view model factory. */
val CreationExtras.appContainer: AppContainer
    get() = (this[APPLICATION_KEY] as DateNightApplication).container
