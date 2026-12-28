package ru.labs.flightsearch

import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import ru.labs.flightsearch.databinding.ActivityMainBinding
import ru.labs.flightsearch.databinding.AirportItemBinding
import ru.labs.flightsearch.databinding.FlightItemBinding
import ru.labs.flightsearch.ui.CatalogState
import ru.labs.flightsearch.ui.CatalogViewModel
import ru.labs.flightsearch.ui.ResultAdapter

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var model: CatalogViewModel
    private var submitted: String? = null
    private val cities get() = (application as FlightApplication).cities

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            binding.title.isVisible = !insets.isVisible(WindowInsetsCompat.Type.ime())
            insets
        }
        val factory = viewModelFactory {
            initializer { CatalogViewModel((application as FlightApplication).repository) }
        }
        model = ViewModelProvider(this, factory)[CatalogViewModel::class.java]
        binding.list.layoutManager = GridLayoutManager(this, resources.getInteger(R.integer.columns))
        setupSearch()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect(::render)
            }
        }
    }

    private fun setupSearch() = with(binding) {
        query.setText(model.text)
        query.setSelection(query.length())
        clear.isVisible = model.text.isNotEmpty()
        query.doAfterTextChanged {
            val text = it.toString()
            clear.isVisible = text.isNotEmpty()
            submitted = null
            if (text != model.text) model.edit(text)
        }
        clear.setOnClickListener {
            query.text.clear()
            query.requestFocus()
        }
        query.setOnEditorActionListener { _, action, event ->
            val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
            if (action != EditorInfo.IME_ACTION_SEARCH && !enter) return@setOnEditorActionListener false
            hideKeyboard()
            if (model.text.isNotBlank()) {
                submitted = model.text
                val current = model.state.value
                if (current is CatalogState.Suggestions) submitWhenReady(current)
            }
            true
        }
    }

    private fun submitWhenReady(state: CatalogState.Suggestions): Boolean {
        if (state.query != submitted) return false
        submitted = null
        val exact = state.airports.find { it.code.equals(state.query.trim(), ignoreCase = true) }
        val airport = exact ?: state.airports.firstOrNull() ?: return false
        select(airport.code)
        return true
    }

    private fun hideKeyboard() {
        WindowCompat.getInsetsController(window, binding.query).hide(WindowInsetsCompat.Type.ime())
        binding.query.clearFocus()
    }

    private fun select(code: String) {
        model.select(code)
        binding.query.setText(code)
        binding.query.setSelection(code.length)
        hideKeyboard()
    }

    private fun render(state: CatalogState) = with(binding) {
        status.isVisible = true
        count.isVisible = false
        list.isVisible = false
        when (state) {
            CatalogState.Loading -> status.setText(R.string.loading)
            CatalogState.Error -> {
                heading.setText(R.string.airports)
                status.setText(R.string.error)
            }
            is CatalogState.Suggestions -> {
                if (state.query != model.text || submitWhenReady(state)) return@with
                heading.setText(if (state.query.isBlank()) R.string.popular else R.string.airports)
                if (state.airports.isEmpty()) {
                    heading.setText(R.string.not_found)
                    status.setText(R.string.check_code)
                } else {
                    showList(ResultAdapter(state.airports, AirportItemBinding::inflate) { option ->
                        code.text = option.code
                        city.text = cities.city(option.code)
                        name.text = option.name
                        root.setOnClickListener { select(option.code) }
                    })
                }
            }
            is CatalogState.Departures -> {
                heading.text = getString(R.string.directions, state.code)
                if (state.routes.isEmpty()) {
                    status.setText(R.string.no_routes)
                } else {
                    showList(ResultAdapter(state.routes, FlightItemBinding::inflate) { route ->
                        origin.text = route.departureCode
                        originCity.text = cities.city(route.departureCode)
                        originName.text = route.departureName
                        destination.text = route.arrivalCode
                        destinationCity.text = cities.city(route.arrivalCode)
                        destinationName.text = route.arrivalName
                        routeId.text = getString(R.string.route_id, route.id)
                    })
                }
            }
        }
    }

    private fun showList(adapter: RecyclerView.Adapter<*>) = with(binding) {
        status.isVisible = false
        count.isVisible = true
        count.text = adapter.itemCount.toString()
        list.adapter = adapter
        list.isVisible = true
    }
}
