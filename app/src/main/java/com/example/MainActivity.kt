package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.data.CloudRoomInvite
import com.example.data.PlayRole
import com.example.ui.MainViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.LoadoutScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.OwnerPanelScreen
import com.example.ui.theme.BloodCrimsonBright
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrassGold
import com.example.ui.theme.DreadHavenTheme
import com.example.ui.theme.DreadSurface
import com.example.ui.theme.DreadSurfaceElevated
import com.example.ui.theme.DreadSurfaceHigh
import com.example.ui.theme.DreadVoid
import com.example.ui.theme.FogAsh
import com.example.ui.theme.OwnerPurple
import com.example.ui.theme.SpectralTeal
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            DreadHavenTheme {
                DreadHavenAuthGate()
            }
        }
    }
}

@Composable
private fun DreadHavenAuthGate() {
    val auth = remember { Firebase.auth }
    var firebaseUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            firebaseUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = firebaseUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { firebaseUser = auth.currentUser }
        )
    } else {
        key(user.uid) {
            val vm: MainViewModel = viewModel(key = user.uid)
            LaunchedEffect(user.uid) {
                vm.onAuthenticatedUserReady()
            }
            DreadHavenApp(viewModel = vm)
        }
    }
}

private data class NavTabItem(
    val screen: AppScreen,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val navItems = listOf(
    NavTabItem(AppScreen.HOME, "Haven", Icons.Rounded.Home, "nav_home"),
    NavTabItem(AppScreen.LEVELS, "Sectors", Icons.Rounded.Map, "nav_levels"),
    NavTabItem(AppScreen.FRIENDS, "Friends", Icons.Rounded.PersonAdd, "nav_friends"),
    NavTabItem(AppScreen.LOBBY, "Squad", Icons.Rounded.Groups, "nav_lobby"),
    NavTabItem(AppScreen.LOADOUT, "Armory", Icons.Rounded.Storefront, "nav_loadout")
)

@Composable
fun DreadHavenApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val registeredAccounts by viewModel.registeredAccounts.collectAsStateWithLifecycle()
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val incomingInvites by viewModel.incomingInvites.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val ownerConfig by viewModel.ownerConfig.collectAsStateWithLifecycle()
    val selectedLevelId by viewModel.selectedLevelId.collectAsStateWithLifecycle()
    val selectedLoadoutTab by viewModel.selectedLoadoutTab.collectAsStateWithLifecycle()
    val roomCode by viewModel.roomCode.collectAsStateWithLifecycle()
    val squadBotsEnabled by viewModel.squadBotsEnabled.collectAsStateWithLifecycle()
    val localPlayerReady by viewModel.localPlayerReady.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val matchHistory by viewModel.matchHistory.collectAsStateWithLifecycle()
    val ownerAnnouncement by viewModel.ownerAnnouncement.collectAsStateWithLifecycle()
    val liveGameState by viewModel.liveGameState.collectAsStateWithLifecycle()
    val lastMatchResult by viewModel.lastMatchResult.collectAsStateWithLifecycle()

    val micLevel by viewModel.micMonitor.level.collectAsStateWithLifecycle()
    val micListening by viewModel.micMonitor.isListening.collectAsStateWithLifecycle()
    val micSpeaking by viewModel.micMonitor.isSpeaking.collectAsStateWithLifecycle()
    val micError by viewModel.micMonitor.errorMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val onSignOutAction = remember(viewModel, credentialManager) {
        { viewModel.signOut(credentialManager) }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // System back button returns to Home or pauses active match
    BackHandler(enabled = currentScreen != AppScreen.HOME) {
        if (currentScreen == AppScreen.GAME) {
            viewModel.togglePause()
        } else {
            viewModel.navigate(AppScreen.HOME)
        }
    }

    if (currentScreen == AppScreen.GAME) {
        val gs = liveGameState
        if (gs != null) {
            GameScreen(
                gameState = gs,
                profile = profile,
                ownerConfig = ownerConfig,
                lastResult = lastMatchResult,
                micListening = micListening,
                hasMicPermission = viewModel.micMonitor.hasPermission(),
                chatMessages = chatMessages,
                onMoveInput = viewModel::updateMoveInput,
                onAimAngle = viewModel::updateAimAngle,
                onSprintChange = viewModel::setSprinting,
                onToggleFlashlight = viewModel::toggleFlashlight,
                onTriggerAction = viewModel::triggerContextAction,
                onUseQuickItem = viewModel::useQuickItemInGame,
                onTogglePause = viewModel::togglePause,
                onRetry = viewModel::retryLastMatch,
                onExitToHaven = { viewModel.navigate(AppScreen.HOME) },
                onMicEnable = viewModel::onMicPermissionGranted,
                onMicDisable = viewModel::stopMic,
                onSendChat = viewModel::sendChat,
                onOwnerSpawnMonster = viewModel::ownerSpawnMonsterLive,
                onOwnerToggleFullbright = viewModel::ownerToggleFullbright,
                onOwnerSwitchRole = viewModel::switchRoleLive,
                onMonsterLunge = viewModel::triggerMonsterLunge,
                onMonsterRoar = viewModel::triggerMonsterRoar,
                onMonsterStalk = viewModel::triggerMonsterStalk
            )
            return
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DreadVoid)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = DreadVoid,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = DreadSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = currentScreen == item.screen
                            val accent = if (item.screen == AppScreen.FRIENDS) OwnerPurple else BloodCrimsonBright
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigate(item.screen) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = BoneWhite,
                                    indicatorColor = DreadSurfaceHigh,
                                    unselectedIconColor = FogAsh,
                                    unselectedTextColor = FogAsh
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DreadSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = currentScreen == item.screen
                            val accent = if (item.screen == AppScreen.FRIENDS) OwnerPurple else BloodCrimsonBright
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigate(item.screen) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = BoneWhite,
                                    indicatorColor = DreadSurfaceHigh,
                                    unselectedIconColor = FogAsh,
                                    unselectedTextColor = FogAsh
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                        NavigationRailItem(
                            selected = currentScreen == AppScreen.OWNER,
                            onClick = { viewModel.navigate(AppScreen.OWNER) },
                            icon = { Icon(Icons.Rounded.Shield, contentDescription = "Owner") },
                            label = { Text("Owner", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = OwnerPurple,
                                selectedTextColor = BoneWhite,
                                indicatorColor = DreadSurfaceHigh,
                                unselectedIconColor = if (ownerConfig.isUnlocked) OwnerPurple.copy(alpha = 0.7f) else FogAsh,
                                unselectedTextColor = FogAsh
                            ),
                            modifier = Modifier.testTag("nav_owner")
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 760.dp).fillMaxSize()
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220))) togetherWith
                                fadeOut(tween(150))
                        },
                        label = "screen_transition"
                    ) { screen ->
                        when (screen) {
                            AppScreen.HOME -> HomeScreen(
                                profile = profile,
                                ownerConfig = ownerConfig,
                                selectedLevelId = selectedLevelId,
                                friendCount = friends.count { it.status == "ACCEPTED" },
                                matchHistory = matchHistory,
                                ownerAnnouncement = ownerAnnouncement,
                                onDismissAnnouncement = viewModel::dismissAnnouncement,
                                onPlayNow = { viewModel.launchMatch(selectedLevelId, PlayRole.SURVIVOR) },
                                onPlayAsMonster = { monster ->
                                    viewModel.launchMatch(selectedLevelId, PlayRole.MONSTER, monster)
                                },
                                onOpenScreen = viewModel::navigate,
                                onOpenLoadout = viewModel::openLoadout,
                                onToggleSound = viewModel::toggleSound,
                                onSignOut = onSignOutAction,
                                modifier = contentModifier
                            )
                            AppScreen.LEVELS -> LevelsScreen(
                                profile = profile,
                                ownerConfig = ownerConfig,
                                selectedLevelId = selectedLevelId,
                                onSelectLevel = { viewModel.selectLevel(it.id) },
                                onUnlockLevel = viewModel::unlockLevel,
                                onLaunchLevel = { viewModel.launchMatch(it.id, PlayRole.SURVIVOR) },
                                onPlayAsMonster = { viewModel.launchMatch(it.id, PlayRole.MONSTER, it.monster) },
                                onOpenLobby = {
                                    viewModel.selectLevel(it.id)
                                    viewModel.navigate(AppScreen.LOBBY)
                                },
                                modifier = contentModifier
                            )
                            AppScreen.FRIENDS -> FriendsScreen(
                                profile = profile,
                                ownerConfig = ownerConfig,
                                friends = friends,
                                incomingInvites = incomingInvites,
                                onAddFriend = viewModel::addFriendByCode,
                                onAcceptFriend = { viewModel.acceptFriend(it.cloudDocId) },
                                onRemoveFriend = { viewModel.removeFriend(it.cloudDocId) },
                                onInviteToSquad = viewModel::inviteFriendToSquad,
                                onAcceptRoomInvite = viewModel::acceptRoomInvite,
                                onDeclineRoomInvite = viewModel::declineRoomInvite,
                                onGrantOwner = { viewModel.grantOwnerToCodeOrFriend(it.uid, it.friendName, it.friendCode) },
                                onRevokeOwner = { viewModel.revokeOwnerFromCodeOrUid(it.uid.ifBlank { it.friendCode }) },
                                modifier = contentModifier
                            )
                            AppScreen.LOBBY -> LobbyScreen(
                                profile = profile,
                                ownerConfig = ownerConfig,
                                selectedLevelId = selectedLevelId,
                                roomCode = roomCode,
                                squadMembers = remember(profile, ownerConfig.isUnlocked, squadBotsEnabled, localPlayerReady, micSpeaking, activeRoom) {
                                    viewModel.getSquadMembers()
                                },
                                squadBotsEnabled = squadBotsEnabled,
                                micLevel = micLevel,
                                micListening = micListening,
                                micSpeaking = micSpeaking,
                                micError = micError,
                                hasMicPermission = viewModel.micMonitor.hasPermission(),
                                chatMessages = chatMessages,
                                onRegenerateRoomCode = viewModel::regenerateRoomCode,
                                onJoinRoom = viewModel::joinOnlineRoom,
                                onToggleSquadBots = viewModel::toggleSquadBots,
                                onToggleReady = viewModel::toggleLocalReady,
                                onMicPermissionGranted = viewModel::onMicPermissionGranted,
                                onStopMic = viewModel::stopMic,
                                onSendChat = viewModel::sendChat,
                                onUpdateCallsign = viewModel::updateDisplayName,
                                onDeploy = { viewModel.launchMatch(selectedLevelId, PlayRole.SURVIVOR) },
                                modifier = contentModifier
                            )
                            AppScreen.LOADOUT -> LoadoutScreen(
                                profile = profile,
                                ownerConfig = ownerConfig,
                                selectedTab = selectedLoadoutTab,
                                onSelectTab = viewModel::selectLoadoutTab,
                                onBuyItem = viewModel::buyItem,
                                onEquipQuickItem = viewModel::equipQuickItem,
                                onBuyOrEquipSkin = viewModel::buyOrEquipSkin,
                                modifier = contentModifier
                            )
                            AppScreen.OWNER -> OwnerPanelScreen(
                                profile = profile,
                                ownerConfig = ownerConfig,
                                selectedLevelId = selectedLevelId,
                                registeredAccounts = registeredAccounts,
                                onUnlock = viewModel::unlockOwner,
                                onLock = viewModel::lockOwner,
                                onSignOut = onSignOutAction,
                                onGrantCoins = viewModel::ownerGrantCoins,
                                onSetCoins = viewModel::ownerSetCoins,
                                onUnlockEverything = viewModel::ownerUnlockEverything,
                                onSelectPlayableMonster = viewModel::ownerSelectPlayableMonster,
                                onPlayAsMonster = { monster ->
                                    viewModel.launchMatch(selectedLevelId, PlayRole.MONSTER, monster)
                                },
                                onGrantOwnerTo = { viewModel.grantOwnerToCodeOrFriend(it) },
                                onRevokeOwnerFrom = viewModel::revokeOwnerFromCodeOrUid,
                                onToggleGodMode = viewModel::ownerToggleGodMode,
                                onToggleInfiniteStamina = viewModel::ownerToggleInfiniteStamina,
                                onToggleInfiniteBattery = viewModel::ownerToggleInfiniteBattery,
                                onToggleFullbright = viewModel::ownerToggleFullbright,
                                onToggleFreezeMonsters = viewModel::ownerToggleFreezeMonsters,
                                onToggleEnrageMonsters = viewModel::ownerToggleEnrageMonsters,
                                onSetMonsterSpeed = viewModel::ownerSetMonsterSpeed,
                                onSetCoinMultiplier = viewModel::ownerSetCoinMultiplier,
                                onSetExtraMonsters = viewModel::ownerSetExtraMonsters,
                                onBroadcast = viewModel::ownerBroadcast,
                                onResetProgress = viewModel::ownerResetProgress,
                                modifier = contentModifier
                            )
                            AppScreen.GAME -> Unit
                        }
                    }

                    // Live floating room invite banner outside Friends screen
                    val topInvite = incomingInvites.firstOrNull()
                    androidx.compose.animation.AnimatedVisibility(
                        visible = topInvite != null && currentScreen != AppScreen.FRIENDS,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .widthIn(max = 600.dp)
                    ) {
                        if (topInvite != null) {
                            LiveRoomInviteBanner(
                                invite = topInvite,
                                onAccept = { viewModel.acceptRoomInvite(topInvite) },
                                onDecline = { viewModel.declineRoomInvite(topInvite) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRoomInviteBanner(
    invite: CloudRoomInvite,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF210A10).copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(BloodCrimsonBright, BrassGold))),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floating_room_invite_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${invite.senderName} invited you!",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = BoneWhite
                )
                Text(
                    text = "Room ${invite.roomCode} • ${invite.levelName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGold
                )
            }
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = SpectralTeal),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("floating_invite_join_btn")
            ) {
                Text(
                    text = "JOIN",
                    color = DreadVoid,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            IconButton(
                onClick = onDecline,
                modifier = Modifier
                    .background(DreadSurfaceElevated, CircleShape)
                    .testTag("floating_invite_decline_btn")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Decline room invite", tint = FogAsh)
            }
        }
    }
}
