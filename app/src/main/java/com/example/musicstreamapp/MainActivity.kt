package com.example.musicstreamapp

import android.app.AlertDialog
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {
    data class Playlist(val name: String, val tracks: MutableList<Track>)
    private val myPlaylists = mutableListOf<Playlist>(Playlist("Мій Обране", mutableListOf()))

    private lateinit var spinnerRole: Spinner
    private lateinit var btnNavHome: Button
    private lateinit var btnNavPlaylists: Button
    private lateinit var btnNavUpload: Button
    private lateinit var btnNavAdmin: Button

    private lateinit var containerLibrary: LinearLayout
    private lateinit var containerPlaylists: LinearLayout
    private lateinit var containerUpload: LinearLayout
    private lateinit var containerAdmin: LinearLayout

    private lateinit var etSearchArtist: EditText
    private lateinit var scrollGenres: HorizontalScrollView
    private lateinit var genresContainer: LinearLayout
    private lateinit var spinnerGenres: Spinner
    private lateinit var tracksContainer: LinearLayout

    private lateinit var playlistsContainer: LinearLayout
    private lateinit var btnCreatePlaylist: Button
    private lateinit var btnBackToPlaylists: Button
    private lateinit var tvPlaylistsHeader: TextView

    private lateinit var playerSection: LinearLayout
    private lateinit var tvNowPlayingTitle: TextView
    private lateinit var tvNowPlayingArtist: TextView
    private lateinit var btnStop: Button
    private lateinit var etReview: EditText
    private lateinit var btnSubmitReview: Button

    private lateinit var etUploadTitle: EditText
    private lateinit var etUploadArtist: EditText
    private lateinit var etUploadGenre: EditText
    private lateinit var btnChooseFile: Button
    private lateinit var tvSelectedFile: TextView
    private lateinit var btnSubmitUpload: Button

    private lateinit var tableAnalyticsAll: TableLayout
    private lateinit var tableAnalyticsPlays: TableLayout

    private var mediaPlayer: MediaPlayer? = null
    private var currentTrackId: Int? = null
    private var allTracks: List<Track> = emptyList()
    private var currentGenre: String = "Всі"
    private var selectedFileUri: Uri? = null

    data class UserRole(val id: Int, val role: String, val name: String)
    private val roles = listOf(
        UserRole(1, "listener", "Олексій (Слухач)"),
        UserRole(2, "uploader", "Марія (Завантажувач)"),
        UserRole(3, "admin", "Адмін")
    )
    private var currentUser = roles[0]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupRoleSpinner()
        setupNavigation()
        setupPlayer()
        setupUploadLogic()
        setupPlaylistsLogic()

        etSearchArtist.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { renderTracks(allTracks, tracksContainer) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        loadTracks()
    }

    private fun initViews() {
        spinnerRole = findViewById(R.id.spinnerRole)
        btnNavHome = findViewById(R.id.btnNavHome)
        btnNavPlaylists = findViewById(R.id.btnNavPlaylists)
        btnNavUpload = findViewById(R.id.btnNavUpload)
        btnNavAdmin = findViewById(R.id.btnNavAdmin)

        containerLibrary = findViewById(R.id.containerLibrary)
        containerPlaylists = findViewById(R.id.containerPlaylists)
        containerUpload = findViewById(R.id.containerUpload)
        containerAdmin = findViewById(R.id.containerAdmin)

        etSearchArtist = findViewById(R.id.etSearchArtist)
        scrollGenres = findViewById(R.id.scrollGenres)
        genresContainer = findViewById(R.id.genresContainer)
        spinnerGenres = findViewById(R.id.spinnerGenres)
        tracksContainer = findViewById(R.id.tracksContainer)

        playlistsContainer = findViewById(R.id.playlistsContainer)
        btnCreatePlaylist = findViewById(R.id.btnCreatePlaylist)
        btnBackToPlaylists = findViewById(R.id.btnBackToPlaylists)
        tvPlaylistsHeader = findViewById(R.id.tvPlaylistsHeader)

        playerSection = findViewById(R.id.playerSection)
        tvNowPlayingTitle = findViewById(R.id.tvNowPlayingTitle)
        tvNowPlayingArtist = findViewById(R.id.tvNowPlayingArtist)
        btnStop = findViewById(R.id.btnStop)
        etReview = findViewById(R.id.etReview)
        btnSubmitReview = findViewById(R.id.btnSubmitReview)

        etUploadTitle = findViewById(R.id.etUploadTitle)
        etUploadArtist = findViewById(R.id.etUploadArtist)
        etUploadGenre = findViewById(R.id.etUploadGenre)
        btnChooseFile = findViewById(R.id.btnChooseFile)
        tvSelectedFile = findViewById(R.id.tvSelectedFile)
        btnSubmitUpload = findViewById(R.id.btnSubmitUpload)

        tableAnalyticsAll = findViewById(R.id.tableAnalyticsAll)
        tableAnalyticsPlays = findViewById(R.id.tableAnalyticsPlays)
    }

    private fun setupRoleSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, roles.map { it.name })
        spinnerRole.adapter = adapter
        spinnerRole.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentUser = roles[position]
                btnNavUpload.visibility = if (currentUser.role == "uploader") View.VISIBLE else View.GONE
                btnNavAdmin.visibility = if (currentUser.role == "admin") View.VISIBLE else View.GONE
                showView("library")
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupNavigation() {
        btnNavHome.setOnClickListener { showView("library") }
        btnNavPlaylists.setOnClickListener {
            showView("playlists")
            renderPlaylistsMenu()
        }
        btnNavUpload.setOnClickListener { showView("upload") }
        btnNavAdmin.setOnClickListener {
            showView("admin")
            loadAnalytics()
        }
    }

    private fun showView(viewName: String) {
        containerLibrary.visibility = if (viewName == "library") View.VISIBLE else View.GONE
        containerPlaylists.visibility = if (viewName == "playlists") View.VISIBLE else View.GONE
        containerUpload.visibility = if (viewName == "upload") View.VISIBLE else View.GONE
        containerAdmin.visibility = if (viewName == "admin") View.VISIBLE else View.GONE
    }

    private fun loadTracks() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                allTracks = RetrofitClient.apiService.getTracks()
                withContext(Dispatchers.Main) {
                    renderGenres()
                    renderTracks(allTracks, tracksContainer)
                }
            } catch (e: Exception) {}
        }
    }

    private fun renderGenres() {
        genresContainer.removeAllViews()
        val uniqueGenres = mutableListOf("Всі")
        uniqueGenres.addAll(allTracks.map { it.genre }.distinct())

        if (uniqueGenres.size > 3) {
            scrollGenres.visibility = View.GONE
            spinnerGenres.visibility = View.VISIBLE

            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, uniqueGenres)
            spinnerGenres.adapter = adapter
            spinnerGenres.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    currentGenre = uniqueGenres[position]
                    renderTracks(allTracks, tracksContainer)
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        } else {
            scrollGenres.visibility = View.VISIBLE
            spinnerGenres.visibility = View.GONE

            for (genre in uniqueGenres) {
                val btn = Button(this).apply {
                    text = genre
                    backgroundTintList = resources.getColorStateList(if (genre == currentGenre) android.R.color.holo_blue_dark else android.R.color.darker_gray, theme)
                    setOnClickListener {
                        currentGenre = genre
                        renderGenres()
                        renderTracks(allTracks, tracksContainer)
                    }
                }
                val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                params.setMargins(0, 0, 10, 0)
                btn.layoutParams = params
                genresContainer.addView(btn)
            }
        }
    }

    private fun renderTracks(sourceTracks: List<Track>, targetContainer: LinearLayout, ignoreFilters: Boolean = false) {
        targetContainer.removeAllViews()
        val searchQuery = etSearchArtist.text.toString().lowercase()

        val filteredTracks = if (ignoreFilters) sourceTracks else sourceTracks.filter { track ->
            (currentGenre == "Всі" || track.genre == currentGenre) &&
                    track.artist.lowercase().contains(searchQuery)
        }

        for (track in filteredTracks) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 30, 20, 30)
                setBackgroundColor(android.graphics.Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
            }

            val tvInfo = TextView(this).apply {
                text = "${track.title} - ${track.artist} (${track.genre})"
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }

            val btnRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 15, 0, 0) }
            }

            val btnPlay = Button(this).apply {
                text = "▶ Слухати"
                textSize = 12f
                backgroundTintList = resources.getColorStateList(android.R.color.holo_blue_light, theme)
                setOnClickListener { playTrack(track) }
            }

            val btnAddPlaylist = Button(this).apply {
                text = "+ Плейліст"
                textSize = 12f
                backgroundTintList = resources.getColorStateList(android.R.color.holo_blue_light, theme)
                setOnClickListener { showAddToPlaylistDialog(track) }
            }
            btnRow.addView(btnPlay, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, 10, 0) })
            btnRow.addView(btnAddPlaylist, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            card.addView(tvInfo)
            card.addView(btnRow)
            targetContainer.addView(card)
        }
    }
    private fun setupPlaylistsLogic() {
        btnCreatePlaylist.setOnClickListener {
            showCreatePlaylistDialog(null)
        }

        btnBackToPlaylists.setOnClickListener {
            renderPlaylistsMenu()
        }
    }

    private fun renderPlaylistsMenu() {
        tvPlaylistsHeader.text = "Ваші плейлісти"
        btnBackToPlaylists.visibility = View.GONE
        btnCreatePlaylist.visibility = View.VISIBLE
        playlistsContainer.removeAllViews()

        for (playlist in myPlaylists) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(30, 40, 30, 40)
                setBackgroundColor(android.graphics.Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 15) }

                setOnClickListener {
                    openPlaylist(playlist)
                }
            }

            val tvName = TextView(this).apply {
                text = "📁 ${playlist.name} (Треків: ${playlist.tracks.size})"
                textSize = 16f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            card.addView(tvName)
            playlistsContainer.addView(card)
        }
    }

    private fun openPlaylist(playlist: Playlist) {
        tvPlaylistsHeader.text = "Плейліст: ${playlist.name}"
        btnBackToPlaylists.visibility = View.VISIBLE
        btnCreatePlaylist.visibility = View.GONE
        renderTracks(playlist.tracks, playlistsContainer, ignoreFilters = true)

        if (playlist.tracks.isEmpty()) {
            playlistsContainer.addView(TextView(this).apply { text = "Тут поки що немає треків." })
        }
    }

    private fun showAddToPlaylistDialog(track: Track) {
        val options = mutableListOf("Створити новий")
        options.addAll(myPlaylists.map { it.name })

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Додати до плейліста")
        builder.setItems(options.toTypedArray()) { _, which ->
            if (which == 0) {
                showCreatePlaylistDialog(track)
            } else {
                // Обрали існуючий
                val selectedPlaylist = myPlaylists[which - 1]
                if (!selectedPlaylist.tracks.contains(track)) {
                    selectedPlaylist.tracks.add(track)
                    Toast.makeText(this, "Додано у ${selectedPlaylist.name}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Трек вже є у цьому плейлісті", Toast.LENGTH_SHORT).show()
                }
            }
        }
        builder.show()
    }

    private fun showCreatePlaylistDialog(trackToAdd: Track?) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Назва нового плейлісту:")

        val input = EditText(this)
        builder.setView(input)

        builder.setPositiveButton("ОК") { _, _ ->
            val name = input.text.toString()
            if (name.isNotBlank()) {
                val newPlaylist = Playlist(name, mutableListOf())
                if (trackToAdd != null) {
                    newPlaylist.tracks.add(trackToAdd)
                    Toast.makeText(this, "Створено та додано!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Плейліст створено!", Toast.LENGTH_SHORT).show()
                    renderPlaylistsMenu() // Оновлюємо список
                }
                myPlaylists.add(newPlaylist)
            }
        }
        builder.setNegativeButton("Скасувати") { dialog, _ -> dialog.cancel() }
        builder.show()
    }

    private fun setupPlayer() {
        btnStop.setOnClickListener {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                btnStop.text = "Продовжити"
            } else {
                mediaPlayer?.start()
                btnStop.text = "Пауза"
            }
        }
        btnSubmitReview.setOnClickListener {
            val text = etReview.text.toString()
            if (text.isNotBlank() && currentTrackId != null) {
                Toast.makeText(this, "Відгук додано!", Toast.LENGTH_SHORT).show()
                etReview.text.clear()
            }
        }
    }

    fun getCurrentUserId(): Int = currentUser.id
    private fun playTrack(track: Track) {
        currentTrackId = track.id
        val bottomSheet = PlayerBottomSheetFragment.newInstance(track.id, track.title, track.artist)
        bottomSheet.show(supportFragmentManager, bottomSheet.tag)

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            setDataSource("http://10.0.2.2:5000/${track.url}")
            prepareAsync()
            setOnPreparedListener {
                start()
            }
        }
        CoroutineScope(Dispatchers.IO).launch {
            try { RetrofitClient.apiService.logAction(LogRequest(track.id, currentUser.id, "play")) } catch (e: Exception) {}
        }
    }

    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        selectedFileUri = uri
        tvSelectedFile.text = uri?.path ?: "Файл не вибрано"
    }

    private fun setupUploadLogic() {
        btnChooseFile.setOnClickListener { filePickerLauncher.launch("audio/*") }
        btnSubmitUpload.setOnClickListener {
            val title = etUploadTitle.text.toString()
            val artist = etUploadArtist.text.toString()
            val genre = etUploadGenre.text.toString()

            if (title.isEmpty() || artist.isEmpty() || genre.isEmpty() || selectedFileUri == null) {
                Toast.makeText(this, "Заповніть всі поля і виберіть файл", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnSubmitUpload.text = "Завантажується..."
            btnSubmitUpload.isEnabled = false

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val tempFile = File(cacheDir, "upload_temp.mp3")
                    contentResolver.openInputStream(selectedFileUri!!)?.use { input -> FileOutputStream(tempFile).use { output -> input.copyTo(output) } }

                    val requestFile = tempFile.asRequestBody("audio/mpeg".toMediaTypeOrNull())
                    val filePart = MultipartBody.Part.createFormData("audio", tempFile.name, requestFile)
                    val titlePart = title.toRequestBody(MultipartBody.FORM)
                    val artistPart = artist.toRequestBody(MultipartBody.FORM)
                    val genrePart = genre.toRequestBody(MultipartBody.FORM)
                    val userIdPart = currentUser.id.toString().toRequestBody(MultipartBody.FORM)

                    RetrofitClient.apiService.uploadTrack(titlePart, artistPart, genrePart, userIdPart, filePart)

                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Успішно завантажено!", Toast.LENGTH_LONG).show()
                        btnSubmitUpload.text = "Опублікувати"
                        btnSubmitUpload.isEnabled = true
                        etUploadTitle.text.clear()
                        etUploadArtist.text.clear()
                        etUploadGenre.text.clear()
                        selectedFileUri = null
                        tvSelectedFile.text = "Файл не вибрано"
                        loadTracks()
                        showView("library")
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Помилка завантаження", Toast.LENGTH_SHORT).show()
                        btnSubmitUpload.text = "Опублікувати"
                        btnSubmitUpload.isEnabled = true
                    }
                }
            }
        }
    }

    private fun loadAnalytics() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val logs = RetrofitClient.apiService.getAnalytics()
                withContext(Dispatchers.Main) {
                    tableAnalyticsAll.removeAllViews()
                    tableAnalyticsPlays.removeAllViews()
                    tableAnalyticsAll.addView(createTableRow("Користувач", "Дія", "Трек", "Час", true))
                    tableAnalyticsPlays.addView(createTableRow("Слухач", "Трек", "Час", "", true))

                    for (log in logs) {
                        val actionText = if (log.action == "play") "▶ Прослуховування" else "⬇ Завантаження"
                        tableAnalyticsAll.addView(createTableRow(log.username, actionText, log.trackTitle, log.timestamp.take(19).replace("T", " "), false))
                        if (log.action == "play") {
                            tableAnalyticsPlays.addView(createTableRow(log.username, log.trackTitle, log.timestamp.take(19).replace("T", " "), "", false))
                        }
                    }
                }
            } catch (e: Exception) {}
        }
    }

    private fun createTableRow(c1: String, c2: String, c3: String, c4: String, isHeader: Boolean): TableRow {
        val row = TableRow(this).apply { setPadding(10, 10, 10, 10); if (isHeader) setBackgroundColor(android.graphics.Color.LTGRAY) }
        row.addView(TextView(this).apply { text = c1; if (isHeader) setTypeface(null, android.graphics.Typeface.BOLD) })
        row.addView(TextView(this).apply { text = c2; if (isHeader) setTypeface(null, android.graphics.Typeface.BOLD) })
        row.addView(TextView(this).apply { text = c3; if (isHeader) setTypeface(null, android.graphics.Typeface.BOLD) })
        if (c4.isNotEmpty() || isHeader) row.addView(TextView(this).apply { text = c4; if (isHeader) setTypeface(null, android.graphics.Typeface.BOLD) })
        return row
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
    }

    fun togglePlayback() {
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.pause()
        } else {
            mediaPlayer?.start()
        }
    }

    fun submitTrackReview(reviewText: String) {
        if (reviewText.isNotBlank() && currentTrackId != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Використовуємо існуючу логіку Retrofit
                    RetrofitClient.apiService.submitReview(ReviewRequest(currentTrackId!!, currentUser.id, reviewText))
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Відгук додано!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {}
            }
        }
    }
}