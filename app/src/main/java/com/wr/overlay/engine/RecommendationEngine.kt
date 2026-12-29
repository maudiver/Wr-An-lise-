package com.wr.overlay.engine

data class ItemIcon(
    val name: String,
    val iconKey: String,   // ex: "item_echoes_of_helia" para res/drawable/
    val shortLabel: String,
    val colorHex: String
)

data class DraftBuildPlan(
    val coreIcons: List<ItemIcon>,
    val laneFirstBuy: List<String>,
    val avoidItems: List<String>,
    val runeTip: String,
    val preObjectiveTip: String
)

class RecommendationEngine {

    private val healChamps = setOf("Soraka", "Aatrox", "Dr. Mundo", "Vladimir", "Warwick", "Swain", "Yuumi", "Nami", "Sona", "Milio")
    private val apBurstChamps = setOf("Ahri", "Syndra", "Lux", "Vex", "Katarina", "Evelynn", "Fizz", "Brand", "Hwei", "Orianna", "Veigar", "Annie")
    private val engageChamps = setOf("Nautilus", "Leona", "Alistar", "Rell", "Blitzcrank", "Malphite", "Rakan", "Jarvan IV", "Amumu", "Thresh")
    private val antiHealAllies = setOf("Brand", "Morgana", "Zyra", "Singed", "Varus", "Katarina")

    fun generateDraftPlan(
        myChampion: String,
        myAllies: Set<String>,
        enemies: Set<String>
    ): DraftBuildPlan {
        val core = mutableListOf(
            ItemIcon("Foice Espectral", "item_spectral_sickle", "SUP", "#0284C7"),
            ItemIcon("Botas da Lucidez", "item_lucidity_boots", "BOTA", "#4F46E5"),
            ItemIcon("Ecos de Helia", "item_echoes_of_helia", "HEL", "#0D9488")
        )
        val laneBuy = mutableListOf("Item de suporte + Bota base")
        val avoid = mutableListOf<String>()

        val enemyHealCount = enemies.count { it in healChamps }
        val enemyApCount = enemies.count { it in apBurstChamps }
        val enemyEngageCount = enemies.count { it in engageChamps }
        val allyAlreadyAppliesAntiHeal = myAllies.any { it in antiHealAllies }

        if (enemyHealCount >= 2 && !allyAlreadyAppliesAntiHeal) {
            core.add(ItemIcon("Orbe do Esquecimento", "item_oblivion_orb", "C-CUR", "#DC2626"))
            laneBuy.add("Orbe do Esquecimento cedo")
        } else if (enemyHealCount >= 2 && allyAlreadyAppliesAntiHeal) {
            avoid.add("Corta-cura (seu time já aplica bem em área)")
            core.add(ItemIcon("Turíbulo Ardente", "item_ardent_censer", "TUR", "#D97706"))
        } else {
            core.add(ItemIcon("Cajado Água Fluente", "item_staff_of_flowing_water", "CAF", "#2563EB"))
        }

        if (enemyApCount >= 3) {
            core[1] = ItemIcon("Passos de Mercúrio", "item_mercury_treads", "MR", "#7C3AED")
            avoid.add("Botas de Armadura / foco em Armadura")
        } else if (enemyEngageCount >= 2) {
            core.add(ItemIcon("Redenção", "item_redemption", "RED", "#16A34A"))
        } else {
            core.add(ItemIcon("Convergência de Zeke", "item_zekes", "ZEK", "#475569"))
        }

        val runeTip = when {
            enemyApCount >= 3 -> "Orbe Anulador + resistência mágica"
            enemyEngageCount >= 2 -> "Guardião / Osso Revestido contra burst de engage"
            else -> "Aery padrão + Fonte da Vida"
        }

        val preObjective = if (enemyEngageCount >= 2) {
            "Chegue 35–40s antes no dragão e warde da distância; não dê facecheck."
        } else {
            "Ajude a puxar a wave do mid/bot antes de rotacionar para o 1º objetivo."
        }

        return DraftBuildPlan(
            coreIcons = core.take(5),
            laneFirstBuy = laneBuy,
            avoidItems = avoid.ifEmpty { listOf("Nenhum conflito crítico de item no seu time") },
            runeTip = "$myChampion: $runeTip",
            preObjectiveTip = preObjective
        )
    }
}
