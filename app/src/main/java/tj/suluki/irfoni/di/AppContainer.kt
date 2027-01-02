package tj.suluki.irfoni.di

import tj.suluki.irfoni.data.extra.ExtraStore
import tj.suluki.irfoni.data.extra.FavoritesRepository
import tj.suluki.irfoni.data.quran.QuranRepository
import tj.suluki.irfoni.util.AmbientSound
import tj.suluki.irfoni.util.BackupManager
import tj.suluki.irfoni.util.CalmMusic
import tj.suluki.irfoni.util.MySounds
import tj.suluki.irfoni.util.QuranAudio
import tj.suluki.irfoni.util.Speaker

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import tj.suluki.irfoni.data.local.db.AppDatabase
import tj.suluki.irfoni.data.local.prefs.SettingsDataStore
import tj.suluki.irfoni.data.repository.ContentRepositoryImpl
import tj.suluki.irfoni.data.repository.JournalRepositoryImpl
import tj.suluki.irfoni.data.repository.KhatmRepositoryImpl
import tj.suluki.irfoni.data.repository.ProgressRepositoryImpl
import tj.suluki.irfoni.data.repository.WirdRepositoryImpl
import tj.suluki.irfoni.domain.model.AppSettings
import tj.suluki.irfoni.domain.repository.ContentRepository
import tj.suluki.irfoni.domain.repository.JournalRepository
import tj.suluki.irfoni.domain.repository.KhatmRepository
import tj.suluki.irfoni.domain.repository.ProgressRepository
import tj.suluki.irfoni.domain.repository.SettingsRepository
import tj.suluki.irfoni.domain.repository.WirdRepository
import tj.suluki.irfoni.domain.usecase.ObserveTariqaProgressUseCase
import tj.suluki.irfoni.domain.usecase.RecordZikrUseCase
import tj.suluki.irfoni.domain.usecase.SearchEncyclopediaUseCase
import tj.suluki.irfoni.util.FeedbackManager

/** Manual dependency injection: one instance per process, created in [tj.suluki.irfoni.SulukApp]. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = AppDatabase.build(context)

    val settingsRepository: SettingsRepository = SettingsDataStore(context.applicationContext)
    val settings: StateFlow<AppSettings> =
        settingsRepository.settings.stateIn(appScope, SharingStarted.Eagerly, AppSettings())

    val contentRepository: ContentRepository = ContentRepositoryImpl()
    val progressRepository: ProgressRepository = ProgressRepositoryImpl(database)
    val wirdRepository: WirdRepository = WirdRepositoryImpl(database)
    val journalRepository: JournalRepository = JournalRepositoryImpl(database)
    val khatmRepository: KhatmRepository = KhatmRepositoryImpl(database)

    val feedback = FeedbackManager(context.applicationContext, settings, appScope)

    val recordZikr = RecordZikrUseCase(progressRepository)
    val observeProgress = ObserveTariqaProgressUseCase(progressRepository)
    val searchEncyclopedia = SearchEncyclopediaUseCase(contentRepository)

    // v2
    val extra = ExtraStore(context.applicationContext)
    val favorites = FavoritesRepository(database)
    val quran = QuranRepository(context.applicationContext)
    val quranAudio = QuranAudio(context.applicationContext, appScope)
    val ambient = AmbientSound()
    val backup = BackupManager(context.applicationContext, database)
    val recentStats = database.statsDao().observeRecent(14)

    // v3: Arabic pronunciation (phone TTS + Quran word audio)
    val speaker = Speaker(context.applicationContext).also { it.preferredVoice = extra.state.value.ttsVoice }

    // v4: Quran vocabulary course
    val vocabData = tj.suluki.irfoni.data.vocab.VocabData(context.applicationContext)
    val vocab = tj.suluki.irfoni.data.vocab.VocabStore(context.applicationContext)
    val hadith = tj.suluki.irfoni.data.hadith.HadithRepository(context.applicationContext)
    val stories = tj.suluki.irfoni.data.stories.StoryRepository(context.applicationContext)
    val storyPlayer = tj.suluki.irfoni.util.StoryPlayer(context.applicationContext, appScope)

    // lessons are given by the murshid: dates, questions
    val murshid = tj.suluki.irfoni.data.extra.MurshidStore(context.applicationContext)

    // until the phone is registered only the living tasbih is shown
    val gate = tj.suluki.irfoni.data.extra.GateStore(context.applicationContext)

    // calm music, and the sounds that the user has added himself
    val music = CalmMusic(context.applicationContext, appScope)
    val mySounds = MySounds(context.applicationContext, appScope) { ticks ->
        ticks["shab"]?.let { feedback.useRecorded(tj.suluki.irfoni.util.BeadSound.GLOW, it) }
        ticks["kahrabo"]?.let { feedback.useRecorded(tj.suluki.irfoni.util.BeadSound.AMBER, it) }
    }

    init {
        // older versions opened the next lesson by themselves; such a lesson is closed again, once
        appScope.launch {
            if (murshid.oldRule) runCatching { progressRepository.closeOpenedByItself() }.onSuccess { closed ->
                murshid.oldRule = false
                if (closed.isNotEmpty()) {
                    val list = closed.entries.joinToString(", ") { (t, n) -> "$n (${t.title})" }
                    murshid.update { it.copy(notice = "Сабақи $list худаш кушода шуда буд, ҳоло боз баста аст. Сабақи нав танҳо он вақт кушода мешавад, ки шумо «Аз муршид гирифтам»-ро пахш кунед.") }
                }
            }
        }
        // no music under the recitation of the Quran
        appScope.launch {
            kotlinx.coroutines.flow.combine(quranAudio.state, speaker.speaking) { q, w -> q.isPlaying || w != null }.collect {
                music.quiet = it
                ambient.quiet = it
            }
        }
        // the look is set before the first frame; look and bead sound then follow the settings
        tj.suluki.irfoni.presentation.theme.SulukColors.palette = tj.suluki.irfoni.presentation.theme.SulukPalette.from(extra.state.value.palette)
        appScope.launch {
            extra.state.collect {
                feedback.bead = tj.suluki.irfoni.util.BeadSound.from(it.beadSound)
                feedback.volume = it.beadVolume
                tj.suluki.irfoni.presentation.theme.SulukColors.palette = tj.suluki.irfoni.presentation.theme.SulukPalette.from(it.palette)
            }
        }
    }
}
