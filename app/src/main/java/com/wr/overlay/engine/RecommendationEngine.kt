package com.wr.overlay.engine

data class EnemyProfile(
    val name: String,
    val tags: Set<String> // ex: "heavy_heal", "heavy_ap_burst", "engage_tank"
)

data class BuildPlan(
    val laneFirstBuy: List<String>,
    val firstSkirmish: List<String>,
    val keystone: String,
    val runeAdjustments: List<String>,
    val preObjectiveTips: List<String>
)

class RecommendationEngine {

    fun generatePlan(
        enemies: List<EnemyProfile>,
        baseLane: List<String>,
        baseSkirmish: List<String>,
        baseKeystone: String
    ): BuildPlan {
        val laneItems = baseLane.toMutableList()
        val skirmishItems = baseSkirmish.toMutableList()
        val runeTips = mutableListOf<String>()
        val objectiveTips = mutableListOf<String>()

        val healCount = enemies.count { "heavy_heal" in it.tags }
        val apBurstCount = enemies.count { "heavy_ap_burst" in it.tags }
        val engageCount = enemies.count { "engage_tank" in it.tags }

        if (healCount >= 2) {
            laneItems.add("Orbe do Esquecimento (corta-cura cedo)")
        }
        if (apBurstCount >= 3) {
            runeTips.add("Priorize Orbe Anulador / resistência mágica na bota")
        }
        if (engageCount >= 2) {
            objectiveTips.add("Chegue 35–40s antes no rio e warde da distância; evite facecheck.")
        } else {
            objectiveTips.add("Ajude a puxar a rota do meio/bot antes de rotacionar para o primeiro dragão.")
        }

        return BuildPlan(
            laneFirstBuy = laneItems,
            firstSkirmish = skirmishItems,
            keystone = baseKeystone,
            runeAdjustments = runeTips.ifEmpty { listOf("Manter runas padrão Top 30 CN") },
            preObjectiveTips = objectiveTips
        )
    }
}
