package com.chuanyi.hyperdanmaku.hook

import android.util.Log
import com.chuanyi.hyperdanmaku.config.Config
import io.github.libxposed.api.XposedInterface.HookHandle
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.HotReloadingParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

class ModuleMain : XposedModule() {
    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName == Config.TARGET_PACKAGE) install(param.classLoader, emptyList())
    }

    override fun onHotReloading(param: HotReloadingParam) = true

    override fun onHotReloaded(param: HotReloadedParam) {
        val old = param.oldHookHandles
        val loader = old.firstOrNull()?.executable?.declaringClass?.classLoader ?: return
        install(loader, old)
    }

    /** Installs all hooks, atomically replacing those left by a previous module generation. */
    private fun install(loader: ClassLoader, old: List<HookHandle>) {
        val remaining = old.toMutableList()
        try {
            val hooks = BarrageHooks(loader, getRemotePreferences(Config.GROUP)) {
                log(Log.ERROR, TAG, "Failed to show a danmaku", it)
            }
            for (spec in hooks.specs()) {
                val previous = remaining.find { it.id == spec.id && it.executable == spec.target }
                if (previous != null) {
                    remaining -= previous
                    previous.replaceHook(spec.hooker)
                } else {
                    hook(spec.target).setId(spec.id).intercept(spec.hooker)
                }
            }
            log(Log.INFO, TAG, "Hooks installed")
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "Failed to install hooks, unsupported ${Config.TARGET_PACKAGE} version?", t)
        } finally {
            remaining.forEach { it.unhook() }
        }
    }

    private companion object {
        const val TAG = "HyperDanmaku"
    }
}
