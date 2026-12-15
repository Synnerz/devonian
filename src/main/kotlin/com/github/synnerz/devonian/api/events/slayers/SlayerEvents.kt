package com.github.synnerz.devonian.api.events.slayers

import com.github.synnerz.devonian.api.events.ChatEvent
import com.github.synnerz.devonian.api.events.Event
import com.github.synnerz.devonian.api.events.EventBus
import com.github.synnerz.devonian.api.events.ScoreboardEvent
import com.github.synnerz.devonian.api.events.Threaded
import com.github.synnerz.devonian.api.events.WorldChangeEvent
import kotlinx.atomicfu.atomic

object SlayerEvents {
    val questStartedRegex = "^  SLAYER QUEST STARTED!$".toRegex()
    val hasQuestRegex = "^Slayer Quest$".toRegex()
    val bossSpawnedRegex = "^Slay the boss!".toRegex()
    val questCompletedRegex = "^Boss slain!$".toRegex()
    val questCompletedChatRegex = "^  SLAYER QUEST COMPLETE!$".toRegex()
    val questCompletedNoAutoStart = "^  NICE! SLAYER BOSS SLAIN!$".toRegex()
    val questFailedChatRegex = "^  SLAYER QUEST FAILED!$".toRegex()
    val slayerCocoonedSpawnRegex = "^  YOU COCOONED YOUR SLAYER BOSS$".toRegex()
    var hasQuestActive = atomic(false)

    class QuestStarted : Event
    @Threaded
    class BossSpawned : Event
    @Threaded
    class QuestCompleted(val _internal: Boolean = false) : Event
    class QuestFailed : Event

    fun initialize() {
        EventBus.on<ScoreboardEvent> { event ->
            // fallback in case the user started the quest before the mod knows
            // (meaning as re-launch mid-slayer quest)
            event.matches(hasQuestRegex)?.let {
                if (hasQuestActive.value) return@on

                hasQuestActive.value = true
                QuestStarted().post()

                return@on
            }

            event.matches(questCompletedRegex)?.let {
                hasQuestActive.value = false
                QuestCompleted().post()

                return@on
            }

            if (event.matches(bossSpawnedRegex) == null || !hasQuestActive.value) return@on

            BossSpawned().post()
        }

        EventBus.on<ChatEvent> { event ->
            event.matches(questStartedRegex)?.let {
                hasQuestActive.value = true
                QuestStarted().post()

                return@on
            }

            event.matches(slayerCocoonedSpawnRegex)?.let {
                hasQuestActive.value = true
                BossSpawned().post()

                return@on
            }

            event.matches(questCompletedChatRegex)?.let {
                hasQuestActive.value = false
                QuestCompleted().post()
                return@on
            }

            event.matches(questCompletedNoAutoStart)?.let {
                hasQuestActive.value = false
                QuestCompleted().post()
                return@on
            }

            event.matches(questFailedChatRegex)?.let {
                hasQuestActive.value = false
                QuestFailed().post()
                return@on
            }
        }

        EventBus.on<WorldChangeEvent> {
            reset()
        }
    }

    private fun reset() {
        hasQuestActive.value = false
        QuestCompleted(true).post()
    }
}