package com.namazwaqt.live.ui.quran

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.Navigation
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.namazwaqt.live.R
import com.namazwaqt.live.api.QuranApiService
import com.namazwaqt.live.model.quran.Surah
import com.namazwaqt.live.model.quran.SurahListResponse
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class QuranFragment : Fragment(), SurahAdapter.OnSurahClickListener {

    private var recyclerView: RecyclerView? = null
    private var progressBar: ProgressBar? = null
    private var textError: TextView? = null
    private var searchInput: EditText? = null
    private lateinit var adapter: SurahAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_quran, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recycler_surahs)
        progressBar = view.findViewById(R.id.progress_bar)
        textError = view.findViewById(R.id.text_error)
        searchInput = view.findViewById(R.id.search_input)

        adapter = SurahAdapter(this)
        recyclerView?.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@QuranFragment.adapter
        }

        // Search filtering
        searchInput?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s?.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        fetchSurahs()
    }

    private fun fetchSurahs() {
        progressBar?.visibility = View.VISIBLE
        textError?.visibility = View.GONE
        recyclerView?.visibility = View.GONE

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(QuranApiService::class.java)

        service.getAllSurahs().enqueue(object : Callback<SurahListResponse> {
            override fun onResponse(call: Call<SurahListResponse>, response: Response<SurahListResponse>) {
                if (!isAdded) return
                progressBar?.visibility = View.GONE

                if (response.isSuccessful && response.body() != null && response.body()!!.data != null) {
                    recyclerView?.visibility = View.VISIBLE
                    adapter.setSurahList(response.body()!!.data ?: emptyList())
                } else {
                    showError("Failed to load Surahs. Please try again.")
                }
            }

            override fun onFailure(call: Call<SurahListResponse>, t: Throwable) {
                if (!isAdded) return
                progressBar?.visibility = View.GONE
                Log.e(TAG, "Error fetching surahs", t)
                showError("Network error. Please check your connection.")
            }
        })
    }

    private fun showError(message: String) {
        textError?.apply {
            visibility = View.VISIBLE
            text = message
        }
    }

    override fun onSurahClick(surah: Surah) {
        val args = Bundle().apply {
            putInt("surah_number", surah.number)
            putString("surah_name", surah.englishName)
            putString("surah_arabic_name", surah.name)
            putString("surah_translation", surah.englishNameTranslation)
            putInt("surah_ayah_count", surah.numberOfAyahs)
            putString("surah_revelation", surah.revelationType)
        }
        view?.let {
            Navigation.findNavController(it).navigate(R.id.action_quran_to_surah_read, args)
        }
    }

    companion object {
        private const val TAG = "QuranFragment"
        private const val BASE_URL = "http://api.alquran.cloud/"
    }
}
