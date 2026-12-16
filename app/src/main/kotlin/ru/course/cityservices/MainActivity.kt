package ru.course.cityservices

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.course.cityservices.core.NOTICE_EXTRA
import ru.course.cityservices.core.REQUEST_EXTRA
import ru.course.cityservices.state.CityViewModel
import ru.course.cityservices.ui.theme.CityServicesTheme

class MainActivity : ComponentActivity() {
    private val model by viewModels<CityViewModel> { (application as CityApplication).container.factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openNotification(intent)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { model.poll() }
        }
        setContent { CityServicesTheme { CityServicesApp(model) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openNotification(intent)
    }

    private fun openNotification(source: Intent) {
        val id = source.getStringExtra(REQUEST_EXTRA) ?: return
        model.openNotification(id, source.getLongExtra(NOTICE_EXTRA, -1))
        source.removeExtra(REQUEST_EXTRA)
        source.removeExtra(NOTICE_EXTRA)
    }
}
