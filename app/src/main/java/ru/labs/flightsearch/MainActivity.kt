package ru.labs.flightsearch

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import ru.labs.flightsearch.databinding.ActivityMainBinding
import ru.labs.flightsearch.ui.CatalogState
import ru.labs.flightsearch.ui.CatalogViewModel

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        val factory = viewModelFactory {
            initializer { CatalogViewModel((application as FlightApplication).repository) }
        }
        val model = ViewModelProvider(this, factory)[CatalogViewModel::class.java]
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect(::render)
            }
        }
    }

    private fun render(state: CatalogState) = with(binding) {
        content.isVisible = state is CatalogState.Ready
        status.isVisible = state !is CatalogState.Ready
        when (state) {
            CatalogState.Loading -> status.setText(R.string.loading)
            CatalogState.Error -> status.setText(R.string.error)
            is CatalogState.Ready -> {
                airports.text = state.stats.airports.toString()
                flights.text = state.stats.routes.toString()
                favorites.text = state.stats.favorites.toString()
                directions.text = getString(R.string.directions, state.code, state.routes.size)
                val route = state.routes.firstOrNull()
                ticket.isVisible = route != null
                if (route != null) {
                    origin.text = route.departureCode
                    destination.text = route.arrivalCode
                    originName.text = route.departureName
                    destinationName.text = route.arrivalName
                    routeId.text = getString(R.string.route_id, route.id)
                }
            }
        }
    }
}
