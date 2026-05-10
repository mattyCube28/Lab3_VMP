package com.example.musicstreamapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.*

class PlayerBottomSheetFragment : BottomSheetDialogFragment() {

    companion object {
        private const val ARG_TRACK_ID = "arg_track_id"
        private const val ARG_TITLE = "arg_title"
        private const val ARG_ARTIST = "arg_artist"

        fun newInstance(trackId: Int, trackTitle: String, trackArtist: String): PlayerBottomSheetFragment {
            val fragment = PlayerBottomSheetFragment()
            val args = Bundle().apply {
                putInt(ARG_TRACK_ID, trackId)
                putString(ARG_TITLE, trackTitle)
                putString(ARG_ARTIST, trackArtist)
            }
            fragment.arguments = args
            return fragment
        }
    }

    private var trackId: Int = -1
    private var trackTitle: String? = null
    private var trackArtist: String? = null
    private lateinit var reviewsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        trackId = arguments?.getInt(ARG_TRACK_ID) ?: -1
        trackTitle = arguments?.getString(ARG_TITLE)
        trackArtist = arguments?.getString(ARG_ARTIST)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.bottom_sheet_player, container, false)

        val tvBsTitle = view.findViewById<TextView>(R.id.tvBsTitle)
        val tvBsArtist = view.findViewById<TextView>(R.id.tvBsArtist)
        val btnBsPause = view.findViewById<ImageButton>(R.id.btnBsPause)
        val btnBsPlay = view.findViewById<ImageButton>(R.id.btnBsPlay)
        val etBsReview = view.findViewById<EditText>(R.id.etBsReview)
        val btnBsSubmitReview = view.findViewById<Button>(R.id.btnBsSubmitReview)
        reviewsContainer = view.findViewById(R.id.reviewsContainer)

        tvBsTitle.text = trackTitle ?: "Демо Трек"
        tvBsArtist.text = trackArtist ?: "Демо Виконавець"

        val mainActivity = requireActivity() as MainActivity

        btnBsPause.setOnClickListener {
            btnBsPause.visibility = View.GONE
            btnBsPlay.visibility = View.VISIBLE
            mainActivity.togglePlayback()
        }
        btnBsPlay.setOnClickListener {
            btnBsPlay.visibility = View.GONE
            btnBsPause.visibility = View.VISIBLE
            mainActivity.togglePlayback()
        }

        loadReviews()

        btnBsSubmitReview.setOnClickListener {
            val text = etBsReview.text.toString()
            if (text.isNotBlank() && trackId != -1) {
                btnBsSubmitReview.isEnabled = false
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val userId = mainActivity.getCurrentUserId()
                        RetrofitClient.apiService.submitReview(ReviewRequest(trackId, userId, text))
                        withContext(Dispatchers.Main) {
                            etBsReview.text.clear()
                            btnBsSubmitReview.isEnabled = true
                            Toast.makeText(requireContext(), "Відгук додано!", Toast.LENGTH_SHORT).show()
                            loadReviews()
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) { btnBsSubmitReview.isEnabled = true }
                    }
                }
            }
        }

        return view
    }

    private fun loadReviews() {
        if (trackId == -1) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reviews = RetrofitClient.apiService.getReviews(trackId)
                withContext(Dispatchers.Main) {
                    renderReviews(reviews)
                }
            } catch (e: Exception) {}
        }
    }
    private fun renderReviews(reviews: List<Review>) {
        reviewsContainer.removeAllViews()

        if (reviews.isEmpty()) {
            reviewsContainer.addView(TextView(requireContext()).apply {
                text = "Ще немає відгуків. Будьте першим!"
                setPadding(0, 10, 0, 10)
            })
            return
        }

        for (review in reviews) {
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 20, 20, 20)
                setBackgroundResource(android.R.drawable.dialog_holo_light_frame)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
            }

            val tvUserAndText = TextView(requireContext()).apply {
                val boldName = "<b>${review.username}</b>: ${review.text}"
                text = android.text.Html.fromHtml(boldName, android.text.Html.FROM_HTML_MODE_COMPACT)
                textSize = 14f
                setTextColor(android.graphics.Color.BLACK)
            }

            val tvDate = TextView(requireContext()).apply {
                text = review.date.take(19).replace("T", ", ")
                textSize = 10f
                setTextColor(android.graphics.Color.GRAY)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 5, 0, 0) }
            }

            card.addView(tvUserAndText)
            card.addView(tvDate)
            reviewsContainer.addView(card)
        }
    }
}