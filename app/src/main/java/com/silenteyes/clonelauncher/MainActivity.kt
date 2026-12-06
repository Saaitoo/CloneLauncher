package com.silenteyes.clonelauncher

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ShizukuHelper.attach(this)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    // Lần đầu mở app: bắt chọn ngôn ngữ trước. Đổi ngôn ngữ thì hệ thống tự dựng lại Activity.
                    var picked by remember { mutableStateOf(AppLanguage.chosen(this) != null) }
                    if (picked) {
                        CloneScreen()
                    } else {
                        LanguagePickScreen(onPick = { tag ->
                            AppLanguage.set(this, tag)
                            picked = true
                        })
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        ShizukuHelper.detach()
        super.onDestroy()
    }
}

private enum class Tab { InClone, AddApps }

/** Các bước thiết lập, theo đúng thứ tự người dùng mới cần làm. */
private enum class Step(@StringRes val title: Int) {
    Shizuku(R.string.step_shizuku),
    Profile(R.string.step_profile),
    AddApp(R.string.step_add),
    Pin(R.string.step_pin),
    Debug(R.string.step_debug),
}

/** Hai lựa chọn ngôn ngữ, hiện bằng lá cờ. */
private val LANGUAGES = listOf(AppLanguage.VI to R.string.lang_vi, AppLanguage.EN to R.string.lang_en)

