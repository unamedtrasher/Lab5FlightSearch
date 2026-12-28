package ru.labs.flightsearch.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import ru.labs.flightsearch.R
import ru.labs.flightsearch.databinding.FlightItemBinding
import ru.labs.flightsearch.domain.Route

class RouteAdapter(
    private val city: (String) -> String,
    private val toggle: (Route) -> Unit
) : ListAdapter<Route, ResultHolder<FlightItemBinding>>(object : DiffUtil.ItemCallback<Route>() {
    override fun areItemsTheSame(oldItem: Route, newItem: Route) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Route, newItem: Route) = oldItem == newItem
}) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ResultHolder(FlightItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ResultHolder<FlightItemBinding>, position: Int) {
        val route = getItem(position)
        with(holder.binding) {
            origin.text = route.departureCode
            originCity.text = city(route.departureCode)
            originName.text = route.departureName
            destination.text = route.arrivalCode
            destinationCity.text = city(route.arrivalCode)
            destinationName.text = route.arrivalName
            routeId.text = root.context.getString(R.string.route_id, route.id)
            heart.isSelected = route.isFavorite
            val label = if (route.isFavorite) R.string.remove_favorite else R.string.add_favorite
            heart.contentDescription = root.context.getString(label, route.id)
            heart.setOnClickListener { toggle(route) }
        }
    }
}
