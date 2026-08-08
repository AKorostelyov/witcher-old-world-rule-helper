package com.vedmak.companion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vedmak.companion.data.Content
import com.vedmak.companion.data.Search
import com.vedmak.companion.data.SearchResult
import com.vedmak.companion.data.Section
import com.vedmak.companion.ui.theme.VedmakTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VedmakTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNav()
                }
            }
        }
    }
}

/** Ширина, начиная с которой включается двухпанельный режим (планшет в альбомной ориентации). */
private const val TWO_PANE_MIN_WIDTH_DP = 840

@Composable
fun AppNav(vm: GameViewModel = viewModel()) {
    val nav = rememberNavController()
    val isWide = LocalConfiguration.current.screenWidthDp >= TWO_PANE_MIN_WIDTH_DP

    NavHost(navController = nav, startDestination = "players") {
        composable("players") {
            PlayerCountScreen(
                selected = vm.playerCount,
                onSelect = { count ->
                    vm.setPlayers(count)
                    nav.navigate("home") { popUpTo("players") { inclusive = false } }
                },
            )
        }
        composable("home") {
            if (isWide) {
                TwoPaneScreen(
                    vm = vm,
                    onChangePlayers = { nav.popBackStack("players", inclusive = false) },
                    onOpenSearch = { nav.navigate("search") },
                )
            } else {
                HomeScreen(
                    playerCount = vm.playerCount,
                    onOpenSection = { nav.navigate("section/${it.id}") },
                    onChangePlayers = { nav.popBackStack("players", inclusive = false) },
                    onOpenSearch = { nav.navigate("search") },
                )
            }
        }
        composable("search") {
            SearchScreen(
                playerCount = vm.playerCount,
                onBack = { nav.popBackStack() },
                onOpenResult = { sectionId, step -> nav.navigate("section/$sectionId?step=$step") },
            )
        }
        composable(
            route = "section/{id}?step={step}",
            arguments = listOf(navArgument("step") { type = NavType.IntType; defaultValue = 0 }),
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val initialStep = entry.arguments?.getInt("step") ?: 0
            val section = id?.let(Content::findSection)
            if (section == null) {
                nav.popBackStack()
            } else if (isWide) {
                // На широком экране отдельный маршрут раздела не нужен —
                // показываем двухпанельный экран с этим разделом.
                LaunchedEffect(section.id) {
                    vm.selectedSectionId = section.id
                }
                TwoPaneScreen(
                    vm = vm,
                    onChangePlayers = { nav.popBackStack("players", inclusive = false) },
                    onOpenSearch = { nav.navigate("search") },
                    initialSectionId = section.id,
                    initialStep = initialStep,
                )
            } else {
                WizardScreen(
                    section = section,
                    playerCount = vm.playerCount,
                    initialStep = initialStep,
                    onBackToHome = { nav.popBackStack("home", inclusive = false) },
                )
            }
        }
    }
}

// ───────────────────────── Экран выбора игроков ─────────────────────────

