package tj.suluki.irfoni.presentation.navigation

import androidx.compose.runtime.LaunchedEffect
import tj.suluki.irfoni.presentation.course.CourseQuizScreen
import tj.suluki.irfoni.presentation.course.CourseLessonScreen
import tj.suluki.irfoni.presentation.course.CourseScreen
import tj.suluki.irfoni.presentation.vocab.VocabHomeScreen
import tj.suluki.irfoni.presentation.vocab.VocabListScreen
import tj.suluki.irfoni.presentation.vocab.VocabPiecesScreen
import tj.suluki.irfoni.presentation.vocab.VocabSessionScreen
import tj.suluki.irfoni.presentation.vocab.VocabWordScreen
import tj.suluki.irfoni.presentation.rites.ZakatScreen
import tj.suluki.irfoni.presentation.rites.RiteScreen
import tj.suluki.irfoni.presentation.rites.RitesScreen
import tj.suluki.irfoni.presentation.extra.PersonScreen
import tj.suluki.irfoni.presentation.extra.CalendarScreen
import tj.suluki.irfoni.presentation.extra.FavoritesScreen
import tj.suluki.irfoni.presentation.extra.GlobalSearchScreen
import tj.suluki.irfoni.presentation.extra.SheikhsScreen
import tj.suluki.irfoni.presentation.namaz.NamazDetailScreen
import tj.suluki.irfoni.presentation.namaz.NamazScreen
import tj.suluki.irfoni.presentation.namaz.PrayerTimesScreen
import tj.suluki.irfoni.presentation.quran.QuranIndexScreen
import tj.suluki.irfoni.presentation.quran.SurahScreen
import tj.suluki.irfoni.presentation.quran.TajwidScreen
import tj.suluki.irfoni.presentation.zikr.DuasScreen
import tj.suluki.irfoni.presentation.zikr.ZikrHubScreen
import tj.suluki.irfoni.presentation.zikr.ZikrTableScreen
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.SulukBackground
import tj.suluki.irfoni.presentation.encyclopedia.ArticleScreen
import tj.suluki.irfoni.presentation.encyclopedia.EncyclopediaScreen
import tj.suluki.irfoni.presentation.home.HomeScreen
import tj.suluki.irfoni.presentation.home.MoreScreen
import tj.suluki.irfoni.presentation.library.IrfaniLibraryScreen
import tj.suluki.irfoni.presentation.journal.JournalEditScreen
import tj.suluki.irfoni.presentation.journal.JournalScreen
import tj.suluki.irfoni.presentation.lessons.LessonDetailScreen
import tj.suluki.irfoni.presentation.lessons.LessonsScreen
import tj.suluki.irfoni.presentation.prayers.KhatmScreen
import tj.suluki.irfoni.presentation.prayers.PrayerCounterScreen
import tj.suluki.irfoni.presentation.prayers.PrayersScreen
import tj.suluki.irfoni.presentation.settings.SettingsScreen
import tj.suluki.irfoni.presentation.tasbih.TasbihScreen
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.wird.WirdScreen

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

object Routes {
    const val HOME = "home"
    const val LESSONS = "lessons"
    const val TASBIH = "tasbih"
    const val ENCYCLOPEDIA = "encyclopedia"
    const val MORE = "more"
    const val PRAYERS = "prayers"
    const val WIRD = "wird"
    const val JOURNAL = "journal"
    const val SETTINGS = "settings"
    const val QURAN = "quran"
    const val TAJWID = "tajwid"
    const val NAMAZ = "namaz"
    const val PRAYER_TIMES = "prayer_times"
    const val DUAS = "duas"
    const val ZIKR = "zikr"
    const val SHEIKHS = "sheikhs"
    const val CALENDAR = "calendar"
    const val FAVORITES = "favorites"
    const val SEARCH = "search"
    const val ZIKR_TABLE = "zikr_table"
    const val IRFANI_LIBRARY = "irfani_library"

    fun surah(n: Int, ayah: Int = 1) = "surah/$n?a=$ayah"
    fun namaz(id: String) = "namaz/$id"
    fun person(t: Tariqa, i: Int) = "person/${t.name}/$i"
    fun rite(id: String) = "rite/$id"
    fun courseLesson(id: String) = "course/$id"
    const val RITES = "rites"
    const val ZAKAT = "zakat"
    const val COURSE = "course"
    const val COURSE_QUIZ = "course_quiz"
    const val VOCAB = "vocab"
    const val ZIKR_FLOWS = "zikr_flows"
    const val HADITH = "hadith"
    fun hadithList(col: String) = "hadith_list/$col"
    fun hadith(col: String, n: Int) = "hadith_item/$col/$n"
    fun hadithBooks(col: String) = "hadith_books/$col"
    fun hadithChapter(col: String, book: Int) = "hadith_chapter/$col/$book"
    fun articles(cat: String) = "articles/$cat"
    const val KHATM_QURAN = "khatm_quran"
    fun zikrFlow(id: String) = "zikr_flow/$id"
    const val STORIES = "stories"
    fun storyList(col: String) = "story_list/$col"
    fun story(id: String, auto: Boolean = false) = "story/$id?auto=${if (auto) 1 else 0}"
    const val VOCAB_PIECES = "vocab_pieces"
    fun vocabSession(mode: Int) = "vocab_session/$mode"
    fun vocabList(unit: Int) = "vocab_list/$unit"
    fun vocabWord(id: Int) = "vocab_word/$id"

