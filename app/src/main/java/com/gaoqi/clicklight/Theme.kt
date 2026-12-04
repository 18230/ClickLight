package com.gaoqi.clicklight

import android.graphics.Color

/** A palette for the whole screen. Rocker colors are chosen to contrast clearly with the background. */
data class Theme(
    val name: String,
    val bg: Int, val bgOn: Int,          // background off / on
    val well: Int,                       // recess the rocker sits in
    val light: Int, val shade: Int, val deep: Int,   // rocker face: lit / mid / pressed
    val lipTop: Int, val lipBot: Int,    // end face of the raised half
    val mark: Int, val markOn: Int,      // O / I marks
    val text: Int, val dark: Boolean     // status/gear text, whether background is dark
) {
    companion object {
        private fun c(s: String) = Color.parseColor(s)
        val ALL = listOf(
            Theme("雾蓝", c("#C9D3DD"), c("#D9D6CC"), c("#AEB9C5"),
                c("#F7F9FB"), c("#DCE3EA"), c("#C2CCD6"), c("#FFFFFF"), c("#B7C2CD"),
                c("#9AA7B4"), c("#F0A63A"), c("#6F7C8A"), false),
            Theme("燕麦", c("#DCD3C4"), c("#E8D9BE"), c("#C6BBA9"),
                c("#FBF8F2"), c("#E6DED0"), c("#D2C7B5"), c("#FFFFFF"), c("#C9BEAC"),
                c("#ADA190"), c("#E9932B"), c("#857A69"), false),
            Theme("鼠尾草", c("#C3CEC2"), c("#D4D3BC"), c("#A9B7A8"),
                c("#F6F8F3"), c("#DCE3D9"), c("#C3CDC1"), c("#FFFFFF"), c("#B4C0B2"),
                c("#93A291"), c("#EFA43B"), c("#677766"), false),
            Theme("石墨", c("#3A3D42"), c("#4A443A"), c("#2C2E32"),
                c("#E9E7E3"), c("#C9C6C0"), c("#A9A6A0"), c("#F4F2EE"), c("#9C9993"),
                c("#8E8B85"), c("#FFB341"), c("#9A9DA3"), true),
            Theme("午夜", c("#1E2430"), c("#2C2A28"), c("#141921"),
                c("#3B4352"), c("#2F3644"), c("#262C38"), c("#465063"), c("#20262F"),
                c("#5E6879"), c("#FFB341"), c("#6F7A8C"), true),
        )
        fun get(i: Int) = ALL[i.coerceIn(0, ALL.size - 1)]
    }
}
