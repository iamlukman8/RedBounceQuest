package com.redbounce.quest.game

/**
 * All the levels, drawn as text. Each character is one tile (see the legend in [Level]).
 *
 * Want to make your own level? Copy one of these blocks, change the characters,
 * and add it to [all]. Keep these rules in mind:
 *  - a normal jump climbs 2 rows and crosses a gap of about 4 tiles,
 *  - a spring ('J') launches the ball about 6 rows up,
 *  - every level needs one 'P' (start) and one 'E' (exit);
 *    the exit only opens after every 'R' ring has been collected.
 */
object Levels {

    val all: List<LevelDef> = listOf(
        // ---------------- Level 1 ----------------
        LevelDef(
            name = "Brick Meadow",
            theme = Theme.DAY,
            enemySpeed = 1.0f,
            map = listOf(
                "",
                "",
                "",
                "",
                "",
                "",
                "                                            R                oooR",
                "                                         o o                BBBBBB",
                "                                oo      BBBBBB           o            oo",
                "             o   oo     R      o  o                      o           o  o          o o",
                "                BBBB                 BB           o                               BBBBB",
                "  P  o o o   ^              oo  ^^   BB o o o  C         J            ^^      ^         o o o o    ^^  oo  E",
                "BBBBBBBBBBBBBBBBBBBBBBB   BBBBBBBBBBBBBBBBBBBBBBB   BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
                "DDDDDDDDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD",
            ),
        ),
        // ---------------- Level 2 ----------------
        LevelDef(
            name = "Sky Steps",
            theme = Theme.DAY,
            enemySpeed = 1.0f,
            map = listOf(
                "",
                "",
                "",
                "",
                "",
                "                                        R                                      R",
                "                        R              o o",
                "                                       BBB                                    BB",
                "                       o o       o o                   oo          ooo        DD",
                "                       BBB       BBBB          C      o  o        o   o       DD         oo              o o",
                "                  o    DDD                  BBBBBBB                           DD                        BBBBB",
                "  P  o o o       BBB   DDD   BB             DDDDDDD    ^^     ^    ^^^      J DD  o o o         ^   ^^          o o o     E",
                "BBBBBBBBBBBBBB   DDD   DDD   DD             DDDDDDDBBBBBBBBBBBBBBBBBBBBBBBBBBBDDBBBBBBBB    BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
                "DDDDDDDDDDDDDD   DDD   DDD   DD             DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD    DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD",
            ),
        ),
        // ---------------- Level 3 ----------------
        LevelDef(
            name = "Underground Passage",
            theme = Theme.DAY,
            enemySpeed = 1.0f,
            map = listOf(
                "",
                "",
                "                     ##",
                "                     ##",
                "                     ##                                                                  oo",
                "                     ##                                                                 o  o      R",
                "                     ##",
                "  P  o o o  ^        ##                                                                  ^^               M    o o    E",
                "BBBBBBBBBBBBBBBBBBbbbDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDbbbbbBBBBBBBBBBBBB   BBBBBBBBBBBBBBBBBBBBBBBB",
                "DDDDDDDDDDDDDDDDDDbbbDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDbbbbbDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDD",
                "DDDDDDDDDDDDDDDDDDbbbbbbbbbbbbbbbbDDDDDDDDbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDD",
                "DDDDDDDDDDDDDDDDDDbobbbbbbbbbbbbbbbvvvvvvbbbbbRbbbbbobobobbbbbbbooobbbRbbbbbobbboDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDD",
                "DDDDDDDDDDDDDDDDDDbobbbbbbbbbbbbbbbbbbbbbbbbbDDDbbbbbbbbbbbbbbbbbbbbbDDDbbbbbbDDDDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDD",
                "DDDDDDDDDDDDDDDDDDbbbbbobobobb^^bbbobobobbbbbbbbbbbbbbMbbbbbCbbb^^^bbbbbbbbbbbDDDDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDD",
                "DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDD",
                "DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD   DDDDDDDDDDDDDDDDDDDDDDDD",
            ),
        ),
        // ---------------- Level 4 ----------------
        LevelDef(
            name = "Moving Bridges",
            theme = Theme.AFTERNOON,
            enemySpeed = 1.0f,
            map = listOf(
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "                                                         oRo                                    oRo",
                "                                     R                  BBBBB                                  BBBBB                        oo",
                "                   o o o o                              DDDDD        N      o  o  o  o                      o o o          o  o",
                "                                    BBB              |  DDDDD                               BB",
                "  P  o o  ^          =              BBB   M    C        DDDDD   ^^          =      =        BB          C     M       M     ^^   o o  E",
                "BBBBBBBBBBBBBBBB            BBBBBBBBBBBBBBBBBBBBBB      DDDDDBBBBBBBBBBBB                BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
                "DDDDDDDDDDDDDDDD            DDDDDDDDDDDDDDDDDDDDDD      DDDDDDDDDDDDDDDDD                DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD",
            ),
        ),
        // ---------------- Level 5 ----------------
        LevelDef(
            name = "Sunset Fortress",
            theme = Theme.SUNSET,
            enemySpeed = 1.15f,
            map = listOf(
                "",
                "",
                "",
                "",
                "",
                "                                              R",
                "                      R                                                     o",
                "               oo                           #### o o o                     ###      M",
                "              ####   ###                                                   ###                             o o o",
                "                            ##   #   #            =          N    N        ###   ##   ##        R",
                "          ##                                                               ###                 ###          =                 o       o",
                "  P  o o  ##                 o ^ o ^ o C J                           ^^  J ###                      C   ^^^^^^^^^^^       M       M             E",
                "###############          BBBBBBBBBBBBBBBBB              BBBBBBBBBBBBBBBBBBB###             BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
                "###############          DDDDDDDDDDDDDDDDD              DDDDDDDDDDDDDDDDDDD###             DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD",
            ),
        ),
        // ---------------- Level 6 ----------------
        LevelDef(
            name = "Thorn Castle",
            theme = Theme.NIGHT,
            enemySpeed = 1.3f,
            map = listOf(
                "",
                "",
                "",
                "",
                "",
                "                                                                                                                  R",
                "                                                                                                                oo",
                "                           o  o  o   R              R                                            M              ####",
                "                        ###############            ###   =                                                                                    ooo",
                "               o o o    ###############            ###             N   N   N                                                             N   o   o",
                "                        vvvvvvvvvvvvvvv         |  ###                                       =      =",
                "  P    ^        =         o  o  o  o    J   C      ###                         ^^    M                        J       C   ^^      M           ^^^   o o   E",
                "#############        BBBBBBBBBBBBBBBBBBBBBBBBBB    ###         BBBBBBBBBBBBBBBBBBBBBBBBBBBB              BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
                "#############        DDDDDDDDDDDDDDDDDDDDDDDDDD    ###         DDDDDDDDDDDDDDDDDDDDDDDDDDDD              DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD",
            ),
        ),
    )
}
