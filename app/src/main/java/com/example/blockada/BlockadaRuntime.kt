package com.example.blockada

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent

object BlockadaRuntime {
    private val ruleEngine = RuleEngine()
    private var sessionManager: SessionManager? = null
    private var overlayController: OverlayController? = null
    private var accessibilityService: AccessibilityService? = null
    private var lastHandledPackage: String? = null
    private var lastHandledAtMillis: Long = 0L
    private var lastForegroundPackage: String? = null

    fun attachAccessibilityService(service: AccessibilityService) {
        accessibilityService = service
    }

    fun detachAccessibilityService(service: AccessibilityService) {
        if (accessibilityService === service) {
            accessibilityService = null
        }
    }

    fun handleForegroundPackage(context: Context, packageName: String) {
        if (packageName == context.packageName) return
        lastForegroundPackage = packageName

        val appContext = context.applicationContext
        val store = RuleStore(appContext)
        if (!store.isMonitoringEnabled()) return

        val now = System.currentTimeMillis()
        if (packageName == lastHandledPackage && now - lastHandledAtMillis < 700L) return
        lastHandledPackage = packageName
        lastHandledAtMillis = now

        val sessions = sessionManager ?: SessionManager(appContext).also { sessionManager = it }
        val decision = ruleEngine.decide(packageName, store.findRule(packageName), sessions, nowMillis = now)
        val overlay = overlayController ?: OverlayController(appContext, sessions).also { overlayController = it }

        when (decision) {
            RuleDecision.Allow -> overlay.hide()
            is RuleDecision.Interrupt -> {
                if (!overlay.isShowingFor(packageName)) {
                    overlay.showInterrupt(decision.rule, decision.message)
                }
            }
            is RuleDecision.Block -> {
                if (overlay.isShowingFor(packageName)) return
                if (decision.rule.blockBehavior != BlockBehavior.OVERLAY) {
                    accessibilityService?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                }
                if (decision.rule.blockBehavior != BlockBehavior.LEAVE_APP) {
                    overlay.showBlock(decision.rule, decision.reason, decision.canOverride)
                } else {
                    lastForegroundPackage = null
                    appContext.startActivity(
                        Intent(appContext, BlockScreenActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            .putExtra(BlockScreenActivity.EXTRA_REASON, decision.reason)
                    )
                }
            }
        }
    }

    fun reevaluateLastForegroundPackage(context: Context) {
        val packageName = lastForegroundPackage ?: return
        handleForegroundPackage(context, packageName)
    }

    fun reevaluateIfStillForeground(context: Context, packageName: String) {
        if (lastForegroundPackage == packageName) {
            handleForegroundPackage(context, packageName)
        }
    }
}
