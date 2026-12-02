package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ScienceBlogRepository
import com.example.model.BlogCategory
import com.example.model.BlogPost
import com.example.model.CuratedArticle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ArticleDetailTarget {
    data class Curated(val article: CuratedArticle) : ArticleDetailTarget
    data class UserPost(val post: BlogPost) : ArticleDetailTarget
}

data class BlogEditorState(
    val isVisible: Boolean = false,
    val editingPostId: String? = null,
    val title: String = "",
    val content: String = "",
    val category: BlogCategory = BlogCategory.GENERAL,
    val validationError: String? = null,
    val isSubmitting: Boolean = false,
)

class ScienceBlogViewModel(
    private val repository: ScienceBlogRepository,
    private val currentUserId: String,
) : ViewModel() {

    val userPostsState: StateFlow<UiState<List<BlogPost>>> = repository.observeUserPosts(currentUserId)
        .map<List<BlogPost>, UiState<List<BlogPost>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user posts", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load blog posts"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val bookmarkedFactIdsState: StateFlow<UiState<Set<String>>> = repository.observeBookmarkedFactIds(currentUserId)
        .map<Set<String>, UiState<Set<String>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing bookmarked facts", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load saved facts"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _selectedFactsCategory = MutableStateFlow<BlogCategory?>(null)
    val selectedFactsCategory: StateFlow<BlogCategory?> = _selectedFactsCategory.asStateFlow()

    private val _showSavedFactsOnly = MutableStateFlow(false)
    val showSavedFactsOnly: StateFlow<Boolean> = _showSavedFactsOnly.asStateFlow()

    private val _selectedBlogCategory = MutableStateFlow<BlogCategory?>(null)
    val selectedBlogCategory: StateFlow<BlogCategory?> = _selectedBlogCategory.asStateFlow()

    private val _editorState = MutableStateFlow(BlogEditorState())
    val editorState: StateFlow<BlogEditorState> = _editorState.asStateFlow()

    private val _activeArticleDetail = MutableStateFlow<ArticleDetailTarget?>(null)
    val activeArticleDetail: StateFlow<ArticleDetailTarget?> = _activeArticleDetail.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun selectFactsCategory(category: BlogCategory?) {
        _selectedFactsCategory.value = category
    }

    fun toggleShowSavedFactsOnly(savedOnly: Boolean) {
        _showSavedFactsOnly.value = savedOnly
    }

    fun selectBlogCategory(category: BlogCategory?) {
        _selectedBlogCategory.value = category
    }

    fun openArticleDetail(target: ArticleDetailTarget) {
        _activeArticleDetail.value = target
    }

    fun closeArticleDetail() {
        _activeArticleDetail.value = null
    }

    fun openNewPostEditor(initialCategory: BlogCategory = BlogCategory.GENERAL) {
        _editorState.value = BlogEditorState(
            isVisible = true,
            category = initialCategory,
        )
    }

    fun openEditPostEditor(post: BlogPost) {
        _editorState.value = BlogEditorState(
            isVisible = true,
            editingPostId = post.id,
            title = post.title,
            content = post.content,
            category = post.parsedCategory,
        )
    }

    fun closeEditor() {
        _editorState.value = BlogEditorState()
    }

    fun updateEditorTitle(title: String) {
        _editorState.value = _editorState.value.copy(
            title = title.take(120),
            validationError = null,
        )
    }

    fun updateEditorContent(content: String) {
        _editorState.value = _editorState.value.copy(
            content = content.take(5000),
            validationError = null,
        )
    }

    fun updateEditorCategory(category: BlogCategory) {
        _editorState.value = _editorState.value.copy(category = category)
    }

    fun submitBlogPost(emptyErrorMessage: String) {
        val current = _editorState.value
        val trimmedTitle = current.title.trim()
        val trimmedContent = current.content.trim()
        if (trimmedTitle.isEmpty() || trimmedContent.isEmpty()) {
            _editorState.value = current.copy(validationError = emptyErrorMessage)
            return
        }
        if (current.isSubmitting) return

        _editorState.value = current.copy(isSubmitting = true, validationError = null)
        viewModelScope.launch {
            val result = if (current.editingPostId == null) {
                repository.publishPost(
                    userId = currentUserId,
                    title = trimmedTitle,
                    content = trimmedContent,
                    category = current.category,
                )
            } else {
                repository.updatePost(
                    userId = currentUserId,
                    postId = current.editingPostId,
                    title = trimmedTitle,
                    content = trimmedContent,
                    category = current.category,
                )
            }
            result.fold(
                onSuccess = {
                    val wasEdit = current.editingPostId != null
                    _editorState.value = BlogEditorState()
                    _snackbarMessage.value = if (wasEdit) {
                        "आपका ब्लॉग सफलतापूर्वक अपडेट हो गया!"
                    } else {
                        "आपका नया साइंस ब्लॉग प्रकाशित हो गया!"
                    }
                    if (wasEdit && _activeArticleDetail.value is ArticleDetailTarget.UserPost) {
                        val activePost = (_activeArticleDetail.value as ArticleDetailTarget.UserPost).post
                        if (activePost.id == current.editingPostId) {
                            _activeArticleDetail.value = ArticleDetailTarget.UserPost(
                                activePost.copy(
                                    title = trimmedTitle,
                                    content = trimmedContent,
                                    category = current.category.name,
                                )
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _editorState.value = _editorState.value.copy(
                        isSubmitting = false,
                        validationError = error.localizedMessage ?: "ब्लॉग सहेजने में त्रुटि हुई।",
                    )
                },
            )
        }
    }

    fun deleteBlogPost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(currentUserId, postId).fold(
                onSuccess = {
                    val active = _activeArticleDetail.value
                    if (active is ArticleDetailTarget.UserPost && active.post.id == postId) {
                        _activeArticleDetail.value = null
                    }
                    _snackbarMessage.value = "ब्लॉग हटाया गया।"
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "ब्लॉग हटाने में त्रुटि हुई।"
                },
            )
        }
    }

    fun toggleFactBookmark(factId: String, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleFactBookmark(
                userId = currentUserId,
                factId = factId,
                shouldBookmark = !currentlyBookmarked,
            ).onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "बुकमार्क अपडेट करने में त्रुटि हुई।"
            }
        }
    }

    fun consumeSnackbarMessage() {
        _snackbarMessage.value = null
    }

    private companion object {
        const val TAG = "ScienceBlogVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
