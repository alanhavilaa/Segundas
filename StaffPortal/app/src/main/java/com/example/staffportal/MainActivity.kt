package com.example.staffportal

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.staffportal.ui.StaffPortalApp

class MainActivity : AppCompatActivity() {

    private val viewModel: AppViewModel by viewModels()
    private val logTag: String by lazy { getString(R.string.logcat_tag) }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        viewModel.currentLifecycleState = "onCreate()"
        Log.v(logTag, "MainActivity -> onCreate() ejecutado")
        Log.d(logTag, "Portal de Empleados inicializado correctamente")

        setContent {
            StaffPortalApp(viewModel = viewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.currentLifecycleState = "onStart()"
        Log.v(logTag, "MainActivity -> onStart() ejecutado")
    }

    override fun onResume() {
        super.onResume()
        viewModel.currentLifecycleState = "onResume()"
        Log.d(logTag, "MainActivity -> onResume() ejecutado (Interfaz activa)")
    }

    override fun onPause() {
        super.onPause()
        viewModel.currentLifecycleState = "onPause()"
        Log.d(logTag, "MainActivity -> onPause() ejecutado")
    }

    override fun onStop() {
        super.onStop()
        viewModel.currentLifecycleState = "onStop()"
        Log.v(logTag, "MainActivity -> onStop() ejecutado")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(logTag, "MainActivity -> onDestroy() ejecutado")
    }
}
