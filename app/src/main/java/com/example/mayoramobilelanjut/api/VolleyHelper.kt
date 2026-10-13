package com.example.mayoramobilelanjut.api

import android.content.Context
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

class VolleyHelper private constructor(context: Context) {

    private val requestQueue: RequestQueue = Volley.newRequestQueue(context.applicationContext)

    companion object {
        @Volatile
        private var instance: VolleyHelper? = null

        fun getInstance(context: Context): VolleyHelper =
            instance ?: synchronized(this) {
                instance ?: VolleyHelper(context).also { instance = it }
            }
    }

    fun <T> addToRequestQueue(req: Request<T>) {
        requestQueue.add(req)
    }

    /**
     * Rubrik Item 19: Pustaka Volley (1%)
     * Melakukan request asynchronous dengan Volley StringRequest
     */
    fun getVolleyHealthCheck(
        url: String,
        onSuccess: (response: String) -> Unit,
        onError: (error: String) -> Unit
    ) {
        val stringRequest = StringRequest(
            Request.Method.GET,
            url,
            { response -> onSuccess(response) },
            { error -> onError(error.message ?: "Volley Request Error") }
        )
        requestQueue.add(stringRequest)
    }

    /**
     * Fetch IoT Telemetri data dengan Volley JsonObjectRequest
     */
    fun fetchIotTelemetri(
        url: String,
        onSuccess: (data: JSONObject) -> Unit,
        onError: (error: String) -> Unit
    ) {
        val jsonRequest = JsonObjectRequest(
            Request.Method.GET,
            url,
            null,
            { response -> onSuccess(response) },
            { error -> onError(error.message ?: "Volley IoT JSON Error") }
        )
        requestQueue.add(jsonRequest)
    }
}
