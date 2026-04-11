package com.namazwaqt.live.ui.quran

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.Navigation
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.namazwaqt.live.R
import com.namazwaqt.live.api.QuranApiService
import com.namazwaqt.live.model.quran.SurahDetailResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SurahReadFragment : Fragment() {

    private var recyclerView: RecyclerView? = null
    private var progressBar: ProgressBar? = null
    private var textSurahName: TextView? = null
    private var textSurahArabic: TextView? = null
    private var textSurahInfo: TextView? = null
    private var textBismillah: TextView? = null
    private var btnBack: ImageButton? = null
    private lateinit var adapter: AyahAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_surah_read, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recycler_ayahs)
        progressBar = view.findViewById(R.id.progress_bar)
        textSurahName = view.findViewById(R.id.text_surah_name)
        textSurahArabic = view.findViewById(R.id.text_surah_arabic)
        textSurahInfo = view.findViewById(R.id.text_surah_info)
        textBismillah = view.findViewById(R.id.text_bismillah)
        btnBack = view.findViewById(R.id.btn_back)

        adapter = AyahAdapter()
        recyclerView?.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SurahReadFragment.adapter
        }

        btnBack?.setOnClickListener { v -> Navigation.findNavController(v).popBackStack() }

        // Extract the surah args
        arguments?.let { args ->
            val surahNumber = args.getInt("surah_number", 1)
            val name = args.getString("surah_name", "")
            val arabicName = args.getString("surah_arabic_name", "")
            val translation = args.getString("surah_translation", "")
            val ayahCount = args.getInt("surah_ayah_count", 0)
            val revelation = args.getString("surah_revelation", "")

            textSurahName?.text = name
            textSurahArabic?.text = arabicName
            textSurahInfo?.text = "$translation • $ayahCount Ayahs • $revelation"

            // Hide Bismillah for Surah At-Tawbah (9) as it doesn't start with Bismillah
            if (surahNumber == 9) {
                textBismillah?.visibility = View.GONE
            }

            fetchAyahs(surahNumber)
        }
    }

    private fun fetchAyahs(surahNumber: Int) {
        progressBar?.visibility = View.VISIBLE
        recyclerView?.visibility = View.GONE

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(QuranApiService::class.java)

        service.getSurah(surahNumber).enqueue(object : Callback<SurahDetailResponse> {
            override fun onResponse(call: Call<SurahDetailResponse>, response: Response<SurahDetailResponse>) {
                if (!isAdded) return
                progressBar?.visibility = View.GONE

                if (response.isSuccessful && response.body() != null) {
                    val surah = response.body()!!.data
                    if (surah?.ayahs != null) {
                        recyclerView?.visibility = View.VISIBLE
                        adapter.setAyahList(surah.ayahs)
                    }
                }
            }

            override fun onFailure(call: Call<SurahDetailResponse>, t: Throwable) {
                if (!isAdded) return
                progressBar?.visibility = View.GONE
                Log.e(TAG, "Error fetching ayahs", t)
            }
        })
    }

    companion object {
        private const val TAG = "SurahReadFragment"
        private const val BASE_URL = "http://api.alquran.cloud/"
    }
}
