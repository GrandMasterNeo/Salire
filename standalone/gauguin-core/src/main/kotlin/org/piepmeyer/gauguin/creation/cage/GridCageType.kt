package org.piepmeyer.gauguin.creation.cage

enum class GridCageType(
    val coordinates: Array<Pair<Int, Int>>,
    val satisfiesConstraints: (IntArray) -> Boolean = rowAndColumnConstraints(coordinates),
    val borderInfos: List<BorderInfo> = traceCageBorder(coordinates),
) {
    SINGLE(
        arrayOf(Pair(0, 0)),
        { true },
        BorderInfo.rectangle(1, 1),
    ),
    DOUBLE_HORIZONTAL(
        arrayOf(Pair(0, 0), Pair(1, 0)),
        { it[0] != it[1] },
        BorderInfo.rectangle(2, 1),
    ),
    DOUBLE_VERTICAL(
        arrayOf(Pair(0, 0), Pair(0, 1)),
        { it[0] != it[1] },
        BorderInfo.rectangle(1, 2),
    ),
    TRIPLE_HORIZONTAL(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0)),
        { it[0] != it[1] && it[0] != it[2] && it[1] != it[2] },
        BorderInfo.rectangle(3, 1),
    ),
    TRIPLE_VERTICAL(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2)),
        { it[0] != it[1] && it[0] != it[2] && it[1] != it[2] },
        BorderInfo.rectangle(1, 3),
    ),
    ANGLE_RIGHT_BOTTOM(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1)),
        { it[0] != it[1] && it[0] != it[2] },
        BorderInfoBuilder()
            .down(2, 2)
            .right(1, 2)
            .up()
            .right()
            .up(1, 2)
            .left(2, 2)
            .build(),
    ),
    ANGLE_LEFT_TOP(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(-1, 1)),
        { it[0] != it[1] && it[1] != it[2] },
        BorderInfoBuilder()
            .down(1)
            .left()
            .down(1, 2)
            .right(2, 2)
            .up(2, 2)
            .left(1, 2)
            .build(),
    ),
    ANGLE_LEFT_BOTTOM(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1)),
        { it[0] != it[1] && it[1] != it[2] },
        BorderInfoBuilder()
            .down(1, 2)
            .right()
            .down()
            .right(1, 2)
            .up(2, 2)
            .left(2, 2)
            .build(),
    ),
    ANGLE_RIGHT_TOP(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1)),
        { it[0] != it[1] && it[1] != it[2] },
        BorderInfoBuilder()
            .down(2, 2)
            .right(2, 2)
            .up(1, 2)
            .left()
            .up()
            .left(1, 2)
            .build(),
    ),
    SQUARE(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1), Pair(1, 1)),
        { it[0] != it[1] && it[0] != it[2] && it[1] != it[3] && it[2] != it[3] },
        BorderInfo.rectangle(2, 2),
    ),

    /*     0
     * 1 2 3
     */
    L_HORIZONTAL_SHORT_RIGHT_TOP(
        arrayOf(Pair(0, 0), Pair(-2, 1), Pair(-1, 1), Pair(0, 1)),
        { it[0] != it[3] && it[1] != it[2] && it[1] != it[3] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(1)
            .left(2)
            .down(1, 2)
            .right(3, 2)
            .up(2, 2)
            .left(1, 2)
            .build(),
    ),

    /* 0 1 2
     *     3
     */
    L_HORIZONTAL_SHORT_RIGHT_BOTTOM(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(2, 1)),
        { it[0] != it[1] && it[0] != it[2] && it[1] != it[2] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(1, 2)
            .right(2)
            .down()
            .right(1, 2)
            .up(2, 2)
            .left(3, 2)
            .build(),
    ),

    /* 0
     * 1 2 3
     */
    L_HORIZONTAL_SHORT_LEFT_TOP(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1)),
        { it[0] != it[1] && it[1] != it[2] && it[1] != it[3] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(2, 2)
            .right(3, 2)
            .up(1, 2)
            .left(2)
            .up()
            .left(1, 2)
            .build(),
    ),

    /* 0 1 2
     * 3
     */
    L_HORIZONTAL_SHORT_LEFT_BOTTOM(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(0, 1)),
        { it[0] != it[1] && it[0] != it[2] && it[0] != it[3] && it[1] != it[2] },
        BorderInfoBuilder()
            .down(2, 2)
            .right(1, 2)
            .up()
            .right(2)
            .up(1, 2)
            .left(3, 2)
            .build(),
    ),

    /* 0 3
     * 1
     * 2
     */
    L_VERTICAL_SHORT_RIGHT_TOP(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(1, 0)),
        { it[0] != it[1] && it[0] != it[2] && it[0] != it[3] && it[1] != it[2] },
        BorderInfoBuilder()
            .down(3, 2)
            .right(1, 2)
            .up(2)
            .right()
            .up(1, 2)
            .left(2, 2)
            .build(),
    ),

    /* 0
     * 1
     * 2 3
     */
    L_VERTICAL_SHORT_RIGHT_BOTTOM(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(1, 2)),
        { it[0] != it[1] && it[0] != it[2] && it[1] != it[2] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(3, 2)
            .right(2, 2)
            .up(1, 2)
            .left()
            .up(2)
            .left(1, 2)
            .build(),
    ),

    /*   0
     *   1
     * 3 2
     */
    L_VERTICAL_SHORT_LEFT_BOTTOM(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(-1, 2)),
        { it[0] != it[1] && it[0] != it[2] && it[1] != it[2] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(2)
            .left()
            .down(1, 2)
            .right(2, 2)
            .up(3, 2)
            .left(1, 2)
            .build(),
    ),

    /* 0 1
     *   2
     *   3
     */
    L_VERTICAL_SHORT_LEFT_TOP(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(1, 2)),
        { it[0] != it[1] && it[1] != it[2] && it[1] != it[3] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(1, 2)
            .right()
            .down(2)
            .right(1, 2)
            .up(3, 2)
            .left(2, 2)
            .build(),
    ),

    /* 0 1
     *   2 3
     */
    TETRIS_HORIZONTAL_LEFT_TOP(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(2, 1)),
        { it[0] != it[1] && it[1] != it[2] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(1, 2)
            .right()
            .down()
            .right(2, 2)
            .up(1, 2)
            .left()
            .up()
            .left(2, 2)
            .build(),
    ),

    /*   0 1
     * 2 3
     */
    TETRIS_HORIZONTAL_RIGHT_TOP(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(-1, 1), Pair(0, 1)),
        { it[0] != it[1] && it[0] != it[3] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(1)
            .left()
            .down(1, 2)
            .right(2, 2)
            .up(1)
            .right()
            .up(1, 2)
            .left(2, 2)
            .build(),
    ),

    /* 0
     * 1 2
     *   3
     */
    TETRIS_VERTICAL_LEFT_TOP(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(1, 2)),
        { it[0] != it[1] && it[1] != it[2] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(2, 2)
            .right()
            .down()
            .right(1, 2)
            .up(2, 2)
            .left()
            .up()
            .left(1, 2)
            .build(),
    ),

    /*   0
     * 1 2
     * 3
     */
    TETRIS_VERTICAL_RIGHT_TOP(
        arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(-1, 2)),
        { it[0] != it[2] && it[1] != it[2] && it[1] != it[3] },
        BorderInfoBuilder()
            .down(1)
            .left(1)
            .down(2, 2)
            .right(1, 2)
            .up()
            .right()
            .up(2, 2)
            .left(1, 2)
            .build(),
    ),

    /* 0 1 2
     *   3
     */
    TETRIS_T(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(1, 1)),
        { it[0] != it[1] && it[0] != it[2] && it[1] != it[2] && it[1] != it[3] },
        BorderInfoBuilder()
            .down(1, 2)
            .right()
            .down()
            .right(1, 2)
            .up()
            .right()
            .up(1, 2)
            .left(3, 2)
            .build(),
    ),

    /*   0
     * 1 2 3
     */
    TETRIS_T_BOTTOM_UP(
        arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(1, 1)),
        { it[0] != it[2] && it[1] != it[2] && it[1] != it[3] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(1)
            .left(1)
            .down(1, 2)
            .right(3, 2)
            .up(1, 2)
            .left(1)
            .up()
            .left(1, 2)
            .build(),
    ),

    /* 0
     * 1 2
     * 3
     */
    TETRIS_T_LEFT_UP(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(0, 2)),
        { it[0] != it[1] && it[0] != it[3] && it[1] != it[2] && it[1] != it[3] },
        BorderInfoBuilder()
            .down(3, 2)
            .right(1, 2)
            .up()
            .right()
            .up(1, 2)
            .left()
            .up()
            .left(1, 2)
            .build(),
    ),

    /*   0
     * 1 2
     *   3
     */
    TETRIS_T_RIGHT_UP(
        arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(0, 2)),
        { it[0] != it[2] && it[0] != it[3] && it[1] != it[2] && it[2] != it[3] },
        BorderInfoBuilder()
            .down(1)
            .left()
            .down(1, 2)
            .right()
            .down()
            .right(1, 2)
            .up(3, 2)
            .left(1, 2)
            .build(),
    ),

    FOUR_HORIZONTAL(
        arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(3, 0)),
        { it[0] != it[1] && it[0] != it[2] && it[0] != it[3] && it[1] != it[2] && it[1] != it[3] && it[2] != it[3] },
        BorderInfo.rectangle(4, 1),
    ),
    FOUR_VERTICAL(
        arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(0, 3)),
        { it[0] != it[1] && it[0] != it[2] && it[0] != it[3] && it[1] != it[2] && it[1] != it[3] && it[2] != it[3] },
        BorderInfo.rectangle(1, 4),
    ),
    PENTOMINO_01(arrayOf(Pair(0, 0), Pair(-3, 1), Pair(-2, 1), Pair(-1, 1), Pair(0, 1))),
    PENTOMINO_02(arrayOf(Pair(0, 0), Pair(-2, 1), Pair(-1, 1), Pair(0, 1), Pair(-2, 2))),
    PENTOMINO_03(arrayOf(Pair(0, 0), Pair(-2, 1), Pair(-1, 1), Pair(0, 1), Pair(-1, 2))),
    PENTOMINO_04(arrayOf(Pair(0, 0), Pair(-2, 1), Pair(-1, 1), Pair(0, 1), Pair(0, 2))),
    PENTOMINO_05(arrayOf(Pair(0, 0), Pair(-2, 1), Pair(-1, 1), Pair(0, 1), Pair(1, 1))),
    PENTOMINO_06(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(-2, 2), Pair(-1, 2))),
    PENTOMINO_07(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(-1, 2), Pair(-1, 3))),
    PENTOMINO_08(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(-1, 2), Pair(0, 2))),
    PENTOMINO_09(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(0, 2), Pair(0, 3))),
    PENTOMINO_10(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(0, 2), Pair(1, 2))),
    PENTOMINO_11(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(1, 1), Pair(-1, 2))),
    PENTOMINO_12(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(1, 1), Pair(0, 2))),
    PENTOMINO_13(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(1, 1), Pair(1, 2))),
    PENTOMINO_14(arrayOf(Pair(0, 0), Pair(-1, 1), Pair(0, 1), Pair(1, 1), Pair(2, 1))),
    PENTOMINO_15(arrayOf(Pair(0, 0), Pair(0, 1), Pair(-2, 2), Pair(-1, 2), Pair(0, 2))),
    PENTOMINO_16(arrayOf(Pair(0, 0), Pair(0, 1), Pair(-1, 2), Pair(0, 2), Pair(-1, 3))),
    PENTOMINO_17(arrayOf(Pair(0, 0), Pair(0, 1), Pair(-1, 2), Pair(0, 2), Pair(0, 3))),
    PENTOMINO_18(arrayOf(Pair(0, 0), Pair(0, 1), Pair(-1, 2), Pair(0, 2), Pair(1, 2))),
    PENTOMINO_19(arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(-1, 3), Pair(0, 3))),
    PENTOMINO_20(arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(0, 3), Pair(0, 4))),
    PENTOMINO_21(arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(0, 3), Pair(1, 3))),
    PENTOMINO_22(arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(1, 2), Pair(0, 3))),
    PENTOMINO_23(arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(1, 2), Pair(1, 3))),
    PENTOMINO_24(arrayOf(Pair(0, 0), Pair(0, 1), Pair(0, 2), Pair(1, 2), Pair(2, 2))),
    PENTOMINO_25(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(-1, 2), Pair(0, 2))),
    PENTOMINO_26(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(0, 2), Pair(0, 3))),
    PENTOMINO_27(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(0, 2), Pair(1, 2))),
    PENTOMINO_28(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(1, 2), Pair(1, 3))),
    PENTOMINO_29(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(1, 2), Pair(2, 2))),
    PENTOMINO_30(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1), Pair(0, 2))),
    PENTOMINO_31(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1), Pair(1, 2))),
    PENTOMINO_32(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1), Pair(2, 2))),
    PENTOMINO_33(arrayOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1), Pair(3, 1))),
    PENTOMINO_34(arrayOf(Pair(0, 0), Pair(1, 0), Pair(-2, 1), Pair(-1, 1), Pair(0, 1))),
    PENTOMINO_35(arrayOf(Pair(0, 0), Pair(1, 0), Pair(-1, 1), Pair(0, 1), Pair(-1, 2))),
    PENTOMINO_36(arrayOf(Pair(0, 0), Pair(1, 0), Pair(-1, 1), Pair(0, 1), Pair(0, 2))),
    PENTOMINO_37(arrayOf(Pair(0, 0), Pair(1, 0), Pair(-1, 1), Pair(0, 1), Pair(1, 1))),
    PENTOMINO_38(arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1), Pair(-1, 2), Pair(0, 2))),
    PENTOMINO_39(arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1), Pair(0, 2), Pair(0, 3))),
    PENTOMINO_40(arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1), Pair(0, 2), Pair(1, 2))),
    PENTOMINO_41(arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1), Pair(1, 1), Pair(0, 2))),
    PENTOMINO_42(arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1), Pair(1, 1), Pair(1, 2))),
    PENTOMINO_43(arrayOf(Pair(0, 0), Pair(1, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1))),
    PENTOMINO_44(arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(0, 2), Pair(1, 2))),
    PENTOMINO_45(arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(1, 2), Pair(1, 3))),
    PENTOMINO_46(arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(1, 2), Pair(2, 2))),
    PENTOMINO_47(arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(2, 1), Pair(1, 2))),
    PENTOMINO_48(arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(2, 1), Pair(2, 2))),
    PENTOMINO_49(arrayOf(Pair(0, 0), Pair(1, 0), Pair(1, 1), Pair(2, 1), Pair(3, 1))),
    PENTOMINO_50(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(-1, 1), Pair(0, 1))),
    PENTOMINO_51(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(0, 1), Pair(0, 2))),
    PENTOMINO_52(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(0, 1), Pair(1, 1))),
    PENTOMINO_53(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(0, 1), Pair(2, 1))),
    PENTOMINO_54(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(1, 1), Pair(1, 2))),
    PENTOMINO_55(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(1, 1), Pair(2, 1))),
    PENTOMINO_56(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(2, 1), Pair(2, 2))),
    PENTOMINO_57(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(2, 1), Pair(3, 1))),
    PENTOMINO_58(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(3, 0), Pair(0, 1))),
    PENTOMINO_59(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(3, 0), Pair(1, 1))),
    PENTOMINO_60(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(3, 0), Pair(2, 1))),
    PENTOMINO_61(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(3, 0), Pair(3, 1))),
    PENTOMINO_62(arrayOf(Pair(0, 0), Pair(1, 0), Pair(2, 0), Pair(3, 0), Pair(4, 0))),
    PENTOMINO_63(arrayOf(Pair(0, 0), Pair(2, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1))),
    ;

    companion object {
        fun classicCageTypes(): List<GridCageType> =
            listOf(
                SINGLE,
                DOUBLE_HORIZONTAL,
                DOUBLE_VERTICAL,
                TRIPLE_HORIZONTAL,
                TRIPLE_VERTICAL,
                ANGLE_RIGHT_BOTTOM,
                ANGLE_LEFT_TOP,
                ANGLE_LEFT_BOTTOM,
                ANGLE_RIGHT_TOP,
                SQUARE,
                L_VERTICAL_SHORT_RIGHT_TOP,
                L_HORIZONTAL_SHORT_RIGHT_BOTTOM,
                L_VERTICAL_SHORT_LEFT_BOTTOM,
                L_HORIZONTAL_SHORT_LEFT_BOTTOM,
            )
    }
}
