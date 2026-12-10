package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameData
import com.example.data.GameScreen as ScreenRoute
import com.example.ui.components.CommandStrip
import com.example.ui.components.TopBar
import com.example.ui.dialogs.AdminPanelNoticeDialog
import com.example.ui.dialogs.ControlSchemeDialog
import com.example.ui.dialogs.CustomerAccountDialog
import com.example.ui.dialogs.PixCheckoutDialog
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HangarScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.ShipsScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.WorldsScreen
import com.example.ui.theme.LoritosFutureTheme
import com.example.ui.theme.SpaceBg
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LoritosFutureTheme {
                LoritosFutureApp()
            }
        }
    }
}

@Composable
fun LoritosFutureApp(
    vm: GameViewModel = viewModel(),
) {
    val save by vm.save.collectAsState()
    val screen by vm.screen.collectAsState()
    val activeMission by vm.activeMission.collectAsState()
    val missionRunId by vm.missionRunId.collectAsState()
    val lastResult by vm.lastResult.collectAsState()
    val paidWorlds by vm.paidUnlockedWorlds.collectAsState()
    val pixModalWorld by vm.pixModalWorld.collectAsState()
    val accountOpen by vm.accountModalOpen.collectAsState()
    val adminOpen by vm.adminModalOpen.collectAsState()
    val controlOpen by vm.controlModalOpen.collectAsState()

    BackHandler(enabled = screen != ScreenRoute.TITLE && screen != ScreenRoute.GAME) {
        vm.handleBackPress()
    }

    when (screen) {
        ScreenRoute.TITLE -> {
            TitleScreen(
                save = save,
                onEnterCommand = {
                    vm.soundEngine.playClick()
                    vm.navigate(ScreenRoute.MENU)
                },
                onQuickPlay = {
                    vm.soundEngine.playClick()
                    vm.quickPlay()
                },
                onOpenAccount = {
                    vm.soundEngine.playClick()
                    vm.setAccountModalOpen(true)
                },
                onOpenAdmin = {
                    vm.soundEngine.playClick()
                    vm.setAdminModalOpen(true)
                },
                onToggleSound = vm::toggleSound,
            )
        }

        ScreenRoute.GAME -> {
            val world = GameData.worldById(activeMission.worldId.id)
            val ship = GameData.shipById(save.selectedShipId)
            GameScreen(
                missionRunId = missionRunId,
                mission = activeMission,
                world = world,
                ship = ship,
                upgrades = save.upgrades,
                highScore = save.highScore,
                soundEnabled = save.soundEnabled,
                autoFireInitial = save.autoFire,
                controlScheme = save.controlScheme,
                soundEngine = vm.soundEngine,
                onToggleSound = vm::toggleSound,
                onToggleAutoFire = vm::toggleAutoFire,
                onChangeControlScheme = vm::setControlScheme,
                onFinishMission = vm::finishMission,
                onAbortMission = { vm.navigate(ScreenRoute.MENU) },
                onGoPhaseOne = vm::goToPhaseOne,
                onResetToPhaseOne = { vm.resetProgress(launchPhaseOne = true) },
            )
        }

        ScreenRoute.RESULTS -> {
            val result = lastResult
            if (result != null) {
                ResultsScreen(
                    result = result,
                    save = save,
                    paidUnlockedWorlds = paidWorlds,
                    onReplay = {
                        vm.soundEngine.playClick()
                        vm.launchMission(activeMission)
                    },
                    onNextMission = { nextId ->
                        vm.soundEngine.playClick()
                        vm.launchMission(GameData.missionById(nextId))
                    },
                    onRequestPayWorld = vm::openPixModal,
                    onGoHangar = {
                        vm.soundEngine.playClick()
                        vm.navigate(ScreenRoute.HANGAR)
                    },
                    onGoMenu = {
                        vm.soundEngine.playClick()
                        vm.navigate(ScreenRoute.MENU)
                    },
                    onGoPhaseOne = vm::goToPhaseOne,
                )
            } else {
                vm.navigate(ScreenRoute.MENU)
            }
        }

        else -> {
            Scaffold(
                containerColor = SpaceBg,
                topBar = {
                    TopBar(
                        currentScreen = screen,
                        onNavigate = { next ->
                            vm.soundEngine.playClick()
                            vm.navigate(next)
                        },
                        onQuickPlay = {
                            vm.soundEngine.playClick()
                            vm.quickPlay()
                        },
                    )
                },
            ) { innerPadding ->
                val scrollState = rememberScrollState()
                LaunchedEffect(screen) {
                    scrollState.scrollTo(0)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SpaceBg)
                        .verticalScroll(scrollState)
                        .navigationBarsPadding()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CommandStrip(
                        save = save,
                        onToggleSound = vm::toggleSound,
                        onOpenAccount = {
                            vm.soundEngine.playClick()
                            vm.setAccountModalOpen(true)
                        },
                        onOpenControls = {
                            vm.soundEngine.playClick()
                            vm.setControlModalOpen(true)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )

                    when (screen) {
                        ScreenRoute.MENU -> MainMenuScreen(
                            save = save,
                            paidUnlockedWorlds = paidWorlds,
                            onNavigate = { next ->
                                vm.soundEngine.playClick()
                                vm.navigate(next)
                            },
                            onLaunchMission = { m ->
                                vm.soundEngine.playClick()
                                vm.launchMission(m)
                            },
                            onRequestPayWorld = vm::openPixModal,
                            onOpenAdmin = {
                                vm.soundEngine.playClick()
                                vm.setAdminModalOpen(true)
                            },
                            onGoPhaseOne = vm::goToPhaseOne,
                            onResetProgress = vm::resetProgress,
                        )

                        ScreenRoute.WORLDS -> WorldsScreen(
                            save = save,
                            paidUnlockedWorlds = paidWorlds,
                            onSelectWorld = { id ->
                                vm.soundEngine.playClick()
                                vm.selectWorld(id)
                            },
                            onRequestPayWorld = vm::openPixModal,
                            onGoMissions = { vm.navigate(ScreenRoute.MISSIONS) },
                            onGoPhaseOne = vm::goToPhaseOne,
                            onResetToPhaseOne = { vm.resetProgress(launchPhaseOne = true) },
                        )

                        ScreenRoute.MISSIONS -> MissionsScreen(
                            save = save,
                            paidUnlockedWorlds = paidWorlds,
                            onSelectWorld = { id ->
                                vm.soundEngine.playClick()
                                vm.selectWorld(id)
                            },
                            onLaunchMission = { m ->
                                vm.soundEngine.playClick()
                                vm.launchMission(m)
                            },
                            onRequestPayWorld = vm::openPixModal,
                            onGoPhaseOne = vm::goToPhaseOne,
                            onResetToPhaseOne = { vm.resetProgress(launchPhaseOne = true) },
                        )

                        ScreenRoute.SHIPS -> ShipsScreen(
                            save = save,
                            onSelectShip = { id ->
                                vm.soundEngine.playClick()
                                vm.selectShip(id)
                            },
                            onUnlockShip = { id, cost ->
                                vm.soundEngine.playPickup()
                                vm.unlockShip(id, cost)
                            },
                        )

                        ScreenRoute.HANGAR -> HangarScreen(
                            save = save,
                            onUpgrade = { key, cost ->
                                vm.soundEngine.playPickup()
                                vm.upgradeStat(key, cost)
                            },
                        )

                        else -> Unit
                    }
                }
            }
        }
    }

    pixModalWorld?.let { world ->
        PixCheckoutDialog(
            world = world,
            onClose = vm::closePixModal,
        )
    }

    if (accountOpen) {
        CustomerAccountDialog(
            save = save,
            onClose = { vm.setAccountModalOpen(false) },
        )
    }

    if (adminOpen) {
        AdminPanelNoticeDialog(
            onClose = { vm.setAdminModalOpen(false) },
        )
    }

    if (controlOpen) {
        ControlSchemeDialog(
            current = save.controlScheme,
            onSelect = { scheme ->
                vm.soundEngine.playClick()
                vm.setControlScheme(scheme)
            },
            onClose = { vm.setControlModalOpen(false) },
        )
    }
}
