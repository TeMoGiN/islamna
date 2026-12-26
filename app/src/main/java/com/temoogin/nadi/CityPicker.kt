package com.temoogin.nadi

import android.app.AlertDialog
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * The place picker: one search field over every bundled city.
 *
 * It matches the Arabic name, the name in its own script, and the country, so
 * «دبي», «Dubai» and «الإمارات» all find the same place. With 10,950 cities and
 * close to two thousand in some countries, a list without a search was not
 * usable. Nothing here touches the network.
 */
object CityPicker {

    fun open(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val d = activity.resources.displayMetrics.density
        val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

        val top = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        val search = EditText(activity).apply {
            hint = activity.getString(R.string.city_search_hint)
            setSingleLine(true)
            setTextColor(activity.getColor(R.color.tezhip_ink))
            setHintTextColor(activity.getColor(R.color.nadi_text_secondary))
            background = activity.getDrawable(R.drawable.bg_tezhip_card)
            textSize = 15.5f
            minHeight = (44 * d).toInt()
            setPadding((10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
        }
        val searchBox = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        searchBox.addView(TextView(activity).apply {
            text = activity.getString(R.string.city_search_hint)
            textSize = 13f
            setTextColor(activity.getColor(R.color.tezhip_gold_deep))
        })
        searchBox.addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        top.addView(searchBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val browse = TextView(activity).apply {
            text = activity.getString(R.string.choose_country)
            setPadding((8 * d).toInt(), (10 * d).toInt(), (16 * d).toInt(), (10 * d).toInt())
            setTextColor(Accent.color(activity))
        }
        top.addView(browse)
        column.addView(NadiDialog.tile(activity, top))

        val results = ListView(activity)
        val listParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (8 * 56 * d).toInt()
        )
        column.addView(results, listParams)

        val empty = TextView(activity).apply {
            text = activity.getString(R.string.city_search_none)
            gravity = Gravity.CENTER
            setPadding(0, (18 * d).toInt(), 0, (18 * d).toInt())
            visibility = View.GONE
        }
        column.addView(empty)

        var shown: List<City> = emptyList()
        var country: String? = null
        val labels = ArrayList<String>()
        val adapter = object : ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1, labels) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val c = shown.getOrNull(position)
                val text = TextView(activity).apply {
                    this.text = if (c != null) "${c.name} — ${c.country}" else labels[position]
                    textSize = 15.5f
                    setTextColor(activity.getColor(R.color.tezhip_ink))
                    setPadding((4 * d).toInt(), (2 * d).toInt(), (4 * d).toInt(), (2 * d).toInt())
                }
                return NadiDialog.tile(activity, text)
            }
        }
        results.adapter = adapter

        fun refresh() {
            val q = search.text.toString().trim()
            shown = if (q.isEmpty() && country != null) {
                Cities.inCountry(activity, country!!)
            } else if (q.isEmpty()) {
                // Nothing typed: his own country's biggest places, then the world's.
                val here = Cities.inCountry(activity, prefs.city().country).take(25)
                val world = Cities.all(activity).sortedByDescending { it.population }.take(25)
                (here + world).distinct()
            } else {
                Cities.search(activity, q)
            }
            labels.clear()
            labels.addAll(shown.map { "${it.name} — ${it.country}" })
            adapter.notifyDataSetChanged()
            empty.visibility = if (shown.isEmpty() && q.isNotEmpty()) View.VISIBLE else View.GONE
        }

        val dialog = NadiDialog.custom(
            activity,
            activity.getString(R.string.choose_city),
            column,
            null,
            activity.getString(R.string.cancel)
        )

        results.setOnItemClickListener { _, _, position, _ ->
            shown.getOrNull(position)?.let { city ->
                prefs.setCityManual(city)
                prefs.setMethod(CalcMethod.forCountry(city.code))
                dialog.dismiss()
                onChanged()
            }
        }
        // Browsing by country, for a place whose name he does not know.
        browse.setOnClickListener {
            val countries = Cities.countries(activity)
            NadiDialog.choice(
                activity,
                activity.getString(R.string.choose_country),
                countries,
                countries.indexOf(country)
            ) { which ->
                country = countries[which]
                search.setText("")
                refresh()
            }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = refresh()
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        refresh()
        dialog.show()
    }
}