@Composable
private fun LanguagePickScreen(onPick: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(160.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(32.dp))
        // Màn hình này hiện trước khi chọn, nên ghi cả hai thứ tiếng.
        Text(stringResource(R.string.lang_pick_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        LANGUAGES.forEach { (tag, label) ->
            OutlinedButton(
                onClick = { onPick(tag) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(64.dp),
            ) { Text(stringResource(label), style = MaterialTheme.typography.titleLarge) }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.lang_pick_subtitle),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SettingsDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val current = remember { AppLanguage.current(ctx) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LANGUAGES.forEach { (tag, label) ->
                        FilterChip(
                            selected = current == tag,
                            onClick = { if (current != tag) AppLanguage.set(ctx, tag) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloneScreen() {
    val ctx = LocalContext.current
    fun s(@StringRes id: Int, vararg args: Any): String = ctx.getString(id, *args)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var refreshKey by remember { mutableIntStateOf(0) }
    val shizuku by ShizukuHelper.state.collectAsState()
    var debug by remember { mutableStateOf(ShizukuHelper.debugStatus(ctx)) }
    var busy by remember { mutableStateOf(false) }

    // Mỗi lần quay lại app (ví dụ từ Shizuku, Cài đặt hay màn hình chính) thì đọc lại mọi trạng thái.
    LifecycleResumeEffect(Unit) {
        ShizukuHelper.refresh()
        debug = ShizukuHelper.debugStatus(ctx)
        refreshKey++
        onPauseOrDispose { }
    }

    val profiles = remember(refreshKey) { CloneRepo.profiles(ctx) }
    var selectedSerial by remember { mutableStateOf<Long?>(null) }
    val selected = profiles.firstOrNull { it.serial == selectedSerial } ?: profiles.firstOrNull()
    val cloneApps = remember(selected, refreshKey) {
        selected?.let { CloneRepo.apps(ctx, it) } ?: Result.success(emptyList())
    }
    val allClone = cloneApps.getOrDefault(emptyList())
    val userApps = allClone.filterNot { it.isSystem }
    val systemApps = allClone.filter { it.isSystem }
    val clonedPackages = allClone.map { it.component.packageName }.toSet()
    val mainApps = remember(refreshKey) { CloneRepo.mainApps(ctx) }
    val pinnedCount = remember(refreshKey) { CloneRepo.pinnedCount(ctx) }
    val broken = remember(refreshKey) { CloneRepo.brokenShortcuts(ctx) }
    val ready = shizuku == ShizukuState.Ready
    // userType null (Android 14 không đọc được loại) thì coi như có thể là clone, không nhắc tạo thêm.
    val hasClone = profiles.any { it.isClone || it.userType == null }

    // Trạng thái từng bước. Shizuku coi như xong khi đã có app trong clone, vì lúc đó không cần nữa.
    val done = mapOf(
        Step.Shizuku to (ready || (hasClone && userApps.isNotEmpty())),
        Step.Profile to hasClone,
        Step.AddApp to userApps.isNotEmpty(),
        Step.Pin to (pinnedCount > broken.size),
        Step.Debug to !debug.anyOn,
    )
    val current = Step.entries.firstOrNull { done[it] != true }
    val allDone = current == null

    var tab by remember { mutableStateOf(Tab.InClone) }
    var query by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(setOf<String>()) }
    var details by remember { mutableStateOf<String?>(null) }
    var pinTarget by remember { mutableStateOf<CloneApp?>(null) }
    var removeTarget by remember { mutableStateOf<CloneApp?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf("com.zing.zalo") }
    var showStepsOverride by remember { mutableStateOf<Boolean?>(null) }
    // Bước đang mở: mặc định là bước hiện tại; người dùng bấm vào bước khác (hoặc đóng lại) thì theo lựa chọn đó.
    var openStep by remember { mutableStateOf<Step?>(null) }
    var openStepChosen by remember { mutableStateOf(false) }
    val openStepShown = if (openStepChosen) openStep else current
    var showSystem by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var showPackages by remember { mutableStateOf(false) }
    // Vị trí của thanh tab trong danh sách, để các bước có thể cuộn tới đó.
    val tabsIndex = remember { IntArray(1) }

    /** Báo kết quả bằng Snackbar ở đáy màn hình; chi tiết kỹ thuật chỉ hiện khi bấm "Chi tiết". */
    fun notify(text: String, detail: String? = null) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(
                message = text,
                actionLabel = if (detail != null) s(R.string.details) else null,
                withDismissAction = detail == null,
                duration = if (detail != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (r == SnackbarResult.ActionPerformed) details = detail
        }
    }

    fun report(action: String, r: Result<Unit>) {
        r.fold(
            onSuccess = { notify(s(R.string.action_done, action)) },
            onFailure = { notify(s(R.string.action_failed, action), "${it.javaClass.name}\n${it.message}") },
        )
    }

    fun copy(label: String, text: String) {
        CloneRepo.copy(ctx, text)
        notify(s(R.string.copied, label), text)
    }

    fun afterShell() {
        ShizukuHelper.refresh()
        debug = ShizukuHelper.debugStatus(ctx)
        refreshKey++
    }

    // Gõ tìm kiếm thì giữ thanh tab và ô tìm kiếm ở đầu màn hình.
    val q = query.trim().lowercase()
    val filtered = mainApps.getOrDefault(emptyList()).filter {
        q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
    }
    // Chạy lại khi số kết quả đổi (danh sách đã dựng xong), vì LazyColumn tự neo theo item cũ và để lại khoảng trống.
    LaunchedEffect(q, filtered.size) {
        if (tab == Tab.AddApps && q.isNotEmpty()) listState.scrollToItem(tabsIndex[0])
    }

    // Yêu cầu cuộn tới thanh tab. Chạy trong LaunchedEffect để danh sách kịp dựng lại (ví dụ vừa tạo xong
    // bản nhân bản thì thanh tab mới xuất hiện) trước khi đọc vị trí của nó.
    var scrollToTabs by remember { mutableIntStateOf(0) }
    LaunchedEffect(scrollToTabs) {
        if (scrollToTabs == 0) return@LaunchedEffect
        delay(100)
        listState.animateScrollToItem(tabsIndex[0])
    }

    fun goToTab(t: Tab) {
        tab = t
        query = ""
        openStepChosen = false
        scrollToTabs++
    }

    /** Chạy lần lượt các lệnh qua Shizuku, báo ngắn gọn, log đầy đủ để ở "Chi tiết". */
    fun runShell(
        okText: String,
        failText: String,
        commands: List<Pair<String, Array<String>>>,
        onDone: suspend (Boolean) -> Unit = {},
    ) {
        if (busy) return
        scope.launch {
            busy = true
            val results = commands.map { (label, cmd) ->
                val r = runCatching { ShizukuHelper.exec(*cmd) }
                val ok = r.getOrNull()?.ok == true
                ok to r.fold(
                    onSuccess = { res ->
                        val tag = s(if (res.ok) R.string.log_ok else R.string.log_error)
                        "$tag $label: ${res.output.ifBlank { s(R.string.log_code, res.code) }}"
                    },
                    onFailure = { e -> "${s(R.string.log_error)} $label: ${e.javaClass.simpleName}: ${e.message}" },
                )
            }
            busy = false
            val allOk = results.all { it.first }
            notify(if (allOk) okText else failText, results.joinToString("\n") { it.second })
            afterShell()
            onDone(allOk)
        }
    }

    /** Chờ app vừa thêm xuất hiện trong danh sách của launcher (Android cập nhật không tức thì). */
    suspend fun waitForCloneApp(profile: OtherProfile, pkg: String): CloneApp? {
        repeat(15) {
            CloneRepo.apps(ctx, profile).getOrNull()?.firstOrNull { it.component.packageName == pkg }?.let { return it }
            delay(300)
        }
        return null
    }

    fun addApps(profile: OtherProfile, pkgs: List<String>, label: String) {
        runShell(
            okText = s(R.string.added_ok, label),
            failText = s(R.string.added_failed, label),
            commands = pkgs.map { it to ShizukuHelper.installExistingCmd(profile.userId, it) },
        ) { ok ->
            if (!ok) return@runShell
            refreshKey++
            checked = emptySet()
            goToTab(Tab.InClone)
            // Thêm một app thì gợi ý ghim luôn, để luồng chính chỉ còn một chạm.
            // Nếu app đã có icon cũ trên màn hình chính (bị làm mờ khi gỡ trước đó) thì bật lại icon đó, không hỏi.
            if (pkgs.size == 1) {
                waitForCloneApp(profile, pkgs.first())?.let { app ->
                    // App hệ thống mặc định bị ẩn; vừa thêm thì bật công tắc để người dùng thấy nó trong danh sách.
                    if (app.isSystem) showSystem = true
                    when {
                        CloneRepo.hasWorkingPin(ctx, app) -> Unit
                        CloneRepo.pinnedFor(ctx, app.component.packageName) != null ->
                            CloneRepo.pin(ctx, app, s(R.string.pin_default_name, app.label)).onSuccess {
                                notify(s(R.string.added_reactivated, label))
                            }
                        else -> pinTarget = app
                    }
                }
                refreshKey++
            }
        }
    }

    fun disableDebugging() {
        if (busy) return
        scope.launch {
            busy = true
            // Tắt gỡ lỗi làm Shizuku dừng theo, nên lệnh thường không kịp trả kết quả. Kiểm tra lại bằng cách đọc cài đặt.
            runCatching { ShizukuHelper.exec(*ShizukuHelper.disableDebuggingCmd) }
            busy = false
            afterShell()
            notify(s(if (!debug.anyOn) R.string.debug_turned_off else R.string.debug_partially_off))
        }
    }

    fun createCloneProfile() {
        if (busy) return
        scope.launch {
            busy = true
            val log = StringBuilder()
            var id: String? = null
            runCatching { ShizukuHelper.exec(*ShizukuHelper.createCloneProfileCmd) }.fold(
                onSuccess = { r ->
                    log.append(r.output.ifBlank { s(R.string.log_code, r.code) }).append('\n')
                    id = Regex("""created user id (\d+)""").find(r.output)?.groupValues?.get(1)
                    id?.let { newId ->
                        val started = runCatching { ShizukuHelper.exec(*ShizukuHelper.startUserCmd(newId)) }
                        log.append(
                            started.fold(
                                onSuccess = { st -> st.output.ifBlank { s(R.string.user_started, newId) } },
                                onFailure = { e -> s(R.string.user_start_failed, newId, e.message.orEmpty()) },
                            ),
                        )
                    }
                },
                onFailure = { e -> log.append("${s(R.string.log_error)}: ${e.javaClass.simpleName}: ${e.message}") },
            )
            busy = false
            afterShell()
            if (id != null) {
                notify(s(R.string.profile_created), log.toString())
                goToTab(Tab.AddApps)
            } else {
                notify(s(R.string.profile_create_failed), log.toString())
            }
        }
    }

    fun repairShortcuts() {
        val fixed = broken.filter { CloneRepo.repair(ctx, it) }
        val disabled = broken - fixed.toSet()
        afterShell()
        notify(
            listOfNotNull(
                fixed.takeIf { it.isNotEmpty() }?.let { s(R.string.fixed_n, it.size) },
                disabled.takeIf { it.isNotEmpty() }?.let { s(R.string.disabled_n, it.size) },
            ).joinToString(" "),
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        LazyColumn(
            state = listState,
            // Đệm phía trên đặt ở modifier (không phải contentPadding) để thanh tab dính không đè lên thanh trạng thái.
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            var index = 0
            fun next() = index++

            next()
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                    )
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                    }
                    OutlinedButton(onClick = { afterShell() }) { Text(stringResource(R.string.refresh)) }
                    TextButton(onClick = { showSettings = true }) {
                        Text("⚙", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            // Cảnh báo gỡ lỗi chỉ là một dòng nhỏ khi còn đang thiết lập; nút tắt nằm ở bước cuối.
            if (debug.anyOn && current != null && current != Step.Debug) {
                next()
                item {
                    Text(
                        stringResource(R.string.debug_line),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            if (broken.isNotEmpty()) {
                next()
                item {
                    BrokenShortcutsCard(broken, onRepair = { repairShortcuts() })
                }
            }

            next()
            item {
                StepsCard(
                    done = done,
                    current = current,
                    expanded = showStepsOverride ?: !allDone,
                    onToggle = { showStepsOverride = !(showStepsOverride ?: !allDone) },
                    open = openStepShown,
                    onOpen = {
                        openStepChosen = true
                        openStep = if (openStepShown == it) null else it
                    },
                ) { step ->
                    when (step) {
                        Step.Shizuku -> ShizukuStep(
                            state = shizuku,
                            onInstall = { ShizukuHelper.openShizukuStore(ctx) },
                            onOpen = { if (!ShizukuHelper.openShizuku(ctx)) ShizukuHelper.openShizukuStore(ctx) },
                            onOpenDevSettings = { ShizukuHelper.openDeveloperSettings(ctx) },
                            onGrant = { ShizukuHelper.requestPermission() },
                        )

                        Step.Profile -> ProfileStep(
                            hasClone = hasClone,
                            shizukuReady = ready,
                            busy = busy,
                            onOpenSettings = {
                                if (!CloneRepo.openClonedAppsSettings(ctx)) notify(s(R.string.clone_settings_not_found))
                            },
                            onCreateWithShizuku = { createCloneProfile() },
                            onCopyAdb = { copy(s(R.string.label_create_command), ShizukuHelper.CREATE_CLONE_PROFILE_ADB) },
                        )

                        Step.AddApp -> StepText(
                            stringResource(R.string.step_add_text),
                            button = stringResource(R.string.step_add_button) to { goToTab(Tab.AddApps) },
                        )

                        Step.Pin -> StepText(
                            stringResource(R.string.step_pin_text),
                            button = stringResource(R.string.step_pin_button) to { goToTab(Tab.InClone) },
                        )

                        Step.Debug -> DebugStep(
                            status = debug,
                            canDisable = ready && !busy,
                            onDisable = { disableDebugging() },
                            onOpenSettings = { ShizukuHelper.openDeveloperSettings(ctx) },
                        )
                    }
                }
            }

            if (selected == null) return@LazyColumn

            if (profiles.size > 1) {
                next()
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profiles, key = { it.serial }) { p ->
                            FilterChip(
                                selected = p == selected,
                                onClick = { selectedSerial = p.serial; checked = emptySet() },
                                label = { Text(p.typeLabel(ctx)) },
                            )
                        }
                    }
                }
            }

            // Thanh tab và ô tìm kiếm luôn dính ở đầu màn hình khi cuộn danh sách dài.
            tabsIndex[0] = next()
            stickyHeader(key = "tabs") {
                Surface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = tab == Tab.InClone,
                                onClick = { tab = Tab.InClone },
                                label = { Text(stringResource(R.string.tab_in_clone, userApps.size)) },
                            )
                            FilterChip(
                                selected = tab == Tab.AddApps,
                                onClick = { tab = Tab.AddApps },
                                label = { Text(stringResource(R.string.tab_add)) },
                            )
                        }
                        if (tab == Tab.AddApps) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text(stringResource(R.string.search_hint)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (checked.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (ready) {
                                        Button(enabled = !busy, onClick = {
                                            addApps(selected, checked.sorted(), s(R.string.n_apps, checked.size))
                                        }) { Text(stringResource(R.string.add_n, checked.size)) }
                                    } else {
                                        Button(onClick = {
                                            val cmd = checked.sorted().joinToString("; ") { CloneRepo.installCommand(selected, it) }
                                            copy(s(R.string.label_command_n, checked.size), cmd)
                                        }) { Text(stringResource(R.string.copy_command_n, checked.size)) }
                                    }
                                    TextButton(onClick = { checked = emptySet() }) { Text(stringResource(R.string.clear_selection)) }
                                }
                            }
                        }
                    }
                }
            }

            when (tab) {
                Tab.InClone -> {
                    cloneApps.onFailure { e ->
                        item { InfoCard(s(R.string.list_error), "${e.javaClass.name}\n${e.message}") }
                    }
                    if (cloneApps.isSuccess && userApps.isEmpty()) {
                        item {
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.no_user_apps))
                                    Button(onClick = { tab = Tab.AddApps }) { Text(stringResource(R.string.tab_add)) }
                                }
                            }
                        }
                    }
                    items(userApps, key = { it.component.flattenToString() }) { app ->
                        CloneAppRow(
                            app = app,
                            showPackage = showPackages,
                            removeLabel = stringResource(if (ready) R.string.remove_from_clone else R.string.copy_remove_command),
                            onOpen = { report(s(R.string.open_x, app.label), CloneRepo.launch(ctx, app.component, app.profile.user)) },
                            onPin = { pinTarget = app },
                            onRemove = {
                                if (ready) removeTarget = app
                                else copy(s(R.string.label_remove_command), CloneRepo.uninstallCommand(selected, app.component.packageName))
                            },
                            onInfo = { report(s(R.string.open_info_x, app.label), CloneRepo.openAppDetails(ctx, app)) },
                        )
                    }
                    if (systemApps.isNotEmpty()) {
                        item(key = "system-switch") {
                            Row(
                                Modifier.fillMaxWidth().clickable { showSystem = !showSystem }.padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.show_system_apps, systemApps.size),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = showSystem, onCheckedChange = { showSystem = it })
                            }
                        }
                        if (showSystem) {
                            item(key = "system-note") {
                                Text(stringResource(R.string.system_apps_note), style = MaterialTheme.typography.bodySmall)
                            }
                            items(systemApps, key = { it.component.flattenToString() }) { app ->
                                CloneAppRow(
                                    app = app,
                                    showPackage = showPackages,
                                    removeLabel = null,
                                    onOpen = { report(s(R.string.open_x, app.label), CloneRepo.launch(ctx, app.component, app.profile.user)) },
                                    onPin = { pinTarget = app },
                                    onRemove = {},
                                    onInfo = null,
                                )
                            }
                        }
                    }
                }

                Tab.AddApps -> {
                    if (!ready) {
                        item {
                            Text(stringResource(R.string.shizuku_not_ready_add), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    mainApps.onFailure { e ->
                        item { InfoCard(s(R.string.list_error), "${e.javaClass.name}\n${e.message}") }
                    }
                    if (filtered.isEmpty() && mainApps.isSuccess) {
                        item { Text(stringResource(R.string.no_match, query), style = MaterialTheme.typography.bodyMedium) }
                    }
                    items(filtered, key = { it.packageName }) { app ->
                        MainAppRow(
                            app = app,
                            showPackage = showPackages,
                            inClone = app.packageName in clonedPackages,
                            isChecked = app.packageName in checked,
                            actionLabel = stringResource(if (ready) R.string.add else R.string.copy_command),
                            actionEnabled = !busy,
                            onCheckedChange = { on ->
                                checked = if (on) checked + app.packageName else checked - app.packageName
                            },
                            onAction = {
                                if (ready) addApps(selected, listOf(app.packageName), app.label)
                                else copy(s(R.string.label_command), CloneRepo.installCommand(selected, app.packageName))
                            },
                        )
                    }
                    // Khi đang tìm, kết quả ít làm danh sách ngắn lại và trang tự trôi về đầu.
                    // Chừa khoảng trống phía dưới để ô tìm kiếm vẫn nằm yên ở đầu màn hình.
                    if (q.isNotEmpty()) {
                        item(key = "search-filler") { Spacer(Modifier.fillParentMaxHeight(0.85f)) }
                    }
                }
            }

            item(key = "advanced") {
                AdvancedSection(
                    expanded = showAdvanced,
                    onToggle = { showAdvanced = !showAdvanced },
                    profile = selected,
                    showPackages = showPackages,
                    onShowPackages = { showPackages = it },
                    manual = manual,
                    onManualChange = { manual = it },
                    onManualOpen = { report(s(R.string.manual_open), CloneRepo.launchManual(ctx, manual, selected)) },
                    onCopyId = { copy(s(R.string.label_user_id), selected.userId) },
                )
            }
        }
    }

    if (showSettings) SettingsDialog(onDismiss = { showSettings = false })

    pinTarget?.let { app ->
        var name by remember(app) { mutableStateOf(s(R.string.pin_default_name, app.label)) }
        AlertDialog(
            onDismissRequest = { pinTarget = null },
            title = { Text(stringResource(R.string.pin_title, app.label)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.pin_text), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.pin_warning, app.label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.pin_name)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    CloneRepo.pin(ctx, app, name).fold(
                        onSuccess = { newIcon ->
                            if (!newIcon) notify(s(R.string.pin_updated))
                            refreshKey++
                        },
                        onFailure = { notify(s(R.string.pin_failed), "${it.javaClass.name}\n${it.message}") },
                    )
                    pinTarget = null
                }) { Text(stringResource(R.string.pin)) }
            },
            dismissButton = { TextButton(onClick = { pinTarget = null }) { Text(stringResource(R.string.later)) } },
        )
    }

    removeTarget?.let { app ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text(stringResource(R.string.remove_title, app.label)) },
            text = { Text(stringResource(R.string.remove_text)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val profile = app.profile
                        val pkg = app.component.packageName
                        runShell(
                            okText = s(R.string.removed_ok, app.label),
                            failText = s(R.string.removed_failed, app.label),
                            commands = listOf(pkg to ShizukuHelper.uninstallCmd(profile.userId, pkg)),
                        ) { ok ->
                            if (ok) {
                                CloneRepo.disableShortcut(ctx, profile.serial, pkg)
                                refreshKey++
                            }
                        }
                        removeTarget = null
                    },
                ) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = { TextButton(onClick = { removeTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    details?.let { text ->
        AlertDialog(
            onDismissRequest = { details = null },
            title = { Text(stringResource(R.string.details)) },
            text = { SelectionContainer { Text(text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) } },
            confirmButton = {
                TextButton(onClick = { CloneRepo.copy(ctx, text); details = null }) { Text(stringResource(R.string.copy)) }
            },
            dismissButton = { TextButton(onClick = { details = null }) { Text(stringResource(R.string.close)) } },
        )
    }
}

@Composable
private fun StepsCard(
    done: Map<Step, Boolean>,
    current: Step?,
    expanded: Boolean,
    onToggle: () -> Unit,
    open: Step?,
    onOpen: (Step) -> Unit,
    content: @Composable (Step) -> Unit,
) {
    val doneCount = done.values.count { it }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (current == Step.Debug) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (current == null) stringResource(R.string.setup_done)
                    else stringResource(R.string.setup_progress, doneCount, Step.entries.size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(if (expanded) R.string.collapse else R.string.show_steps),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            if (!expanded) return@Column
            Step.entries.forEachIndexed { i, step ->
                val isDone = done[step] == true
                HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(step) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StepBadge(number = i + 1, isDone = isDone, isCurrent = step == current)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(step.title),
                        style = if (step == current) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(if (open == step) "▾" else "▸")
                }
                if (open == step) {
                    Box(Modifier.padding(start = 40.dp, bottom = 8.dp)) { content(step) }
                }
            }
        }
    }
}

