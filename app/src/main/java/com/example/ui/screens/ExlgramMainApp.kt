package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOut
import com.example.model.UiState
import com.example.model.UserStory
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.ExlPremiumEmblem
import com.example.ui.components.ExlgramAvatar
import com.example.ui.components.ForwardMessageSheet
import com.example.ui.components.GoogleBlurredBackground
import com.example.ui.components.NewChatModalSheet
import com.example.ui.components.PublishStorySheet
import com.example.ui.components.StoryViewerDialog
import com.example.ui.components.UserRoleAndPremiumChip
import com.example.ui.theme.ExlAdminCrimson
import com.example.ui.theme.ExlDevTeal
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow
import com.example.ui.viewmodel.ExlgramViewModel
import kotlinx.coroutines.launch

const val ROUTE_CHATS = "chats"
const val ROUTE_CHANNELS = "channels"
const val ROUTE_CONTACTS = "contacts"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_CHAT_DETAIL = "chat/{chatId}"
const val ROUTE_EXL_PREMIUM = "exl_premium"
const val ROUTE_ADMIN_PANEL = "admin_panel"
const val ROUTE_DEV_PANEL = "developer_panel"

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MAIN_TABS = listOf(
    BottomTab(ROUTE_CHATS, "Чаты", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    BottomTab(ROUTE_CHANNELS, "Каналы", Icons.Filled.Campaign, Icons.Outlined.Campaign),
    BottomTab(ROUTE_CONTACTS, "Контакты", Icons.Filled.Contacts, Icons.Outlined.Contacts),
    BottomTab(ROUTE_SETTINGS, "Настройки", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun ExlgramMainApp(
    viewModel: ExlgramViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()
    val premiumTransactions by viewModel.premiumTransactions.collectAsStateWithLifecycle()
    val isAdminOrDev by viewModel.isAdminOrDev.collectAsStateWithLifecycle()
    val adminAllUsers by viewModel.adminAllUsers.collectAsStateWithLifecycle()
    val adminList by viewModel.adminListState.collectAsStateWithLifecycle()
    val devOverlayEnabled by viewModel.devOverlayEnabled.collectAsStateWithLifecycle()
    val devLogs by viewModel.devLogs.collectAsStateWithLifecycle()

    val chatListState by viewModel.chatListState.collectAsStateWithLifecycle()
    val publicChatsState by viewModel.publicChatsState.collectAsStateWithLifecycle()
    val foldersState by viewModel.foldersState.collectAsStateWithLifecycle()
    val contactsState by viewModel.contactsState.collectAsStateWithLifecycle()
    val discoverableState by viewModel.discoverableHandlesState.collectAsStateWithLifecycle()
    val stories by viewModel.storiesState.collectAsStateWithLifecycle()
    val draftsMap by viewModel.draftsMap.collectAsStateWithLifecycle()
    val activeChatState by viewModel.activeChatState.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val activeChatGifts by viewModel.activeChatGifts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val forwardSource by viewModel.forwardSourceMessage.collectAsStateWithLifecycle()

    var showNewChatSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showPublishStorySheet by remember { mutableStateOf(false) }
    var activeViewingStory by remember { mutableStateOf<UserStory?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_CHATS
    val myProfile = (myProfileState as? UiState.Success)?.data
    val contactsList = (contactsState as? UiState.Success)?.data.orEmpty()
    val discoverableList = (discoverableState as? UiState.Success)?.data.orEmpty()
    val chatItemsList = (chatListState as? UiState.Success)?.data.orEmpty()
    val publicChatsList = (publicChatsState as? UiState.Success)?.data.orEmpty()
    val isPremiumUser = myProfile?.premiumActive == true || wallet.activePlan == "exl_premium"

    GoogleBlurredBackground(
        blurIntensity = settings.blurLevel,
        motionEnabled = settings.motionEffects
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedWidth = maxWidth >= 840.dp
            val showPrimaryChrome = currentRoute in MAIN_TABS.map { it.route }

            val openChat: (String) -> Unit = { chatId ->
                viewModel.selectChat(chatId)
                if (!isExpandedWidth) {
                    navController.navigate("chat/$chatId") {
                        launchSingleTop = true
                    }
                }
            }

            val navigateTopTab: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(ROUTE_CHATS) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            val openSpecialRoute: (String) -> Unit = { route ->
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = showPrimaryChrome,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                        modifier = Modifier.width(292.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            GoogleBrandBlue.copy(alpha = 0.22f),
                                            GoogleBrandRed.copy(alpha = 0.14f),
                                            GoogleBrandYellow.copy(alpha = 0.14f),
                                            GoogleBrandGreen.copy(alpha = 0.18f)
                                        )
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .padding(horizontal = 18.dp, vertical = 16.dp)
                            ) {
                                ExlgramAvatar(
                                    name = myProfile?.displayName ?: "Exlgram Google",
                                    photoUrl = myProfile?.photoUrl,
                                    avatarBase64 = myProfile?.avatarBase64,
                                    emojiStatus = myProfile?.emojiStatus,
                                    size = 56.dp,
                                    online = true
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = myProfile?.displayName ?: "Exlgram Google",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                UserRoleAndPremiumChip(
                                    roleBadge = myProfile?.roleBadge,
                                    premiumActive = isPremiumUser
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "@${myProfile?.username ?: "..."}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        NavigationDrawerItem(
                            label = { Text("Exl premium") },
                            icon = { ExlPremiumEmblem(size = 20.dp) },
                            badge = {
                                if (wallet.vaultUnlocked) {
                                    Text("${wallet.exlBalance}", style = MaterialTheme.typography.labelMedium)
                                }
                            },
                            selected = currentRoute == ROUTE_EXL_PREMIUM,
                            onClick = {
                                scope.launch { drawerState.close() }
                                openSpecialRoute(ROUTE_EXL_PREMIUM)
                            },
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("drawer_exl_premium_item")
                        )

                        if (isAdminOrDev) {
                            NavigationDrawerItem(
                                label = { Text("Админ-панель") },
                                icon = { Icon(Icons.Filled.Shield, contentDescription = null, tint = ExlAdminCrimson) },
                                selected = currentRoute == ROUTE_ADMIN_PANEL,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    openSpecialRoute(ROUTE_ADMIN_PANEL)
                                },
                                modifier = Modifier
                                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                                    .testTag("drawer_admin_panel_item")
                            )
                            NavigationDrawerItem(
                                label = { Text("Панель разработчика") },
                                icon = { Icon(Icons.Filled.Code, contentDescription = null, tint = ExlDevTeal) },
                                selected = currentRoute == ROUTE_DEV_PANEL,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    openSpecialRoute(ROUTE_DEV_PANEL)
                                },
                                modifier = Modifier
                                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                                    .testTag("drawer_dev_panel_item")
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }

                        NavigationDrawerItem(
                            label = { Text("Избранное") },
                            icon = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = null) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                openChat("saved_${viewModel.currentUserId}")
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Создать группу / канал") },
                            icon = { Icon(Icons.Outlined.GroupAdd, contentDescription = null) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showNewChatSheet = true
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Создать папку чатов") },
                            icon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showCreateFolderDialog = true
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Контакты") },
                            icon = { Icon(Icons.Outlined.Contacts, contentDescription = null) },
                            selected = currentRoute == ROUTE_CONTACTS,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTopTab(ROUTE_CONTACTS)
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Публичные каналы") },
                            icon = { Icon(Icons.Outlined.Campaign, contentDescription = null) },
                            selected = currentRoute == ROUTE_CHANNELS,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTopTab(ROUTE_CHANNELS)
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        NavigationDrawerItem(
                            label = { Text("Настройки Exlgram") },
                            icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                            selected = currentRoute == ROUTE_SETTINGS,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTopTab(ROUTE_SETTINGS)
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (!isExpandedWidth && showPrimaryChrome) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f),
                                tonalElevation = 2.dp
                            ) {
                                MAIN_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                modifier = Modifier.size(if (settings.compactMode) 21.dp else 24.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        alwaysShowLabel = !settings.compactMode,
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentRoute == ROUTE_CHATS) {
                            FloatingActionButton(
                                onClick = { showNewChatSheet = true },
                                shape = RoundedCornerShape(16.dp),
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .size(if (settings.compactMode) 50.dp else 56.dp)
                                    .testTag("new_chat_fab")
                            ) {
                                Icon(Icons.Filled.Create, contentDescription = "Новое сообщение")
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isExpandedWidth) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.80f)
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                MAIN_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                            VerticalDivider()
                        }

                        val listPaneModifier = if (isExpandedWidth) {
                            Modifier.width(360.dp).fillMaxHeight()
                        } else {
                            Modifier.fillMaxSize()
                        }

                        Box(modifier = listPaneModifier) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_CHATS
                            ) {
                                composable(ROUTE_CHATS) {
                                    ChatsScreen(
                                        currentUid = viewModel.currentUserId,
                                        myProfile = myProfile,
                                        chatListState = chatListState,
                                        foldersState = foldersState,
                                        stories = stories,
                                        draftsMap = draftsMap,
                                        compactMode = settings.compactMode,
                                        searchQuery = searchQuery,
                                        selectedChatId = selectedChatId,
                                        onSearchQueryChange = viewModel::setSearchQuery,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onOpenProfileSheet = { navigateTopTab(ROUTE_SETTINGS) },
                                        onSelectChat = openChat,
                                        onTogglePin = viewModel::togglePinChat,
                                        onToggleMute = viewModel::toggleMuteChat,
                                        onToggleArchive = viewModel::toggleArchiveChat,
                                        onCreateFolderClick = { showCreateFolderDialog = true },
                                        onAddStoryClick = { showPublishStorySheet = true },
                                        onStoryClick = { activeViewingStory = it }
                                    )
                                }

                                composable(ROUTE_CHANNELS) {
                                    ChannelsScreen(
                                        currentUid = viewModel.currentUserId,
                                        publicChatsState = publicChatsState,
                                        compactMode = settings.compactMode,
                                        onOpenChat = openChat,
                                        onJoinOrLeave = viewModel::joinOrLeaveChat,
                                        onBoostChannel = viewModel::boostChannel,
                                        onCreateChannelClick = { showNewChatSheet = true }
                                    )
                                }

                                composable(ROUTE_CONTACTS) {
                                    ContactsScreen(
                                        contactsState = contactsState,
                                        discoverableState = discoverableState,
                                        compactMode = settings.compactMode,
                                        onSearchHandle = viewModel::searchByHandle,
                                        onAddContact = viewModel::addContact,
                                        onRemoveContact = viewModel::removeContact,
                                        onStartChatWithHandle = { handle ->
                                            viewModel.openDirectChat(handle, openChat)
                                        },
                                        onStartChatWithContact = { contact ->
                                            viewModel.openDirectChatFromContact(contact, openChat)
                                        }
                                    )
                                }

                                composable(ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        myProfileState = myProfileState,
                                        settings = settings,
                                        wallet = wallet,
                                        isAdminOrDev = isAdminOrDev,
                                        foldersState = foldersState,
                                        onOpenSavedMessages = { openChat("saved_${viewModel.currentUserId}") },
                                        onOpenExlPremium = { openSpecialRoute(ROUTE_EXL_PREMIUM) },
                                        onOpenAdminPanel = { openSpecialRoute(ROUTE_ADMIN_PANEL) },
                                        onOpenDeveloperPanel = { openSpecialRoute(ROUTE_DEV_PANEL) },
                                        onUpdateProfile = viewModel::updateProfile,
                                        onUpdateAvatar = viewModel::updateProfileAvatar,
                                        onUpdateEmojiStatus = viewModel::updateEmojiStatus,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onCreateFolderClick = { showCreateFolderDialog = true },
                                        onDeleteFolder = viewModel::deleteFolder,
                                        onSignOutClick = {
                                            viewModel.setOnlineStatus(false)
                                            signOut(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = onSignedOut
                                            )
                                        }
                                    )
                                }

                                composable(ROUTE_EXL_PREMIUM) {
                                    ExlPremiumScreen(
                                        wallet = wallet,
                                        transactions = premiumTransactions,
                                        publicChats = publicChatsList,
                                        blurIntensity = settings.blurLevel,
                                        onBack = { navController.popBackStack() },
                                        onUnlockVault = viewModel::unlockPremiumVault,
                                        onLockVault = viewModel::lockPremiumVault,
                                        onActivatePremium = viewModel::activatePremium,
                                        onUnlockPerk = viewModel::unlockPerk,
                                        onBoostChannel = viewModel::boostChannel
                                    )
                                }

                                composable(ROUTE_ADMIN_PANEL) {
                                    AdminPanelScreen(
                                        isAdminOrDev = isAdminOrDev,
                                        allUsers = adminAllUsers,
                                        admins = adminList,
                                        publicChats = publicChatsList,
                                        blurIntensity = settings.blurLevel,
                                        onBack = { navController.popBackStack() },
                                        onGrantExlPremium = viewModel::adminGrantExlPremium,
                                        onSetUserRole = viewModel::adminSetUserRole,
                                        onDeletePublicChat = viewModel::adminDeletePublicChat
                                    )
                                }

                                composable(ROUTE_DEV_PANEL) {
                                    DeveloperPanelScreen(
                                        isAdminOrDev = isAdminOrDev,
                                        uid = viewModel.currentUserId,
                                        email = viewModel.currentUserEmail,
                                        emailVerified = viewModel.isEmailVerified,
                                        authProvider = viewModel.authProviderId,
                                        chatsCount = chatItemsList.size,
                                        publicChatsCount = publicChatsList.size,
                                        contactsCount = contactsList.size,
                                        foldersCount = (foldersState as? UiState.Success)?.data?.size ?: 0,
                                        blurLevel = settings.blurLevel,
                                        devOverlayEnabled = devOverlayEnabled,
                                        devLogs = devLogs,
                                        onBack = { navController.popBackStack() },
                                        onChangeBlurLevel = { lvl -> viewModel.updateSettings(blurLevel = lvl) },
                                        onToggleDevOverlay = viewModel::toggleDevOverlay,
                                        onSyncFounderAccount = viewModel::syncFounderAccount,
                                        onClearLogs = viewModel::clearDevLogs,
                                        onOpenAdminPanel = { openSpecialRoute(ROUTE_ADMIN_PANEL) }
                                    )
                                }

                                composable(
                                    route = ROUTE_CHAT_DETAIL,
                                    arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                                ) { backStack ->
                                    val chatId = backStack.arguments?.getString("chatId")
                                    LaunchedEffect(chatId) {
                                        if (!chatId.isNullOrBlank() && selectedChatId != chatId) {
                                            viewModel.selectChat(chatId)
                                        }
                                    }
                                    ChatDetailScreen(
                                        currentUid = viewModel.currentUserId,
                                        chatState = activeChatState,
                                        messagesState = activeMessagesState,
                                        giftsById = activeChatGifts,
                                        discoverableUsers = discoverableList,
                                        initialDraft = chatId?.let { draftsMap[it] }.orEmpty(),
                                        walletBalance = wallet.exlBalance,
                                        vaultUnlocked = wallet.vaultUnlocked,
                                        settings = settings,
                                        isPremiumActive = isPremiumUser,
                                        showBackButton = true,
                                        onBack = {
                                            viewModel.selectChat(null)
                                            navController.popBackStack()
                                        },
                                        onDraftChange = viewModel::saveDraft,
                                        onSendMessage = { chat, text, img, reply, silent ->
                                            viewModel.sendTextOrImageMessage(chat, text, img, reply, silent)
                                        },
                                        onSendPoll = { chat, q, opts ->
                                            viewModel.sendPoll(chat, q, opts)
                                        },
                                        onSendGift = viewModel::sendExlGift,
                                        onClaimGift = viewModel::claimExlGift,
                                        onEditMessage = { cId, mId, text ->
                                            viewModel.editMessage(cId, mId, text)
                                        },
                                        onDeleteMessage = viewModel::deleteMessage,
                                        onToggleReaction = viewModel::toggleReaction,
                                        onVotePoll = viewModel::votePoll,
                                        onPinMessage = viewModel::pinMessage,
                                        onForwardMessage = viewModel::startForwarding,
                                        onJoinOrLeave = viewModel::joinOrLeaveChat,
                                        onUpdateChatInfo = viewModel::updateChatInfo,
                                        onAddMember = viewModel::addMemberToChat,
                                        onRemoveMember = viewModel::removeMemberFromChat,
                                        onToggleAdmin = viewModel::toggleChatAdmin,
                                        onBoostChannel = viewModel::boostChannel,
                                        onMessagesVisible = viewModel::markActiveChatMessagesRead
                                    )
                                }
                            }
                        }

                        if (isExpandedWidth) {
                            VerticalDivider()
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                ChatDetailScreen(
                                    currentUid = viewModel.currentUserId,
                                    chatState = activeChatState,
                                    messagesState = activeMessagesState,
                                    giftsById = activeChatGifts,
                                    discoverableUsers = discoverableList,
                                    initialDraft = selectedChatId?.let { draftsMap[it] }.orEmpty(),
                                    walletBalance = wallet.exlBalance,
                                    vaultUnlocked = wallet.vaultUnlocked,
                                    settings = settings,
                                    isPremiumActive = isPremiumUser,
                                    showBackButton = false,
                                    onBack = {},
                                    onDraftChange = viewModel::saveDraft,
                                    onSendMessage = { chat, text, img, reply, silent ->
                                        viewModel.sendTextOrImageMessage(chat, text, img, reply, silent)
                                    },
                                    onSendPoll = { chat, q, opts ->
                                        viewModel.sendPoll(chat, q, opts)
                                    },
                                    onSendGift = viewModel::sendExlGift,
                                    onClaimGift = viewModel::claimExlGift,
                                    onEditMessage = { cId, mId, text ->
                                        viewModel.editMessage(cId, mId, text)
                                    },
                                    onDeleteMessage = viewModel::deleteMessage,
                                    onToggleReaction = viewModel::toggleReaction,
                                    onVotePoll = viewModel::votePoll,
                                    onPinMessage = viewModel::pinMessage,
                                    onForwardMessage = viewModel::startForwarding,
                                    onJoinOrLeave = viewModel::joinOrLeaveChat,
                                    onUpdateChatInfo = viewModel::updateChatInfo,
                                    onAddMember = viewModel::addMemberToChat,
                                    onRemoveMember = viewModel::removeMemberFromChat,
                                    onToggleAdmin = viewModel::toggleChatAdmin,
                                    onBoostChannel = viewModel::boostChannel,
                                    onMessagesVisible = viewModel::markActiveChatMessagesRead
                                )
                            }
                        }
                    }
                }
            }

            if (devOverlayEnabled) {
                Surface(
                    shape = CircleShape,
                    color = ExlDevTeal.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 4.dp)
                ) {
                    Text(
                        text = "DEV • ${viewModel.currentUserId.take(8)} • ${chatItemsList.size} чатов • ${settings.blurLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            if (showNewChatSheet) {
                NewChatModalSheet(
                    contacts = contactsList,
                    discoverableUsers = discoverableList,
                    onDismiss = { showNewChatSheet = false },
                    onStartDirectChat = { handle ->
                        showNewChatSheet = false
                        viewModel.openDirectChat(handle, openChat)
                    },
                    onCreateGroupOrChannel = { type, isPublic, title, desc, selectedContacts ->
                        showNewChatSheet = false
                        viewModel.createGroupOrChannel(type, isPublic, title, desc, selectedContacts, openChat)
                    }
                )
            }

            if (showCreateFolderDialog) {
                CreateFolderDialog(
                    onCreateFolder = { title, iconKey, types ->
                        viewModel.createFolder(title, iconKey, types)
                        showCreateFolderDialog = false
                    },
                    onDismiss = { showCreateFolderDialog = false }
                )
            }

            if (showPublishStorySheet) {
                PublishStorySheet(
                    onDismiss = { showPublishStorySheet = false },
                    onPublish = viewModel::publishStory
                )
            }

            activeViewingStory?.let { story ->
                StoryViewerDialog(
                    stories = stories,
                    initialStory = story,
                    currentUid = viewModel.currentUserId,
                    onDismiss = { activeViewingStory = null },
                    onMarkViewed = viewModel::markStoryViewed,
                    onReact = viewModel::reactToStory,
                    onDelete = viewModel::deleteStory
                )
            }

            if (forwardSource != null) {
                ForwardMessageSheet(
                    currentUid = viewModel.currentUserId,
                    chats = chatItemsList,
                    onSelectChat = { targetChat ->
                        viewModel.forwardMessageTo(targetChat)
                    },
                    onDismiss = viewModel::clearForwarding
                )
            }
        }
    }
}
