package com.mattkanninen.cliphistory.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mattkanninen.cliphistory.data.ClipboardEntry
import com.mattkanninen.cliphistory.data.repository.ClipRepository
import com.mattkanninen.cliphistory.service.OverlayWindowService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClipHistoryUiState(
    val clips: List<ClipboardEntry> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val isSearchActive: Boolean = false,
    val bubblesEnabled: Boolean = true,
    val isLoading: Boolean = false
)

@HiltViewModel
class ClipHistoryViewModel @Inject constructor(
    private val repository: ClipRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val prefs = appContext.getSharedPreferences(
        OverlayWindowService.PREFS_NAME, Context.MODE_PRIVATE
    )

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("All")
    private val _isSearchActive = MutableStateFlow(false)
    private val _bubblesEnabled = MutableStateFlow(
        prefs.getBoolean(OverlayWindowService.KEY_BUBBLES_ENABLED, false)
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val _clips = combine(_searchQuery, _isSearchActive) { query, active ->
        query to active
    }.flatMapLatest { (query, active) ->
        if (active && query.isNotBlank()) {
            repository.search(query)
        } else {
            repository.observeAll()
        }
    }

    val uiState: StateFlow<ClipHistoryUiState> = combine(
        _clips,
        _searchQuery,
        _selectedCategory,
        _isSearchActive,
        _bubblesEnabled
    ) { clips: List<ClipboardEntry>, query: String, category: String, searchActive: Boolean, bubblesOn: Boolean ->
        val filtered = clips.filter { entry ->
            val isSecure = isSecureClip(entry)
            when (category) {
                "All" -> !isSecure
                "Unpinned" -> !entry.isPinned && !isSecure
                "Pinned" -> entry.isPinned && !isSecure
                "SECURE" -> isSecure
                "URL" -> (entry.content.startsWith("http://") || entry.content.startsWith("https://")) && !isSecure
                "Text" -> !isSecure && !entry.content.startsWith("http://") && !entry.content.startsWith("https://")
                else -> !isSecure
            }
        }
        ClipHistoryUiState(
            clips = filtered,
            searchQuery = query,
            selectedCategory = category,
            isSearchActive = searchActive,
            bubblesEnabled = bubblesOn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClipHistoryUiState(isLoading = true)
    )

    private fun isSecureClip(entry: ClipboardEntry): Boolean {
        val content = entry.content
        //less magic strings, do we really want the spaces in the teh fal and fun options?
        //TODO: matt is unsure we even need this list, secure was meant to be a manual choice
        return content.contains("[SECURE]") ||
               content.contains("{") ||
               content.contains("val ") ||
               content.contains("fun ") ||
               content.contains("key") ||
               content.contains("token") ||
               content.contains("password")
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onSearchActivated() {
        _isSearchActive.value = true
        _selectedCategory.value = "All"
    }

    fun onSearchDeactivated() {
        _isSearchActive.value = false
        _searchQuery.value = ""
        _selectedCategory.value = "All"
    }

    fun onToggleBubbles() {
        val next = !_bubblesEnabled.value
        prefs.edit().putBoolean(OverlayWindowService.KEY_BUBBLES_ENABLED, next).apply()
        _bubblesEnabled.value = next
    }

    fun onAddClip(content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveClip(trimmed)
        }
    }

    fun onSecureClip(clip: ClipboardEntry) {
        val content = clip.content
        if (content.contains("[SECURE]")) return
        val secureContent = if (isSecureClip(clip)) {
            content
        } else {
            "$content [SECURE]"
        }
        viewModelScope.launch {
            repository.deleteById(clip.id)
            repository.saveClip(secureContent, clip.sourcePackage)
        }
    }

    fun onCategorySelected(category: String) {
        _selectedCategory.value = category
    }

    fun onResumeClipboard(content: String?) {
        val trimmed = content?.trim().orEmpty()
        if (trimmed.isEmpty()) return
        if (uiState.value.clips.firstOrNull()?.content == trimmed) return
        viewModelScope.launch {
            repository.saveClip(trimmed)
        }
    }

    fun onTogglePin(clip: ClipboardEntry) {
        viewModelScope.launch {
            repository.togglePin(clip.id, clip.isPinned)
        }
    }

    fun onDeleteClip(clip: ClipboardEntry) {
        viewModelScope.launch {
            repository.deleteById(clip.id)
        }
    }

    fun onClearHistory() {
        viewModelScope.launch {
            repository.clearUnpinned()
        }
    }

    fun onSaveNote(content: String) {
        val trimmed = content.trim()
        if (trimmed.isNotBlank()) {
            viewModelScope.launch {
                repository.saveClip(trimmed)
            }
        }
    }

    fun handleShareIntent(intent: Intent, sourcePackage: String?, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            var count = 0
            val action = intent.action
            val type = intent.type

            if (action == Intent.ACTION_SEND) {
                val content = extractContentFromSendIntent(intent, type)
                if (!content.isNullOrBlank()) {
                    repository.saveClip(content, sourcePackage)
                    count++
                }
            } else if (action == Intent.ACTION_SEND_MULTIPLE) {
                val contents = extractContentsFromSendMultipleIntent(intent, type)
                for (item in contents) {
                    if (item.isNotBlank()) {
                        repository.saveClip(item, sourcePackage)
                        count++
                    }
                }
            }
            onComplete(count)
        }
    }

    private fun extractContentFromSendIntent(intent: Intent, type: String?): String? {
        val extraText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        if (!extraText.isNullOrBlank()) {
            return extraText
        }

        val uri = getStreamUri(intent)
        if (uri != null) {
            if (type != null && type.startsWith("image/")) {
                return processSharedImage(uri)
            }
            return uri.toString()
        }

        return intent.dataString
    }

    private fun extractContentsFromSendMultipleIntent(intent: Intent, type: String?): List<String> {
        val results = mutableListOf<String>()

        val charSequenceList = intent.getCharSequenceArrayListExtra(Intent.EXTRA_TEXT)
        if (!charSequenceList.isNullOrEmpty()) {
            for (cs in charSequenceList) {
                val text = cs.toString()
                if (text.isNotBlank()) {
                    results.add(text)
                }
            }
        }

        val streamUris = getStreamUriList(intent)
        if (!streamUris.isNullOrEmpty()) {
            for (uri in streamUris) {
                // in the SECURE tab we want to DISPLAY images as iamges
                if (type != null && type.startsWith("image/")) {
                    results.add(processSharedImage(uri))
                } else {
                    results.add(uri.toString())
                }
            }
        }

        return results
    }

    private fun processSharedImage(uri: Uri): String {
        // Stub for Nov 18 OCR path: converts shared image Uri to text on clipboard
        return "[Image Text / OCR Stub]: $uri"
    }

    @Suppress("DEPRECATION")
    private fun getStreamUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    @Suppress("DEPRECATION")
    private fun getStreamUriList(intent: Intent): List<Uri>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
        }
    }
}