@Composable
private fun StepBadge(number: Int, isDone: Boolean, isCurrent: Boolean) {
    val bg = when {
        isDone -> MaterialTheme.colorScheme.primary
        isCurrent -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        isDone -> MaterialTheme.colorScheme.onPrimary
        isCurrent -> MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = bg, contentColor = fg, modifier = Modifier.size(28.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(if (isDone) "✓" else "$number", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun StepText(text: String, button: Pair<String, () -> Unit>? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
        button?.let { (label, onClick) -> Button(onClick = onClick) { Text(label) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShizukuStep(
    state: ShizukuState,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onOpenDevSettings: () -> Unit,
    onGrant: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (state) {
            ShizukuState.Ready -> Text(
                stringResource(R.string.shizuku_ready, ShizukuHelper.modeLabel()),
                style = MaterialTheme.typography.bodyMedium,
            )

            ShizukuState.NoPermission -> {
                Text(stringResource(R.string.shizuku_no_permission), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onGrant) { Text(stringResource(R.string.grant_permission)) }
            }

            ShizukuState.NotRunning -> {
                Text(stringResource(R.string.shizuku_not_running), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpen) { Text(stringResource(R.string.open_shizuku)) }
                    OutlinedButton(onClick = onOpenDevSettings) { Text(stringResource(R.string.developer_options)) }
                }
            }

            ShizukuState.NotInstalled -> {
                Text(stringResource(R.string.shizuku_not_installed), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onInstall) { Text(stringResource(R.string.install_shizuku)) }
            }
        }
        if (state != ShizukuState.Ready) {
            Text(stringResource(R.string.shizuku_pc_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ProfileStep(
    hasClone: Boolean,
    shizukuReady: Boolean,
    busy: Boolean,
    onOpenSettings: () -> Unit,
    onCreateWithShizuku: () -> Unit,
    onCopyAdb: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasClone) {
            Text(stringResource(R.string.profile_exists), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Text(stringResource(R.string.profile_intro), style = MaterialTheme.typography.bodyMedium)

        Text(stringResource(R.string.profile_way1), style = MaterialTheme.typography.titleSmall)
        Button(enabled = shizukuReady && !busy, onClick = onCreateWithShizuku) { Text(stringResource(R.string.create_profile)) }
        if (!shizukuReady) {
            Text(stringResource(R.string.profile_need_shizuku), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onCopyAdb) { Text(stringResource(R.string.copy_adb)) }
        }

        Text(stringResource(R.string.profile_way2), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.profile_way2_text), style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_clone_settings)) }
    }
}

@Composable
private fun DebugStep(
    status: DebugStatus,
    canDisable: Boolean,
    onDisable: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!status.anyOn) {
            Text(stringResource(R.string.debug_already_off), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        val on = buildList {
            if (status.devOptions) add(stringResource(R.string.dev_options_name))
            if (status.usbDebugging) add(stringResource(R.string.usb_debugging_name))
            if (status.wirelessDebugging) add(stringResource(R.string.wireless_debugging_name))
        }.joinToString(", ")
        Text(stringResource(R.string.debug_on_text, on), style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canDisable) {
                Button(
                    onClick = onDisable,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.turn_off_all)) }
            }
            OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
        }
    }
}

@Composable
private fun BrokenShortcutsCard(broken: List<BrokenShortcut>, onRepair: () -> Unit) {
    val ctx = LocalContext.current
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.broken_title, broken.size), style = MaterialTheme.typography.titleSmall)
            Text(
                broken.joinToString("\n") { b ->
                    "• " + ctx.getString(if (b.fixTo != null) R.string.broken_will_fix else R.string.broken_gone, b.label)
                },
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = onRepair) { Text(stringResource(R.string.fix)) }
        }
    }
}

