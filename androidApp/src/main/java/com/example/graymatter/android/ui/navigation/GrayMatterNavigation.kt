package com.example.graymatter.android.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.graymatter.android.ui.addtotopic.AddToTopicScreen
import com.example.graymatter.feature.notes.resourcedetail.ResourceDetailScreen
import com.example.graymatter.android.ui.home.HomeScreen
import com.example.graymatter.android.ui.home.RecentResourcesScreen
import com.example.graymatter.android.ui.library.LibraryScreen
import com.example.graymatter.android.ui.viewmodel.DraftingViewModel
import com.example.graymatter.android.ui.newentry.NewEntryScreen
import com.example.graymatter.feature.notes.topicsynthesis.TopicSynthesisScreen
import com.example.graymatter.android.ui.components.MarkdownEditor
import com.example.graymatter.android.ui.viewmodel.GrayMatterViewModel
import com.example.graymatter.domain.business.ExportService
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.example.graymatter.feature.settings.SettingsScreen
import com.example.graymatter.android.ui.template.TemplatesManagementScreen
import com.example.graymatter.android.ui.tags.TagManagementScreen
import com.example.graymatter.android.ui.tags.TagEntriesScreen
import com.example.graymatter.android.ui.trash.RecentlyDeletedScreen
import com.example.graymatter.android.util.FileUtils
import kotlinx.coroutines.launch

import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlinx.coroutines.flow.first
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Main navigation graph for Gray Matter app.
 */