    fun lesson(t: Tariqa, n: Int) = "lesson/${t.name}/$n"
    fun tasbih(t: Tariqa, n: Int, mode: Int = 0) = "tasbih?t=${t.name}&n=$n&m=$mode"
    fun article(id: String) = "article/$id"
    fun prayer(id: String) = "prayer/$id"
    fun khatm(id: String) = "khatm/$id"
    fun journalEdit(id: Long) = "journal_edit/$id"
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val Tabs = listOf(
    TabItem(Routes.HOME, "Асосӣ", Icons.Filled.Home),
    TabItem(Routes.LESSONS, "Сабақҳо", Icons.Filled.AutoStories),
    TabItem(Routes.ZIKR, "Зикр", Icons.Filled.SelfImprovement),
    TabItem(Routes.QURAN, "Қуръон", Icons.AutoMirrored.Filled.MenuBook),
    TabItem(Routes.MORE, "Дигар", Icons.Filled.Menu),
)

fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun SulukNavHost() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME
    val tabRoute = currentRoute.substringBefore("?")
    val showBottom = Tabs.any { it.route == tabRoute }
    val container = LocalAppContainer.current
    // Pronunciation audio belongs to the screen that started it: stop it when the screen changes.
    LaunchedEffect(backStack?.id) {
        container.speaker.stop()
        container.reader.stop()
        if (container.speaker.quranOwner.value != null) {
            container.quranAudio.stop()
            container.speaker.quranOwner.value = null
        }
    }

    SulukBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottom) {
                    NavigationBar(containerColor = SulukColors.EmeraldNight.copy(alpha = 0.96f)) {
                        Tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = tabRoute == tab.route,
                                onClick = { nav.navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SulukColors.EmeraldNight,
                                    selectedTextColor = SulukColors.GoldLight,
                                    indicatorColor = SulukColors.Gold,
                                    unselectedIconColor = SulukColors.Muted,
                                    unselectedTextColor = SulukColors.Muted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .padding(padding)
                    .then(if (showBottom) Modifier else Modifier.navigationBarsPadding()),
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() },
            ) {
                composable(Routes.HOME) { HomeScreen(nav) }
                composable(Routes.LESSONS) { LessonsScreen(nav) }
                composable(
                    "lesson/{t}/{n}",
                    arguments = listOf(
                        navArgument("t") { type = NavType.StringType },
                        navArgument("n") { type = NavType.IntType },
                    ),
                ) { entry ->
                    val t = Tariqa.fromName(entry.arguments?.getString("t"))
                    val n = entry.arguments?.getInt("n") ?: 1
                    LessonDetailScreen(nav, t, n)
                }
                composable(
                    "tasbih?t={t}&n={n}&m={m}",
                    arguments = listOf(
                        navArgument("t") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("n") { type = NavType.IntType; defaultValue = -1 },
                        navArgument("m") { type = NavType.IntType; defaultValue = 0 },
                    ),
                ) { entry ->
                    val tName = entry.arguments?.getString("t")
                    val n = entry.arguments?.getInt("n") ?: -1
                    val m = entry.arguments?.getInt("m") ?: 0
                    TasbihScreen(nav, tName?.let { Tariqa.fromName(it) }, n, m)
                }
                composable(Routes.ENCYCLOPEDIA) { EncyclopediaScreen(nav) }
                composable(Routes.IRFANI_LIBRARY) { IrfaniLibraryScreen(nav) }
                composable("article/{id}") { entry ->
                    ArticleScreen(nav, entry.arguments?.getString("id") ?: "")
                }
                composable(Routes.MORE) { MoreScreen(nav) }
                composable(Routes.PRAYERS) { PrayersScreen(nav) }
                composable("prayer/{id}") { entry ->
                    PrayerCounterScreen(nav, entry.arguments?.getString("id") ?: "")
                }
                composable("khatm/{id}") { entry ->
                    KhatmScreen(nav, entry.arguments?.getString("id") ?: "")
                }
                composable(Routes.WIRD) { WirdScreen(nav) }
                composable(Routes.JOURNAL) { JournalScreen(nav) }
                composable(
                    "journal_edit/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    JournalEditScreen(nav, entry.arguments?.getLong("id") ?: 0L)
                }
                composable(Routes.SETTINGS) { SettingsScreen(nav) }
                composable(Routes.QURAN) { QuranIndexScreen(nav) }
                composable(
                    "surah/{n}?a={a}",
                    arguments = listOf(
                        navArgument("n") { type = NavType.IntType },
                        navArgument("a") { type = NavType.IntType; defaultValue = 1 },
                    ),
                ) { entry ->
                    SurahScreen(nav, entry.arguments?.getInt("n") ?: 1, entry.arguments?.getInt("a") ?: 1)
                }
                composable(Routes.TAJWID) { TajwidScreen(nav) }
                composable(Routes.NAMAZ) { NamazScreen(nav) }
                composable("namaz/{id}") { entry -> NamazDetailScreen(nav, entry.arguments?.getString("id") ?: "") }
                composable(Routes.PRAYER_TIMES) { PrayerTimesScreen(nav) }
                composable(Routes.DUAS) { DuasScreen(nav) }
                composable(Routes.ZIKR) { ZikrHubScreen(nav) }
                composable(Routes.ZIKR_TABLE) { ZikrTableScreen(nav) }
                composable(Routes.SHEIKHS) { SheikhsScreen(nav) }
                composable(
                    "person/{t}/{i}",
                    arguments = listOf(
                        navArgument("t") { type = NavType.StringType },
                        navArgument("i") { type = NavType.IntType },
                    ),
                ) { entry ->
                    PersonScreen(nav, Tariqa.fromName(entry.arguments?.getString("t")), entry.arguments?.getInt("i") ?: 0)
                }
                composable(Routes.RITES) { RitesScreen(nav) }
                composable("rite/{id}") { entry -> RiteScreen(nav, entry.arguments?.getString("id") ?: "") }
                composable(Routes.ZAKAT) { ZakatScreen(nav) }
                composable(Routes.COURSE) { CourseScreen(nav) }
                composable("course/{id}") { entry -> CourseLessonScreen(nav, entry.arguments?.getString("id") ?: "") }
                composable(Routes.COURSE_QUIZ) { CourseQuizScreen(nav) }
                composable(Routes.VOCAB) { VocabHomeScreen(nav) }
                composable(Routes.HADITH) { tj.suluki.irfoni.presentation.hadith.HadithHomeScreen(nav) }
                composable("hadith_list/{c}") { e -> tj.suluki.irfoni.presentation.hadith.HadithListScreen(nav, e.arguments?.getString("c") ?: "nawawi") }
                composable("hadith_item/{c}/{n}", arguments = listOf(navArgument("c") { type = NavType.StringType }, navArgument("n") { type = NavType.IntType })) { e ->
                    tj.suluki.irfoni.presentation.hadith.HadithDetailScreen(nav, e.arguments?.getString("c") ?: "nawawi", e.arguments?.getInt("n") ?: 1)
                }
                composable("hadith_books/{c}") { e -> tj.suluki.irfoni.presentation.hadith.HadithBooksScreen(nav, e.arguments?.getString("c") ?: "bukhari") }
                composable("hadith_chapter/{c}/{b}", arguments = listOf(navArgument("c") { type = NavType.StringType }, navArgument("b") { type = NavType.IntType })) { e ->
                    tj.suluki.irfoni.presentation.hadith.HadithChapterScreen(nav, e.arguments?.getString("c") ?: "bukhari", e.arguments?.getInt("b") ?: 1)
                }
                composable("articles/{cat}") { e -> tj.suluki.irfoni.presentation.encyclopedia.ArticleListScreen(nav, e.arguments?.getString("cat") ?: "FIQH") }
                composable(Routes.KHATM_QURAN) { tj.suluki.irfoni.presentation.quran.KhatmQuranScreen(nav) }
                composable(Routes.STORIES) { tj.suluki.irfoni.presentation.stories.StoriesHomeScreen(nav) }
                composable("story_list/{c}") { e -> tj.suluki.irfoni.presentation.stories.StoryListScreen(nav, e.arguments?.getString("c") ?: "sira") }
                composable(
                    "story/{id}?auto={auto}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.StringType },
                        navArgument("auto") { type = NavType.IntType; defaultValue = 0 },
                    ),
                ) { e ->
                    tj.suluki.irfoni.presentation.stories.StoryScreen(nav, e.arguments?.getString("id") ?: "", (e.arguments?.getInt("auto") ?: 0) == 1)
                }
                composable(Routes.ZIKR_FLOWS) { tj.suluki.irfoni.presentation.zikr.ZikrFlowsScreen(nav) }
                composable("zikr_flow/{id}") { entry -> tj.suluki.irfoni.presentation.zikr.ZikrFlowScreen(nav, entry.arguments?.getString("id") ?: "") }
                composable(Routes.VOCAB_PIECES) { VocabPiecesScreen(nav) }
                composable("vocab_session/{m}", arguments = listOf(navArgument("m") { type = NavType.IntType })) { entry ->
                    VocabSessionScreen(nav, entry.arguments?.getInt("m") ?: 0)
                }
                composable("vocab_list/{u}", arguments = listOf(navArgument("u") { type = NavType.IntType })) { entry ->
                    VocabListScreen(nav, entry.arguments?.getInt("u") ?: 0)
                }
                composable("vocab_word/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
                    VocabWordScreen(nav, entry.arguments?.getInt("id") ?: 1)
                }
                composable(Routes.CALENDAR) { CalendarScreen(nav) }
                composable(Routes.FAVORITES) { FavoritesScreen(nav) }
                composable(Routes.SEARCH) { GlobalSearchScreen(nav) }
            }
        }
    }
}
