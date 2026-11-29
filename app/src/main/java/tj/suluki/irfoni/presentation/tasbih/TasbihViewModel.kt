package tj.suluki.irfoni.presentation.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.AppSettings
import tj.suluki.irfoni.domain.model.AutoSpeed
import tj.suluki.irfoni.domain.model.Latifa
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.LessonState
import tj.suluki.irfoni.domain.model.Rank
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.model.TariqaProgress

sealed interface TasbihEvent {
    data class StrikeEvent(val id: Long, val toLatifa: Latifa?) : TasbihEvent
    data class Completed(val lesson: Lesson, val next: Lesson?, val newRank: Rank?) : TasbihEvent
}

data class TasbihUiState(
    val tariqa: Tariqa = Tariqa.NAQSHBANDI,
    val lessonNumber: Int = 0,
    val lessonState: LessonState? = null,
    val progress: TariqaProgress? = null,
    val count: Int = 0,
    val session: Int = 0,
    val mode: TasbihMode = TasbihMode.STRIKE,
    val auto: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val today: Int = 0,
) {
    /** Lataif that are "lit" on the map: reached through the lessons of the active path. */
    val litLataif: Set<Latifa>
        get() {
            val p = progress ?: return emptySet()
            val reached = p.states.filter { it.unlocked }.mapNotNull { it.lesson.latifa }.toMutableSet()
            if (p.tariqa == Tariqa.NAQSHBANDI) {
                // Lessons 3..9 are the seven lataif in book order.
                val order = listOf(Latifa.QALB, Latifa.RUH, Latifa.SIRR, Latifa.KHAFI, Latifa.AKHFO, Latifa.NAFS, Latifa.QOLAB)
                order.forEachIndexed { i, l -> if (p.states.getOrNull(i + 2)?.unlocked == true) reached.add(l) }
            } else {
                val n = (p.fraction * 7f).toInt().coerceIn(1, 7)
                Latifa.entries.take(n).forEach { reached.add(it) }
            }
            return reached
        }
}

private data class LocalState(val mode: TasbihMode, val session: Int, val localCount: Int, val auto: Boolean)

class TasbihViewModel(
    private val c: AppContainer,
    initTariqa: Tariqa?,
    initLesson: Int,
    initMode: Int,
) : ViewModel() {

    private val selection = MutableStateFlow(
        if (initTariqa != null && initLesson > 0) initTariqa to initLesson else null
    )
    private val mode = MutableStateFlow(TasbihMode.entries.getOrElse(initMode) { TasbihMode.STRIKE })
    private val session = MutableStateFlow(0)
    private val localCount = MutableStateFlow(-1)
    private val auto = MutableStateFlow(false)
    private val _events = MutableSharedFlow<TasbihEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<TasbihEvent> = _events.asSharedFlow()

    private var autoJob: Job? = null
    private var strikeCounter = 0L

    init {
        if (selection.value == null) {
            viewModelScope.launch {
                val t = c.settingsRepository.settings.first().activeTariqa
                val p = c.observeProgress(t).first()
                selection.value = t to (p.current?.lesson?.number ?: 1)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val progress = selection.filterNotNull().map { it.first }.distinctUntilChanged()
        .flatMapLatest { c.observeProgress(it) }

    private val local = combine(mode, session, localCount, auto) { m, s, l, a -> LocalState(m, s, l, a) }

    val state: StateFlow<TasbihUiState> = combine(
        selection.filterNotNull(),
        progress,
        local,
        c.settings,
        c.progressRepository.observeTodayZikr(),
    ) { sel, p, loc, settings, today ->
        val ls = if (p.tariqa == sel.first) p.states.firstOrNull { it.lesson.number == sel.second } else null
        val count = if (loc.localCount >= 0) loc.localCount else ls?.count ?: 0
        TasbihUiState(sel.first, sel.second, ls, p, count, loc.session, loc.mode, loc.auto, settings, today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasbihUiState())

    fun tap(fromAuto: Boolean = false) {
        val s = state.value
        val ls = s.lessonState ?: return
        if (!ls.unlocked) return
        val base = if (localCount.value >= 0) localCount.value else ls.count
        localCount.value = base + 1
        session.value = session.value + 1

        val toLatifa = if (s.mode == TasbihMode.STRIKE) null else (ls.lesson.latifa ?: Latifa.QALB)
        strikeCounter += 1
        _events.tryEmit(TasbihEvent.StrikeEvent(strikeCounter, toLatifa))
        c.feedback.tick(soft = fromAuto)

        val tariqa = s.tariqa
        val number = s.lessonNumber
        val sessionNow = session.value
        viewModelScope.launch {
            val r = c.recordZikr(tariqa, number, 1)
            if (sessionNow == 100) c.wirdRepository.markDone("w_lesson")
            if (r.justCompleted) {
                c.feedback.complete()
                c.wirdRepository.markDone("w_lesson")
                stopAuto()
                _events.emit(
                    TasbihEvent.Completed(ls.lesson, r.nextLesson, if (r.rankAfter != r.rankBefore) r.rankAfter else null)
                )
            }
        }
    }

    fun undo() {
        val s = state.value
        val ls = s.lessonState ?: return
        val base = if (localCount.value >= 0) localCount.value else ls.count
        if (base <= 0) return
        localCount.value = base - 1
        session.value = (session.value - 1).coerceAtLeast(0)
        val tariqa = s.tariqa
        val number = s.lessonNumber
        viewModelScope.launch { c.recordZikr(tariqa, number, -1) }
    }

    fun resetSession() {
        session.value = 0
    }

    fun setMode(m: TasbihMode) {
        mode.value = m
        if (m != TasbihMode.MURAQABA) stopAuto()
    }

    fun selectLesson(number: Int) {
        val t = selection.value?.first ?: return
        stopAuto()
        localCount.value = -1
        session.value = 0
        selection.value = t to number
    }

    fun selectTariqa(t: Tariqa) {
        stopAuto()
        viewModelScope.launch {
            val p = c.observeProgress(t).first()
            localCount.value = -1
            session.value = 0
            selection.value = t to (p.current?.lesson?.number ?: 1)
            c.settingsRepository.setActiveTariqa(t)
        }
    }

    fun toggleAuto() {
        if (autoJob?.isActive == true) {
            stopAuto()
            return
        }
        auto.value = true
        autoJob = viewModelScope.launch {
            while (isActive) {
                delay(c.settings.value.autoSpeed.intervalMs)
                tap(fromAuto = true)
            }
        }
    }

    fun setSpeed(speed: AutoSpeed) {
        viewModelScope.launch { c.settingsRepository.setAutoSpeed(speed) }
    }

    private fun stopAuto() {
        autoJob?.cancel()
        autoJob = null
        auto.value = false
    }
}
