package com.oka1da.songsuite.ui

private fun lineIcon(data: String) = icon { line(data) }
private fun filledIcon(data: String) = icon { shape(data) }

private fun circle(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

internal object AppIcons {
    val Menu = lineIcon("M4 6h16M4 12h16M4 18h16")
    val Search = lineIcon(circle(11f, 11f, 7f) + "M20 20l-3.8-3.8")
    val Back = lineIcon("M20 12H4M11 19l-7-7 7-7")
    val Close = lineIcon("M18 6L6 18M6 6l12 12")
    val Mic = lineIcon("M9 6a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0ZM6 11v1a6 6 0 0 0 12 0v-1M12 18v3M9 21h6")
    val Clock = lineIcon(circle(12f, 12f, 9f) + "M12 7v5l3 2")
    val Plus = lineIcon("M12 5v14M5 12h14")
    val Sort = lineIcon("M3 8l4-4 4 4M7 4v16M21 16l-4 4-4-4M17 20V4")
    val MoreVert = lineIcon(circle(12f, 5f, 1f) + circle(12f, 12f, 1f) + circle(12f, 19f, 1f))
    val Note = lineIcon("M9 18V5l12-2v13" + circle(6f, 18f, 3f) + circle(18f, 16f, 3f))
    val Chevron = lineIcon("M9 6l6 6-6 6")
    val ChevronLeft = lineIcon("M15 6l-6 6 6 6")
    val ChevronDown = lineIcon("M6 9l6 6 6-6")
    val Swap = lineIcon("M7 16V4M7 4L3 8M7 4l4 4M17 8v12M17 20l4-4M17 20l-4-4")
    val Simplify = lineIcon("M12 2.5l2.2 6.3L20.5 11l-6.3 2.2L12 19.5l-2.2-6.3L3.5 11l6.3-2.2Z")
    val Trash = lineIcon("M4 7h16M10 11v6M14 11v6M5 7l1 12a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2l1-12M9 7V4h6v3")
    val NewSong = lineIcon("M14 3H6v18h12V7ZM14 3v4h4M12 11v6M9 14h6")
    val NewPlaylist = lineIcon("M4 6h16M4 11h10M4 16h7M17 13v8M13 17h8")
    val Import = lineIcon("M12 3v12M7 10l5 5 5-5M4 17v4h16v-4")
    val Export = lineIcon("M12 15V3M7 8l5-5 5 5M4 17v4h16v-4")
    val Settings = lineIcon(
        "M4 7h9M19 7h1M4 17h1M11 17h9" + circle(16f, 7f, 3f) + circle(8f, 17f, 3f),
    )
    val Sun = lineIcon(circle(12f, 12f, 4f) + "M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.5 1.5M17.6 17.6l1.5 1.5M19.1 4.9l-1.5 1.5M6.4 17.6l-1.5 1.5")
    val Moon = lineIcon("M20.5 14.5A8.5 8.5 0 0 1 9.5 3.5 8.5 8.5 0 1 0 20.5 14.5Z")
    val Share = lineIcon(
        circle(18f, 5f, 2.5f) + circle(6f, 12f, 2.5f) + circle(18f, 19f, 2.5f) + "M8.2 10.8l7.6-4.6M8.2 13.2l7.6 4.6",
    )
    val Star = lineIcon("M12 3l2.7 5.6 6.1.8-4.5 4.2 1.1 6-5.4-3-5.4 3 1.1-6-4.5-4.2 6.1-.8Z")
    val Help = lineIcon(circle(12f, 12f, 9f) + "M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.7.3-1 .9-1 1.7M12 17v.1")
    val Shield = lineIcon("M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6Z")
    val Info = lineIcon(circle(12f, 12f, 9f) + "M12 11v6M12 7.5v.1")
    val GridView = lineIcon("M4 4h6.5v6.5H4ZM13.5 4H20v6.5h-6.5ZM4 13.5h6.5V20H4ZM13.5 13.5H20V20h-6.5Z")
    val ListView = lineIcon("M8 6h12M8 12h12M8 18h12M4 6h.5M4 12h.5M4 18h.5")
    val Edit = lineIcon("M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z")
    val Undo = lineIcon("M9 14L4 9l5-5M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
    val Redo = lineIcon("M15 14l5-5-5-5M20 9H9.5a5.5 5.5 0 0 0 0 11H13")
    val Eye = lineIcon(circle(12f, 12f, 3f) + "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z")
    val EyeOff = lineIcon("M3 3l18 18M10.6 10.6a3 3 0 0 0 4.2 4.2M9.9 5.2A10.5 10.5 0 0 1 12 5c6.5 0 10 7 10 7a18 18 0 0 1-3.4 4.4M6.3 6.3A18 18 0 0 0 2 12s3.5 7 10 7c1.4 0 2.7-.3 3.9-.8")
    val Pause = filledIcon("M7 5h3.5v14H7ZM13.5 5H17v14h-3.5Z")
    val Play = filledIcon("M8 5.14v13.72a.5.5 0 0 0 .76.43l11-6.86a.5.5 0 0 0 0-.86l-11-6.86a.5.5 0 0 0-.76.43Z")
    val Stop = filledIcon("M7 7h10v10H7Z")
    val Capo = lineIcon("M5 8h14M5 12h14M8 5v14M16 5v14")
    val Verified = lineIcon("M12 3l2.1 1.5 2.6-.3 1.1 2.4 2.4 1.1-.3 2.6L21 12l-1.5 2.1.3 2.6-2.4 1.1-1.1 2.4-2.6-.3L12 21l-2.1-1.5-2.6.3-1.1-2.4-2.4-1.1.3-2.6L3 12l1.5-2.1-.3-2.6 2.4-1.1 1.1-2.4 2.6.3Z M9 12.2l2 2 4-4")
    // Generated from the original SVGs in design/instruments.
    val AcousticGuitar = InstrumentIcons.AcousticGuitar
    val ElectricGuitar = InstrumentIcons.ElectricGuitar
    val Ukulele = InstrumentIcons.Ukulele
    val Cavaquinho = InstrumentIcons.Cavaquinho
    val Keyboard = InstrumentIcons.Keyboard
    val Bass = InstrumentIcons.Bass
    val ViolaCaipira = InstrumentIcons.ViolaCaipira
    val Drums = InstrumentIcons.Drums
    val Violin = InstrumentIcons.Violin
    val Flute = InstrumentIcons.Flute
    val Trumpet = InstrumentIcons.Trumpet
    val Clarinet = InstrumentIcons.Clarinet
    val Harp = InstrumentIcons.Harp
    // Ícones arredondados comerciais do dock do Reader
    val DockBack = lineIcon(circle(12f, 12f, 8.5f) + "M13.5 8.5L10 12l3.5 3.5")
    val DockTone = lineIcon("M5.5 4h13A2.5 2.5 0 0 1 21 6.5v11a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 17.5v-11A2.5 2.5 0 0 1 5.5 4ZM12 7.5v5M9.5 10h5M9.5 15.8h5")
    val DockScroll = lineIcon(circle(12f, 12f, 8.5f) + "M9 10.5l3 3 3-3M9 14l3 3 3-3")
    val DockScrollPause = lineIcon(circle(12f, 12f, 8.5f) + "M10 9v6M14 9v6")
    val DockCapo = lineIcon("M5.5 4h13A2.5 2.5 0 0 1 21 6.5v11a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 17.5v-11A2.5 2.5 0 0 1 5.5 4ZM6.5 9.5h11M9.5 9.5v6.5M14.5 9.5v6.5")
    val DockOptions = lineIcon(
        circle(8.2f, 8.2f, 2.5f) +
            circle(15.8f, 8.2f, 2.5f) +
            circle(8.2f, 15.8f, 2.5f) +
            "M15.8 13.3v5M13.3 15.8h5",
    )
}