@kotlin.OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@androidx.compose.runtime.Composable
fun GrayMatterNavigation(
    navController: NavHostController = rememberNavController(),
    initialSharedUri: Uri? = null,
    modifier: Modifier = Modifier
) {
    val viewModel: GrayMatterViewModel = koinViewModel()
    val trashViewModel: com.example.graymatter.android.ui.viewmodel.TrashViewModel = koinViewModel()
    val templateViewModel: com.example.graymatter.android.ui.viewmodel.TemplateViewModel = koinViewModel()
    val tagViewModel: com.example.graymatter.android.ui.viewmodel.TagViewModel = koinViewModel()
    val homeViewModel: com.example.graymatter.android.ui.viewmodel.HomeViewModel = koinViewModel()
    val librarySearchViewModel: com.example.graymatter.android.ui.library.LibrarySearchViewModel = koinViewModel()
    val draftingViewModel: com.example.graymatter.android.ui.viewmodel.DraftingViewModel = koinViewModel()
    val opinionRepository: com.example.graymatter.data.OpinionRepository = koinInject()
    val resourceRepository: com.example.graymatter.data.ResourceRepository = koinInject()

    val topics by viewModel.topicsStream.collectAsStateWithLifecycle(initialValue = emptyList())
    val items by viewModel.resourceEntriesStream.collectAsStateWithLifecycle(initialValue = emptyList())
    val templates by templateViewModel.templates.collectAsStateWithLifecycle()
    var editingResource by remember { mutableStateOf<com.example.graymatter.domain.Resource?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val referenceSelectorViewModel: com.example.graymatter.viewmodel.ReferenceSelectorViewModel = koinInject()

    LaunchedEffect(initialSharedUri) {
        if (initialSharedUri != null) {
            navController.navigate(NavigationDestination.NewEntry.route)
        }
    }

    NavHost(
        navController = navController,
        startDestination = NavigationDestination.Home.route,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300)
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300)
            )
        }
    ) {
        // Main Pager (Home, Library, Profile)
        composable(
            route = NavigationDestination.Home.route,
            enterTransition = {
                if (initialState.destination.route?.startsWith("knowledge_graph") == true) {
                    // Special case: Slide in from left (towards right/end) from Relatrix
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(300)
                    )
                } else {
                    // Default forward behavior: Slide in from right (towards start)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(300)
                    )
                }
            },
            popEnterTransition = {
                // Default back behavior: Slide in from left (towards right/end)
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(300)
                )
            }
        ) {
            val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 3 })
            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            
            androidx.compose.material3.Scaffold(
                bottomBar = {
                    if (!isLandscape) {
                        com.example.graymatter.android.ui.GrayMatterBottomBar(
                            currentRoute = when (pagerState.currentPage) {
                                0 -> NavigationDestination.Home.route
                                1 -> NavigationDestination.Library.route
                                2 -> NavigationDestination.KnowledgeGraph.route
                                else -> NavigationDestination.Home.route
                            },
                            onNavigateToHome = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                            onNavigateToLibrary = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                            onNavigateToRelatrix = { coroutineScope.launch { pagerState.animateScrollToPage(2) } }
                        )
                    }
                }
            ) { paddingValues ->
                Row(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                    if (isLandscape) {
                        com.example.graymatter.android.ui.GrayMatterNavigationRail(
                            currentRoute = when (pagerState.currentPage) {
                                0 -> NavigationDestination.Home.route
                                1 -> NavigationDestination.Library.route
                                2 -> NavigationDestination.KnowledgeGraph.route
                                else -> NavigationDestination.Home.route
                            },
                            onNavigateToHome = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                            onNavigateToLibrary = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                            onNavigateToRelatrix = { coroutineScope.launch { pagerState.animateScrollToPage(2) } }
                        )
                    }
                    
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        beyondBoundsPageCount = 0
                    ) { page ->
                    when (page) {
                        0 -> {

                            HomeScreen(
                                viewModel = viewModel,
                                homeViewModel = homeViewModel,
                                onCreateNewEntryClick = {
                                    navController.navigate(NavigationDestination.NewEntry.route)
                                },
                                onItemClick = { resourceEntryId ->
                                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(resourceEntryId))
                                },
                                onNavigateToRecentResources = {
                                    navController.navigate(NavigationDestination.RecentResources.route)
                                },
                                onNavigateToSettings = {
                                    navController.navigate(NavigationDestination.Settings.route)
                                }
                            )
                        }
                        1 -> {
                            LibraryScreen(
                                topics = topics,
                                onTopicClick = { topic ->
                                    navController.navigate(NavigationDestination.TopicDetail.buildRoute(topic.id))
                                },
                                onNavigateToHome = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(0) }
                                },
                                onCreateClick = {
                                    navController.navigate(NavigationDestination.NewEntry.route)
                                },
                                onNavigateToGraph = {
                                    navController.navigate(NavigationDestination.KnowledgeGraph.buildRoute())
                                },
                                onCreateNewTopic = { topicName ->
                                    coroutineScope.launch { viewModel.createTopic(topicName) }
                                },
                                onDeleteTopics = { ids -> viewModel.deleteTopics(ids) },
                                onUndoDeleteTopics = { ids -> viewModel.undoDeleteTopics(ids) },
                                onRenameTopic = { id, name -> viewModel.renameTopic(id, name) },
                                onExportLibrary = { uri ->
                                    coroutineScope.launch {
                                        android.widget.Toast.makeText(context, "Exporting library...", android.widget.Toast.LENGTH_SHORT).show()
                                        val exportManager = org.koin.java.KoinJavaComponent.getKoin().get<com.example.graymatter.android.export.LibraryExportManager>()
                                        val result = exportManager.exportLibraryToZip(context, uri)
                                        if (result.isSuccess) {
                                            android.widget.Toast.makeText(context, "Library exported successfully!", android.widget.Toast.LENGTH_LONG).show()
                                        } else {
                                            android.widget.Toast.makeText(context, "Export failed: ${result.exceptionOrNull()?.message}", android.widget.Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                onExportTopicMarkdown = { topic ->
                                    coroutineScope.launch {
                                        val topicItems = viewModel.getResourceEntriesByTopic(topic.id).first()
                                        val markdown = ExportService.exportTopicSummary(topic, topicItems)
                                        shareText(context, markdown, "Topic Analysis: ${topic.name}")
                                    }
                                },
                                onExportTopicPdf = { topic ->
                                    coroutineScope.launch {
                                        val topicItems = viewModel.getResourceEntriesByTopic(topic.id).first()
                                        val pdfFile = com.example.graymatter.android.export.PdfExportService.generateTopicPdf(context, topic, topicItems)
                                        if (pdfFile != null) {
                                            com.example.graymatter.android.export.PdfExportService.sharePdf(context, pdfFile, "Topic Analysis: ${topic.name}")
                                        } else {
                                            android.widget.Toast.makeText(context, "Failed to generate PDF", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onViewTopicInRelatrix = { topicId ->
                                    navController.navigate(NavigationDestination.KnowledgeGraph.buildRoute(topicId))
                                },
                                onUpdateOrder = { ids -> viewModel.updateTopicOrder(ids) },
                                onUpdateTopicColor = { id, color -> viewModel.updateTopicColor(id, color) },
                                onMoveTopic = { id, parentId -> viewModel.moveTopicToParent(id, parentId) },
                                librarySearchViewModel = librarySearchViewModel,
                                onNavigateToResourceDetail = { id, focusId ->
                                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(id, focusOpinionId = focusId, searchQuery = librarySearchViewModel.searchQuery))
                                },
                                onNavigateToFileViewer = { id, query ->
                                    navController.navigate(NavigationDestination.FileViewer.buildRoute(id, searchQuery = query ?: librarySearchViewModel.searchQuery))
                                }
                            )
                        }
                        2 -> {
                            val graphViewModel: com.example.graymatter.feature.graph.KnowledgeGraphViewModel = koinViewModel()

                            // Force fresh data on every navigation — ViewModel is cached so init only runs once
                            LaunchedEffect(Unit) {
                                graphViewModel.loadGraphData()
                            }

                            com.example.graymatter.feature.graph.KnowledgeGraphScreen(
                                viewModel = graphViewModel,
                                initialSelectedNodeId = null,
                                onBackClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                                onNavigateHome = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                                onNodeDoubleTap = { node ->
                                    when (node.type) {
                                        com.example.graymatter.feature.graph.NodeType.TOPIC -> {
                                            navController.navigate(NavigationDestination.TopicDetail.buildRoute(node.id))
                                        }
                                        com.example.graymatter.feature.graph.NodeType.RESOURCE -> {
                                            val item = viewModel.resourceEntriesStream.value.find { it.resourceId == node.id }
                                            if (item != null) navController.navigate(NavigationDestination.ResourceDetail.buildRoute(item.id))
                                        }
                                        com.example.graymatter.feature.graph.NodeType.BOOKMARK -> {
                                            coroutineScope.launch {
                                                val bookmark = resourceRepository.getBookmarkById(node.id)
                                                if (bookmark != null) {
                                                    val item = viewModel.resourceEntriesStream.value.find { it.resourceId == bookmark.resourceId }
                                                    if (item != null) navController.navigate(NavigationDestination.ResourceDetail.buildRoute(item.id, bookmark.id))
                                                }
                                            }
                                        }
                                        else -> {
                                            coroutineScope.launch {
                                                val opinion = opinionRepository.getOpinionById(node.id)
                                                if (opinion != null) {
                                                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(opinion.itemId, opinion.id))
                                                }
                                            }
                                        }
                                    }
                                },
                                onNavigateToTopic = { topicId ->
                                    navController.navigate(NavigationDestination.TopicDetail.buildRoute(topicId))
                                },
                                onNavigateToResource = { resourceId ->
                                    val item = viewModel.resourceEntriesStream.value.find { it.resourceId == resourceId }
                                    if (item != null) navController.navigate(NavigationDestination.ResourceDetail.buildRoute(item.id))
                                }
                            )
                        }
                    }
                }
            } // Close Row
        } // Close Scaffold
        }

        // Profile Screen standalone route
        composable(route = NavigationDestination.Settings.route) {
            SettingsScreen(
                onNavigateToTemplates = {
                    navController.navigate(NavigationDestination.TemplateManagement.route)
                },
                onNavigateToRecentlyDeleted = {
                    navController.navigate(NavigationDestination.RecentlyDeleted.route)
                },
                onNavigateToLookups = {
                    navController.navigate(NavigationDestination.Lookups.route)
                },
                onNavigateToSecurityBackup = {
                    navController.navigate(NavigationDestination.SecurityBackupSettings.route)
                },
                onNavigateToBackupSettings = {
                    navController.navigate(NavigationDestination.SecurityBackupSettings.route)
                },
                onNavigateToSecuritySettings = {
                    navController.navigate(NavigationDestination.SecurityBackupSettings.route)
                },
                onNavigateToAppearanceSettings = {
                    navController.navigate(NavigationDestination.AppearanceSettings.route)
                },
                onNavigateToLanguageSettings = {
                    navController.navigate(NavigationDestination.LanguageSettings.route)
                },
                onNavigateToTags = {
                    navController.navigate(NavigationDestination.TagManagement.route)
                },
                onExportLibrary = { uri ->
                    coroutineScope.launch {
                        android.widget.Toast.makeText(context, "Exporting library...", android.widget.Toast.LENGTH_SHORT).show()
                        val exportManager = org.koin.java.KoinJavaComponent.getKoin().get<com.example.graymatter.android.export.LibraryExportManager>()
                        val result = exportManager.exportLibraryToZip(context, uri)
                        if (result.isSuccess) {
                            android.widget.Toast.makeText(context, "Library exported successfully!", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            android.widget.Toast.makeText(context, "Export failed: ${result.exceptionOrNull()?.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(route = NavigationDestination.TagManagement.route) {
            TagManagementScreen(
                tagViewModel = tagViewModel,
                onBackClick = { navController.popBackStack() },
                onTagClick = { tagId ->
                    navController.navigate(NavigationDestination.TagEntries.buildRoute(tagId))
                },
                onExportPdf = { tag ->
                    coroutineScope.launch {
                        val opinions = tagViewModel.getOpinionsByTagId(tag.id).first()
                        val resources = homeViewModel.allRecentResourceEntryDetails.first()
                        val resourceMap = resources.associateBy { it.resourceEntry.id } + resources.associateBy { it.resource.id }
                        val pdfFile = com.example.graymatter.android.export.PdfExportService.generateTagPdf(
                            context,
                            tag,
                            opinions,
                            resourceMap
                        )
                        if (pdfFile != null) {
                            com.example.graymatter.android.export.PdfExportService.sharePdf(context, pdfFile, "Tag Export: ${tag.name}")
                        } else {
                            android.widget.Toast.makeText(context, "Failed to generate PDF", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }
        
        composable(
            route = NavigationDestination.TagEntries.route,
            arguments = listOf(
                navArgument(NavigationDestination.TagEntries.ARG_TAG_ID) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val tagId = backStackEntry.arguments?.getString(NavigationDestination.TagEntries.ARG_TAG_ID) ?: return@composable
            TagEntriesScreen(
                tagId = tagId,
                tagViewModel = tagViewModel,
                onBackClick = { navController.popBackStack() },
                onItemClick = { resourceEntryId, opinionId ->
                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(resourceEntryId, opinionId))
                },
                onExportPdf = {
                    coroutineScope.launch {
                        val tag = tagViewModel.allTags.value.find { it.id == tagId }
                        if (tag != null) {
                            val opinions = tagViewModel.getOpinionsByTagId(tag.id).first()
                            val resources = homeViewModel.allRecentResourceEntryDetails.first()
                            val resourceMap = resources.associateBy { it.resourceEntry.id } + resources.associateBy { it.resource.id }
                            val pdfFile = com.example.graymatter.android.export.PdfExportService.generateTagPdf(
                                context,
                                tag,
                                opinions,
                                resourceMap
                            )
                            if (pdfFile != null) {
                                com.example.graymatter.android.export.PdfExportService.sharePdf(context, pdfFile, "Tag Export: ${tag.name}")
                            } else {
                                android.widget.Toast.makeText(context, "Failed to generate PDF", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            )
        }

        // Topic Detail Screen (Synthesis)
        composable(
            route = NavigationDestination.TopicDetail.route,
            arguments = listOf(
                navArgument(NavigationDestination.TopicDetail.ARG_TOPIC_ID) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val topicId = backStackEntry.arguments?.getString(NavigationDestination.TopicDetail.ARG_TOPIC_ID)
            val topic = topics.find { it.id == topicId }
            
            // Collect resources for this topic
            val topicItems by viewModel.getResourceEntriesByTopic(topicId ?: "").collectAsStateWithLifecycle(initialValue = emptyList())
            val resources = topicItems.map { it.resource }

            TopicSynthesisScreen(
                topic = topic,
                resources = resources,
                referenceSelectorViewModel = referenceSelectorViewModel,
                topics = topics,
                onTopicClick = { subtopic ->
                    navController.navigate(NavigationDestination.TopicDetail.buildRoute(subtopic.id))
                },
                onCreateSubtopic = { subtopicName ->
                    coroutineScope.launch { viewModel.createTopic(subtopicName, parentId = topicId) }
                },
                onMoveTopic = { targetTopicId, parentId ->
                    viewModel.moveTopicToParent(targetTopicId, parentId)
                },
                onDeleteResources = { resourceIds ->
                    val entryIds = resourceIds.mapNotNull { resId -> 
                        topicItems.find { entry -> entry.resource.id == resId }?.resourceEntry?.id 
                    }
                    entryIds.forEach { viewModel.deleteResourceEntry(it) }
                    entryIds
                },
                onUndoDeleteResources = { entryIds ->
                    if (entryIds.isNotEmpty()) {
                        viewModel.undoDeleteResourceEntries(entryIds)
                    }
                },
                onMoveResources = { resourceIds, targetTopicId ->
                    val entryIds = resourceIds.mapNotNull { resId -> 
                        topicItems.find { entry -> entry.resource.id == resId }?.resourceEntry?.id 
                    }
                    entryIds.forEach { entryId ->
                        homeViewModel.assignTopicToResourceEntry(entryId, targetTopicId)
                    }
                },
                onBackClick = { navController.popBackStack() },
                onAddResource = {
                    navController.navigate(NavigationDestination.NewEntry.route + "?topicId=$topicId")
                },
                onResourceClick = { resource ->
                    val item = topicItems.find { entry -> entry.resource.id == resource.id }?.resourceEntry
                    item?.let {
                        navController.navigate(NavigationDestination.ResourceDetail.buildRoute(it.id))
                    }
                },
                onSaveOverallOpinion = { notes, selectedReferences ->
                    topic?.id?.let { viewModel.updateTopicNotes(it, notes, selectedReferences) }
                },
                onDeleteTopic = {
                    topicId?.let { 
                        viewModel.deleteTopic(it)
                        navController.popBackStack()
                    }
                },
                onRenameTopic = { newName ->
                    topicId?.let { viewModel.renameTopic(it, newName) }
                },
                onExport = {
                    topic?.let { t ->
                        val markdown = ExportService.exportTopicSummary(t, topicItems)
                        shareText(context, markdown, "Topic Analysis: ${t.name}")
                    }
                },
                onExportPdf = {
                    topic?.let { t ->
                        val pdfFile = com.example.graymatter.android.export.PdfExportService.generateTopicPdf(context, t, topicItems)
                        if (pdfFile != null) {
                            com.example.graymatter.android.export.PdfExportService.sharePdf(context, pdfFile, "Topic Analysis: ${t.name}")
                        } else {
                            android.widget.Toast.makeText(context, "Failed to generate PDF", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onViewInGraph = { id -> 
                    navController.navigate(NavigationDestination.KnowledgeGraph.buildRoute(id))
                },
                onLoadLinks = { id -> viewModel.getLinksForTopic(id) }
            )
        }

        // New Entry Screen
        composable(
            route = NavigationDestination.NewEntry.route + "?topicId={topicId}",
            arguments = listOf(
                navArgument("topicId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val topicId = backStackEntry.arguments?.getString("topicId")
            NewEntryScreen(
                templateViewModel = templateViewModel,
                draftingViewModel = draftingViewModel,
                referenceSelectorViewModel = referenceSelectorViewModel,
                tagViewModel = tagViewModel,
                preSelectedTopicId = topicId,
                sharedUri = initialSharedUri,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(NavigationDestination.Home.route) {
                        popUpTo(NavigationDestination.Home.route) { inclusive = true }
                    }
                },
                onNavigateToAddToTopic = { resourceEntryId ->
                    navController.navigate("add_to_topic/$resourceEntryId")
                }
            )
        }

        // Resource Detail Screen
        composable(
            route = NavigationDestination.ResourceDetail.route,
            arguments = listOf(
                navArgument(NavigationDestination.ResourceDetail.ARG_RESOURCE_ENTRY_ID) { type = NavType.StringType },
                navArgument(NavigationDestination.ResourceDetail.ARG_FOCUS_OPINION_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val resourceEntryId = backStackEntry.arguments?.getString(NavigationDestination.ResourceDetail.ARG_RESOURCE_ENTRY_ID) ?: return@composable
            val focusOpinionId = backStackEntry.arguments?.getString(NavigationDestination.ResourceDetail.ARG_FOCUS_OPINION_ID)
            val itemDetails by viewModel.getResourceEntryDetails(resourceEntryId).collectAsStateWithLifecycle(initialValue = null)
            val readingProgress by viewModel.getReadingProgressStream(itemDetails?.resource?.id ?: "").collectAsStateWithLifecycle(initialValue = null)

            ResourceDetailScreen(
                resourceEntryDetails = itemDetails,
                readingProgress = readingProgress,
                focusOpinionId = focusOpinionId,
                templates = templates,
                referenceSelectorViewModel = referenceSelectorViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenResource = {
                    itemDetails?.resource?.let { resource ->
                        when (resource.type) {
                            com.example.graymatter.domain.ResourceType.WEB_LINK -> {
                                if (resource.url != null) {
                                    viewModel.openUrlInBrowser(context, resource.url!!)
                                }
                            }
                            com.example.graymatter.domain.ResourceType.PDF,
                            com.example.graymatter.domain.ResourceType.MARKDOWN -> {
                                // Check integrity before opening
                                if (FileUtils.verifyFileExists(resource.filePath)) {
                                    navController.navigate(NavigationDestination.FileViewer.buildRoute(resource.id))
                                } else {
                                    android.widget.Toast.makeText(context, "File missing from storage", android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                            else -> {
                                resource.filePath?.let { path ->
                                    FileUtils.openFileWithIntent(context, path)
                                }
                            }
                        }
                    }
                },
                onOpenBookmark = { bookmark ->
                    navController.navigate(NavigationDestination.FileViewer.buildRoute(bookmark.resourceId, bookmark.page))
                },
                onUpdateDescription = { desc, refs ->
                    viewModel.updateResourceEntryDescription(resourceEntryId, desc, refs)
                },
                onAddOpinion = { text, confidence, selectedLinks, tags, imagePath ->
                    viewModel.addOpinion(resourceEntryId, text, confidence, imagePath = imagePath, referenceLinks = selectedLinks, tags = tags)
                },
                onUpdateOpinion = { opinionId, text, confidence, date, selectedLinks, tags, imagePath ->
                    viewModel.updateOpinion(opinionId, text, confidence, date, imagePath = imagePath, referenceLinks = selectedLinks, tags = tags)
                },
                onDeleteOpinion = { opinionId ->
                    viewModel.deleteOpinion(opinionId)
                },
                onDeleteBookmark = { bookmarkId ->
                    viewModel.deleteBookmark(bookmarkId)
                },
                onUndoDeleteBookmark = { bookmarkId ->
                    viewModel.undoDeleteBookmark(bookmarkId)
                },
                onUpdateBookmark = { id, text, conf, date ->
                    viewModel.updateBookmark(id, text, conf, date)
                },
                onShareBookmark = { bookmark ->
                    val tempOpinion = com.example.graymatter.domain.Opinion(
                        id = bookmark.id,
                        itemId = bookmark.resourceId,
                        text = bookmark.opinion ?: bookmark.title ?: "",
                        confidenceScore = bookmark.confidenceScore ?: 0,
                        pageNumber = bookmark.page,
                        createdAt = bookmark.createdAt,
                        updatedAt = bookmark.createdAt
                    )
                    val imageFile = com.example.graymatter.android.export.PngShareService.generateOpinionImage(context, tempOpinion, itemDetails?.resource?.title)
                    if (imageFile != null) {
                        com.example.graymatter.android.export.PngShareService.shareImage(context, imageFile, "Shared from GrayMatter")
                    } else {
                        android.widget.Toast.makeText(context, "Failed to generate image", android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                onShareBookmarkMarkdown = { bookmark ->
                    val tempOpinion = com.example.graymatter.domain.Opinion(
                        id = bookmark.id,
                        itemId = bookmark.resourceId,
                        text = bookmark.opinion ?: bookmark.title ?: "",
                        confidenceScore = bookmark.confidenceScore ?: 0,
                        pageNumber = bookmark.page,
                        createdAt = bookmark.createdAt,
                        updatedAt = bookmark.createdAt
                    )
                    val markdown = ExportService.exportOpinion(tempOpinion, itemDetails?.resource?.title)
                    shareText(context, markdown, "Bookmark")
                },
                onRenameResource = { newName ->
                    itemDetails?.resource?.let { resource ->
                        // Maintain extension when renaming if it's a file
                        val finalName = if (resource.type != com.example.graymatter.domain.ResourceType.WEB_LINK && !newName.contains(".")) {
                            val oldExt = resource.title?.substringAfterLast('.', "") ?: ""
                            if (oldExt.isNotEmpty()) "$newName.$oldExt" else newName
                        } else newName
                        
                        viewModel.renameResource(resource.id, finalName)
                    }
                },
                onDeleteResourceEntry = {
                    viewModel.deleteResourceEntry(resourceEntryId)
                },
                onUndoDeleteResourceEntry = {
                    viewModel.undoDeleteResourceEntry(resourceEntryId)
                },
                onUndoDeleteOpinion = { opinionId -> 
                    viewModel.undoDeleteOpinion(opinionId)
                },
                onEditNote = {
                    editingResource = itemDetails?.resource
                },
                onExport = { filteredOpinions ->
                    itemDetails?.let { details ->
                        val markdown = ExportService.exportResourceHistory(details, filteredOpinions)
                        shareText(context, markdown, "Opinion History: ${details.resource.title ?: "Untitled"}")
                    }
                },
                onExportPdf = { filteredOpinions ->
                    itemDetails?.let { details ->
                        val pdfFile = com.example.graymatter.android.export.PdfExportService.generateResourceHistoryPdf(context, details, filteredOpinions)
                        if (pdfFile != null) {
                            com.example.graymatter.android.export.PdfExportService.sharePdf(context, pdfFile, "Opinion History: ${details.resource.title ?: "Untitled"}")
                        } else {
                            android.widget.Toast.makeText(context, "Failed to generate PDF", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onShareOpinion = { opinion ->
                    val imageFile = com.example.graymatter.android.export.PngShareService.generateOpinionImage(context, opinion, itemDetails?.resource?.title)
                    if (imageFile != null) {
                        com.example.graymatter.android.export.PngShareService.shareImage(context, imageFile, "Shared from GrayMatter")
                    } else {
                        android.widget.Toast.makeText(context, "Failed to generate image", android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                onShareOpinionMarkdown = { opinion ->
                    val markdown = ExportService.exportOpinion(opinion, itemDetails?.resource?.title)
                    shareText(context, markdown, "Knowledge Reflection")
                },
                onLoadLinks = { opinionId -> viewModel.getLinksForOpinion(opinionId) },
                onLoadTags = { opinionId -> viewModel.getTagsForOpinion(opinionId) },
                onLoadResourceLinks = { resourceId -> viewModel.getLinksForResource(resourceId) },
                onNavigateToTag = { tagId ->
                    navController.navigate(NavigationDestination.TagEntries.buildRoute(tagId))
                },
                onViewInGraphClick = { resourceId -> 
                    navController.navigate(NavigationDestination.KnowledgeGraph.buildRoute(resourceId)) 
                },
                onMoveToTopic = { 
                    navController.navigate(NavigationDestination.AddToTopic.buildRoute(resourceEntryId))
                },
                onGoToTopic = { topicId ->
                    navController.navigate(NavigationDestination.TopicDetail.buildRoute(topicId))
                },
                onNavigateToKnowledgeLink = { link ->
                    when (link) {
                        is com.example.graymatter.domain.ReferenceSelectorItem.TopicItem -> {
                            navController.navigate(NavigationDestination.TopicDetail.buildRoute(link.id))
                        }
                        is com.example.graymatter.domain.ReferenceSelectorItem.ResourceItem -> {
                            val targetItem = items.find { it.resourceId == link.id }
                            if (targetItem != null) {
                                navController.navigate(NavigationDestination.ResourceDetail.buildRoute(targetItem.id))
                            }
                        }
                        is com.example.graymatter.domain.ReferenceSelectorItem.DetailItem -> {
                            val targetItem = items.find { it.resourceId == link.resourceId }
                            if (targetItem != null) {
                                navController.navigate(NavigationDestination.ResourceDetail.buildRoute(targetItem.id, link.id))
                            }
                        }
                    }
                },
                onSaveTemplate = { templateViewModel.saveTemplate(it) },
                onNavigateToImageEditor = { uri: Uri, text: String, confidence: Int ->
                    navController.currentBackStackEntry?.savedStateHandle?.set("imageUri", uri)
                    navController.currentBackStackEntry?.savedStateHandle?.set("initialText", text)
                    navController.currentBackStackEntry?.savedStateHandle?.set("initialConfidence", confidence)
                    navController.navigate(NavigationDestination.ImageEditor.route)
                },
                imageResultPath = navController.currentBackStackEntry?.savedStateHandle?.get<String>("imagePath"),
                visualText = navController.currentBackStackEntry?.savedStateHandle?.get<String>("visualText"),
                visualConfidence = navController.currentBackStackEntry?.savedStateHandle?.get<Int>("visualConfidence"),
                onClearVisualResult = {
                    navController.currentBackStackEntry?.savedStateHandle?.remove<String>("imagePath")
                    navController.currentBackStackEntry?.savedStateHandle?.remove<String>("visualText")
                    navController.currentBackStackEntry?.savedStateHandle?.remove<Int>("visualConfidence")
                },
                generateUuid = { viewModel.generateUuid() }
            )

            // Overlay the editor if we are editing a note
            if (editingResource != null) {
                var showEditReferenceSelector by remember { mutableStateOf(false) }
                var editReferenceToInsert by remember { mutableStateOf<String?>(null) }
                var editSelectedReferences by remember { mutableStateOf(emptyList<com.example.graymatter.domain.ReferenceSelectorItem>()) }
                var currentEditorText by remember { mutableStateOf(editingResource?.extractedText ?: "") }

                // Load existing references on startup
                LaunchedEffect(editingResource?.id) {
                    editingResource?.id?.let { resId ->
                        viewModel.getLinksForResource(resId).collect { links ->
                            editSelectedReferences = links
                        }
                    }
                }

                // Robust reference synchronizer (matches NewEntryScreen)
                LaunchedEffect(currentEditorText) {
                    val regex = Regex("\\[\\[(.*?)\\]\\]")
                    val foundTexts = regex.findAll(currentEditorText).map { it.groupValues[1] }.toSet()
                    
                    editSelectedReferences = editSelectedReferences.filter { ref ->
                        val refText = when (ref) {
                            is com.example.graymatter.domain.ReferenceSelectorItem.TopicItem -> ref.name
                            is com.example.graymatter.domain.ReferenceSelectorItem.ResourceItem -> ref.title
                            is com.example.graymatter.domain.ReferenceSelectorItem.DetailItem -> ref.snippet
                        }
                        foundTexts.contains(refText) || foundTexts.any { it.endsWith(refText) }
                    }.distinctBy { it.id }
                }

                MarkdownEditor(
                    title = editingResource?.title ?: "Untitled",
                    initialText = editingResource?.extractedText ?: "",
                    onBackClick = { editingResource = null },
                    onTextChange = { currentEditorText = it },
                    onTitleChange = { newTitle -> 
                        editingResource?.let { res ->
                            viewModel.renameResource(res.id, newTitle)
                        }
                    },
                    onSave = { newText: String ->
                        editingResource?.let { res ->
                            viewModel.updateResourceText(res.id, newText, editSelectedReferences)
                            // Update the local snapshot so MarkdownEditor tracks saved state correctly
                            editingResource = res.copy(extractedText = newText)
                        }
                    },
                    onShowReferenceSelector = { 
                        referenceSelectorViewModel.clearSelection()
                        showEditReferenceSelector = true 
                    },
                    referenceToInsert = editReferenceToInsert,
                    onReferenceInserted = { editReferenceToInsert = null },
                    onReferenceTap = { refText ->
                        // Resolve the reference text to a navigation target
                        // Strip prefixes like "Topic: ", "Resource: ", "Knowledge: "
                        val cleanText = refText
                            .removePrefix("Topic: ")
                            .removePrefix("Resource: ")
                            .removePrefix("Knowledge: ")
                            .removeSuffix("...")
                            .trim()

                        // Try to find a matching topic (synchronous — already in memory)
                        val matchingTopic = topics.firstOrNull { 
                            it.name.equals(cleanText, ignoreCase = true) 
                        }
                        if (matchingTopic != null) {
                            editingResource = null
                            navController.navigate(NavigationDestination.TopicDetail.buildRoute(matchingTopic.id))
                            return@MarkdownEditor
                        }

                        // Try to find a matching resource (async lookup)
                        coroutineScope.launch {
                            for (entry in items) {
                                val resource = viewModel.getResourceForResourceEntry(entry.resourceId)
                                if (resource?.title?.contains(cleanText, ignoreCase = true) == true) {
                                    editingResource = null
                                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(entry.id))
                                    return@launch
                                }
                            }
                        }
                    }
                )
                
                if (showEditReferenceSelector) {
                    com.example.graymatter.android.ui.components.ReferenceSelectorSheet(
                        viewModel = referenceSelectorViewModel,
                        onDismissRequest = { showEditReferenceSelector = false },
                        onConfirm = { items ->
                            showEditReferenceSelector = false
                            editSelectedReferences = (editSelectedReferences + items).distinctBy { it.id }
                            
                            if (items.isNotEmpty()) {
                                val item = items.first()
                                val refText = when (item) {
                                    is com.example.graymatter.domain.ReferenceSelectorItem.TopicItem -> item.name
                                    is com.example.graymatter.domain.ReferenceSelectorItem.ResourceItem -> item.title
                                    is com.example.graymatter.domain.ReferenceSelectorItem.DetailItem -> item.snippet
                                }
                                editReferenceToInsert = "[[$refText]]"
                            }
                        }
                    )
                }
            }
        }

        // Add to Topic Screen
        composable(
            route = NavigationDestination.AddToTopic.route,
            arguments = listOf(
                navArgument(NavigationDestination.AddToTopic.ARG_RESOURCE_ENTRY_ID) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val resourceEntryId = backStackEntry.arguments?.getString(NavigationDestination.AddToTopic.ARG_RESOURCE_ENTRY_ID)
            val resourceEntryDetails by viewModel.getResourceEntryDetails(resourceEntryId ?: "").collectAsStateWithLifecycle(initialValue = null)
            val currentTopic = resourceEntryDetails?.topic

            AddToTopicScreen(
                topics = topics,
                currentTopicName = currentTopic?.name,
                currentTopicId = currentTopic?.id,
                onSelectTopic = { topic ->
                    resourceEntryId?.let { homeViewModel.assignTopicToResourceEntry(it, topic.id) }
                    navController.navigate(NavigationDestination.Home.route) {
                        popUpTo(NavigationDestination.Home.route)
                    }
                },
                onSelectTopicId = { topicId ->
                    resourceEntryId?.let { homeViewModel.assignTopicToResourceEntry(it, topicId) }
                    navController.navigate(NavigationDestination.Home.route) {
                        popUpTo(NavigationDestination.Home.route)
                    }
                },
                onCreateNewTopic = { topicName ->
                    coroutineScope.launch {
                        val newTopicId = viewModel.createTopic(topicName)
                        resourceEntryId?.let { homeViewModel.assignTopicToResourceEntry(it, newTopicId) }
                        navController.navigate(NavigationDestination.Home.route) {
                            popUpTo(NavigationDestination.Home.route)
                        }
                    }
                },
                onCreateTopicInParent = { name, parentId ->
                    viewModel.createTopic(name, parentId = parentId)
                },
                onCreateTopicPath = { segments, startParentId ->
                    viewModel.createOrGetTopicPath(segments, startParentId = startParentId)
                }
            )
        }

        // Search Screen (placeholder)
        composable(NavigationDestination.Search.route) {
            HomeScreen(
                viewModel = viewModel,
                homeViewModel = homeViewModel,
                onCreateNewEntryClick = {},
                onNavigateToRecentResources = {},
                onNavigateToSettings = {},
                onItemClick = {}
            )
        }

        // File Viewer
        composable(
            route = NavigationDestination.FileViewer.route,
            arguments = listOf(
                navArgument(NavigationDestination.FileViewer.ARG_RESOURCE_ID) { type = NavType.StringType },
                navArgument(NavigationDestination.FileViewer.ARG_PAGE) { 
                    type = NavType.IntType
                    defaultValue = -1 
                }
            )
        ) { backStackEntry ->
            val resourceId = backStackEntry.arguments?.getString(NavigationDestination.FileViewer.ARG_RESOURCE_ID) ?: return@composable
            val initialPage = backStackEntry.arguments?.getInt(NavigationDestination.FileViewer.ARG_PAGE) ?: -1
            val initialSearchQuery = backStackEntry.arguments?.getString(NavigationDestination.FileViewer.ARG_SEARCH_QUERY)
            
            val fileViewerViewModel: com.example.graymatter.feature.fileviewer.FileViewerViewModel = koinViewModel()

            com.example.graymatter.feature.fileviewer.FileViewerScreen(
                viewModel = fileViewerViewModel,
                referenceSelectorViewModel = referenceSelectorViewModel,
                resourceId = resourceId,
                initialPage = if (initialPage >= 0) initialPage else null,
                initialSearchQuery = initialSearchQuery,
                onBackClick = { navController.popBackStack() },
                onViewInGraph = { resId -> 
                    navController.navigate(NavigationDestination.KnowledgeGraph.buildRoute(resId)) 
                },
                onNavigateToLookupOrigin = { opinionId, itemId ->
                    // Navigate to the resource detail page and focus the dictionary opinion
                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(itemId, opinionId))
                }
            )
        }

        // Relatrix (Knowledge Graph) Screen
        composable(
            route = NavigationDestination.KnowledgeGraph.route,
            arguments = listOf(
                navArgument(NavigationDestination.KnowledgeGraph.ARG_NODE_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString(NavigationDestination.KnowledgeGraph.ARG_NODE_ID)
            
            val graphViewModel: com.example.graymatter.feature.graph.KnowledgeGraphViewModel = koinViewModel()

            // Force fresh data on every navigation — ViewModel is cached so init only runs once
            LaunchedEffect(Unit) {
                graphViewModel.loadGraphData()
            }

            com.example.graymatter.feature.graph.KnowledgeGraphScreen(
                viewModel = graphViewModel,
                initialSelectedNodeId = nodeId,
                onBackClick = { navController.popBackStack() },
                onNavigateHome = {
                    navController.navigate(NavigationDestination.Home.route) {
                        popUpTo(NavigationDestination.Home.route) { inclusive = true }
                    }
                },
                onNodeDoubleTap = { node ->
                    when (node.type) {
                        com.example.graymatter.feature.graph.NodeType.TOPIC -> {
                            navController.navigate(NavigationDestination.TopicDetail.buildRoute(node.id))
                        }
                        com.example.graymatter.feature.graph.NodeType.RESOURCE -> {
                            // Find corresponding item mapped to this resource
                            val item = viewModel.resourceEntriesStream.value.find { it.resourceId == node.id }
                            if (item != null) navController.navigate(NavigationDestination.ResourceDetail.buildRoute(item.id))
                        }
                        com.example.graymatter.feature.graph.NodeType.BOOKMARK -> {
                            coroutineScope.launch {
                                val bookmark = resourceRepository.getBookmarkById(node.id)
                                if (bookmark != null) {
                                    val item = viewModel.resourceEntriesStream.value.find { it.resourceId == bookmark.resourceId }
                                    if (item != null) navController.navigate(NavigationDestination.ResourceDetail.buildRoute(item.id, bookmark.id))
                                }
                            }
                        }
                        else -> {
                            // Opinions open the ItemDetail for their parent item
                            coroutineScope.launch {
                                val opinion = opinionRepository.getOpinionById(node.id)
                                if (opinion != null) {
                                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(opinion.itemId, opinion.id))
                                }
                            }
                        }
                    }
                },
                onNavigateToTopic = { topicId ->
                    navController.navigate(NavigationDestination.TopicDetail.buildRoute(topicId))
                },
                onNavigateToResource = { resourceId ->
                    val item = viewModel.resourceEntriesStream.value.find { it.resourceId == resourceId }
                    if (item != null) navController.navigate(NavigationDestination.ResourceDetail.buildRoute(item.id))
                }
            )
        }

        // Template Management Screen
        composable(
            route = NavigationDestination.TemplateManagement.route
        ) {
            TemplatesManagementScreen(
                templateViewModel = templateViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        // Recently Deleted Screen
        composable(
            route = NavigationDestination.RecentlyDeleted.route
        ) {
            RecentlyDeletedScreen(
                viewModel = viewModel,
                trashViewModel = trashViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        // Lookups Screen
        composable(
            route = NavigationDestination.Lookups.route
        ) {
            val lookupsViewModel: com.example.graymatter.feature.settings.LookupsViewModel = koinViewModel()
            com.example.graymatter.feature.settings.LookupsScreen(
                viewModel = lookupsViewModel,
                onBackClick = { navController.popBackStack() },
                onNavigateToOrigin = { itemId, opinionId ->
                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(itemId, opinionId))
                }
            )
        }

        // Recent Resources Screen
        composable(
            route = NavigationDestination.RecentResources.route
        ) {
            RecentResourcesScreen(
                homeViewModel = homeViewModel,
                onBackClick = { navController.popBackStack() },
                onItemClick = { resourceEntryId ->
                    navController.navigate(NavigationDestination.ResourceDetail.buildRoute(resourceEntryId))
                }
            )
        }

        // Image Editor Screen
        composable(
            route = NavigationDestination.ImageEditor.route
        ) {
            val imageUri = navController.previousBackStackEntry?.savedStateHandle?.get<Uri>("imageUri") ?: return@composable
            val initialText = navController.previousBackStackEntry?.savedStateHandle?.get<String>("initialText") ?: ""
            val initialConfidence = navController.previousBackStackEntry?.savedStateHandle?.get<Int>("initialConfidence") ?: 100
            
            com.example.graymatter.android.ui.components.ImageEditorScreen(
                imageUri = imageUri,
                initialText = initialText,
                initialConfidence = initialConfidence,
                onBackClick = { navController.popBackStack() },
                onSave = { bitmap, text, confidence ->
                    val path = FileUtils.saveBitmapToInternalStorage(context, bitmap)
                    navController.previousBackStackEntry?.savedStateHandle?.set("imagePath", path)
                    navController.previousBackStackEntry?.savedStateHandle?.set("visualText", text)
                    navController.previousBackStackEntry?.savedStateHandle?.set("visualConfidence", confidence)
                    navController.popBackStack()
                }
            )
        }

        // Combined Security & Back up Settings Screen
        composable(
            route = NavigationDestination.SecurityBackupSettings.route
        ) {
            val securityViewModel: com.example.graymatter.feature.settings.SecurityViewModel = koinViewModel()
            val backupViewModel: com.example.graymatter.feature.settings.BackupViewModel = koinViewModel()
            com.example.graymatter.feature.settings.SecurityBackupScreen(
                securityViewModel = securityViewModel,
                backupViewModel = backupViewModel,
                onExportLibrary = { uri ->
                    coroutineScope.launch {
                        android.widget.Toast.makeText(context, "Exporting library (unencrypted)...", android.widget.Toast.LENGTH_SHORT).show()
                        val exportManager = org.koin.java.KoinJavaComponent.getKoin().get<com.example.graymatter.android.export.LibraryExportManager>()
                        val result = exportManager.exportLibraryToZip(context, uri)
                        if (result.isSuccess) {
                            android.widget.Toast.makeText(context, "Library exported successfully!", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            android.widget.Toast.makeText(context, "Export failed: ${result.exceptionOrNull()?.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Legacy routes redirected cleanly to combined Security & Back up screen
        composable(
            route = NavigationDestination.BackupSettings.route
        ) {
            val securityViewModel: com.example.graymatter.feature.settings.SecurityViewModel = koinViewModel()
            val backupViewModel: com.example.graymatter.feature.settings.BackupViewModel = koinViewModel()
            com.example.graymatter.feature.settings.SecurityBackupScreen(
                securityViewModel = securityViewModel,
                backupViewModel = backupViewModel,
                onExportLibrary = { uri ->
                    coroutineScope.launch {
                        android.widget.Toast.makeText(context, "Exporting library (unencrypted)...", android.widget.Toast.LENGTH_SHORT).show()
                        val exportManager = org.koin.java.KoinJavaComponent.getKoin().get<com.example.graymatter.android.export.LibraryExportManager>()
                        val result = exportManager.exportLibraryToZip(context, uri)
                        if (result.isSuccess) {
                            android.widget.Toast.makeText(context, "Library exported successfully!", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            android.widget.Toast.makeText(context, "Export failed: ${result.exceptionOrNull()?.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = NavigationDestination.SecuritySettings.route
        ) {
            val securityViewModel: com.example.graymatter.feature.settings.SecurityViewModel = koinViewModel()
            val backupViewModel: com.example.graymatter.feature.settings.BackupViewModel = koinViewModel()
            com.example.graymatter.feature.settings.SecurityBackupScreen(
                securityViewModel = securityViewModel,
                backupViewModel = backupViewModel,
                onExportLibrary = { uri ->
                    coroutineScope.launch {
                        android.widget.Toast.makeText(context, "Exporting library (unencrypted)...", android.widget.Toast.LENGTH_SHORT).show()
                        val exportManager = org.koin.java.KoinJavaComponent.getKoin().get<com.example.graymatter.android.export.LibraryExportManager>()
                        val result = exportManager.exportLibraryToZip(context, uri)
                        if (result.isSuccess) {
                            android.widget.Toast.makeText(context, "Library exported successfully!", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            android.widget.Toast.makeText(context, "Export failed: ${result.exceptionOrNull()?.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Interface Language Settings Screen
        composable(
            route = NavigationDestination.LanguageSettings.route
        ) {
            com.example.graymatter.feature.settings.LanguageSettingsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // Appearance Settings Screen
        composable(
            route = NavigationDestination.AppearanceSettings.route
        ) {
            com.example.graymatter.android.ui.screens.AppearanceSettingsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

private fun shareText(context: Context, text: String, title: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Gray Matter Export", text)
    clipboard.setPrimaryClip(clip)
    
    val sendIntent: Intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, text)
        putExtra(Intent.EXTRA_TITLE, title)
        type = "text/plain"
    }

    val shareIntent = Intent.createChooser(sendIntent, null)
    context.startActivity(shareIntent)
}
