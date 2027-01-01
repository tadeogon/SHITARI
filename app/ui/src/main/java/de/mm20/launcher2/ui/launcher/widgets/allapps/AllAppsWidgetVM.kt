package de.mm20.launcher2.ui.launcher.widgets.allapps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.mm20.launcher2.search.SearchService
import de.mm20.launcher2.searchable.SavableSearchableRepository
import de.mm20.launcher2.searchable.VisibilityLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class AllAppsWidgetVM : ViewModel(), KoinComponent {

    private val searchService: SearchService by inject()
    private val searchableRepository: SavableSearchableRepository by inject()

    // Versión personal: igual que el cajón, sin las apps que el usuario ocultó.
    private val hiddenAppKeys = searchableRepository.getKeys(
        maxVisibility = VisibilityLevel.SearchOnly,
        includeTypes = listOf("app"),
    )

    val apps = searchService.getAllApps()
        .combine(hiddenAppKeys) { results, hiddenKeys ->
            val hidden = hiddenKeys.toHashSet()
            results.standardProfileApps.filterNot { it.key in hidden }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
