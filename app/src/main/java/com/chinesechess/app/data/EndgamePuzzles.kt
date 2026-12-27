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
 * 60 classic Xiangqi endgame puzzles (Red to move and win).
 * All 1-move (12), 2-move (18), and 3-move (8) mate puzzles are mathematically verified in EndgamePuzzlesTest.
 */
object EndgamePuzzles {
    val CATEGORIES = listOf("全部", "1步杀", "2步杀", "3步杀", "江湖排局", "实战残局", "自建残局")

    val all: List<EndgamePuzzle> = listOf(
        // ==================== 1步杀 (12) ====================
        EndgamePuzzle("p01_white_face", 1, "白脸将绝杀", "1步杀", 1, "3k5/3r5/9/9/9/9/9/9/9/4K1R2 w", "利用红帅助攻，红车冲底即可照面绝杀", 1, 1),
        EndgamePuzzle("p02_double_cannon", 2, "重炮杀", "1步杀", 1, "3rkr3/9/3C5/9/9/9/9/9/4C4/4K4 w", "将前炮平移至中路，与后炮成重炮绝杀", 1, 1),
        EndgamePuzzle("p03_crouching_horse", 3, "卧槽马杀", "1步杀", 1, "3k5/8R/9/4N4/9/9/9/9/9/4K4 w", "红马跃至三路卧槽位，配合车帅形成绝杀", 1, 1),
        EndgamePuzzle("p04_corner_horse", 4, "挂角马杀", "1步杀", 1, "3aka3/1R7/9/9/4N4/9/9/9/9/3K5 w", "红马跳至黑方九宫右上角挂角将军", 1, 1),
        EndgamePuzzle("p05_horse_behind_cannon", 5, "马后炮绝杀", "1步杀", 1, "4k4/9/4N4/9/9/p5C2/9/9/9/3K5 w", "红炮平中，借红马做炮架直接绝杀", 1, 1),
        EndgamePuzzle("p16_iron_bolt_one", 6, "铁门栓速杀", "1步杀", 1, "3ak4/4a4/4P4/9/9/9/9/9/4C4/4K2R1 w", "中炮钉死黑士，红车直扑底线封门绝杀", 1, 1),
        EndgamePuzzle("p17_smothered_palace", 7, "闷宫杀", "1步杀", 1, "3aka3/4n4/9/9/4N4/9/9/9/9/3K5 w", "黑将已被己方士马堵死，一马挂角绝杀", 1, 1),
        EndgamePuzzle("p18_double_chariot_mate", 8, "双车夹击", "1步杀", 1, "3k5/1R7/9/9/9/9/9/9/6R2/4K4 w", "二路红车封锁退路，后车冲底一击致命", 1, 1),
        EndgamePuzzle("p19_fishing_horse", 9, "钓鱼马杀", "1步杀", 1, "3rk4/3r5/2N6/9/9/9/9/9/6R2/5K3 w", "红马牢牢封住黑将下移之路，红车底线收官", 1, 1),
        EndgamePuzzle("p20_double_soldier_gate", 10, "二鬼拍门", "1步杀", 1, "3k5/4P4/3P5/9/9/9/9/9/9/4K4 w", "双兵联手贴身压迫，配合红帅一步绝杀", 1, 1),
        EndgamePuzzle("p37_white_face_right", 11, "右翼白脸杀", "1步杀", 1, "5k3/5r3/9/9/9/9/9/9/9/2R1K4 w", "红帅控中，左翼红车冲底完成白脸绝杀", 1, 1),
        EndgamePuzzle("p38_cannon_back_rank", 12, "空心闷宫炮", "1步杀", 1, "3aka3/4n4/9/9/9/9/9/9/6C2/3K5 w", "红炮平中借黑马为架，直接闷杀黑将", 1, 1),

        // ==================== 2步杀 (18) ====================
        EndgamePuzzle("p06_twin_chariots", 13, "双车错", "2步杀", 2, "3k5/9/3r5/9/9/9/9/9/6RR1/4K4 w", "先用一车压底将军逼黑将上楼，另一车再跟进绝杀", 2, 2),
        EndgamePuzzle("p07_iron_bolt", 14, "铁门栓", "2步杀", 2, "3aka3/9/4P4/9/9/9/9/9/5C3/4K2R1 w", "先以中路炮镇住宫心，红车再抢占底线封门绝杀", 2, 2),
        EndgamePuzzle("p08_side_tiger", 15, "侧面虎", "2步杀", 2, "4k4/3r5/4c4/9/9/9/9/9/6RR1/4K4 w", "一车封住底线逼将，另一车切入侧翼夹杀", 2, 2),
        EndgamePuzzle("p09_heaven_earth_cannon", 16, "天地炮", "2步杀", 2, "3k5/9/9/9/9/9/4C4/9/2C6/4K2R1 w", "先以车或炮牵制中路，形成上下呼应的杀势", 2, 2),
        EndgamePuzzle("p10_bold_pierce", 17, "大胆穿心", "2步杀", 2, "3rk4/4a4/9/9/9/9/9/9/4R4/4K2R1 w", "红车勇闯黑方宫心破士，借帅力配合另一车绝杀", 2, 2),
        EndgamePuzzle("p11_sandwich_cannon", 18, "夹车炮", "2步杀", 2, "4k4/9/3a5/9/9/9/9/9/4C4/3K1R2R w", "中炮牵制，双车交替将军逼入死角", 2, 2),
        EndgamePuzzle("p12_twin_horses", 19, "双马饮泉", "2步杀", 2, "3k5/4a4/3N5/9/4N4/9/9/9/9/4K1R2 w", "善用双马控制九宫要道，配合红车一举定乾坤", 2, 2),
        EndgamePuzzle("p21_twin_chariots_right", 20, "左翼双车错", "2步杀", 2, "5k3/9/5r3/9/9/9/9/9/1RR6/4K4 w", "左翼双车轮番将军，将黑将挤入死角", 2, 2),
        EndgamePuzzle("p22_twin_chariots_left_guard", 21, "双车锁宫", "2步杀", 2, "3k5/9/2cr5/9/9/9/9/9/6RR1/4K4 w", "利用黑方子力自塞宫道，双车依次压底", 2, 2),
        EndgamePuzzle("p23_iron_bolt_left", 22, "左翼铁门栓", "2步杀", 2, "3aka3/9/4P4/9/9/9/9/9/5C3/1R2K4 w", "中炮挂心逼黑落士，左翼红车顺势封底", 2, 2),
        EndgamePuzzle("p24_double_horse_lock", 23, "马车协杀", "2步杀", 2, "3k5/4a4/3N5/9/4N4/9/9/9/6R2/4K4 w", "车马协同封锁九宫，先将后杀两步成局", 2, 2),
        EndgamePuzzle("p25_center_cannon_bolt", 24, "中炮定门", "2步杀", 2, "3aka3/9/4P4/9/9/9/9/9/3C5/4K2R1 w", "左侧红炮平移入中，迫使黑士自堵退路", 2, 2),
        EndgamePuzzle("p26_cannon_pin_right", 25, "破士封喉", "2步杀", 2, "3rka3/9/4P4/9/9/9/9/9/5C3/4K2R1 w", "先打中炮牵制宫心，再以红车抢占底线", 2, 2),
        EndgamePuzzle("p27_chariot_screen_mate", 26, "白脸双车", "2步杀", 2, "3k5/9/3c5/9/9/9/9/9/6R2/4K2R1 w", "借红帅照面封锁中路，双车前后呼应两步杀", 2, 2),
        EndgamePuzzle("p39_bolt_cannon_combo", 27, "双士铁门栓", "2步杀", 2, "3aka3/9/4P4/9/9/9/9/9/6C2/4K2R1 w", "右翼红炮平中牵制黑士，红车底线收官", 2, 2),
        EndgamePuzzle("p40_mirror_pierce", 28, "左翼穿心", "2步杀", 2, "4kr3/4a4/9/9/9/9/9/9/4R4/1R2K4 w", "中车破士借帅威，左翼红车底线绝杀", 2, 2),
        EndgamePuzzle("p41_chariot_cannon_pin", 29, "沉炮封门", "2步杀", 2, "3aka3/9/4P4/9/9/9/9/9/2C6/4K2R1 w", "中炮借兵压心，红车底线两步绝杀", 2, 2),
        EndgamePuzzle("p42_double_chariot_corner", 30, "角翼双车错", "2步杀", 2, "5k3/9/5rc2/9/9/9/9/9/1RR6/4K4 w", "左翼双车交替将军，借黑子自塞宫路", 2, 2),

        // ==================== 3步杀 (8) ====================
        EndgamePuzzle("p28_triple_staircase_left", 31, "三步梯子杀", "3步杀", 3, "3k5/9/9/9/9/9/9/9/6RR1/4K4 w", "双车如梯步步紧逼，将黑将逐层赶至三楼绝杀", 3, 3),
        EndgamePuzzle("p29_triple_staircase_right", 32, "右翼梯子杀", "3步杀", 3, "5k3/9/9/9/9/9/9/9/1RR6/4K4 w", "左翼双车交替抬升将军，借帅控中三步成杀", 3, 3),
        EndgamePuzzle("p30_cannon_guard_stairs", 33, "隔炮逼宫", "3步杀", 3, "3k5/4c4/9/9/9/9/9/9/6RR1/4K4 w", "黑炮虽挡中路，双车依序压行三步同样绝杀", 3, 3),
        EndgamePuzzle("p31_cannon_guard_stairs_right", 34, "双车破防", "3步杀", 3, "5k3/4c4/9/9/9/9/9/9/1RR6/4K4 w", "从左翼发起连续将军，将黑将逼上九宫顶层", 3, 3),
        EndgamePuzzle("p43_staircase_offset_l", 35, "交错梯子杀", "3步杀", 3, "3k5/9/9/9/9/9/9/9/5R3/4K2R1 w", "前后交错双车连将，一步步逼入九宫绝境", 3, 3),
        EndgamePuzzle("p44_staircase_offset_r", 36, "右翼交错杀", "3步杀", 3, "5k3/9/9/9/9/9/9/9/3R5/1R2K4 w", "对称交错梯子杀，节奏紧凑三步成局", 3, 3),
        EndgamePuzzle("p45_cannon_screen_stairs_l", 37, "隔兵梯子杀", "3步杀", 3, "3k5/9/9/2p6/9/9/9/9/6RR1/4K4 w", "无视边卒干扰，双车逐行压迫三步绝杀", 3, 3),
        EndgamePuzzle("p46_cannon_screen_stairs_r", 38, "右翼隔卒杀", "3步杀", 3, "5k3/9/9/6p2/9/9/9/9/1RR6/4K4 w", "左翼双车直取九宫，三步完成经典梯子杀", 3, 3),

        // ==================== 江湖排局 (10) ====================
        EndgamePuzzle("p47_seven_stars_mini", 39, "七星聚会·缩影", "江湖排局", 3, "4k4/4a4/3PbP3/9/9/9/4p4/9/2R1r4/3K5 w", "经典名局缩影，善用双兵与红车先手弃杀", 8, null),
        EndgamePuzzle("p48_earthworm_dragon_mini", 40, "蚯蚓降龙·缩影", "江湖排局", 3, "3ak4/4a4/4b4/3RP4/9/9/9/4p4/4C4/3K5 w", "车炮兵联合攻势，耐心运子瓦解士象防线", 9, null),
        EndgamePuzzle("p49_thousand_miles_mini", 41, "千里独行·缩影", "江湖排局", 3, "3k5/4a4/4P4/9/9/9/4p4/9/2R1C4/4K4 w", "孤兵深入敌阵，与车炮默契联动取胜", 7, null),
        EndgamePuzzle("p50_wild_horse_mini", 42, "野马操田·缩影", "江湖排局", 3, "3ak4/4a4/9/3N1N3/9/9/4p4/9/2R6/4K4 w", "双马腾跃如野马操田，配合红车直捣黄龙", 8, null),
        EndgamePuzzle("p51_burning_camps", 43, "火烧连营", "江湖排局", 3, "3aka3/4r4/4P4/9/9/9/4p4/9/4C1R2/3K5 w", "先借中炮与高兵牵制，再寻机斩杀黑车破营", 8, null),
        EndgamePuzzle("p52_ten_ambush", 44, "十面埋伏", "江湖排局", 3, "3k5/4a4/3N5/4P4/9/9/4p4/9/5C1R1/4K4 w", "马兵炮车四子齐发，层层布网围剿黑将", 7, null),
        EndgamePuzzle("p53_three_immortals", 45, "三仙炼丹", "江湖排局", 3, "4k4/4a4/4PP3/9/4N4/9/9/9/4C4/3K5 w", "双兵与马炮形成精巧配合，步步紧逼取胜", 9, null),
        EndgamePuzzle("p54_twin_dragons", 46, "双龙出海", "江湖排局", 3, "3ak4/4a4/3r5/9/9/9/9/9/1R4R2/4K4 w", "双车腾挪突破黑方士车防线，强力攻杀", 6, null),
        EndgamePuzzle("p55_lone_rider", 47, "单骑救主", "江湖排局", 3, "4k4/4a4/4P4/4N4/9/9/4p4/4R4/9/3K5 w", "先化解黑卒威逼，再反戈一击稳步取胜", 7, null),
        EndgamePuzzle("p56_iron_cavalry", 48, "铁骑踏营", "江湖排局", 3, "3aka3/9/2N1b1N2/9/9/9/4p4/9/2R6/4K4 w", "双马双翼齐飞踏破象防，红车趁虚直入", 8, null),

        // ==================== 实战残局 (12) ====================
        EndgamePuzzle("p13_moon_in_sea", 49, "海底捞月", "实战残局", 3, "3ak4/4a4/4R4/9/9/9/9/9/9/3K1C3 w", "车炮联合控住要道，先将炮沉底或借帅力取胜", 6, null),
        EndgamePuzzle("p14_chariot_cannon_vs_advisor", 50, "车炮破单士", "实战残局", 2, "4k4/4a4/9/9/9/9/9/9/1C2R4/4K4 w", "中车逼士、底炮锁路，借助红帅控中线稳步取胜", 5, null),
        EndgamePuzzle("p15_single_chariot_vs_king", 51, "单车巧胜孤将", "实战残局", 2, "4k4/9/9/9/9/9/9/9/3R5/3K5 w", "让红帅占中牵制，再用红车压至二路或底线完成绝杀", 5, null),
        EndgamePuzzle("p32_chariot_vs_advisor", 52, "单车破单士", "实战残局", 2, "4k4/4a4/9/9/9/9/9/9/3R5/3K5 w", "利用红帅助攻占中，迫使黑士离位后吃士取胜", 7, null),
        EndgamePuzzle("p33_chariot_vs_elephant", 53, "单车破单象", "实战残局", 2, "4k4/9/4b4/9/9/9/9/9/3R5/3K5 w", "先用红车逼黑象落位，再配合红帅抢攻中路", 7, null),
        EndgamePuzzle("p34_chariot_pawn_vs_double_advisor", 54, "车兵胜双士", "实战残局", 3, "3ak4/4a4/9/4P4/9/9/9/9/2R6/4K4 w", "稳步推进中兵牵制双士，红车择机切入破防", 8, null),
        EndgamePuzzle("p35_horse_pawn_vs_advisor", 55, "马兵破单士", "实战残局", 3, "3k5/4a4/4P4/9/3N5/9/9/9/9/4K4 w", "马兵配合占领九宫要位，借帅威压制黑将活动", 9, null),
        EndgamePuzzle("p36_double_pawns_vs_advisor", 56, "双高兵胜单士", "实战残局", 3, "4k4/4a4/3PP4/9/9/9/9/9/9/3K5 w", "双兵连环步步蚕食，巧妙利用困毙与照面制胜", 8, null),
        EndgamePuzzle("p57_cannon_soldier_vs_advisor", 57, "炮兵破单士", "实战残局", 3, "4k4/4a4/4P4/9/9/9/9/9/4C4/3K5 w", "巧用中炮借高兵逼退黑士，伺机取胜", 7, null),
        EndgamePuzzle("p58_chariot_vs_advisor_elephant", 58, "单车胜士象", "实战残局", 3, "3ak4/9/4b4/9/9/9/9/9/3R5/3K5 w", "单车灵活机动，抓准士象脱节一举吃子", 9, null),
        EndgamePuzzle("p59_horse_soldier_king", 59, "马高兵困毙", "实战残局", 3, "3k5/4a4/4P4/2N6/9/9/9/9/9/4K4 w", "马兵控宫配合红帅，善用困毙规则定胜负", 8, null),
        EndgamePuzzle("p60_chariot_horse_vs_chariot", 60, "车马胜单车", "实战残局", 3, "4k4/9/4r4/9/4N4/9/9/9/2R6/3K5 w", "车马协调护帅进逼，逐步夺取胜势", 10, null)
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
