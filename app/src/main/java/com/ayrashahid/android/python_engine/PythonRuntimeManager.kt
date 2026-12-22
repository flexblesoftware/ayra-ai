package com.ayrashahid.android.python_engine

import android.content.Context
import com.chaquo.python.PyException
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface PythonEngineState {
    data object Uninitialized : PythonEngineState
    data object Starting : PythonEngineState
    data class Ready(val pythonVersion: String, val skillsCount: Int) : PythonEngineState
    data class Failed(val errorMessage: String) : PythonEngineState
}

class PythonRuntimeManager(private val appContext: Context) {

    private val mutex = Mutex()
    private var bridgeModule: PyObject? = null

    private val _state = MutableStateFlow<PythonEngineState>(PythonEngineState.Uninitialized)
    val state: StateFlow<PythonEngineState> = _state.asStateFlow()

    suspend fun ensureStarted(): Result<PyObject> = withContext(Dispatchers.IO) {
        mutex.withLock {
            bridgeModule?.let { return@withLock Result.success(it) }
            _state.value = PythonEngineState.Starting
            try {
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(appContext))
                }
                val module = Python.getInstance().getModule("ayra.bridge")
                bridgeModule = module
                Result.success(module)
            } catch (e: PyException) {
                val msg = e.message ?: "Chaquopy Python exception during initialization."
                _state.value = PythonEngineState.Failed(msg)
                Result.failure(e)
            } catch (t: Throwable) {
                val msg = t.message ?: "Failed to start embedded Python runtime."
                _state.value = PythonEngineState.Failed(msg)
                Result.failure(t)
            }
        }
    }

    fun markReady(pythonVersion: String, skillsCount: Int) {
        _state.value = PythonEngineState.Ready(pythonVersion, skillsCount)
    }

    fun markFailed(message: String) {
        _state.value = PythonEngineState.Failed(message)
    }

    suspend fun callBridge(functionName: String, vararg args: Any?): Result<String> =
        withContext(Dispatchers.IO) {
            val module = ensureStarted().getOrElse { return@withContext Result.failure(it) }
            try {
                val output = module.callAttr(functionName, *args).toString()
                Result.success(output)
            } catch (e: PyException) {
                Result.failure(IllegalStateException("Python '$functionName' failed: ${e.message}", e))
            } catch (t: Throwable) {
                Result.failure(IllegalStateException("Bridge call '$functionName' failed: ${t.message}", t))
            }
        }
}