@Composable
private fun AdvancedSection(
    expanded: Boolean,
    onToggle: () -> Unit,
    profile: OtherProfile,
    showPackages: Boolean,
    onShowPackages: (Boolean) -> Unit,
    manual: String,
    onManualChange: (String) -> Unit,
    onManualOpen: () -> Unit,
    onCopyId: () -> Unit,
) {
    val ctx: Context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onToggle) { Text("${if (expanded) "▾" else "▸"} ${stringResource(R.string.advanced)}") }
        if (!expanded) return@Column
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.user_id, profile.userId), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.type_serial, profile.typeLabel(ctx), profile.serial),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    TextButton(onClick = onCopyId) { Text(stringResource(R.string.copy_id)) }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.show_package_names), Modifier.weight(1f))
                    Switch(checked = showPackages, onCheckedChange = onShowPackages)
                }
                HorizontalDivider()
                Text(stringResource(R.string.manual_open), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.manual_open_hint), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = manual,
                    onValueChange = onManualChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = onManualOpen) { Text(stringResource(R.string.open_in_user, profile.userId)) }
            }
        }
    }
}

@Composable
private fun AppIcon(drawable: Drawable, key: Any) {
    val bitmap = remember(key) { drawable.toBitmap(96, 96).asImageBitmap() }
    Image(bitmap, contentDescription = null, modifier = Modifier.size(40.dp))
}

