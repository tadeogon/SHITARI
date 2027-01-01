package de.mm20.launcher2.preferences.ui

import de.mm20.launcher2.preferences.AppDrawerGrouping
import de.mm20.launcher2.preferences.AppDrawerStyle
import de.mm20.launcher2.preferences.LauncherDataStore
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class SearchUiSettings internal constructor(
    private val launcherDataStore: LauncherDataStore,
) {
    val launchOnEnter
        get() = launcherDataStore.data.map { it.searchLaunchOnEnter }.distinctUntilChanged()

    fun setLaunchOnEnter(launchOnEnter: Boolean) {
        launcherDataStore.update {
            it.copy(searchLaunchOnEnter = launchOnEnter)
        }
    }

    val hiddenItemsButton
        get() = launcherDataStore.data.map { it.hiddenItemsShowButton }.distinctUntilChanged()

    fun setHiddenItemsButton(hiddenItemsButton: Boolean) {
        launcherDataStore.update {
            it.copy(hiddenItemsShowButton = hiddenItemsButton)
        }
    }

    val favorites
        get() = launcherDataStore.data.map { it.favoritesEnabled }.distinctUntilChanged()

    fun setFavorites(favorites: Boolean) {
        launcherDataStore.update {
            it.copy(favoritesEnabled = favorites)
        }
    }

    val allApps
        get() = launcherDataStore.data.map { it.searchAllApps }.distinctUntilChanged()

    fun setAllApps(allAppsGrid: Boolean) {
        launcherDataStore.update {
            it.copy(searchAllApps = allAppsGrid)
        }
    }

    val openKeyboard
        get() = launcherDataStore.data.map { it.searchBarKeyboard }.distinctUntilChanged()

    fun setOpenKeyboard(openKeyboard: Boolean) {
        launcherDataStore.update {
            it.copy(searchBarKeyboard = openKeyboard)
        }
    }

    val reversedResults
        get() = launcherDataStore.data.map { it.searchResultsReversed }.distinctUntilChanged()

    fun setReversedResults(reversedResults: Boolean) {
        launcherDataStore.update {
            it.copy(searchResultsReversed = reversedResults)
        }
    }

    val separateWorkProfile
        get() = launcherDataStore.data.map { it.separateWorkProfile }.distinctUntilChanged()

    fun setSeparateWorkProfile(separateWorkProfile: Boolean) {
        launcherDataStore.update {
            it.copy(separateWorkProfile = separateWorkProfile)
        }
    }

    val showAppDetails
        get() = launcherDataStore.data.map { it.appsShowDetails }.distinctUntilChanged()

    fun setShowAppDetails(showAppDetails: Boolean) {
        launcherDataStore.update {
            it.copy(appsShowDetails = showAppDetails)
        }
    }

    val appDrawerStyle
        get() = launcherDataStore.data.map { it.appDrawerStyle }.distinctUntilChanged()

    fun setAppDrawerStyle(style: AppDrawerStyle) {
        launcherDataStore.update {
            it.copy(appDrawerStyle = style)
        }
    }

    val niagaraAlphabetLeft
        get() = launcherDataStore.data.map { it.niagaraAlphabetLeft }.distinctUntilChanged()

    fun setNiagaraAlphabetLeft(left: Boolean) {
        launcherDataStore.update {
            it.copy(niagaraAlphabetLeft = left)
        }
    }

    val niagaraLetterPreview
        get() = launcherDataStore.data.map { it.niagaraLetterPreview }.distinctUntilChanged()

    fun setNiagaraLetterPreview(enabled: Boolean) {
        launcherDataStore.update {
            it.copy(niagaraLetterPreview = enabled)
        }
    }

    val niagaraFrequentApps
        get() = launcherDataStore.data.map { it.niagaraFrequentApps }.distinctUntilChanged()

    fun setNiagaraFrequentApps(enabled: Boolean) {
        launcherDataStore.update {
            it.copy(niagaraFrequentApps = enabled)
        }
    }

    val bestMatchCard
        get() = launcherDataStore.data.map { it.searchBestMatchCard }.distinctUntilChanged()

    fun setBestMatchCard(enabled: Boolean) {
        launcherDataStore.update { it.copy(searchBestMatchCard = enabled) }
    }

    val appDrawerGrouping
        get() = launcherDataStore.data.map { it.appDrawerGrouping }.distinctUntilChanged()

    fun setAppDrawerGrouping(grouping: AppDrawerGrouping) {
        launcherDataStore.update {
            it.copy(appDrawerGrouping = grouping)
        }
    }

}