@Composable
fun PlayerCountScreen(selected: Int, onSelect: (Int) -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Ведьмак: Старый мир",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                "помощник ведущего партии",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(40.dp))
            Text(
                "Сколько ведьмаков выходит на Путь?",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (1..5).forEach { n ->
                    val label = "$n"
                    if (n == selected) {
                        Button(
                            onClick = { onSelect(n) },
                            modifier = Modifier.size(52.dp),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(label, style = MaterialTheme.typography.titleLarge)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { onSelect(n) },
                            modifier = Modifier.size(52.dp),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(label, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "Подсказки подстроятся под число игроков.\n" +
                    "1 — одиночная игра со своими правилами.\n" +
                    "Первая партия? Правила рекомендуют играть вдвоём или втроём.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ───────────────────────── Главный экран (телефон) ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    playerCount: Int,
    onOpenSection: (Section) -> Unit,
    onChangePlayers: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    Scaffold(
        topBar = { HomeTopBar(playerCount, onChangePlayers, onOpenSearch) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        SectionGrid(
            playerCount = playerCount,
            onOpenSection = onOpenSection,
            selectedId = null,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(playerCount: Int, onChangePlayers: () -> Unit, onOpenSearch: () -> Unit) {
    CenterAlignedTopAppBar(
        title = { Text(if (playerCount == 1) "Одиночная игра" else "Партия на $playerCount игроков") },
        actions = {
            IconButton(onClick = onOpenSearch) { Text("🔍", style = MaterialTheme.typography.titleLarge) }
            IconButton(onClick = onChangePlayers) { Text("⚙", style = MaterialTheme.typography.titleLarge) }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

/**
 * Сетка разделов: на телефоне — один столбец, на планшете колонок столько,
 * сколько помещается карточек шириной от 300 dp.
 */
@Composable
private fun SectionGrid(
    playerCount: Int,
    onOpenSection: (Section) -> Unit,
    selectedId: String?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Content.groups(playerCount).forEach { group ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    group.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
            }
            items(group.sections, key = { it.id }) { section ->
                val selected = section.id == selectedId
                Card(
                    onClick = { onOpenSection(section) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            section.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ───────────────────────── Двухпанельный экран (планшет) ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwoPaneScreen(
    vm: GameViewModel,
    onChangePlayers: () -> Unit,
    onOpenSearch: () -> Unit,
    initialSectionId: String? = null,
    initialStep: Int = 0,
) {
    val section = vm.selectedSectionId?.let(Content::findSection)
    Scaffold(
        topBar = { HomeTopBar(vm.playerCount, onChangePlayers, onOpenSearch) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Row(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SectionGrid(
                playerCount = vm.playerCount,
                onOpenSection = { vm.selectedSectionId = it.id },
                selectedId = section?.id,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxSize(),
            )
            VerticalDivider()
            Box(
                Modifier
                    .weight(0.58f)
                    .fillMaxSize(),
            ) {
                if (section == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Выберите раздел слева",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    WizardPane(
                        section = section,
                        playerCount = vm.playerCount,
                        showTitle = true,
                        initialStep = if (section.id == initialSectionId) initialStep else 0,
                        onFinished = { vm.selectedSectionId = null },
                    )
                }
            }
        }
    }
}

// ───────────────────────── Мастер шагов ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WizardScreen(
    section: Section,
    playerCount: Int,
    onBackToHome: () -> Unit,
    initialStep: Int = 0,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(section.title, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBackToHome) { Text("←", style = MaterialTheme.typography.headlineSmall) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.padding(padding)) {
            WizardPane(
                section = section,
                playerCount = playerCount,
                showTitle = false,
                initialStep = initialStep,
                onFinished = onBackToHome,
            )
        }
    }
}

/**
 * Содержимое мастера без Scaffold — используется и на отдельном экране (телефон),
 * и в правой панели планшетного режима. Контент ограничен по ширине для читаемости.
 */
@Composable
fun WizardPane(
    section: Section,
    playerCount: Int,
    showTitle: Boolean,
    onFinished: () -> Unit,
    initialStep: Int = 0,
) {
    val steps = section.buildSteps(playerCount)
    var index by rememberSaveable(section.id, initialStep) {
        mutableIntStateOf(initialStep.coerceIn(0, steps.lastIndex))
    }
    val step = steps[index.coerceIn(0, steps.lastIndex)]

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 700.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (showTitle) {
                Spacer(Modifier.height(12.dp))
                Text(
                    section.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "Шаг ${index + 1} из ${steps.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(step.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepBody(step.body)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Column(
            Modifier
                .widthIn(max = 700.dp)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            LinearProgressIndicator(
                progress = { (index + 1f) / steps.size },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { if (index > 0) index-- },
                    enabled = index > 0,
                    modifier = Modifier.weight(1f),
                ) { Text("Назад") }
                Button(
                    onClick = { if (index < steps.lastIndex) index++ else onFinished() },
                    modifier = Modifier.weight(1f),
                ) { Text(if (index < steps.lastIndex) "Далее" else "Готово") }
            }
        }
    }
}

// ───────────────────────── Поиск ─────────────────────────

/** Примеры запросов, показываются, пока строка поиска пустая. */
private fun searchSuggestions(playerCount: Int): List<String> = if (playerCount == 1) listOf(
    "битва с монстром",
    "одиночная игра",
    "подготовка к игре",
    "покер на костях",
    "результаты",
    "истощение",
    "как победить",
) else listOf(
    "битва с монстром",
    "битва с ведьмаком",
    "подготовка к игре",
    "покер на костях",
    "медитация",
    "истощение",
    "новый монстр",
    "как победить",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    playerCount: Int,
    onBack: () -> Unit,
    onOpenResult: (sectionId: String, stepIndex: Int) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, playerCount) {
        if (query.isBlank()) emptyList() else Search.search(query, playerCount)
    }
    val focusRequester = remember { FocusRequester() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Поиск по правилам", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Text("←", style = MaterialTheme.typography.headlineSmall) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    placeholder = { Text("Например: битва с монстром") },
                    singleLine = true,
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Text("✕") }
                        }
                    },
                )
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
                Spacer(Modifier.height(12.dp))
                when {
                    query.isBlank() -> SearchSuggestions(
                        playerCount = playerCount,
                        onPick = { query = it },
                    )
                    results.isEmpty() -> Text(
                        "Ничего не найдено. Попробуйте другое слово: «бой», «трофей», «покер»…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> SearchResults(
                        results = results,
                        playerCount = playerCount,
                        onOpenResult = onOpenResult,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchSuggestions(playerCount: Int, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Популярные запросы",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        searchSuggestions(playerCount).forEach { suggestion ->
            FilledTonalButton(onClick = { onPick(suggestion) }) { Text(suggestion) }
        }
    }
}

@Composable
private fun SearchResults(
    results: List<SearchResult>,
    playerCount: Int,
    onOpenResult: (sectionId: String, stepIndex: Int) -> Unit,
) {
    // Лучший результат раскрыт сразу — его содержимое видно без лишних нажатий.
    var expandedIds by rememberSaveable(results.firstOrNull()?.section?.id) {
        mutableStateOf(listOfNotNull(results.firstOrNull()?.section?.id))
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(results, key = { it.section.id }) { result ->
            val id = result.section.id
            SearchResultCard(
                result = result,
                playerCount = playerCount,
                expanded = id in expandedIds,
                onToggle = {
                    expandedIds = if (id in expandedIds) expandedIds - id else expandedIds + id
                },
                onOpenInWizard = { onOpenResult(id, 0) },
            )
        }
    }
}

/** Карточка результата: заголовок раздела и весь его контент пошагово. */
@Composable
private fun SearchResultCard(
    result: SearchResult,
    playerCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenInWizard: () -> Unit,
) {
    val section = result.section
    Card(
        onClick = onToggle,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            val steps = section.buildSteps(playerCount)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (expanded) section.subtitle else "${section.subtitle} • ${steps.size} шагов",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    if (expanded) "▲" else "▼",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                val matched = result.matchedSteps.map { it.stepIndex }.toSet()
                steps.forEachIndexed { i, step ->
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Шаг ${i + 1}. ${step.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (i in matched) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StepBody(step.body)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Открыть в пошаговом режиме →",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onOpenInWizard),
                )
            }
        }
    }
}

/** Простая разметка: строки с "•" — пункты списка, «N.» — нумерованные шаги, прочее — абзацы. */
@Composable
private fun StepBody(body: String) {
    body.split("\n").forEach { raw ->
        val line = raw.trim()
        if (line.isEmpty()) return@forEach
        when {
            line.startsWith("•") -> Row {
                Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(line.removePrefix("•").trim(), style = MaterialTheme.typography.bodyLarge)
            }
            line.firstOrNull()?.isDigit() == true && line.getOrNull(1) == '.' -> Row {
                Text(
                    line.take(2),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(line.drop(2).trim(), style = MaterialTheme.typography.bodyLarge)
            }
            line.startsWith("Важно") || line.startsWith("Помните") -> {
                HorizontalDivider()
                Text(
                    line,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            else -> Text(line, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
