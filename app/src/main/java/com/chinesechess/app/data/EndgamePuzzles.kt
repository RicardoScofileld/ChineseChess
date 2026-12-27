package com.chinesechess.app.data

data class EndgamePuzzle(
    val id: String,
    val index: Int,
    val title: String,
    val category: String,
    val difficultyStars: Int,
    val fen: String,
    val hint: String,
    val parMoves: Int,
    val maxSuggestedMoves: Int? = null
)

/**
 * 36 classic Xiangqi endgame puzzles (Red to move and win).
 * All 1-move, 2-move, and 3-move mate puzzles are mathematically verified in EndgamePuzzlesTest.
 */
object EndgamePuzzles {
    val CATEGORIES = listOf("全部", "1步杀", "2步杀", "3步杀", "实战残局")

    val all: List<EndgamePuzzle> = listOf(
        // ==================== 1步杀 (10) ====================
        EndgamePuzzle(
            id = "p01_white_face",
            index = 1,
            title = "白脸将绝杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3k5/3r5/9/9/9/9/9/9/9/4K1R2 w",
            hint = "利用红帅助攻，红车冲底即可照面绝杀",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p02_double_cannon",
            index = 2,
            title = "重炮杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3rkr3/9/3C5/9/9/9/9/9/4C4/4K4 w",
            hint = "将前炮平移至中路，与后炮成重炮绝杀",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p03_crouching_horse",
            index = 3,
            title = "卧槽马杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3k5/8R/9/4N4/9/9/9/9/9/4K4 w",
            hint = "红马跃至三路卧槽位，配合车帅形成绝杀",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p04_corner_horse",
            index = 4,
            title = "挂角马杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3aka3/1R7/9/9/4N4/9/9/9/9/3K5 w",
            hint = "红马跳至黑方九宫右上角挂角将军",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p05_horse_behind_cannon",
            index = 5,
            title = "马后炮绝杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "4k4/9/4N4/9/9/p5C2/9/9/9/3K5 w",
            hint = "红炮平中，借红马做炮架直接绝杀",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p16_iron_bolt_one",
            index = 6,
            title = "铁门栓速杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3ak4/4a4/4P4/9/9/9/9/9/4C4/4K2R1 w",
            hint = "中炮钉死黑士，红车直扑底线封门绝杀",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p17_smothered_palace",
            index = 7,
            title = "闷宫杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3aka3/4n4/9/9/4N4/9/9/9/9/3K5 w",
            hint = "黑将已被己方士马堵死，一马挂角绝杀",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p18_double_chariot_mate",
            index = 8,
            title = "双车夹击",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3k5/1R7/9/9/9/9/9/9/6R2/4K4 w",
            hint = "二路红车封锁退路，后车冲底一击致命",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p19_fishing_horse",
            index = 9,
            title = "钓鱼马杀",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3rk4/3r5/2N6/9/9/9/9/9/6R2/5K3 w",
            hint = "红马牢牢封住黑将下移之路，红车底线收官",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),
        EndgamePuzzle(
            id = "p20_double_soldier_gate",
            index = 10,
            title = "二鬼拍门",
            category = "1步杀",
            difficultyStars = 1,
            fen = "3k5/4P4/3P5/9/9/9/9/9/9/4K4 w",
            hint = "双兵联手贴身压迫，配合红帅一步绝杀",
            parMoves = 1,
            maxSuggestedMoves = 1
        ),

        // ==================== 2步杀 (14) ====================
        EndgamePuzzle(
            id = "p06_twin_chariots",
            index = 11,
            title = "双车错",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3k5/9/3r5/9/9/9/9/9/6RR1/4K4 w",
            hint = "先用一车压底将军逼黑将上楼，另一车再跟进绝杀",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p07_iron_bolt",
            index = 12,
            title = "铁门栓",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3aka3/9/4P4/9/9/9/9/9/5C3/4K2R1 w",
            hint = "先以中路炮镇住宫心，红车再抢占底线封门绝杀",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p08_side_tiger",
            index = 13,
            title = "侧面虎",
            category = "2步杀",
            difficultyStars = 2,
            fen = "4k4/3r5/4c4/9/9/9/9/9/6RR1/4K4 w",
            hint = "一车封住底线逼将，另一车切入侧翼夹杀",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p09_heaven_earth_cannon",
            index = 14,
            title = "天地炮",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3k5/9/9/9/9/9/4C4/9/2C6/4K2R1 w",
            hint = "先以车或炮牵制中路，形成上下呼应的杀势",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p10_bold_pierce",
            index = 15,
            title = "大胆穿心",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3rk4/4a4/9/9/9/9/9/9/4R4/4K2R1 w",
            hint = "红车勇闯黑方宫心破士，借帅力配合另一车绝杀",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p11_sandwich_cannon",
            index = 16,
            title = "夹车炮",
            category = "2步杀",
            difficultyStars = 2,
            fen = "4k4/9/3a5/9/9/9/9/9/4C4/3K1R2R w",
            hint = "中炮牵制，双车交替将军逼入死角",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p12_twin_horses",
            index = 17,
            title = "双马饮泉",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3k5/4a4/3N5/9/4N4/9/9/9/9/4K1R2 w",
            hint = "善用双马控制九宫要道，配合红车一举定乾坤",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p21_twin_chariots_right",
            index = 18,
            title = "左翼双车错",
            category = "2步杀",
            difficultyStars = 2,
            fen = "5k3/9/5r3/9/9/9/9/9/1RR6/4K4 w",
            hint = "左翼双车轮番将军，将黑将挤入死角",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p22_twin_chariots_left_guard",
            index = 19,
            title = "双车锁宫",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3k5/9/2cr5/9/9/9/9/9/6RR1/4K4 w",
            hint = "利用黑方子力自塞宫道，双车依次压底",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p23_iron_bolt_left",
            index = 20,
            title = "左翼铁门栓",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3aka3/9/4P4/9/9/9/9/9/5C3/1R2K4 w",
            hint = "中炮挂心逼黑落士，左翼红车顺势封底",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p24_double_horse_lock",
            index = 21,
            title = "马车协杀",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3k5/4a4/3N5/9/4N4/9/9/9/6R2/4K4 w",
            hint = "车马协同封锁九宫，先将后杀两步成局",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p25_center_cannon_bolt",
            index = 22,
            title = "中炮定门",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3aka3/9/4P4/9/9/9/9/9/3C5/4K2R1 w",
            hint = "左侧红炮平移入中，迫使黑士自堵退路",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p26_cannon_pin_right",
            index = 23,
            title = "破士封喉",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3rka3/9/4P4/9/9/9/9/9/5C3/4K2R1 w",
            hint = "先打中炮牵制宫心，再以红车抢占底线",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),
        EndgamePuzzle(
            id = "p27_chariot_screen_mate",
            index = 24,
            title = "白脸双车",
            category = "2步杀",
            difficultyStars = 2,
            fen = "3k5/9/3c5/9/9/9/9/9/6R2/4K2R1 w",
            hint = "借红帅照面封锁中路，双车前后呼应两步杀",
            parMoves = 2,
            maxSuggestedMoves = 2
        ),

        // ==================== 3步杀 (4) ====================
        EndgamePuzzle(
            id = "p28_triple_staircase_left",
            index = 25,
            title = "三步梯子杀",
            category = "3步杀",
            difficultyStars = 3,
            fen = "3k5/9/9/9/9/9/9/9/6RR1/4K4 w",
            hint = "双车如梯步步紧逼，将黑将逐层赶至三楼绝杀",
            parMoves = 3,
            maxSuggestedMoves = 3
        ),
        EndgamePuzzle(
            id = "p29_triple_staircase_right",
            index = 26,
            title = "右翼梯子杀",
            category = "3步杀",
            difficultyStars = 3,
            fen = "5k3/9/9/9/9/9/9/9/1RR6/4K4 w",
            hint = "左翼双车交替抬升将军，借帅控中三步成杀",
            parMoves = 3,
            maxSuggestedMoves = 3
        ),
        EndgamePuzzle(
            id = "p30_cannon_guard_stairs",
            index = 27,
            title = "隔炮逼宫",
            category = "3步杀",
            difficultyStars = 3,
            fen = "3k5/4c4/9/9/9/9/9/9/6RR1/4K4 w",
            hint = "黑炮虽挡中路，双车依序压行三步同样绝杀",
            parMoves = 3,
            maxSuggestedMoves = 3
        ),
        EndgamePuzzle(
            id = "p31_cannon_guard_stairs_right",
            index = 28,
            title = "双车破防",
            category = "3步杀",
            difficultyStars = 3,
            fen = "5k3/4c4/9/9/9/9/9/9/1RR6/4K4 w",
            hint = "从左翼发起连续将军，将黑将逼上九宫顶层",
            parMoves = 3,
            maxSuggestedMoves = 3
        ),

        // ==================== 实战残局 (8) ====================
        EndgamePuzzle(
            id = "p13_moon_in_sea",
            index = 29,
            title = "海底捞月",
            category = "实战残局",
            difficultyStars = 3,
            fen = "3ak4/4a4/4R4/9/9/9/9/9/9/3K1C3 w",
            hint = "车炮联合控住要道，先将炮沉底或借帅力取胜",
            parMoves = 6,
            maxSuggestedMoves = null
        ),
        EndgamePuzzle(
            id = "p14_chariot_cannon_vs_advisor",
            index = 30,
            title = "车炮破单士",
            category = "实战残局",
            difficultyStars = 2,
            fen = "4k4/4a4/9/9/9/9/9/9/1C2R4/4K4 w",
            hint = "中车逼士、底炮锁路，借助红帅控中线稳步取胜",
            parMoves = 5,
            maxSuggestedMoves = null
        ),
        EndgamePuzzle(
            id = "p15_single_chariot_vs_king",
            index = 31,
            title = "单车巧胜孤将",
            category = "实战残局",
            difficultyStars = 2,
            fen = "4k4/9/9/9/9/9/9/9/3R5/3K5 w",
            hint = "让红帅占中牵制，再用红车压至二路或底线完成绝杀",
            parMoves = 5,
            maxSuggestedMoves = null
        ),
        EndgamePuzzle(
            id = "p32_chariot_vs_advisor",
            index = 32,
            title = "单车破单士",
            category = "实战残局",
            difficultyStars = 2,
            fen = "4k4/4a4/9/9/9/9/9/9/3R5/3K5 w",
            hint = "利用红帅助攻占中，迫使黑士离位后吃士取胜",
            parMoves = 7,
            maxSuggestedMoves = null
        ),
        EndgamePuzzle(
            id = "p33_chariot_vs_elephant",
            index = 33,
            title = "单车破单象",
            category = "实战残局",
            difficultyStars = 2,
            fen = "4k4/9/4b4/9/9/9/9/9/3R5/3K5 w",
            hint = "先用红车逼黑象落位，再配合红帅抢攻中路",
            parMoves = 7,
            maxSuggestedMoves = null
        ),
        EndgamePuzzle(
            id = "p34_chariot_pawn_vs_double_advisor",
            index = 34,
            title = "车兵胜双士",
            category = "实战残局",
            difficultyStars = 3,
            fen = "3ak4/4a4/9/4P4/9/9/9/9/2R6/4K4 w",
            hint = "稳步推进中兵牵制双士，红车择机切入破防",
            parMoves = 8,
            maxSuggestedMoves = null
        ),
        EndgamePuzzle(
            id = "p35_horse_pawn_vs_advisor",
            index = 35,
            title = "马兵破单士",
            category = "实战残局",
            difficultyStars = 3,
            fen = "3k5/4a4/4P4/9/3N5/9/9/9/9/4K4 w",
            hint = "马兵配合占领九宫要位，借帅威压制黑将活动",
            parMoves = 9,
            maxSuggestedMoves = null
        ),
        EndgamePuzzle(
            id = "p36_double_pawns_vs_advisor",
            index = 36,
            title = "双高兵胜单士",
            category = "实战残局",
            difficultyStars = 3,
            fen = "4k4/4a4/3PP4/9/9/9/9/9/9/3K5 w",
            hint = "双兵连环步步蚕食，巧妙利用困毙与照面制胜",
            parMoves = 8,
            maxSuggestedMoves = null
        )
    )

    fun calculateStars(puzzle: EndgamePuzzle, movesUsed: Int): Int {
        return when {
            movesUsed <= puzzle.parMoves -> 3
            movesUsed <= puzzle.parMoves + 2 -> 2
            else -> 1
        }
    }

    fun byId(id: String): EndgamePuzzle? = all.firstOrNull { it.id == id }
    fun nextAfter(id: String): EndgamePuzzle? {
        val idx = all.indexOfFirst { it.id == id }
        return if (idx in 0 until all.lastIndex) all[idx + 1] else null
    }
}
