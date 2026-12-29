package com.wr.overlay.engine

data class ItemIcon(
    val name: String,
    val iconKey: String,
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

    private val adcChamps = setOf("Ashe", "Caitlyn", "Draven", "Ezreal", "Jhin", "Jinx", "Kai'Sa", "Kog'Maw", "Lucian", "Miss Fortune", "Nilah", "Samira", "Sivir", "Smolder", "Tristana", "Twitch", "Varus", "Vayne", "Xayah", "Zeri")
    private val mageChamps = setOf("Ahri", "Annie", "Aurelion Sol", "Aurora", "Brand", "Fizz", "Heimerdinger", "Hwei", "Kassadin", "Katarina", "Lissandra", "Lux", "Morgana", "Orianna", "Ryze", "Swain", "Syndra", "Taliyah", "Twisted Fate", "Veigar", "Vel'Koz", "Vex", "Viktor", "Ziggs", "Zoe", "Zyra")
    private val tankSupChamps = setOf("Alistar", "Blitzcrank", "Braum", "Leona", "Nautilus", "Rakan", "Rell", "Thresh")
    private val bruiserChamps = setOf("Aatrox", "Ambessa", "Camille", "Darius", "Dr. Mundo", "Fiora", "Garen", "Gnar", "Irelia", "Jax", "Jayce", "Lee Sin", "Olaf", "Pantheon", "Renekton", "Riven", "Sett", "Tryndamere", "Vi", "Viego", "Volibear", "Warwick", "Wukong", "Xin Zhao", "Yasuo", "Yone")

    fun generateDraftPlan(
        myChampion: String,
        myAllies: Set<String>,
        enemies: Set<String>
    ): DraftBuildPlan {
        val enemyHealCount = enemies.count { it in healChamps }
        val enemyApCount = enemies.count { it in apBurstChamps }
        val enemyEngageCount = enemies.count { it in engageChamps }
        val allyAlreadyAntiHeal = myAllies.any { it in antiHealAllies }

        val core = mutableListOf<ItemIcon>()
        val laneBuy = mutableListOf<String>()
        val avoid = mutableListOf<String>()

        when (myChampion) {
            in adcChamps -> {
                core += listOf(
                    ItemIcon("Grevas do Berserker", "item_berserker_greaves", "ATK", "#B45309"),
                    ItemIcon("Saqueadora de Essência", "item_essence_reaver", "SAQ", "#D97706"),
                    ItemIcon("Gume do Infinito", "item_infinity_edge", "CRIT", "#92400E")
                )
                laneBuy += "Bota base + componente de AD"
                if (enemyHealCount >= 2 && !allyAlreadyAntiHeal) {
                    core += ItemIcon("Lembrete Mortal", "item_mortal_reminder", "GW", "#DC2626")
                } else {
                    core += ItemIcon("Sedenta por Sangue", "item_bloodthirster", "ROU", "#991B1B")
                }
                avoid += "Itens de tanque/suporte (atrasa DPS)"
            }
            in mageChamps -> {
                core += listOf(
                    ItemIcon("Botas de Mana", "item_mana_boots", "MPEN", "#4F46E5"),
                    ItemIcon("Tempestade de Luden", "item_ludens", "LUD", "#6D28D9"),
                    ItemIcon("Capuz da Morte", "item_rabadon", "RAB", "#7C3AED")
                )
                laneBuy += "Capítulo Perdido / Bota de Mana"
                if (enemyHealCount >= 2 && !allyAlreadyAntiHeal) {
                    core += ItemIcon("Morellonomicon", "item_morellonomicon", "GW", "#DC2626")
                } else {
                    core += ItemIcon("Cajado do Vazio", "item_void_staff", "PEN", "#4338CA")
                }
                avoid += "Letalidade AD / Crítico"
            }
            in tankSupChamps -> {
                core += listOf(
                    ItemIcon("Passos de Mercúrio", "item_mercury_treads", "MR", "#7C3AED"),
                    ItemIcon("Juramento do Protetor", "item_protectors_vow", "PRO", "#15803D"),
                    ItemIcon("Convergência de Zeke", "item_zekes", "ZEK", "#475569")
                )
                laneBuy += "Bota defensiva + Armadura/MR base"
                core += ItemIcon("Coração Congelado", "item_frozen_heart", "ARM", "#1E40AF")
                avoid += "Full AP sem resistência"
            }
            in bruiserChamps -> {
                val boot = if (enemyApCount >= 3) {
                    ItemIcon("Passos de Mercúrio", "item_mercury_treads", "MR", "#7C3AED")
                } else {
                    ItemIcon("Botas Blindadas", "item_plated_steelcaps", "ARM", "#334155")
                }
                core += listOf(
                    boot,
                    ItemIcon("Força da Trindade", "item_trinity_force", "TRI", "#0F766E"),
                    ItemIcon("Cutelo Negro", "item_black_cleaver", "CUT", "#9A3412")
                )
                laneBuy += "Bota base + Fago/Brilho"
                if (enemyHealCount >= 2 && !allyAlreadyAntiHeal) {
                    core += ItemIcon("Lembrete Mortal", "item_mortal_reminder", "GW", "#DC2626")
                } else {
                    core += ItemIcon("Sinal de Sterak", "item_steraks", "STR", "#B45309")
                }
                avoid += "Full AP / Itens de encantador"
            }
            else -> {
                // Encantador / Suporte AP
                core += listOf(
                    ItemIcon("Foice Espectral", "item_spectral_sickle", "SUP", "#0284C7"),
                    ItemIcon("Botas da Lucidez", "item_lucidity_boots", "CDR", "#4F46E5"),
                    ItemIcon("Ecos de Helia", "item_echoes_of_helia", "HEL", "#0D9488")
                )
                laneBuy += "Item de suporte + Bota base"
                if (enemyHealCount >= 2 && !allyAlreadyAntiHeal) {
                    core += ItemIcon("Orbe do Esquecimento", "item_oblivion_orb", "GW", "#DC2626")
                } else if (enemyHealCount >= 2 && allyAlreadyAntiHeal) {
                    avoid += "Corta-cura (aliado já cobre em área)"
                    core += ItemIcon("Turíbulo Ardente", "item_ardent_censer", "TUR", "#D97706")
                } else {
                    core += ItemIcon("Cajado Água Fluente", "item_staff_of_flowing_water", "CAF", "#2563EB")
                }
                avoid += "Itens de dano explosivo/letalidade"
            }
        }

        val runeTip = when {
            enemyApCount >= 3 -> "Orbe Anulador + resistência mágica"
            enemyEngageCount >= 2 -> "Osso Revestido / Tenacidade contra engage"
            else -> "Runa principal padrão de rota"
        }

        val preObj = if (enemyEngageCount >= 2) {
            "Chegue 35s antes no dragão e warde da distância; não dê facecheck."
        } else {
            "Empurre a wave antes de rotacionar para o 1º objetivo."
        }

        return DraftBuildPlan(
            coreIcons = core.take(4),
            laneFirstBuy = laneBuy,
            avoidItems = avoid.ifEmpty { listOf("Nenhum conflito crítico de item no seu time") },
            runeTip = "$myChampion: $runeTip",
            preObjectiveTip = preObj
        )
    }
}
