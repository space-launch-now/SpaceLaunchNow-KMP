package me.calebjones.spacelaunchnow.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.calebjones.spacelaunchnow.UserViewModel
import me.calebjones.spacelaunchnow.api.iss.IssTrackingRepository
import me.calebjones.spacelaunchnow.api.iss.IssTrackingRepositoryImpl
import me.calebjones.spacelaunchnow.cache.LaunchCache
import me.calebjones.spacelaunchnow.data.UserRepository
import me.calebjones.spacelaunchnow.data.UserRepositoryImpl
import me.calebjones.spacelaunchnow.data.billing.BillingClient
import me.calebjones.spacelaunchnow.data.billing.DefaultRevenueCatAttributes
import me.calebjones.spacelaunchnow.data.billing.RevenueCatAttributes
import me.calebjones.spacelaunchnow.data.billing.RevenueCatAttributesSyncer
import me.calebjones.spacelaunchnow.data.model.DataBackend
import me.calebjones.spacelaunchnow.data.model.resolveDataBackend
import me.calebjones.spacelaunchnow.data.notifications.PushMessaging
import me.calebjones.spacelaunchnow.data.notifications.v6.TopicSubscriptionStore
import me.calebjones.spacelaunchnow.data.preferences.WidgetPreferences
import me.calebjones.spacelaunchnow.data.repository.ArticlesRepository
import me.calebjones.spacelaunchnow.data.repository.ArticlesRepositoryImpl
import me.calebjones.spacelaunchnow.data.repository.InfoRepository
import me.calebjones.spacelaunchnow.data.repository.InfoRepositoryImpl
import me.calebjones.spacelaunchnow.data.repository.LaunchRepository
import me.calebjones.spacelaunchnow.di.terminus.terminusApiModule
import me.calebjones.spacelaunchnow.data.repository.LaunchWeatherRepository
import me.calebjones.spacelaunchnow.data.repository.NoSimulationSimPathRepository
import me.calebjones.spacelaunchnow.data.repository.SimPathRepository
import me.calebjones.spacelaunchnow.data.repository.terminus.TerminusSimPathRepositoryImpl
import me.calebjones.spacelaunchnow.data.repository.terminus.TerminusLaunchWeatherRepositoryImpl
import me.calebjones.spacelaunchnow.data.notifications.NotificationWeatherLineProvider
import me.calebjones.spacelaunchnow.data.notifications.NotificationWeatherNseSync
import me.calebjones.spacelaunchnow.data.repository.NotificationRepository
import me.calebjones.spacelaunchnow.data.repository.NotificationRepositoryImpl
import me.calebjones.spacelaunchnow.data.repository.RemoteConfigRepository
import me.calebjones.spacelaunchnow.data.repository.RemoteConfigRepositoryImpl
import me.calebjones.spacelaunchnow.data.repository.SimpleSubscriptionRepository
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.services.LaunchFilterService
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.rating.NotificationRatingPrompter
import me.calebjones.spacelaunchnow.rating.NotificationRatingTrigger
import me.calebjones.spacelaunchnow.ui.ads.InterstitialBreakController
import me.calebjones.spacelaunchnow.ui.ads.InterstitialGate
import me.calebjones.spacelaunchnow.ui.ads.createInterstitialGate
import me.calebjones.spacelaunchnow.data.storage.DebugPreferences
import me.calebjones.spacelaunchnow.data.storage.NotificationHistoryStorage
import me.calebjones.spacelaunchnow.data.storage.NotificationStateStorage
import me.calebjones.spacelaunchnow.data.storage.HomeUpgradeRowPreferences
import me.calebjones.spacelaunchnow.data.storage.PinnedContentPreferences
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.data.storage.ThemePreferences
import me.calebjones.spacelaunchnow.data.subscription.LocalSubscriptionStorage
import me.calebjones.spacelaunchnow.data.subscription.SubscriptionSyncer
import me.calebjones.spacelaunchnow.database.ArticleLocalDataSource
import me.calebjones.spacelaunchnow.database.CacheCleanupService
import me.calebjones.spacelaunchnow.database.CacheWiper
import me.calebjones.spacelaunchnow.database.LocalCacheWiper
import me.calebjones.spacelaunchnow.database.DatabaseDriverFactory
import me.calebjones.spacelaunchnow.database.EventLocalDataSource
import me.calebjones.spacelaunchnow.database.FilterOptionsLocalDataSource
import me.calebjones.spacelaunchnow.database.LaunchLocalDataSource
import me.calebjones.spacelaunchnow.database.ProgramLocalDataSource
import me.calebjones.spacelaunchnow.database.SpaceLaunchDatabase
import me.calebjones.spacelaunchnow.navigation.WebLinkResolver
import me.calebjones.spacelaunchnow.database.SpacecraftLocalDataSource
import me.calebjones.spacelaunchnow.database.SpaceStationLocalDataSource
import me.calebjones.spacelaunchnow.database.StatsLocalDataSource
import me.calebjones.spacelaunchnow.database.LaunchStatsLocalDataSource
import me.calebjones.spacelaunchnow.data.repository.LaunchStatsRepository
import me.calebjones.spacelaunchnow.data.repository.terminus.TerminusLaunchStatsRepositoryImpl
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsApi
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchStatsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchStatsYearViewModel
import io.ktor.client.HttpClient
import me.calebjones.spacelaunchnow.database.UpdateLocalDataSource
import me.calebjones.spacelaunchnow.platform.AppEnvironmentInfo
import me.calebjones.spacelaunchnow.platform.ContextFactory
import me.calebjones.spacelaunchnow.ui.ads.GlobalAdManager
import me.calebjones.spacelaunchnow.ui.roadmap.RoadmapViewModel
import me.calebjones.spacelaunchnow.ui.settings.ThemeCustomizationViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.AgencyListViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.AgencyViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.AppRatingViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.AppSettingsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.AstronautDetailViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.AstronautListViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.DebugSettingsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.EventViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.EventsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.FeaturedLaunchViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.FeedViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.HistoryViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.HomeUpgradeRowViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchWeatherViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchCarouselViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchesViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.NewsEventsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.NextUpViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.OnboardingPaywallViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.OnboardingViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.PreloadViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.RocketViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.ScheduleViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.SettingsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.SpaceStationViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.StarshipViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.StatsViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.SubscriptionViewModel
import me.calebjones.spacelaunchnow.winback.WinbackSheetController
import me.calebjones.spacelaunchnow.offer.HolidayOfferController
import me.calebjones.spacelaunchnow.ui.viewmodel.UpdatesViewModel
import me.calebjones.spacelaunchnow.util.BuildConfig
import me.calebjones.spacelaunchnow.util.logging.LoggingPreferences
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import me.calebjones.spacelaunchnow.ui.viewmodel.RocketDetailViewModel
import org.koin.core.qualifier.named
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.includes
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

