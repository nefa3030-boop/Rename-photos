package ir.shamsirenamer

/**
 * تبدیل تاریخ میلادی به شمسی (جلالی)
 * بدون نیاز به کتابخانه خارجی
 */
object JalaliCalendar {

    fun toJalali(gYear: Int, gMonth: Int, gDay: Int): Triple<Int, Int, Int> {
        val jdFromGregorian = gregorianToJd(gYear, gMonth, gDay)
        return jdToJalali(jdFromGregorian)
    }

    private fun gregorianToJd(year: Int, month: Int, day: Int): Long {
        val y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        return (367 * y
                - (7 * (y + (m + 9) / 12)) / 4
                - (3 * ((y + (m - 9) / 7) / 100 + 1)) / 4
                + (275 * m) / 9
                + d + 1721028)
    }

    private fun jdToJalali(jd: Long): Triple<Int, Int, Int> {
        var jdd = jd - 1948320
        var jy = (jdd - 0.5).toLong() / 365L

        var temp = jdd - (365L * jy + leapCount(jy))
        if (temp < 0) {
            jy--
            temp = jdd - (365L * jy + leapCount(jy))
        }
        if (temp >= 365 + (if (isLeapJalali(jy + 1)) 1 else 0)) {
            jy++
            temp = 0
        }

        val day = temp.toInt()
        var jm = 0
        var jd2 = day
        val monthLengths = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30,
            if (isLeapJalali(jy)) 30 else 29)

        for (i in monthLengths.indices) {
            if (jd2 < monthLengths[i]) {
                jm = i + 1
                break
            }
            jd2 -= monthLengths[i]
        }

        return Triple((jy + 1948320 - 1948319 + 474).toInt(), jm, jd2 + 1)
    }

    private fun leapCount(jy: Long): Long {
        val breaks = longArrayOf(-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178)
        var jump: Long
        var leaps = -14L
        var jp = breaks[0]
        var jY = jy + 474
        if (jY >= 0) jY = jY - ((jY / 2820 + 1) * 2820)
        val jyA = jY + 2820
        for (i in 1 until breaks.size) {
            val jb = breaks[i]
            jump = jb - jp
            if (jyA < jb) {
                leaps += (38 * (jyA - jp) / jump)
                break
            }
            leaps += (38 * jump + 682) / 2816
            jp = jb
        }
        return leaps + (jY - 1) / 31
    }

    fun isLeapJalali(jy: Long): Boolean {
        val normalYear = jy - (if (jy > 473) 474 else 473)
        val cycleYear = normalYear % 2820 + 474 + (if (normalYear <= 0) 1 else 0)
        return ((cycleYear + 38) * 682) % 2816 < 682
    }

    /**
     * تبدیل عدد به فارسی
     */
    fun toPersianDigits(number: Int, digits: Int = 2): String {
        val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val str = number.toString().padStart(digits, '0')
        return str.map { persian[it - '0'] }.joinToString("")
    }

    fun toLatinDigits(number: Int, digits: Int = 2): String {
        return number.toString().padStart(digits, '0')
    }
}