@Composable
private fun CloneAppRow(
    app: CloneApp,
    showPackage: Boolean,
    /** Null thì không cho gỡ (app hệ thống). */
    removeLabel: String?,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onRemove: () -> Unit,
    /** Null thì không có mục Thông tin app (app hệ thống: trang đó có nút gỡ/tắt, trái với "không cho gỡ"). */
    onInfo: (() -> Unit)?,
) {
    var menu by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app.icon, app.component)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleMedium)
                if (showPackage) {
                    SelectionContainer { Text(app.component.packageName, style = MaterialTheme.typography.bodySmall) }
                }
            }
            TextButton(onClick = onOpen) { Text(stringResource(R.string.open)) }
            Button(onClick = onPin) { Text(stringResource(R.string.pin)) }
            if (removeLabel != null || onInfo != null) {
                // Gỡ là thao tác mất dữ liệu nên giấu vào menu, tránh bấm nhầm.
                Box {
                    TextButton(onClick = { menu = true }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        onInfo?.let { info ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.app_info_clone)) },
                                onClick = { menu = false; info() },
                            )
                        }
                        removeLabel?.let { label ->
                            DropdownMenuItem(
                                text = { Text(label, color = MaterialTheme.colorScheme.error) },
                                onClick = { menu = false; onRemove() },
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Composable
private fun MainAppRow(
    app: MainApp,
    showPackage: Boolean,
    inClone: Boolean,
    isChecked: Boolean,
    actionLabel: String,
    actionEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onAction: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = isChecked && !inClone, onCheckedChange = onCheckedChange, enabled = !inClone)
            AppIcon(app.icon, app.packageName)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleMedium)
                if (showPackage) {
                    SelectionContainer { Text(app.packageName, style = MaterialTheme.typography.bodySmall) }
                }
            }
            if (inClone) {
                Text(
                    stringResource(R.string.in_clone_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                TextButton(onClick = onAction, enabled = actionEnabled) { Text(actionLabel) }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            SelectionContainer { Text(body, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
