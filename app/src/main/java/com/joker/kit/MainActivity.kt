@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.joker.kit

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import dagger.hilt.android.AndroidEntryPoint

data class Movie(
    val id: Int,
    val title: String,
    val year: String,
    val genre: String,
    val badgeText: String,
    val category: String,
    val description: String,
    val posterUrl: String,
    val freeVideoUrl: String? = null,
    val youtubeVideoId: String? = null,
    val kpOfficialUrl: String? = null
)

val allMovies = listOf(
    Movie(
        id = 101,
        title = "Дюна: Часть третья",
        year = "Декабрь 2026",
        genre = "Фантастика, приключения",
        badgeText = "Премьера • 2026",
        category = "Новинки",
        description = "Продолжение масштабной фантастической саги Дени Вильнёва о судьбе Пола Атрейдеса и империи Арракиса.",
        posterUrl = "https://yandex.net",
        kpOfficialUrl = "https://kinopoisk.ru"
    ),
    Movie(
        id = 201,
        title = "Бриллиантовая рука (Мосфильм)",
        year = "1968",
        genre = "Комедия, приключения",
        badgeText = "YouTube • Бесплатно",
        category = "YouTube",
        description = "Легендарная советская комедия Леонида Гайдая. Официальная версия с канала киностудии «Мосфильм».",
        posterUrl = "https://yandex.net",
        youtubeVideoId = "B-iVfLXfqdQ"
    ),
    Movie(
        id = 202,
        title = "Иван Васильевич меняет профессию",
        year = "1973",
        genre = "Комедия, фантастика",
        badgeText = "YouTube • Бесплатно",
        category = "YouTube",
        description = "Инженер-изобретатель Тимофеев сконструировал машину времени, соединившую его квартиру с XVI веком.",
        posterUrl = "https://yandex.net",
        youtubeVideoId = "a50qT9bW2Qo"
    ),
    Movie(
        id = 1,
        title = "Ночь живых мертвецов",
        year = "1968",
        genre = "Ужасы, фантастика",
        badgeText = "Прямой плеер • Бесплатно",
        category = "Бесплатно",
        description = "Культовый фильм Джорджа Ромеро (общественное достояние). Полная версия из открытого архива.",
        posterUrl = "https://wikimedia.org",
        freeVideoUrl = "https://archive.org"
    )
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CinemaMainApp(movies = allMovies)
                }
            }
        }
    }
}

@Composable
fun CinemaMainApp(movies: List<Movie>) {
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var localVideoUri by remember { mutableStateOf<Uri?>(null) }

    BackHandler(enabled = selectedMovie != null || localVideoUri != null) {
        selectedMovie = null
        localVideoUri = null
    }

    when {
        selectedMovie != null -> {
            MovieDetailAndPlayerScreen(
                movie = selectedMovie!!,
                onBack = { selectedMovie = null }
            )
        }
        localVideoUri != null -> {
            MovieDetailAndPlayerScreen(
                movie = Movie(
                    id = 999,
                    title = "Локальный видеофайл",
                    year = "Память телефона",
                    genre = "Личное видео",
                    badgeText = "С устройства",
                    category = "Бесплатно",
                    description = "Воспроизведение выбранного видеофайла из памяти смартфона.",
                    posterUrl = "",
                    freeVideoUrl = localVideoUri.toString()
                ),
                customVideoUri = localVideoUri,
                onBack = { localVideoUri = null }
            )
        }
        else -> {
            CatalogScreen(
                movies = movies,
                onMovieClick = { selectedMovie = it },
                onLocalFilePicked = { localVideoUri = it }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    movies: List<Movie>,
    onMovieClick: (Movie) -> Unit,
    onLocalFilePicked: (Uri) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Все") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) onLocalFilePicked(uri)
    }

    val filteredMovies = remember(searchQuery, selectedFilter, movies) {
        movies.filter { movie ->
            val matchesSearch = searchQuery.isBlank() ||
                    movie.title.contains(searchQuery, ignoreCase = true) ||
                    movie.genre.contains(searchQuery, ignoreCase = true)

            val matchesFilter = selectedFilter == "Все" || movie.category == selectedFilter

            matchesSearch && matchesFilter
        }
    }

    Scaffold(
                topBar = {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Кинозал: Афиша и YouTube",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
                }
                
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            OutlinedButton(
                onClick = { filePickerLauncher.launch("video/*") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("▶")
        
                Spacer(modifier = Modifier.width(8.dp))
                Text("Открыть видеофайл с телефона")
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Поиск фильмов, новинок, YouTube...") },
                leadingIcon = { Text("🔍") },
                    
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Text("✕", fontWeight = FontWeight.Bold)
                        }
                     }
                    
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Все", "Новинки", "YouTube", "Бесплатно").forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredMovies) { movie ->
                    MovieCard(movie = movie, onClick = { onMovieClick(movie) })
                }
            }
        }
    }
}

@Composable
fun MovieCard(movie: Movie, onClick: () -> Unit) {
    val badgeColor = when (movie.category) {
        "Новинки" -> Color(0xFFFF5500)
        "YouTube" -> Color(0xFFCC0000)
        else -> Color(0xFF2E7D32)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = movie.title,
                modifier = Modifier
                    .width(90.dp)
                    .height(135.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(135.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(
                        color = badgeColor,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = movie.badgeText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = movie.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${movie.year} • ${movie.genre}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = movie.description,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp
                    )
                }

                val actionText = when {
                    movie.youtubeVideoId != null -> "▶ Смотреть на YouTube в плеере"
                    movie.freeVideoUrl != null -> "▶ Смотреть в нативном плеере"
                    else -> "Подробнее об афише →"
                }

                Text(
                    text = actionText,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailAndPlayerScreen(
    movie: Movie,
    customVideoUri: Uri? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val videoUri = customVideoUri ?: movie.freeVideoUrl?.let { Uri.parse(it) }

    Scaffold(
                topBar = {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Text("←", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = movie.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
                }
                
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                movie.youtubeVideoId != null -> {
                    EmbeddedYouTubePlayer(
                        videoId = movie.youtubeVideoId,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                videoUri != null -> {
                    NativeExoPlayer(
                        videoUri = videoUri,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                else -> {
                    AsyncImage(
                        model = movie.posterUrl,
                        contentDescription = movie.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Text(text = movie.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(text = "${movie.year} • ${movie.genre}", fontSize = 14.sp, color = Color.Gray)

            HorizontalDivider()

            Text(text = "О фильме", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(text = movie.description, fontSize = 15.sp, lineHeight = 22.sp)

            movie.kpOfficialUrl?.let { url ->
                Button(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5500)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Смотреть расписание на Кинопоиске",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun EmbeddedYouTubePlayer(videoId: String, modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current

    AndroidView(
        modifier = modifier,
        factory = { context ->
            YouTubePlayerView(context).apply {
                lifecycleOwner.lifecycle.addObserver(this)
                addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        youTubePlayer.loadVideo(videoId, 0f)
                    }
                })
            }
        }
    )
}

@OptIn(UnstableApi::class)
@Composable
fun NativeExoPlayer(videoUri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val exoPlayer = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(videoUri) {
        onDispose { exoPlayer.release() }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
            }
        }
    )
}
