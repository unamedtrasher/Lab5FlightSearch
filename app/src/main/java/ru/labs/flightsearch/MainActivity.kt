package ru.labs.flightsearch

import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.Toast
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
import ru.labs.flightsearch.domain.Route
import ru.labs.flightsearch.ui.RouteAdapter
import ru.labs.flightsearch.ui.CatalogState
import ru.labs.flightsearch.ui.CatalogViewModel
import ru.labs.flightsearch.ui.ResultAdapter

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var model: CatalogViewModel
    private var submitted: String? = null
    private val cities get() = (application as FlightApplication).cities

    private val routes by lazy { RouteAdapter(cities::city, model::toggle) }
    private var lastSection: String? = null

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
            initializer {
                val app = application as FlightApplication
                CatalogViewModel(app.repository, app.history)
            }
        }
        model = ViewModelProvider(this, factory)[CatalogViewModel::class.java]
        binding.list.layoutManager = GridLayoutManager(this, resources.getInteger(R.integer.columns))
        setupSearch()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { model.state.collect(::render) }
                model.storageErrors.collect {
                    Toast.makeText(this@MainActivity, R.string.storage_error, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupSearch() = with(binding) {
        retry.setOnClickListener { model.retry() }
        listOf(empty.svo, empty.muc, empty.dub).forEach { button ->
            button.setOnClickListener { select(button.text.toString()) }
        }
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
            hideKeyboard()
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
        retry.isVisible = state is CatalogState.Error
        empty.root.isVisible = false
        status.isVisible = true
        count.isVisible = false
        if (state !is CatalogState.Departures && state !is CatalogState.Favorites) {
            lastSection = null
            list.isVisible = false
        }
        when (state) {
            CatalogState.Loading -> status.setText(R.string.loading)
            CatalogState.Error -> {
                heading.setText(R.string.airports)
                status.setText(R.string.error)
            }
            is CatalogState.Suggestions -> {
                if (state.query != model.text || submitWhenReady(state)) return@with
                heading.setText(R.string.airports)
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
                if (state.code != model.text) return@with
                if (query.text.toString() != state.code) {
                    query.setText(state.code)
                    query.setSelection(state.code.length)
                }
                heading.text = getString(R.string.directions, state.code)
                showRoutes(state.code, state.routes)
            }
            is CatalogState.Favorites -> {
                heading.setText(R.string.favorites)
                showRoutes("", state.routes)
            }
        }
    }

    private fun showRoutes(section: String, items: List<Route>) = with(binding) {
        val reset = lastSection != section
        lastSection = section
        count.text = items.size.toString()
        count.isVisible = true
        status.isVisible = items.isEmpty() && section.isNotEmpty()
        if (status.isVisible) status.setText(R.string.no_routes)
        empty.root.isVisible = items.isEmpty() && section.isEmpty()
        list.isVisible = items.isNotEmpty()
        if (list.adapter !== routes) list.adapter = routes
        routes.submitList(items) {
            if (reset && items.isNotEmpty()) list.scrollToPosition(0)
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
