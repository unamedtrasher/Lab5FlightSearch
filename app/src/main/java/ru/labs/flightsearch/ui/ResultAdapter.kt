package ru.labs.flightsearch.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding

class ResultAdapter<T, B : ViewBinding>(
    private val items: List<T>,
    private val inflate: (LayoutInflater, ViewGroup, Boolean) -> B,
    private val bindItem: B.(T) -> Unit
) : RecyclerView.Adapter<ResultHolder<B>>() {
    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ResultHolder(inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ResultHolder<B>, position: Int) {
        holder.binding.bindItem(items[position])
    }
}
