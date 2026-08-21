package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.CryptoManager
import com.example.data.model.CallType
import com.example.data.model.Conversation
import com.example.data.model.User
import com.example.data.remote.SupabaseService
import com.example.data.repository.ChatRepository
import com.example.data.repository.GeminiRepository
import com.example.media.VoiceManager
import com.example.notification.NotificationHelper
import com.example.ui.theme.EmeraldPrimary
import com.example.webrtc.CallManager

enum class NavDestination {
    MAIN_TABS,
    NEW_CHAT,
    CONVERSATION,
    GEMINI_CHAT
}

@Composable
fun MainScreen(
    repository: ChatRepository,
    geminiRepository: GeminiRepository,
    supabaseService: SupabaseService,
    cryptoManager: CryptoManager,
    voiceManager: VoiceManager,
    callManager: CallManager,
    notificationHelper: NotificationHelper,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Chats, 1 = Calls, 2 = Settings
    var currentDestination by remember { mutableStateOf(NavDestination.MAIN_TABS) }
    var activeConversation by remember { mutableStateOf<Conversation?>(null) }

    val activeCallState by callManager.callState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        when (currentDestination) {
            NavDestination.MAIN_TABS -> {
                Scaffold(
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == 0) Icons.Default.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Chats",
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        "Chats",
                                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("tab_chats")
                            )

                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == 1) Icons.Default.Call else Icons.Outlined.Call,
                                        contentDescription = "Calls",
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        "Calls",
                                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("tab_calls")
                            )

                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == 2) Icons.Default.Settings else Icons.Outlined.Settings,
                                        contentDescription = "Settings",
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        "Settings",
                                        fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("tab_settings")
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> ChatsScreen(
                                repository = repository,
                                onConversationClick = { conv ->
                                    activeConversation = conv
                                    currentDestination = NavDestination.CONVERSATION
                                },
                                onNewChatClick = {
                                    currentDestination = NavDestination.NEW_CHAT
                                },
                                onGeminiChatClick = {
                                    currentDestination = NavDestination.GEMINI_CHAT
                                }
                            )
                            1 -> CallsScreen(
                                repository = repository,
                                onStartCall = { peerId, peerUsername, peerDisplayName, peerAvatar, type ->
                                    callManager.startCall(peerId, peerUsername, peerDisplayName, peerAvatar, type)
                                }
                            )
                            2 -> SettingsScreen(
                                supabaseService = supabaseService,
                                repository = repository,
                                cryptoManager = cryptoManager,
                                notificationHelper = notificationHelper,
                                isDarkMode = isDarkMode,
                                onToggleDarkMode = onToggleDarkMode,
                                onLogout = onLogout
                            )
                        }
                    }
                }
            }

            NavDestination.NEW_CHAT -> {
                NewChatScreen(
                    supabaseService = supabaseService,
                    onBack = { currentDestination = NavDestination.MAIN_TABS },
                    onGeminiChatClick = { currentDestination = NavDestination.GEMINI_CHAT },
                    onUserSelected = { user ->
                        val convId = "conv_${user.id}"
                        activeConversation = Conversation(
                            id = convId,
                            participantId = user.id,
                            participantUsername = user.username,
                            participantDisplayName = user.displayName,
                            participantAvatar = user.avatarUrl,
                            isOnline = user.isOnline
                        )
                        currentDestination = NavDestination.CONVERSATION
                    },
                    onStartCall = { user, callType ->
                        callManager.startCall(
                            user.id,
                            user.username,
                            user.displayName,
                            user.avatarUrl,
                            callType
                        )
                    }
                )
            }

            NavDestination.CONVERSATION -> {
                activeConversation?.let { conv ->
                    ConversationScreen(
                        conversation = conv,
                        repository = repository,
                        cryptoManager = cryptoManager,
                        voiceManager = voiceManager,
                        onBack = { currentDestination = NavDestination.MAIN_TABS },
                        onStartCall = { peerId, peerUsername, peerDisplayName, peerAvatar, type ->
                            callManager.startCall(peerId, peerUsername, peerDisplayName, peerAvatar, type)
                        }
                    )
                } ?: run {
                    currentDestination = NavDestination.MAIN_TABS
                }
            }

            NavDestination.GEMINI_CHAT -> {
                GeminiChatScreen(
                    geminiRepository = geminiRepository,
                    onBack = { currentDestination = NavDestination.MAIN_TABS }
                )
            }
        }


        // WebRTC Voice/Video Call Overlay
        AnimatedVisibility(
            visible = activeCallState != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            activeCallState?.let { state ->
                CallScreen(callState = state, callManager = callManager)
            }
        }
    }
}
