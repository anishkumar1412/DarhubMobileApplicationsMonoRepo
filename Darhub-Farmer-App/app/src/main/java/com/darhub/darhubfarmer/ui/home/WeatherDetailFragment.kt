package com.darhub.darhubfarmer.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.CurrentWeatherResponse
import com.darhub.darhubfarmer.data.network.ForecastItem
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import java.text.SimpleDateFormat
import java.util.*

class WeatherDetailFragment : Fragment(R.layout.fragment_weather_detail) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupObservers(view)
        
        // Use last known location or fallback to Rajkot if absolutely nothing exists
        val loc = appViewModel.lastLocation.value
        if (loc != null) {
            appViewModel.fetchWeather(loc.first, loc.second)
        } else {
            appViewModel.fetchWeather(22.3039, 70.8022)
        }
    }

    private fun setupObservers(view: View) {
        appViewModel.currentWeather.observe(viewLifecycleOwner) { weather ->
            weather?.let { updateCurrentWeatherUI(view, it) }
        }

        appViewModel.weatherForecast.observe(viewLifecycleOwner) { forecast ->
            forecast?.let {
                updateDailyForecast(view, it.list)
                updateHourlyForecast(view, it.list)
            }
        }
    }

    private fun updateCurrentWeatherUI(view: View, weather: CurrentWeatherResponse) {
        view.findViewById<TextView>(R.id.tvLocationName).text = weather.name // Exact City Name
        view.findViewById<TextView>(R.id.tvMainTemp).text = "${weather.main.temp.toInt()}°C"
        view.findViewById<TextView>(R.id.tvMainCond).text = weather.weather.firstOrNull()?.main ?: "Clear"
        view.findViewById<TextView>(R.id.tvFeelsLike).text = "Feels like ${weather.main.feels_like.toInt()}°C"
        view.findViewById<TextView>(R.id.tvHumidity).text = "${weather.main.humidity}%"
        view.findViewById<TextView>(R.id.tvWind).text = "${weather.wind.speed} km/h"
        
        // Mock rain chance for now as it's not always in current weather v2.5
        view.findViewById<TextView>(R.id.tvRainChance).text = "10%"
    }

    private fun updateDailyForecast(view: View, list: List<ForecastItem>) {
        val rv = view.findViewById<RecyclerView>(R.id.rvDailyForecast)
        
        // Simple grouping by day for 7 days (or max available)
        val dailyList = list.filter { it.dt_txt.contains("12:00:00") }
        rv.adapter = DailyForecastAdapter(dailyList)
    }

    private fun updateHourlyForecast(view: View, list: List<ForecastItem>) {
        val rv = view.findViewById<RecyclerView>(R.id.rvHourlyForecast)
        // Show next 8 items (24 hours)
        val hourlyList = list.take(8)
        rv.adapter = HourlyForecastAdapter(hourlyList)
    }

    inner class DailyForecastAdapter(private val list: List<ForecastItem>) : RecyclerView.Adapter<DailyForecastAdapter.VH>() {
        inner class VH(val v: View) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH = VH(LayoutInflater.from(parent.context).inflate(R.layout.item_weather_daily, parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(item.dt_txt)
            
            holder.v.findViewById<TextView>(R.id.tvDayName).text = SimpleDateFormat("EEE", Locale.getDefault()).format(date!!)
            holder.v.findViewById<TextView>(R.id.tvDate).text = SimpleDateFormat("dd MMM", Locale.getDefault()).format(date)
            holder.v.findViewById<TextView>(R.id.tvMaxTemp).text = "${item.main.temp_max.toInt()}°"
            holder.v.findViewById<TextView>(R.id.tvMinTemp).text = "${item.main.temp_min.toInt()}°"
            holder.v.findViewById<TextView>(R.id.tvRain).text = "10%" // Mock
        }
        override fun getItemCount(): Int = list.size
    }

    inner class HourlyForecastAdapter(private val list: List<ForecastItem>) : RecyclerView.Adapter<HourlyForecastAdapter.VH>() {
        inner class VH(val v: View) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH = VH(LayoutInflater.from(parent.context).inflate(R.layout.item_weather_hourly, parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(item.dt_txt)

            holder.v.findViewById<TextView>(R.id.tvTime).text = SimpleDateFormat("h a", Locale.getDefault()).format(date!!)
            holder.v.findViewById<TextView>(R.id.tvTemp).text = "${item.main.temp.toInt()}°C"
            holder.v.findViewById<TextView>(R.id.tvWind).text = "${item.wind.speed.toInt()} km/h"
            holder.v.findViewById<TextView>(R.id.tvRain).text = "10%" // Mock
            
            // Highlight 'Now' (first item)
            if (position == 0) {
                holder.v.findViewById<TextView>(R.id.tvTime).text = "Now"
                holder.v.findViewById<View>(R.id.rootContainer).setBackgroundResource(R.drawable.bg_light_green_tint)
            }
        }
        override fun getItemCount(): Int = list.size
    }
}
