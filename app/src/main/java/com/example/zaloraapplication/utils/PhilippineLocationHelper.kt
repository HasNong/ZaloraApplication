package com.example.zaloraapplication.utils

import android.content.Context
import org.json.JSONArray
import java.io.InputStream
import java.nio.charset.Charset

data class Province(
    val name: String,
    val region: String,
    val key: String
) {
    override fun toString(): String = name
}

data class City(
    val name: String,
    val provinceKey: String
)

object PhilippineLocationHelper {

    private var provincesList: List<Province>? = null
    private var citiesList: List<City>? = null

    /**
     * Reads a file from the app's assets folder and returns it as a String
     */
    private fun loadJSONFromAsset(context: Context, filename: String): String? {
        return try {
            val inputStream: InputStream = context.assets.open(filename)
            val size: Int = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            String(buffer, Charset.forName("UTF-8"))
        } catch (ex: Exception) {
            ex.printStackTrace()
            null
        }
    }

    /**
     * Retrieves all provinces sorted alphabetically
     */
    fun getProvinces(context: Context): List<Province> {
        if (provincesList != null) return provincesList!!

        val list = ArrayList<Province>()
        val jsonString = loadJSONFromAsset(context, "provinces.json") ?: return emptyList()

        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Province(
                        name = obj.getString("name"),
                        region = obj.getString("region"),
                        key = obj.getString("key")
                    )
                )
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }

        // Sort alphabetically by name
        provincesList = list.sortedBy { it.name }
        return provincesList!!
    }

    /**
     * Retrieves all cities/towns filtered by a specific province key
     */
    fun getCitiesForProvince(context: Context, provinceKey: String): List<String> {
        if (citiesList == null) {
            val list = ArrayList<City>()
            val jsonString = loadJSONFromAsset(context, "cities.json")
            if (jsonString != null) {
                try {
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        list.add(
                            City(
                                name = obj.getString("name"),
                                provinceKey = obj.getString("province")
                            )
                        )
                    }
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }
            citiesList = list
        }

        // Filter and map to simple strings sorted alphabetically
        return citiesList!!
            .filter { it.provinceKey == provinceKey }
            .map { it.name }
            .sorted()
    }
}
