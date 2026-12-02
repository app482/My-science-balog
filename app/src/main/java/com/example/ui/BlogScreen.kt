package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BlogCategory
import com.example.model.BlogPost
import com.example.model.CuratedArticle
import com.example.model.CuratedScienceContent
import com.example.ui.theme.DevanagariFontFamily
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun BlogScreen(
    userPostsState: UiState<List<BlogPost>>,
    selectedCategory: BlogCategory?,
    onSelectCategory: (BlogCategory?) -> Unit,
    onOpenNewEditor: () -> Unit,
    onOpenEditEditor: (BlogPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onOpenCuratedArticle: (CuratedArticle) -> Unit,
    onOpenUserPost: (BlogPost) -> Unit,
) {
    var pendingDeletePost by remember { mutableStateOf<BlogPost?>(null) }

    val filteredCurated = remember(selectedCategory) {
        CuratedScienceContent.articles.filter { article ->
            selectedCategory == null || article.category == selectedCategory
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "📚 ${stringResource(id = R.string.blog_heading)}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenNewEditor)
                            .testTag("blog_write_prompt_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "✍️ ${stringResource(id = R.string.blog_write_title)}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "अपना साइंस आर्टिकल लिखें और क्लाउड में सहेजें",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = DevanagariFontFamily,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                            }
                            Button(
                                onClick = onOpenNewEditor,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("blog_write_cta_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Create,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "लिखें",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = DevanagariFontFamily,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = {
                                Text(
                                    text = stringResource(id = R.string.facts_all_filter),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = DevanagariFontFamily,
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("blog_category_all_chip"),
                        )
                    }
                    items(BlogCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                onSelectCategory(if (selectedCategory == category) null else category)
                            },
                            label = {
                                Text(
                                    text = category.labelHi,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = DevanagariFontFamily,
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("blog_category_${category.name.lowercase()}_chip"),
                        )
                    }
                }
            }

            item {
                Text(
                    text = stringResource(id = R.string.blog_my_posts_heading),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            when (userPostsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = userPostsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val filteredUserPosts = userPostsState.data.filter { post ->
                        selectedCategory == null || post.parsedCategory == selectedCategory
                    }
                    if (filteredUserPosts.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = stringResource(id = R.string.blog_empty_user_posts),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = DevanagariFontFamily,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredUserPosts, key = { "user_${it.id}" }) { post ->
                            UserBlogPostCard(
                                post = post,
                                onClick = { onOpenUserPost(post) },
                                onEdit = { onOpenEditEditor(post) },
                                onDelete = { pendingDeletePost = post },
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(id = R.string.blog_curated_heading),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            items(filteredCurated, key = { "curated_${it.id}" }) { article ->
                CuratedBlogCard(
                    article = article,
                    onClick = { onOpenCuratedArticle(article) },
                )
            }
        }
    }

    val deleteTarget = pendingDeletePost
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeletePost = null },
            title = {
                Text(
                    text = stringResource(id = R.string.blog_delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DevanagariFontFamily),
                )
            },
            text = {
                Text(
                    text = "${deleteTarget.title}\n\n${stringResource(id = R.string.blog_delete_confirm_body)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DevanagariFontFamily),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(deleteTarget.id)
                        pendingDeletePost = null
                    },
                    modifier = Modifier.testTag("confirm_delete_post_button"),
                ) {
                    Text(stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePost = null }) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun UserBlogPostCard(
    post: BlogPost,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("user_post_card_${post.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = post.parsedCategory.labelHi,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_post_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(id = R.string.action_edit),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_post_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(id = R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = post.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = DevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = DevanagariFontFamily,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = formatBlogTimestamp(post.updatedAt ?: post.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CuratedBlogCard(
    article: CuratedArticle,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("curated_article_card_${article.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = article.coverResId),
                contentDescription = stringResource(id = R.string.cd_article_cover),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShapeTopOnly),
                contentScale = ContentScale.Crop,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "${article.category.labelHi} • ${article.readMinutes} min read",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "${article.emoji} ${article.title}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = DevanagariFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private val RoundedCornerShapeTopOnly = androidx.compose.foundation.shape.RoundedCornerShape(
    topStart = 22.dp,
    topEnd = 22.dp,
    bottomStart = 0.dp,
    bottomEnd = 0.dp,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlogEditorBottomSheet(
    state: BlogEditorState,
    onDismiss: () -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onCategoryChange: (BlogCategory) -> Unit,
    onSubmit: (String) -> Unit,
) {
    if (!state.isVisible) return

    val emptyValidationMsg = stringResource(id = R.string.blog_validation_empty)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (state.editingPostId == null) {
                    "✍️ ${stringResource(id = R.string.blog_write_title)}"
                } else {
                    "✏️ ${stringResource(id = R.string.blog_edit_title)}"
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = DevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BlogCategory.entries) { category ->
                    FilterChip(
                        selected = state.category == category,
                        onClick = { onCategoryChange(category) },
                        label = {
                            Text(
                                text = category.labelHi,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = DevanagariFontFamily,
                                ),
                            )
                        },
                        modifier = Modifier.testTag("editor_category_${category.name.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = {
                    Text(
                        text = stringResource(id = R.string.blog_field_title_label),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("blog_title_input"),
            )

            OutlinedTextField(
                value = state.content,
                onValueChange = onContentChange,
                label = {
                    Text(
                        text = stringResource(id = R.string.blog_field_content_label),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                    )
                },
                minLines = 5,
                maxLines = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("blog_content_input"),
            )

            if (state.validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = state.validationError,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("blog_editor_cancel_button"),
                ) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                    )
                }

                Button(
                    onClick = { onSubmit(emptyValidationMsg) },
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("blog_publish_button"),
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = if (state.editingPostId == null) {
                                stringResource(id = R.string.blog_publish_button)
                            } else {
                                stringResource(id = R.string.blog_update_button)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = DevanagariFontFamily,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleDetailOverlay(
    target: ArticleDetailTarget,
    onClose: () -> Unit,
    onEditUserPost: (BlogPost) -> Unit,
    onDeleteUserPost: (String) -> Unit,
) {
    BackHandler(onBack = onClose)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("article_detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.cd_back),
                    )
                }

                if (target is ArticleDetailTarget.UserPost) {
                    Row {
                        IconButton(
                            onClick = { onEditUserPost(target.post) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("article_detail_edit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(id = R.string.action_edit),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteUserPost(target.post.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("article_detail_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(id = R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (target) {
                    is ArticleDetailTarget.Curated -> {
                        val article = target.article
                        Image(
                            painter = painterResource(id = article.coverResId),
                            contentDescription = stringResource(id = R.string.cd_article_cover),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(MaterialTheme.shapes.large),
                            contentScale = ContentScale.Crop,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "${article.category.labelHi} • ${article.readMinutes} min read",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = DevanagariFontFamily,
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        Text(
                            text = "${article.emoji} ${article.title}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Text(
                                text = article.content,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = DevanagariFontFamily,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }

                    is ArticleDetailTarget.UserPost -> {
                        val post = target.post
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${post.parsedCategory.labelHi} • ${formatBlogTimestamp(post.updatedAt ?: post.createdAt)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = DevanagariFontFamily,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Text(
                                text = post.content,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = DevanagariFontFamily,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

private fun formatBlogTimestamp(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date)
}