expect fun nativeConfig(): KoinAppDeclaration

val koinConfig = koinConfiguration {
    includes(nativeConfig())
    modules(networkModule, apiModule, terminusApiModule, launchRepositoryModule(), eventsUpdatesRepositoryModule(), filterRepositoryModule(), spaceRepositoryModule(), vehicleRepositoryModule(), appModule, debugModule, imageLoaderModule, analyticsModule)
}

val appModule = module {
    singleOf(::UserRepositoryImpl) { bind<UserRepository>() }
    viewModelOf(::UserViewModel)

    // Database and local data sources
    single {
        val driver = get<DatabaseDriverFactory>().createDriver()
        SpaceLaunchDatabase(driver)
    }
    single { LaunchLocalDataSource(get(), get()) }
    single { EventLocalDataSource(get(), get()) }
    single { ArticleLocalDataSource(get(), get()) }
    single { UpdateLocalDataSource(get(), get()) }
    single { ProgramLocalDataSource(get(), get()) }
    single { SpacecraftLocalDataSource(get(), get()) }
    single { SpaceStationLocalDataSource(get(), get()) }
    single { FilterOptionsLocalDataSource(get(), get()) }
    single { StatsLocalDataSource(get(), get()) }
    single { LaunchStatsLocalDataSource(get()) }
    single<LaunchStatsRepository> {
        TerminusLaunchStatsRepositoryImpl(
            api = LaunchStatsApi(get<HttpClient>(), get<String>(named("TerminusBaseUrl"))),
            cache = get(),
            launchesApi = get(),
            launchCache = get()
        )
    }
    single { TopicSubscriptionStore(get()) }

    single { WebLinkResolver(get(), get()) }
    single<ArticlesRepository> {
        ArticlesRepositoryImpl(
            articlesApi = get(),
            localDataSource = get()
        )
    }
    single<InfoRepository> {
        InfoRepositoryImpl(
            infoApi = get()
        )
    }
    viewModelOf(::LaunchViewModel)
    viewModelOf(::NextUpViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::OnboardingPaywallViewModel)
    viewModelOf(::PreloadViewModel)

    // App rating ViewModel - using standard viewModel DSL
    viewModel {
        AppRatingViewModel(
            appRatingManager = get(),
            appPreferences = get()
        )
    }

    // Domain-specific ViewModels
    viewModelOf(::LaunchesViewModel)
    viewModelOf(::FeaturedLaunchViewModel)
    viewModelOf(::LaunchCarouselViewModel)
    viewModelOf(::FeedViewModel)
    viewModelOf(::EventsViewModel)
    viewModelOf(::NewsEventsViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::StatsViewModel)
    viewModelOf(::LaunchStatsViewModel)
    viewModelOf(::LaunchStatsYearViewModel)
    viewModelOf(::StarshipViewModel)

    viewModelOf(::ScheduleViewModel)
    viewModelOf(::UpdatesViewModel)
    viewModelOf(::EventViewModel)
    viewModelOf(::AgencyViewModel)
    viewModelOf(::AgencyListViewModel)
    viewModelOf(::AstronautListViewModel)
    viewModel { (astronautId: Int) -> AstronautDetailViewModel(get(), get(), astronautId) }

    // Space Station tracking
    singleOf(::IssTrackingRepositoryImpl) {
        bind<IssTrackingRepository>()
    }
    viewModelOf(::SpaceStationViewModel)
    viewModelOf(::RocketViewModel)
    viewModel { (rocketId: Int) -> RocketDetailViewModel(get(), get(), rocketId) }
    singleOf(::LaunchCache)

    // Launch weather (Tasks#1691): the public Terminus weather route, whichever backend serves the launch.
    single<LaunchWeatherRepository> {
        TerminusLaunchWeatherRepositoryImpl(launchesApi = get<me.calebjones.spacelaunchnow.api.terminus.apis.LaunchesApi>())
    }

    // Launch simulation flight path (Tasks#2300): only Terminus computes one; Launch Library has none.
    single<SimPathRepository> {
        when (get<DataBackend>()) {
            DataBackend.LL -> NoSimulationSimPathRepository()
            DataBackend.TERMINUS -> TerminusSimPathRepositoryImpl(viewingApi = get())
        }
    }

    // Data source switch (LL or Terminus): resolved once per Koin graph (app-restart
    // granularity, no hot swap). The DebugPreferences override wins when set (debug builds
    // only); otherwise Remote Config's `use_legacy_backend` key, which falls back to Terminus on
    // any failure. Release users therefore read Terminus unless the emergency switch is `true`.
    // The launch, events, updates, filter, vehicle and space repositories branch on this value.
    single<DataBackend> {
        val remote = try {
            runBlocking { get<RemoteConfigRepository>().getDataBackend() }
        } catch (e: Exception) {
            DataBackend.DEFAULT
        }
        val override = if (BuildConfig.IS_DEBUG) {
            try {
                getOrNull<DebugPreferences>()?.let { prefs ->
                    runBlocking { prefs.getDebugSettings().dataBackendOverride }
                }
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
        resolveDataBackend(override, remote)
    }

    single<CacheWiper> { LocalCacheWiper(database = get(), launchCache = get()) }

    // Background cleanup task for expired cache entries
    single {
        CacheCleanupService(
            launchDataSource = get(),
            eventDataSource = get(),
            articleDataSource = get(),
            updateDataSource = get(),
            programDataSource = get(),
            spacecraftDataSource = get(),
            spaceStationDataSource = get(),
            statsDataSource = get()
        )
    }

    // Review prompt after opening a launch from a notification
    single {
        val prefs = get<AppPreferences>()
        val remoteConfig = get<RemoteConfigRepository>()
        NotificationRatingPrompter(
            launchCount = { prefs.getAppLaunchCount() },
            lastPromptAtMs = { prefs.getLastRatingPromptDate() },
            hasRated = { prefs.hasUserRated() },
            saveLastPromptAtMs = { prefs.updateLastRatingPromptDate(it) },
            flagEnabled = { remoteConfig.getNotificationRatingPromptEnabled() },
            nowMs = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
            analytics = get(),
        )
    }
    single<NotificationRatingTrigger> { get<NotificationRatingPrompter>() }

    // Day-7 win-back sheet after a dismissed onboarding paywall (Tasks#1175)
    single {
        val prefs = get<AppPreferences>()
        val remoteConfig = get<RemoteConfigRepository>()
        WinbackSheetController(
            flagEnabled = { remoteConfig.getWinbackSheetEnabled() },
            onboardingDismissedAtMs = { prefs.getOnboardingPaywallDismissedAtMs() },
            alreadyShown = { prefs.isWinbackSheetShown() },
            saveShown = { prefs.markWinbackSheetShown() },
            nowMs = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
        )
    }

    // Holiday offer sheet - Remote Config campaign window, shown once per campaign id
    single {
        val prefs = get<AppPreferences>()
        val remoteConfig = get<RemoteConfigRepository>()
        HolidayOfferController(
            readConfig = { remoteConfig.getHolidayOfferConfig() },
            shownCampaignId = { prefs.getHolidayOfferShownCampaignId() },
            saveShown = { campaignId -> prefs.markHolidayOfferShown(campaignId) },
            nowMs = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
        )
    }

    // Interstitial pacing gate - persisted counters, Remote Config thresholds
    single { createInterstitialGate(get<AppPreferences>(), get<RemoteConfigRepository>()) }

    // Keeps the interstitial off screens in use: shows only after the last detail screen closes
    single { InterstitialBreakController() }

    // Global Ad Manager - Singleton managed by Koin
    single {
        GlobalAdManager(
            contextFactory = getOrNull<ContextFactory>(),
            interstitialGate = get<InterstitialGate>(),
        ).also {
            it.initializeAndPreload()
        }
    }

    // Notification dependencies
    singleOf(::PushMessaging)

    // Launch filter service - converts filter settings to API parameters
    singleOf(::LaunchFilterService)

    // Notification state storage
    single {
        val dataStore = get<DataStore<Preferences>>()
        NotificationStateStorage(dataStore)
    }

    // App settings dependencies
    single {
        val appDataStore = get<DataStore<Preferences>>(named("AppSettingsDataStore"))
        AppPreferences(appDataStore)
    }

    // Weather line of the pre-launch notifications (Tasks#1811)
    single {
        NotificationWeatherLineProvider.create(get(), get(), get())
    }
    single {
        NotificationWeatherNseSync(get(), get(), get(), get())
    }

    // Premium theme customization preferences
    single {
        val appDataStore = get<DataStore<Preferences>>(named("AppSettingsDataStore"))
        ThemePreferences(appDataStore)
    }

    // Widget appearance preferences
    single {
        val appDataStore = get<DataStore<Preferences>>(named("AppSettingsDataStore"))
        WidgetPreferences(appDataStore)
    }

    // Logging preferences for user-controlled diagnostic logging
    single {
        val appDataStore = get<DataStore<Preferences>>(named("AppSettingsDataStore"))
        LoggingPreferences(appDataStore)
    }

    // Pinned content preferences for storing dismissed pinned content IDs
    single {
        val appDataStore = get<DataStore<Preferences>>(named("AppSettingsDataStore"))
        PinnedContentPreferences(appDataStore)
    }

    // Persisted close of the Home upgrade row
    single {
        val appDataStore = get<DataStore<Preferences>>(named("AppSettingsDataStore"))
        HomeUpgradeRowPreferences(appDataStore)
    }

    // NotificationRepository - new clean architecture
    single<NotificationRepository> {
        NotificationRepositoryImpl(
            pushMessaging = get(),
            storage = get<NotificationStateStorage>(),
            topicSubscriptionStore = get(),
            debugPreferences = getOrNull<DebugPreferences>(),
            analyticsManager = getOrNull()
        )
    }


    // Temporary premium access for rewarded ads
    single {
        val appDataStore = get<DataStore<Preferences>>(named("AppSettingsDataStore"))
        TemporaryPremiumAccess(
            dataStore = appDataStore,
            themePreferences = get<ThemePreferences>(),
            widgetPreferences = get<WidgetPreferences>()
        )
    }

    // RevenueCat subscriber-attribute plumbing
    single<RevenueCatAttributes> { DefaultRevenueCatAttributes() }

    single { AppEnvironmentInfo() }

    // Mirrors conversion-funnel dimensions to Firebase user properties
    // (spec 014 FR-4). Started at platform startup next to the RC syncer.
    single {
        me.calebjones.spacelaunchnow.analytics.FunnelUserPropertySyncer(
            analyticsManager = get(),
            billingManager = get()
        )
    }

    single {
        val tempAccess = get<TemporaryPremiumAccess>()
        val themePrefs = get<ThemePreferences>()
        val appPrefs = get<AppPreferences>()
        val subscriptionRepo =
            get<me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository>()
        RevenueCatAttributesSyncer(
            attributes = get(),
            envInfo = get(),
            subscriptionStateProvider = {
                subscriptionRepo.state.value.subscriptionType.name.lowercase()
            },
            themeModeProvider = {
                runBlocking { appPrefs.themeFlow.first().name.lowercase() }
            },
            hasCustomThemeProvider = {
                runBlocking { themePrefs.customPrimaryColorFlow.first() != null }
            },
            grantsTotalProvider = {
                runBlocking { tempAccess.grantsTotalFlow.first() }
            },
            adsShownTotalProvider = {
                runBlocking { tempAccess.adsShownTotalFlow.first() }
            },
            tempAccessActiveProvider = {
                runBlocking {
                    tempAccess.hasTemporaryAccess(
                        me.calebjones.spacelaunchnow.data.model.PremiumFeature.CUSTOM_THEMES
                    ) || tempAccess.hasTemporaryAccess(
                        me.calebjones.spacelaunchnow.data.model.PremiumFeature.ADVANCED_WIDGETS
                    ) || tempAccess.hasTemporaryAccess(
                        me.calebjones.spacelaunchnow.data.model.PremiumFeature.WIDGETS_CUSTOMIZATION
                    )
                }
            },
        )
    }

    // Billing dependencies - platform-specific BillingManager is provided by platform modules
    // BillingClient wrapper for backward compatibility
    single<BillingClient> {
        BillingClient(billingManager = get())
    }

    // Local subscription storage (KStore)
    single { LocalSubscriptionStorage() }

    // Subscription syncer (uses BillingManager)
    single {
        SubscriptionSyncer(
            localStorage = get(),
            billingManager = get()
        )
    }

    // Simple subscription repository
    single<SubscriptionRepository> {
        SimpleSubscriptionRepository(
            localStorage = get(),
            syncer = get(),
            billingClient = get(),
            widgetPreferences = get(),
            platformWidgetUpdater = getOrNull(),
            temporaryPremiumAccess = get()
        )
    }

    // SubscriptionViewModel - now uses BillingManager (Phase 7 complete!)
    viewModelOf(::SubscriptionViewModel)

    // Lookups moved out of reusable UI (Tasks#2225)
    viewModelOf(::HomeUpgradeRowViewModel)
    viewModel { (launchId: String) -> LaunchWeatherViewModel(launchId, get(), get(), get(), get()) }

    single { AppSettingsViewModel(appPreferences = get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ThemeCustomizationViewModel)

    // Remote Config Repository for Firebase Remote Config
    single<RemoteConfigRepository> { RemoteConfigRepositoryImpl() }

    // Remote diagnostics control (fetch → resolve → apply); started at platform init
    single {
        me.calebjones.spacelaunchnow.util.logging.RemoteDiagnosticsController(
            remoteConfigRepository = get(),
            loggingPreferences = get(),
            debugPreferences = getOrNull(),
        )
    }

    viewModelOf(::RoadmapViewModel)
}

// Debug-only module - dependencies are always provided but only used when BuildConfig.isDebug is true
val debugModule = module {
    single {
        // Use a separate qualifier for debug DataStore
        val debugDataStore = get<DataStore<Preferences>>(named("DebugDataStore"))
        DebugPreferences(debugDataStore)
    }

    // Notification history storage for debugging
    single {
        val historyDataStore = get<DataStore<Preferences>>(named("NotificationHistoryDataStore"))
        NotificationHistoryStorage(historyDataStore)
    }

    // DebugSettingsViewModel - now uses BillingManager (Phase 7 complete!)
    viewModel {
        DebugSettingsViewModel(
            debugPreferences = getOrNull(),
            billingManager = getOrNull(),
            launchRepository = getOrNull(),
            notificationRepository = getOrNull(),
            pushMessaging = getOrNull(),
            notificationHistoryStorage = get(),  // NOT optional - we need this!
            cacheWiper = getOrNull(),
            activeDataBackend = getOrNull(),
            activeTerminusBaseUrl = getOrNull(named("TerminusBaseUrl"))
        )
    }
}