package ru.labs.flightsearch.ui

import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding

class ResultHolder<B : ViewBinding>(val binding: B) : RecyclerView.ViewHolder(binding.root)
