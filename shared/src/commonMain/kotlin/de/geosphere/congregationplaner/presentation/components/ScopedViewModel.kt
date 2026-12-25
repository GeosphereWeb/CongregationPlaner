package de.geosphere.congregationplaner.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlin.reflect.KClass

/**
 * A ViewModel that lives as long as the caller in the composition: when the user leaves the area it is cleared and its
 * queries (e.g. the polling of the desktop app) stop. A bare `remember { … }` never clears the ViewModel, so every
 * left area keeps reading Firestore (CP-189).
 */
@Composable
inline fun <reified VM : ViewModel> rememberScopedViewModel(noinline create: () -> VM): VM {
    val store = remember { ViewModelStore() }
    DisposableEffect(store) { onDispose { store.clear() } }
    return remember(store) { scopedViewModel(store, VM::class, create) }
}

/** The ViewModel of type [type] from [store]; if missing, [create] creates it. `store.clear()` ends it. */
fun <VM : ViewModel> scopedViewModel(store: ViewModelStore, type: KClass<VM>, create: () -> VM): VM =
    ViewModelProvider.create(store, viewModelFactory { addInitializer(type) { create() } })[type]
