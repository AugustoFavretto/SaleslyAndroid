package com.br.salesly

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import android.widget.TextView
import com.br.salesly.appearance.NativeAppearance
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import org.json.JSONObject
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.google.firebase.messaging.FirebaseMessaging
import com.br.salesly.onboarding.SignupDraft
import com.br.salesly.onboarding.SaleslyNativeFlow
import com.br.salesly.onboarding.ConnectionsScreen
import com.br.salesly.signup.TrialSession
import com.br.salesly.push.PushInstallation
import com.br.salesly.push.OverdueTaskOpen
import com.br.salesly.push.PushDestination
import com.br.salesly.tasks.bridge.NativeTaskRequest
import com.br.salesly.tasks.bridge.TaskRequestDeduplicator
import com.br.salesly.tasks.session.NativeTaskSession
import com.br.salesly.tasks.session.WebSessionSnapshot
import com.br.salesly.tasks.data.TaskRepository
import com.br.salesly.tasks.data.TaskHttpException
import com.br.salesly.tasks.presentation.TasksViewModel
import com.br.salesly.tasks.presentation.NativeTasksScreen
import com.br.salesly.tasks.presentation.WebTasksNavigation
import com.br.salesly.salete.data.SaleteRepository
import com.br.salesly.salete.presentation.SaleteViewModel
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var loading: View
    private lateinit var error: View
    private var mainFrameFailed = false
    private var activePopup: WebView? = null
    private var pendingOAuth: NativeMetaOAuthRequest? = null
    private var oauthWasBackgrounded = false
    private lateinit var nativeFlow: ComposeView
    private lateinit var webNavigation: ComposeView
    private lateinit var resumeSignup: Button
    private lateinit var draft: SignupDraft
    private val flowPrefs by lazy { getSharedPreferences("native_flow", MODE_PRIVATE) }
    private var nativeDarkTheme by mutableStateOf(false)
    private var nativeScreen by mutableStateOf("loading")
    private var entryResolved = false
    private var pendingSession: TrialSession? = null
    private var pushRegistrationRequested = false
    private val taskSession by lazy { NativeTaskSession(this) }
    private val taskRepository by lazy { TaskRepository(taskSession,
        onRefresh = { previous, updated -> runOnUiThread { synchronizeWebTokens(previous, updated) } },
        onSessionRejected = { runOnUiThread {
            val fallback = webView.url?.let(Uri::parse)?.path?.takeIf { it.startsWith("/app/tasks") }
            clearNativeTaskSession()
            if (fallback != null) webView.loadUrl("https://salesly.com.br$fallback?web=1")
        } }) }
    private val taskRequests = TaskRequestDeduplicator()
    private var taskViewModel: TasksViewModel? = null
    private var saleteViewModel: SaleteViewModel? = null
    private var nativeSection by mutableStateOf("tasks")
    private var nativeIdentityVersion by mutableStateOf(0)
    private var saleteReturnToWeb = false
    private var nativeSessionReady = false
    private var webUserMatches = false
    private var identityCheck = 0
    private var pendingNativeDeepLink: String? = null
    private var creatingTask by mutableStateOf(false)
    private var pendingPushData: Bundle? = null
    private var lastPushId: String? = null
    private var pushPageReady = false
    private var checkingPushSession = false
    private var pushWebPath: String? = null
    private val overdueTaskOpen = OverdueTaskOpen()
    private val overduePrefs by lazy { getSharedPreferences("pending_overdue_task", MODE_PRIVATE) }
    private var importGeneration = 0
    private var importingWebSession = false
    private var webSessionSyncPending = false
    private var pendingNativeRequest: Pair<NativeTaskRequest, Long>? = null
    private var webNavigationPath by mutableStateOf("")
    private var webMoreOpen by mutableStateOf(false)
    private var webReturnToTasksIndex: Int? = null
    private var nativeTasksReturnToWeb = false
    private lateinit var recreationMarker: RecreationMarker
    private var whatsAppStatusCheck: Job? = null
    private var whatsAppDialog: AlertDialog? = null
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) registerForPush()
    }

    private val startUrl = "https://salesly.com.br/mobile"
    private val loginUrl = "https://salesly.com.br/login"
    private val host = "salesly.com.br"
    private val whatsAppSettingsPath = "/app/settings/integrations"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recreationMarker = ViewModelProvider(this)[RecreationMarker::class.java]
        val configurationRecreation = recreationMarker.initialized
        recreationMarker.initialized = true
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        val entryDeepLink = if (savedInstanceState == null) intent?.dataString?.let(NativeDeepLink::path) else null
        pendingNativeDeepLink = savedInstanceState?.getString("pendingNativeDeepLink")
            ?: entryDeepLink?.takeIf(::isPanelPath)
        overduePrefs.getString("task_id", null)?.let(overdueTaskOpen::receive)
        pendingPushData = savedInstanceState?.getBundle("pendingPushData")
        lastPushId = savedInstanceState?.getString("lastPushId")
        pushWebPath = savedInstanceState?.getString("pushWebPath")
        receivePushTap(intent, restoring = savedInstanceState != null)

        val root = findViewById<FrameLayout>(R.id.root)
        root.setBackgroundColor(android.graphics.Color.WHITE)
        window.statusBarColor = android.graphics.Color.WHITE
        window.navigationBarColor = android.graphics.Color.WHITE
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        webView = findViewById(R.id.web_view)
        loading = findViewById(R.id.loading)
        error = findViewById(R.id.network_error)
        nativeDarkTheme = flowPrefs.getString("appearance", "light") == "dark"
        nativeFlow = findViewById(R.id.native_flow)
        webNavigation = findViewById(R.id.web_navigation)
        resumeSignup = findViewById(R.id.resume_signup)
        draft = SignupDraft(this)
        // A completed onboarding does not need to wait for /mobile's JavaScript
        // session check. The WebView stays attached and can route to /login itself.
        if (flowPrefs.getBoolean("onboarding_completed", false) &&
            !flowPrefs.getBoolean("signup_pending", false)) {
            entryResolved = true
            nativeScreen = if (flowPrefs.getBoolean("connections_pending", false) && taskSession.read() != null) "connections" else "web"
        }
        updateNativeVisibility()
        nativeFlow.setContent {
            if (nativeScreen == "connections") {
                ConnectionsScreen(taskRepository, onFinish = ::finishConnectionsOnboarding)
            } else if (nativeScreen == "onboarding" || nativeScreen == "signup") {
                SaleslyNativeFlow(draft, nativeScreen == "signup",
                    onWeb = {
                        flowPrefs.edit().putBoolean("onboarding_completed", true).apply()
                        openWebLogin()
                    },
                    onStartSignup = {
                        draft.step = 0
                        draft.save()
                        flowPrefs.edit().putBoolean("onboarding_completed", true).putBoolean("signup_pending", true).apply()
                        nativeScreen = "signup"
                        updateNativeVisibility()
                    },
                    onExitSignup = {
                        nativeScreen = "onboarding"
                        updateNativeVisibility()
                    },
                    onLogin = {
                        draft.clear()
                        flowPrefs.edit().putBoolean("signup_pending", false)
                            .putBoolean("onboarding_completed", true).apply()
                        openWebLogin()
                    },
                    onSuccess = { session ->
                        flowPrefs.edit().putBoolean("signup_pending", false).putBoolean("onboarding_completed", true)
                            .putBoolean("connections_pending", true).remove("connections_entry_pending").apply()
                        clearNativeTaskSession()
                        taskSession.save(session.user, session.tokens)
                        entryResolved = true
                        nativeScreen = "connections"
                        updateNativeVisibility()
                    }
                )
            } else if (nativeScreen == "tasks") {
                taskViewModel?.let { vm ->
                    @Suppress("UNUSED_VARIABLE") val identityVersion = nativeIdentityVersion
                    val user = taskSession.read()?.first
                    NativeTasksScreen(vm,
                    saleteViewModel = saleteViewModel ?: SaleteViewModel(SaleteRepository(taskRepository)).also { saleteViewModel = it },
                    selectedSection = nativeSection,
                    onSelectSection = { nativeSection = it; if (it == "salete") saleteReturnToWeb = false },
                    onCloseSalete = ::closeNativeSalete,
                    creatingTask = creatingTask,
                    onCreatingTaskChanged = { creatingTask = it },
                    userName = user?.optString("name").orEmpty().ifBlank { "Salesly" },
                    companyName = user?.optString("company")?.takeIf { it.isNotBlank() && it != "null" } ?: "Minhas tarefas",
                    role = user?.optString("role").orEmpty(),
                    consultantId = user?.optString("consultantId").orEmpty(),
                    onWeb = { path ->
                        webReturnToTasksIndex = webView.copyBackForwardList().currentIndex
                        nativeScreen = "web"
                        updateNativeVisibility()
                        webView.loadUrl("https://salesly.com.br$path")
                    },
                    onExternal = { url -> routeNavigation(Uri.parse(url)) },
                    onLogout = ::logoutFromNativeTasks,
                    darkTheme = nativeDarkTheme)
                }
            }
        }
        webNavigation.setContent {
            val user = taskSession.read()?.first
            WebTasksNavigation(
                path = webNavigationPath,
                role = user?.optString("role").orEmpty(),
                consultantId = user?.optString("consultantId").orEmpty(),
                userName = user?.optString("name").orEmpty(),
                moreOpen = webMoreOpen,
                onTasks = { openNativeTask(NativeTaskRequest(UUID.randomUUID().toString(), null)) },
                onScheduled = { webView.loadUrl("https://salesly.com.br/app/scheduled-messages") },
                onSalete = { openNativeSalete() },
                onMore = { webMoreOpen = true },
                onDismissMore = { webMoreOpen = false },
                onNavigate = { path ->
                    webMoreOpen = false
                    if (path == "/app/tasks") openNativeTask(NativeTaskRequest(UUID.randomUUID().toString(), null))
                    else webView.loadUrl("https://salesly.com.br$path")
                },
                onLogout = { webMoreOpen = false; logoutFromNativeTasks() },
                darkTheme = nativeDarkTheme
            )
        }
        webNavigation.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateWebViewBottomMargin() }
        resumeSignup.setOnClickListener { nativeScreen = "signup"; updateNativeVisibility() }
        findViewById<Button>(R.id.retry_button).setOnClickListener { loadEntry() }

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val safe = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(safe.left, safe.top, safe.right, max(safe.bottom, keyboard.bottom))
            insets
        }

        configureWebView()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (nativeScreen == "signup") {
                    if (draft.step > 0) { draft.step--; draft.save() }
                    else { nativeScreen = "onboarding"; updateNativeVisibility() }
                    return
                }
                if (nativeScreen == "onboarding") { finish(); return }
                if (nativeScreen == "tasks") {
                    if (nativeSection == "salete") { closeNativeSalete(); return }
                    val vm = taskViewModel
                    if (vm?.state?.value?.selected != null) vm.openList()
                    else closeNativeTasks()
                    return
                }
                webReturnToTasksIndex?.let { entryIndex ->
                    val history = webView.copyBackForwardList()
                    val previous = if (history.currentIndex > 0)
                        history.getItemAtIndex(history.currentIndex - 1)?.url?.let(Uri::parse)
                    else null
                    if (history.currentIndex > entryIndex + 1 && isWebAreaOutsideTasks(previous)) {
                        webView.goBack()
                    } else {
                        webReturnToTasksIndex = null
                        if (!openNativeTask(NativeTaskRequest(UUID.randomUUID().toString(), null), returnToWeb = false))
                            if (hasUsefulBackEntry()) webView.goBack() else finish()
                    }
                    return
                }
                val current = webView.url?.let(Uri::parse)
                if (isExitPage(current) || !hasUsefulBackEntry()) {
                    finish()
                } else {
                    webView.goBack()
                }
            }
        })

        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                maybeOfferWhatsAppConnection()
            }
        })
        val unfinishedEntry = if (flowPrefs.getBoolean("connections_entry_pending", false))
            taskSession.read() else null
        if (entryDeepLink in setOf("/login", "/cadastro", "/onboarding")) {
            receiveDeepLink(checkNotNull(entryDeepLink))
            if (entryDeepLink != "/login") loadEntry()
        } else if (unfinishedEntry != null) {
            installSession(TrialSession(unfinishedEntry.first, unfinishedEntry.second))
        } else if (configurationRecreation && savedInstanceState != null &&
            webView.restoreState(savedInstanceState) != null
        ) {
            showContent()
            webView.url?.let {
                resolveEntry(it)
                pushPageReady = webView.progress == 100
                openPendingPush()
            }
        } else {
            loadEntry()
        }
    }

    private fun configureWebView() {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(webView, "saleslyOAuth", setOf("https://salesly.com.br")) {
                    _, message, sourceOrigin, isMainFrame, _ ->
                if (!isMainFrame || sourceOrigin.toString() != "https://salesly.com.br") return@addWebMessageListener
                val body = runCatching { JSONObject(message.data ?: "") }.getOrNull() ?: return@addWebMessageListener
                val id = NativeMetaOAuthRequest.requestId(body) ?: return@addWebMessageListener
                runOnUiThread {
                    if (body.optString("action") == "cancel") {
                        if (pendingOAuth?.requestId == id) {
                            pendingOAuth = null
                            oauthWasBackgrounded = false
                        }
                    } else {
                        val request = NativeMetaOAuthRequest.parse(body, webView.url)
                        if (request == null) publishOAuthResult(id, "failed")
                        else openMetaAuthorization(request)
                    }
                }
            }
        }
        WebHttpLogging.install(webView)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(webView, "saleslyAppearance", setOf("https://salesly.com.br")) {
                    _, message, sourceOrigin, isMainFrame, _ ->
                if (!isMainFrame || sourceOrigin.toString() != "https://salesly.com.br") return@addWebMessageListener
                val theme = NativeAppearance.parse(message.data ?: return@addWebMessageListener) ?: return@addWebMessageListener
                runOnUiThread {
                    nativeDarkTheme = theme == "dark"
                    flowPrefs.edit().putString("appearance", theme).apply()
                    updateNativeVisibility()
                }
            }
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                WebViewCompat.addDocumentStartJavaScript(webView, NativeAppearance.observerScript, setOf("https://salesly.com.br"))
            }
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(webView, "saleslyTasks", setOf("https://salesly.com.br")) {
                    _, message, sourceOrigin, isMainFrame, _ ->
                if (!isMainFrame || sourceOrigin.toString() != "https://salesly.com.br") return@addWebMessageListener
                val request = NativeTaskRequest.parse(message.data ?: return@addWebMessageListener) ?: return@addWebMessageListener
                val receivedAt = SystemClock.elapsedRealtime()
                runOnUiThread { handleNativeTaskRequest(request, receivedAt) }
            }
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(webView, "saleslySession", setOf("https://salesly.com.br")) {
                    _, message, sourceOrigin, isMainFrame, _ ->
                if (!isMainFrame || sourceOrigin.toString() != "https://salesly.com.br") return@addWebMessageListener
                val command = runCatching { JSONObject(message.data ?: "").optString("action") }.getOrNull()
                val version = runCatching { JSONObject(message.data ?: "").optInt("version") }.getOrNull()
                if (version != 1) return@addWebMessageListener
                runOnUiThread {
                    when (command) {
                        "sync" -> {
                            importWebSession(force = true)
                            openPendingPush()
                        }
                        "logout" -> clearNativeTaskSession()
                    }
                }
            }
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(webView, "saleslyPush", setOf("https://salesly.com.br")) {
                    _, message, sourceOrigin, isMainFrame, _ ->
                if (isMainFrame && sourceOrigin.toString() == "https://salesly.com.br" &&
                    message.data == "register") {
                    requestPushRegistration()
                }
            }
        }
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return routeNavigation(request.url)
            }

            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                return routeNavigation(Uri.parse(url))
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                updateSystemAppearance(url)
                pushPageReady = false
                mainFrameFailed = false
                loading.visibility = if (nativeScreen == "web" || nativeScreen == "loading") View.VISIBLE else View.GONE
                error.visibility = View.GONE
                if (!entryResolved && Uri.parse(url).path == "/login" && isInternal(Uri.parse(url))) {
                    finishEntryResolution(false)
                }
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                updateSystemAppearance(url)
                if (pushWebPath != Uri.parse(url).path) pushWebPath = null
                if (nativeScreen == "web" && isInternal(Uri.parse(url)) && Uri.parse(url).path == "/cadastro") startNativeSignup()
                checkWebIdentity(url)
                if (isPanelPath(Uri.parse(url).path)) importWebSession()
                // React Router changes /mobile to /login or /app without a new page load.
                if (!entryResolved && isInternal(Uri.parse(url))) {
                    when {
                        Uri.parse(url).path == "/login" -> finishEntryResolution(false)
                        isPanelPath(Uri.parse(url).path) -> finishEntryResolution(true)
                    }
                }
                openPendingPush()
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (!mainFrameFailed) showContent()
                if (!isInternal(Uri.parse(url))) return
                view.evaluateJavascript(NativeAppearance.observerScript, null)
                checkWebIdentity(url)
                if (Uri.parse(url).path == "/mobile" || isPanelPath(Uri.parse(url).path))
                    importWebSession()
                pendingSession?.let { session ->
                    if (mainFrameFailed) return
                    val script = "(function(){if(location.origin==='https://salesly.com.br'){localStorage.setItem('salesly:tokens',${JSONObject.quote(session.tokens.toString())});localStorage.setItem('salesly:user',${JSONObject.quote(session.user.toString())});return true;}return false;})()"
                    view.evaluateJavascript(script) { result ->
                        if (pendingSession !== session) return@evaluateJavascript
                        if (result == "true") {
                            pendingSession = null
                            flowPrefs.edit().remove("connections_entry_pending").apply()
                            entryResolved = true
                            nativeScreen = "web"
                            updateNativeVisibility()
                            view.loadUrl(startUrl)
                        } else {
                            showNetworkError()
                        }
                    }
                    return
                }
                if (!entryResolved) resolveEntry(url)
                pushPageReady = !mainFrameFailed && view.progress == 100
                openPendingPush()
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                webError: WebResourceError
            ) {
                if (request.isForMainFrame) showNetworkError()
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message
            ): Boolean {
                closePopup()
                val popup = WebView(this@MainActivity)
                activePopup = popup
                popup.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        handlePopupUrl(request.url)
                        return true
                    }

                    @Suppress("DEPRECATION")
                    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                        handlePopupUrl(Uri.parse(url))
                        return true
                    }

                    override fun onPageStarted(
                        view: WebView,
                        url: String,
                        favicon: android.graphics.Bitmap?
                    ) {
                        // Some WebView versions deliver a popup URL only here.
                        handlePopupUrl(Uri.parse(url))
                    }
                }
                val transport = resultMsg.obj as WebView.WebViewTransport
                transport.webView = popup
                resultMsg.sendToTarget()
                return true
            }
        }
    }

    private fun checkWebIdentity(url: String, onChecked: (() -> Unit)? = null) {
        if (nativeScreen == "connections" || pendingSession != null) return
        webUserMatches = false
        val check = ++identityCheck
        val uri = Uri.parse(url)
        if (!isInternal(uri)) { webUserMatches = false; return }
        if ((uri.path == "/login" || uri.path == "/logout") && pendingSession == null) {
            clearNativeTaskSession()
            return
        }
        if (!nativeSessionReady) { onChecked?.invoke(); return }
        // Compare public identity fields only. No credential crosses the bridge.
        val user = taskSession.read()?.first
        val expectedId = JSONObject.quote(user?.optString("id").orEmpty())
        val expectedRole = JSONObject.quote(user?.optString("role").orEmpty())
        val expectedTenant = JSONObject.quote(user?.optString("tenantId")?.takeUnless { it == "null" }.orEmpty())
        val expectedConsultant = JSONObject.quote(user?.optString("consultantId").orEmpty())
        val script = "(function(){try{var u=JSON.parse(localStorage.getItem('salesly:user')||'null');return !!u&&u.id===$expectedId&&u.role===$expectedRole&&(u.tenantId||'')===$expectedTenant&&u.consultantId===$expectedConsultant}catch(e){return false}})()"
        webView.evaluateJavascript(script) { result ->
            if (check != identityCheck) return@evaluateJavascript
            webUserMatches = result == "true" && nativeSessionReady
            if (nativeSessionReady && result != "true") {
                clearNativeTaskSession()
                if (isPanelPath(uri.path)) importWebSession()
            }
            if (!webUserMatches && nativeScreen == "tasks") {
                nativeScreen = "web"; updateNativeVisibility()
            }
            if (!webUserMatches) { taskViewModel = null; resetSaleteSession(); taskRequests.clear() }
            if (webUserMatches) signalNativeSessionReady()
            updateWebNavigation()
            if (webUserMatches) openPendingOverdueTask()
            onChecked?.invoke()
            if (webUserMatches) openCurrentWebTaskRoute()
        }
    }

    private fun handleNativeTaskRequest(request: NativeTaskRequest, receivedAt: Long) {
        val deadline = receivedAt + 1200L
        if (nativeScreen != "web" || pendingNativeDeepLink != null || pendingPushData != null || isPushWebRoute() || webView.url?.let { isInternal(Uri.parse(it)) } != true || !taskRequests.accept(request)) return
        if (!nativeSessionReady || !webUserMatches) {
            pendingNativeRequest = request to deadline
            importWebSession()
            return
        }
        checkWebIdentity(webView.url ?: return) {
            if (webUserMatches && nativeScreen == "web" && pendingPushData == null &&
                !isPushWebRoute() && SystemClock.elapsedRealtime() < deadline)
                openNativeTaskAndAck(request)
        }
    }

    private fun openNativeTaskAndAck(request: NativeTaskRequest) {
        if (!openNativeTask(request)) return
        webView.evaluateJavascript(
            "window.dispatchEvent(new CustomEvent('salesly:native-tasks-ack', { detail: { requestId: ${JSONObject.quote(request.requestId)} } }));",
            null
        )
    }

    private fun openNativeTask(request: NativeTaskRequest, returnToWeb: Boolean = hasWebContextForTasks()): Boolean {
        val consultantId = taskSession.read()?.first?.optString("consultantId") ?: return false
        val vm = taskViewModel ?: createTasksViewModel()
        creatingTask = false
        nativeTasksReturnToWeb = returnToWeb
        nativeSection = "tasks"
        nativeScreen = "tasks"
        updateNativeVisibility()
        if (request.taskId == null) vm.openList() else vm.openDetail(request.taskId)
        return true
    }

    private fun createTasksViewModel(): TasksViewModel {
        val user = taskSession.read()?.first ?: JSONObject()
        return TasksViewModel(taskRepository, user.optString("consultantId"), user.optString("role"), user.optString("tenantId")) { nextUser, nextTokens, done ->
            if (webView.url?.let { isInternal(Uri.parse(it)) } != true) {
                done(false)
            } else {
                val script = "(function(){try{if(location.origin!=='https://salesly.com.br')return false;localStorage.setItem('salesly:user',${JSONObject.quote(nextUser.toString())});localStorage.setItem('salesly:tokens',${JSONObject.quote(nextTokens.toString())});return true}catch(e){return false}})()"
                webView.evaluateJavascript(script) { result ->
                    if (result == "true") {
                        taskSession.save(nextUser, nextTokens)
                        nativeIdentityVersion++
                        identityCheck++
                        nativeSessionReady = true
                        webUserMatches = true
                        resetSaleteSession()
                        webView.loadUrl("https://salesly.com.br/app/company-home")
                        done(true)
                    } else done(false)
                }
            }
        }.also { taskViewModel = it; it.loadSelectors() }
    }

    private fun openNativeSalete(): Boolean {
        if (!nativeSessionReady || !webUserMatches || !taskSession.eligible()) {
            importWebSession()
            return false
        }
        if (taskViewModel == null) createTasksViewModel()
        if (nativeScreen != "tasks") {
            nativeTasksReturnToWeb = hasWebContextForTasks()
            saleteReturnToWeb = true
        }
        nativeSection = "salete"
        nativeScreen = "tasks"
        updateNativeVisibility()
        return true
    }

    private fun closeNativeSalete() {
        nativeSection = "tasks"
        if (saleteReturnToWeb) {
            saleteReturnToWeb = false
            nativeScreen = "web"
            updateNativeVisibility()
        }
    }

    private fun importWebSession(force: Boolean = false) {
        if (nativeScreen == "connections" || pendingSession != null) return
        if (importingWebSession) { if (force) webSessionSyncPending = true; return }
        if (nativeSessionReady && webUserMatches && !force) return
        if (webView.url?.let { isInternal(Uri.parse(it)) } != true) return
        importingWebSession = true
        val generation = ++importGeneration
        val script = "(function(){try{if(location.origin!=='https://salesly.com.br')return null;var u=JSON.parse(localStorage.getItem('salesly:user')||'null');var t=JSON.parse(localStorage.getItem('salesly:tokens')||'null');return u&&t?JSON.stringify({user:u,tokens:t}):null}catch(e){return null}})()"
        webView.evaluateJavascript(script) { result ->
            val snapshot = WebSessionSnapshot.fromJavascriptResult(result)
            if (generation != importGeneration) return@evaluateJavascript
            if (snapshot == null) { clearNativeTaskSession(); return@evaluateJavascript }
            val previousUser = taskSession.read()?.first
            if (previousUser != null && !snapshot.matches(previousUser)) {
                resetWhatsAppPrompt()
                taskViewModel = null
                resetSaleteSession()
                taskRequests.clear()
                pendingNativeRequest = null
                if (nativeScreen == "tasks") { nativeScreen = "web"; updateNativeVisibility() }
            }
            if (runCatching { taskSession.save(snapshot.user, snapshot.tokens) }.isFailure) {
                finishWebSessionImport(generation)
                return@evaluateJavascript
            }
            nativeSessionReady = false
            Thread {
                val userResult = runCatching { taskRepository.currentUser() }
                runOnUiThread {
                    if (generation != importGeneration) { finishWebSessionImport(generation); return@runOnUiThread }
                    val serverUser = userResult.getOrNull()
                    val persisted = taskSession.read()
                    if (serverUser == null || !snapshot.matches(serverUser) || persisted == null) {
                        val failure = userResult.exceptionOrNull()
                        if (serverUser != null || failure is TaskHttpException && failure.status in setOf(401, 403))
                            taskSession.clear()
                        nativeSessionReady = false
                        webUserMatches = false
                        finishWebSessionImport(generation)
                        return@runOnUiThread
                    }
                    val expectedRefresh = JSONObject.quote(persisted.second.optString("refreshToken"))
                    val expectedId = JSONObject.quote(serverUser.optString("id"))
                    val expectedRole = JSONObject.quote(serverUser.optString("role"))
                    val expectedTenant = JSONObject.quote(serverUser.optString("tenantId").takeUnless { it == "null" }.orEmpty())
                    val expectedConsultant = JSONObject.quote(serverUser.optString("consultantId"))
                    val verify = "(function(){try{if(location.origin!=='https://salesly.com.br')return false;var u=JSON.parse(localStorage.getItem('salesly:user')||'null');var t=JSON.parse(localStorage.getItem('salesly:tokens')||'null');return !!u&&!!t&&u.id===$expectedId&&u.role===$expectedRole&&(u.tenantId||'')===$expectedTenant&&u.consultantId===$expectedConsultant&&t.refreshToken===$expectedRefresh}catch(e){return false}})()"
                    webView.evaluateJavascript(verify) { matches ->
                        if (generation != importGeneration) { finishWebSessionImport(generation); return@evaluateJavascript }
                        nativeSessionReady = matches == "true"
                        webUserMatches = nativeSessionReady
                        if (nativeSessionReady) {
                            signalNativeSessionReady()
                            updateWebNavigation()
                            openPendingOverdueTask()
                            val pending = pendingNativeRequest
                            pendingNativeRequest = null
                            if (pending != null && nativeScreen == "web" &&
                                webView.url?.let {
                                    val uri = Uri.parse(it)
                                    uri.getQueryParameter("web") != "1" &&
                                        uri.path == if (pending.first.taskId == null) "/app/tasks" else "/app/tasks/${pending.first.taskId}"
                                } == true
                            ) {
                                if (SystemClock.elapsedRealtime() < pending.second)
                                    openNativeTaskAndAck(pending.first)
                                // The page has already fallen back. Open the verified native
                                // entry without sending an ACK after the protocol deadline.
                                else openNativeTask(pending.first)
                            }
                            openCurrentWebTaskRoute()
                        } else {
                            taskSession.clear()
                            taskViewModel = null
                            resetSaleteSession()
                        }
                        finishWebSessionImport(generation)
                    }
                }
            }.start()
        }
    }

    private fun finishWebSessionImport(generation: Int) {
        if (generation != importGeneration) return
        importingWebSession = false
        if (webSessionSyncPending) {
            webSessionSyncPending = false
            importWebSession(force = true)
        }
    }

    private fun signalNativeSessionReady() {
        if (webView.url?.let { isInternal(Uri.parse(it)) } != true) return
        webView.evaluateJavascript("window.__saleslyNativeTasksReady=true;window.dispatchEvent(new Event('salesly:native-session-ready'));", null)
        openPendingNativeDeepLink()
        openPendingPush()
        maybeOfferWhatsAppConnection()
    }

    private fun whatsAppPromptAccount(): Pair<String, String>? {
        if (!nativeSessionReady || !webUserMatches || nativeScreen !in setOf("web", "tasks")) return null
        val uri = webView.url?.let(Uri::parse) ?: return null
        if (!isInternal(uri) || !isPanelPath(uri.path) || uri.path == whatsAppSettingsPath) return null
        val user = taskSession.read()?.first ?: return null
        return user.optString("id") to user.optString("tenantId")
    }

    private fun maybeOfferWhatsAppConnection() {
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
            whatsAppStatusCheck?.isActive == true || whatsAppDialog?.isShowing == true) return
        val account = whatsAppPromptAccount() ?: return
        if (recreationMarker.whatsAppCheckedFor == account) return

        whatsAppStatusCheck = lifecycleScope.launch {
            val status = try {
                withContext(Dispatchers.IO) { taskRepository.whatsAppStatus() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return@launch
            }
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
                whatsAppPromptAccount() != account) return@launch
            when (status) {
                "connected" -> recreationMarker.whatsAppCheckedFor = account
                "disconnected", "connecting", "reconnect_required" -> {
                    recreationMarker.whatsAppCheckedFor = account
                    whatsAppDialog = AlertDialog.Builder(this@MainActivity)
                        .setTitle("WhatsApp ainda não conectado")
                        .setMessage("Quer conectar o WhatsApp agora? Você também pode fazer isso depois em Configurações.")
                        .setNegativeButton("Agora não", null)
                        .setPositiveButton("Conectar WhatsApp") { _, _ -> openWhatsAppSettings() }
                        .show()
                }
            }
        }
    }

    private fun openWhatsAppSettings() {
        if (nativeScreen == "tasks") webReturnToTasksIndex = webView.copyBackForwardList().currentIndex
        nativeScreen = "web"
        updateNativeVisibility()
        webView.loadUrl("https://$host$whatsAppSettingsPath")
    }

    private fun openPendingNativeDeepLink(): Boolean {
        val path = pendingNativeDeepLink ?: return false
        if (!entryResolved || !nativeSessionReady || !webUserMatches || nativeScreen in setOf("connections", "signup", "onboarding"))
            return false
        pendingNativeDeepLink = null
        if (path == "/app/connections") {
            openWhatsAppSettings()
            return true
        }
        if (!taskSession.eligible()) {
            nativeScreen = "web"
            updateNativeVisibility()
            webView.loadUrl("https://salesly.com.br$path")
            return true
        }
        return when (path) {
            "/app/salete" -> {
                creatingTask = false
                openNativeSalete()
            }
            else -> {
                val taskId = path.takeIf { it.startsWith("/app/tasks/") }?.removePrefix("/app/tasks/")
                if (!openNativeTask(NativeTaskRequest(UUID.randomUUID().toString(), taskId))) return false
                if (taskId == null) taskViewModel?.setActivities(path == "/app/activities")
                if (path == "/app/new-task") {
                    taskViewModel?.beginCreate()
                    creatingTask = true
                }
                true
            }
        }
    }

    private fun openCurrentWebTaskRoute(): Boolean {
        if (nativeScreen != "web" || pendingPushData != null || isPushWebRoute() || !nativeSessionReady || !webUserMatches || !taskSession.eligible())
            return false
        val path = webView.url?.let(Uri::parse)?.let(::taskDeepLink) ?: return false
        val taskId = path.removePrefix("/app/tasks/").takeIf { path != "/app/tasks" }
        return openNativeTask(NativeTaskRequest(UUID.randomUUID().toString(), taskId))
    }

    private fun synchronizeWebTokens(previousRefreshToken: String, updatedTokens: JSONObject) {
        if (webView.url?.let { isInternal(Uri.parse(it)) } != true || previousRefreshToken.isBlank()) return
        val previous = JSONObject.quote(previousRefreshToken)
        val updated = JSONObject.quote(updatedTokens.toString())
        webView.evaluateJavascript("(function(){try{if(location.origin!=='https://salesly.com.br')return;var t=JSON.parse(localStorage.getItem('salesly:tokens')||'null');if(t&&t.refreshToken===$previous)localStorage.setItem('salesly:tokens',$updated)}catch(e){}})()", null)
    }

    private fun resetSaleteSession() {
        creatingTask = false
        saleteViewModel?.closeSession()
        saleteViewModel = null
        nativeSection = "tasks"
        saleteReturnToWeb = false
    }

    private fun resetWhatsAppPrompt() {
        whatsAppStatusCheck?.cancel()
        whatsAppStatusCheck = null
        whatsAppDialog?.dismiss()
        whatsAppDialog = null
        recreationMarker.whatsAppCheckedFor = null
    }

    private fun clearNativeTaskSession(clearStoredSession: Boolean = true) {
        resetWhatsAppPrompt()
        importGeneration++
        importingWebSession = false
        webSessionSyncPending = false
        pendingNativeRequest = null
        if (clearStoredSession) taskSession.clear()
        nativeSessionReady = false
        webUserMatches = false
        taskViewModel = null
        resetSaleteSession()
        taskRequests.clear()
        webReturnToTasksIndex = null
        nativeTasksReturnToWeb = false
        if (nativeScreen == "tasks") { nativeScreen = "web"; updateNativeVisibility() }
        if (webView.url?.let { isInternal(Uri.parse(it)) } == true)
            webView.evaluateJavascript("window.__saleslyNativeTasksReady=false;", null)
        updateWebNavigation()
    }

    private fun closeNativeTasks() {
        if (!nativeTasksReturnToWeb) { finish(); return }
        nativeTasksReturnToWeb = false
        nativeScreen = "web"
        updateNativeVisibility()
        val uri = webView.url?.let(Uri::parse)
        if (uri?.path?.startsWith("/app/tasks") == true && uri.getQueryParameter("web") != "1") {
            val history = webView.copyBackForwardList()
            val target = (history.currentIndex - 1 downTo 0).firstOrNull { index ->
                val previous = history.getItemAtIndex(index)?.url?.let(Uri::parse)
                isWebAreaOutsideTasks(previous)
            }
            if (target != null) webView.goBackOrForward(target - history.currentIndex)
            else { nativeScreen = "tasks"; updateNativeVisibility() }
        }
    }

    private fun isWebAreaOutsideTasks(uri: Uri?): Boolean =
        uri != null && isInternal(uri) && uri.path?.startsWith("/app/") == true &&
            uri.path?.startsWith("/app/tasks") != true

    private fun hasWebContextForTasks(): Boolean {
        val current = webView.url?.let(Uri::parse)
        if (isWebAreaOutsideTasks(current)) return true
        if (current?.path?.startsWith("/app/tasks") != true) return false
        val history = webView.copyBackForwardList()
        return (history.currentIndex - 1 downTo 0).any { index ->
            isWebAreaOutsideTasks(history.getItemAtIndex(index)?.url?.let(Uri::parse))
        }
    }

    private fun logoutFromNativeTasks() {
        clearNativeTaskSession()
        nativeScreen = "web"
        updateNativeVisibility()
        webView.evaluateJavascript(
            "(function(){if(location.origin==='https://salesly.com.br'){localStorage.removeItem('salesly:tokens');localStorage.removeItem('salesly:user');}})();",
            { webView.loadUrl(loginUrl) }
        )
    }

    private fun requestPushRegistration() {
        pushRegistrationRequested = true
        if (!hasNotificationPermission()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            registerForPush()
        }
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun registerForPush() {
        // register() refreshes the FCM registration and delivers the FID via onRegistered().
        FirebaseMessaging.getInstance().register()
        PushInstallation.current(this)?.let(::publishPushRegistration)
    }

    private fun publishPushRegistration(installationId: String) {
        if (!pushRegistrationRequested || !hasNotificationPermission() ||
            webView.url?.let { isInternal(Uri.parse(it)) } != true) return
        val detail = JSONObject().put("platform", "android").put("installationId", installationId)
        webView.evaluateJavascript(
            "window.dispatchEvent(new CustomEvent('salesly:native-push-registration', { detail: ${detail} }))",
            null
        )
    }

    override fun onStart() {
        super.onStart()
        PushInstallation.listener = ::publishPushRegistration
        PushInstallation.current(this)?.let(::publishPushRegistration)
    }

    override fun onStop() {
        PushInstallation.listener = null
        super.onStop()
    }

    override fun onPause() {
        if (pendingOAuth != null) oauthWasBackgrounded = true
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        val request = pendingOAuth ?: return
        if (!oauthWasBackgrounded) return
        pendingOAuth = null
        oauthWasBackgrounded = false
        // Resuming is neither consent nor cancellation. The authenticated API remains authoritative.
        if (request.matchesDocument(webView.url)) publishOAuthResult(request.requestId, "returned")
    }

    private fun publishOAuthResult(requestId: String, status: String) {
        val detail = JSONObject().put("requestId", requestId).put("status", status)
        webView.evaluateJavascript(
            "if(location.origin==='https://salesly.com.br'){window.dispatchEvent(new CustomEvent('salesly:native-oauth-result',{detail:$detail}));}",
            null
        )
    }

    private fun openMetaAuthorization(request: NativeMetaOAuthRequest) {
        if (pendingOAuth != null) {
            publishOAuthResult(request.requestId, "failed")
            return
        }
        // Pin OAuth to a browser so Instagram/Facebook app links cannot swallow the authorization URL.
        val browserPackage = CustomTabsClient.getPackageName(this, null)
            ?: packageManager.resolveActivity(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER), 0
            )?.activityInfo?.packageName?.takeUnless { it == "android" || it == packageName }
        if (browserPackage == null) {
            publishOAuthResult(request.requestId, "failed")
            return
        }
        val browser = CustomTabsIntent.Builder().setShowTitle(true).build()
        browser.intent.setPackage(browserPackage)
        pendingOAuth = request
        oauthWasBackgrounded = false
        try {
            browser.launchUrl(this, Uri.parse(request.authorizationUrl))
            publishOAuthResult(request.requestId, "opened")
        } catch (_: ActivityNotFoundException) {
            pendingOAuth = null
            publishOAuthResult(request.requestId, "failed")
        } catch (_: SecurityException) {
            pendingOAuth = null
            publishOAuthResult(request.requestId, "failed")
        }
    }

    private fun handlePopupUrl(uri: Uri) {
        if (uri.toString() == "about:blank") return
        val popup = activePopup ?: return
        activePopup = null // Consume the popup URL only once.
        if (isSignupDestination(uri)) {
            startNativeSignup()
        } else if (isInternal(uri)) {
            webView.loadUrl(uri.toString())
        } else {
            routeNavigation(uri)
        }
        webView.post {
            popup.stopLoading()
            popup.destroy()
        }
    }

    /** Returns true when WebView must not load the URL itself. */
    private fun routeNavigation(uri: Uri): Boolean {
        if (isSignupDestination(uri)) {
            runOnUiThread { startNativeSignup() }
            return true
        }
        if (isInternal(uri)) return false
        when (uri.scheme?.lowercase()) {
            "https" -> {
                if (uri.host.equals("wa.me", ignoreCase = true)) openWhatsApp(uri)
                else openExternal(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
            }
            "intent" -> openIntentLink(uri)
            "tel", "mailto", "sms", "smsto", "whatsapp" ->
                openExternal(Intent(Intent.ACTION_VIEW, uri))
            // Block HTTP, file, content, javascript and unknown schemes.
        }
        return true
    }

    private fun isPanelPath(path: String?): Boolean = path == "/app" || path?.startsWith("/app/") == true

    private fun isInternal(uri: Uri): Boolean =
        uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals(host, ignoreCase = true)

    private fun isSignupDestination(uri: Uri): Boolean = isInternal(uri) &&
        (uri.path == "/cadastro" ||
            (uri.path == "/" && uri.fragment == "planos" && webView.url?.let(Uri::parse)?.path == "/login"))

    private fun openWhatsApp(uri: Uri) {
        val link = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        if (openExternal(Intent(link).setPackage("com.whatsapp"))) return
        if (openExternal(Intent(link).setPackage("com.whatsapp.w4b"))) return
        openExternal(link)
    }

    private fun openIntentLink(uri: Uri) {
        try {
            val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
            intent.addCategory(Intent.CATEGORY_BROWSABLE)
            intent.component = null
            intent.selector = null
            if (!openExternal(intent)) {
                val fallback = intent.getStringExtra("browser_fallback_url")?.let(Uri::parse)
                if (fallback?.scheme.equals("https", ignoreCase = true)) {
                    openExternal(Intent(Intent.ACTION_VIEW, fallback).addCategory(Intent.CATEGORY_BROWSABLE))
                }
            }
        } catch (_: Exception) {
            // Malformed or unsupported intent URL: keep Salesly visible.
        }
    }

    private fun openExternal(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun isExitPage(uri: Uri?): Boolean {
        if (uri == null || !isInternal(uri)) return true
        return uri.path in listOf("/", "/mobile", "/login")
    }

    private fun hasUsefulBackEntry(): Boolean {
        val list = webView.copyBackForwardList()
        if (list.currentIndex < 1) return false
        val previous = list.getItemAtIndex(list.currentIndex - 1)?.url?.let(Uri::parse)
        return !isExitPage(previous)
    }

    private fun loadEntry() {
        if (!hasInternetNetwork()) {
            showNetworkError()
            if (!entryResolved && pendingNativeDeepLink == null && (flowPrefs.getBoolean("signup_pending", false) || !flowPrefs.getBoolean("onboarding_completed", false))) {
                entryResolved = true
                nativeScreen = if (flowPrefs.getBoolean("signup_pending", false)) "signup" else "onboarding"
                updateNativeVisibility()
            } else if (!entryResolved) {
                nativeScreen = "web"
                updateNativeVisibility()
            }
            return
        }
        mainFrameFailed = false
        error.visibility = View.GONE
        loading.visibility = View.VISIBLE
        webView.loadUrl(startUrl)
    }

    private fun resolveEntry(url: String) {
        if (entryResolved || !isInternal(Uri.parse(url))) return
        if (Uri.parse(webView.url ?: url).path == "/login") {
            finishEntryResolution(false)
            return
        }
        webView.evaluateJavascript("(function(){try{return !!localStorage.getItem('salesly:tokens')}catch(e){return false}})()") { hasTokens ->
            if (entryResolved) return@evaluateJavascript
            val path = Uri.parse(webView.url ?: url).path
            finishEntryResolution(isPanelPath(path) ||
                (hasTokens == "true" && path != "/login"))
        }
    }

    private fun finishEntryResolution(active: Boolean) {
        if (entryResolved) return
        entryResolved = true
        if (active) flowPrefs.edit().putBoolean("onboarding_completed", true)
            .putBoolean("signup_pending", false).apply()
        nativeScreen = when {
            active || pendingNativeDeepLink != null || pendingPushData != null || overdueTaskOpen.pendingId != null -> "web"
            flowPrefs.getBoolean("signup_pending", false) -> "signup"
            flowPrefs.getBoolean("onboarding_completed", false) -> "web"
            else -> "onboarding"
        }
        updateNativeVisibility()
        openPendingPush()
        if (active) openPendingNativeDeepLink()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receivePushTap(intent)
        intent.dataString?.let(NativeDeepLink::path)?.let(::receiveDeepLink)
    }

    private fun receiveDeepLink(path: String) {
        when (path) {
            "/login" -> {
                pendingNativeDeepLink = null
                openWebLogin()
            }
            "/cadastro", "/onboarding" -> {
                pendingNativeDeepLink = null
                entryResolved = true
                if (path == "/onboarding") {
                    nativeScreen = "onboarding"
                    updateNativeVisibility()
                } else if (flowPrefs.getBoolean("signup_pending", false)) {
                    nativeScreen = "signup"
                    updateNativeVisibility()
                } else startNativeSignup()
            }
            else -> {
                pendingNativeDeepLink = path
                if (nativeScreen in setOf("onboarding", "signup")) openWebLogin()
                if (!openPendingNativeDeepLink() && entryResolved && nativeScreen == "web") {
                    val current = webView.url?.let(Uri::parse)
                    if (isPanelPath(current?.path)) importWebSession()
                    else if (current?.path != "/login" && current?.path != "/mobile") loadEntry()
                }
            }
        }
    }

    private fun receivePushTap(source: Intent?, restoring: Boolean = false) {
        source ?: return
        if (!source.hasExtra("saleslyPushTap") && !source.hasExtra("google.message_id") &&
            PushDestination.keys.none(source::hasExtra)) return
        val id = source.getStringExtra("google.message_id")
            ?: source.action?.takeIf { it.startsWith("com.br.salesly.PUSH_TAP.") }
        if (source.getBooleanExtra("saleslyPushConsumed", false) ||
            (id != null && id == lastPushId) || (restoring && id == null)) return
        lastPushId = id
        val data = Bundle()
        PushDestination.keys.forEach { key ->
            if (source.hasExtra(key)) data.putString(key, source.getStringExtra(key))
            source.removeExtra(key)
        }
        source.putExtra("saleslyPushConsumed", true)
        val destination = pushDestination(data)
        pendingPushData = data.takeUnless { destination is PushDestination.OverdueTask }
        if (destination is PushDestination.OverdueTask) receiveOverdueTask(destination.id)
        else openPendingPush()
    }

    private fun pushDestination(data: Bundle): PushDestination =
        PushDestination.from(PushDestination.keys.associateWith(data::getString)) {
            NativeDeepLink.path(it.toString())?.takeIf(::isPanelPath)
        }

    private fun isPushWebRoute(): Boolean =
        pushWebPath != null && pushWebPath == webView.url?.let(Uri::parse)?.path

    private fun openPendingPush() {
        val data = pendingPushData ?: return
        if (!entryResolved || !pushPageReady || checkingPushSession || pendingSession != null ||
            nativeScreen == "connections") return
        val url = webView.url ?: return
        val uri = Uri.parse(url)
        if (!isInternal(uri)) return
        val onPanel = isPanelPath(uri.path)
        val destination = pushDestination(data)
        if (destination == PushDestination.Home) {
            pendingPushData = null
            openPushWeb(startUrl)
        } else if (uri.path == "/login") {
            nativeScreen = "web"
            updateNativeVisibility()
        } else if (onPanel) {
            when (destination) {
                is PushDestination.Native -> {
                    if (!nativeSessionReady || !webUserMatches) return
                    pendingPushData = null
                    if (!taskSession.eligible()) {
                        openPushWeb(startUrl)
                        return
                    }
                    pendingNativeDeepLink = destination.path
                    if (!openPendingNativeDeepLink()) {
                        pendingNativeDeepLink = null
                        openPushWeb(startUrl)
                    }
                }
                is PushDestination.Web -> {
                    checkingPushSession = true
                    webView.evaluateJavascript(
                        "location.origin === 'https://salesly.com.br' && !!localStorage.getItem('salesly:user') && !!localStorage.getItem('salesly:tokens')"
                    ) { ready ->
                        checkingPushSession = false
                        if (pendingPushData !== data || webView.url != url || !pushPageReady) {
                            openPendingPush()
                        } else if (ready == "true") {
                            pendingPushData = null
                            openPushWeb(destination.url)
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    private fun openPushWeb(url: String) {
        pushWebPath = Uri.parse(url).path
        pendingNativeRequest = null
        pushPageReady = false
        nativeScreen = "web"
        updateNativeVisibility()
        webView.loadUrl(url)
    }

    private fun receiveOverdueTask(id: String) {
        if (!overdueTaskOpen.receive(id)) return
        overduePrefs.edit().putString("task_id", id).apply()
        if (::webView.isInitialized) {
            if (webView.url?.let { Uri.parse(it).path } == "/login" && nativeScreen in setOf("onboarding", "signup")) {
                nativeScreen = "web"
                updateNativeVisibility()
            }
            if (nativeSessionReady && webUserMatches) {
                webView.url?.let { checkWebIdentity(it) { openPendingOverdueTask() } }
            } else importWebSession()
        }
    }

    private fun openPendingOverdueTask() {
        val id = overdueTaskOpen.takeIfReady(nativeSessionReady && webUserMatches &&
            ::webView.isInitialized && webView.url?.let { isInternal(Uri.parse(it)) } == true) ?: return
        val userId = taskSession.userId()
        Thread {
            val result = runCatching { taskRepository.get(id) }
            runOnUiThread {
                val unauthorized = (result.exceptionOrNull() as? TaskHttpException)?.status == 401
                if (unauthorized) {
                    overdueTaskOpen.complete(id, keepPending = true)
                    clearNativeTaskSession()
                    nativeScreen = "web"
                    updateNativeVisibility()
                    webView.loadUrl(loginUrl)
                    return@runOnUiThread
                }
                if (!nativeSessionReady || !webUserMatches || userId == null || taskSession.userId() != userId) {
                    overdueTaskOpen.complete(id, keepPending = true)
                    return@runOnUiThread
                }
                result.onSuccess { task ->
                    overdueTaskOpen.complete(id)
                    overduePrefs.edit().remove("task_id").apply()
                    val consultantId = taskSession.read()?.first?.optString("consultantId")
                    if (consultantId != null) {
                        val vm = taskViewModel ?: createTasksViewModel()
                        nativeTasksReturnToWeb = hasWebContextForTasks()
                        vm.openLoadedDetail(task)
                        nativeScreen = "tasks"
                        updateNativeVisibility()
                    }
                }.onFailure { failure ->
                    overdueTaskOpen.complete(id)
                    overduePrefs.edit().remove("task_id").apply()
                    val message = when ((failure as? TaskHttpException)?.status) {
                        404 -> "Esta tarefa não está mais disponível."
                        403 -> "Você não tem acesso a esta tarefa."
                        else -> "Não foi possível carregar a tarefa. Verifique sua conexão e tente novamente."
                    }
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    openNativeTask(NativeTaskRequest(UUID.randomUUID().toString(), null))
                }
            }
        }.start()
    }

    private fun taskDeepLink(uri: Uri?): String? {
        if (uri == null || !isInternal(uri)) return null
        return uri.encodedPath?.takeIf(NativeDeepLink::isTasksPath)
    }

    private fun openWebLogin() {
        pendingSession = null
        flowPrefs.edit().remove("connections_pending").remove("connections_entry_pending").apply()
        entryResolved = true
        nativeScreen = "web"
        updateNativeVisibility()
        webView.loadUrl(loginUrl)
    }

    private fun startNativeSignup() {
        draft.step = 0
        draft.save()
        flowPrefs.edit().putBoolean("signup_pending", true).apply()
        nativeScreen = "signup"
        updateNativeVisibility()
    }

    private fun updateSystemAppearance(url: String? = webView.url) {
        val onboarding = nativeScreen in setOf("onboarding", "signup", "connections")
        val dark = onboarding || (nativeDarkTheme && (nativeScreen == "tasks" ||
            url?.let { isInternal(Uri.parse(it)) && isPanelPath(Uri.parse(it).path) } == true))
        val background = if (dark) android.graphics.Color.rgb(16, 26, 34) else android.graphics.Color.WHITE
        findViewById<View>(R.id.root).setBackgroundColor(background)
        webView.setBackgroundColor(background)
        error.setBackgroundColor(background)
        (error as? android.view.ViewGroup)?.let { group ->
            for (index in 0 until group.childCount) {
                val child = group.getChildAt(index)
                if (child is TextView && child !is Button) child.setTextColor(
                    if (dark) android.graphics.Color.rgb(234, 243, 239) else android.graphics.Color.rgb(17, 33, 43))
            }
        }
        window.statusBarColor = if (dark) android.graphics.Color.rgb(16, 26, 34) else android.graphics.Color.WHITE
        window.navigationBarColor = if (onboarding) android.graphics.Color.rgb(10, 13, 26) else background
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    private fun updateNativeVisibility() {
        updateSystemAppearance()
        nativeFlow.visibility = if (nativeScreen == "web") View.GONE else View.VISIBLE
        resumeSignup.visibility = if (nativeScreen == "web" && flowPrefs.getBoolean("signup_pending", false)) View.VISIBLE else View.GONE
        if (nativeScreen == "onboarding" || nativeScreen == "signup" || nativeScreen == "connections" || nativeScreen == "tasks") {
            loading.visibility = View.GONE
            error.visibility = View.GONE
        }
        updateWebNavigation()
    }

    private fun updateWebNavigation() {
        if (!::webNavigation.isInitialized || !::webView.isInitialized) return
        val uri = webView.url?.let(Uri::parse)
        webNavigationPath = uri?.path.orEmpty()
        val visible = nativeScreen == "web" && nativeSessionReady && webUserMatches &&
            uri != null && isInternal(uri) && uri.path?.startsWith("/app/") == true
        webNavigation.visibility = if (visible) View.VISIBLE else View.GONE
        if (!visible) webMoreOpen = false
        updateWebViewBottomMargin()
    }

    private fun updateWebViewBottomMargin() {
        if (!::webNavigation.isInitialized || !::webView.isInitialized) return
        val params = webView.layoutParams as FrameLayout.LayoutParams
        val bottom = if (webNavigation.visibility == View.VISIBLE)
            webNavigation.height.takeIf { it > 0 } ?: (80 * resources.displayMetrics.density).toInt()
        else 0
        if (params.bottomMargin != bottom) {
            params.bottomMargin = bottom
            webView.layoutParams = params
        }
    }

    private fun finishConnectionsOnboarding() {
        if (nativeScreen != "connections") return
        val saved = taskSession.read()
        if (saved == null) {
            openWebLogin()
            return
        }
        flowPrefs.edit().remove("connections_pending").putBoolean("connections_entry_pending", true).apply()
        installSession(TrialSession(saved.first, saved.second))
    }

    private fun installSession(session: TrialSession) {
        clearNativeTaskSession(clearStoredSession = false)
        pendingSession = session
        nativeScreen = "loading"
        updateNativeVisibility()
        if (webView.url?.let { isInternal(Uri.parse(it)) } == true) {
            // Reload an HTTPS document on the Salesly origin before writing localStorage.
            webView.reload()
        } else loadEntry()
    }

    private fun hasInternetNetwork(): Boolean {
        val connectivity = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun showNetworkError() {
        mainFrameFailed = true
        loading.visibility = View.GONE
        error.visibility = if (nativeScreen == "onboarding" || nativeScreen == "signup") View.GONE else View.VISIBLE
    }

    private fun showContent() {
        loading.visibility = View.GONE
        error.visibility = View.GONE
    }

    private fun closePopup() {
        activePopup?.apply {
            stopLoading()
            destroy()
        }
        activePopup = null
    }

    class RecreationMarker : ViewModel() {
        var initialized = false
        var whatsAppCheckedFor: Pair<String, String>? = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pendingNativeDeepLink", pendingNativeDeepLink)
        outState.putBundle("pendingPushData", pendingPushData)
        outState.putString("lastPushId", lastPushId)
        outState.putString("pushWebPath", pushWebPath)
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        pendingOAuth = null
        whatsAppStatusCheck?.cancel()
        whatsAppDialog?.dismiss()
        draft.password = ""
        closePopup()
        webView.destroy()
        super.onDestroy()
    }
}
