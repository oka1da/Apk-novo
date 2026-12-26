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
    val AcousticGuitar = icon {
        // Corpo violão clássico (formato 8 inclinado) + boca circular + braço e mão
        line("M14.5 9.5L19.5 4.5M18 3l3 3", 1.7f)
        line("M14.8 9.2c-1.4-1.2-3.4-.9-4.5.3-.5.5-1 .6-1.7.4-1.8-.5-3.8.3-4.8 2-1.2 2-.8 4.7.9 6.3 1.7 1.6 4.4 1.9 6.3.6 1.5-1 2.2-2.9 1.7-4.6-.2-.7-.1-1.2.4-1.7 1.2-1.1 1.5-3.1.3-4.5Z", 1.6f)
        line(circle(9.8f, 14.2f, 1.3f), 1.4f)
        line("M6.8 15.8l1.6 1.6", 1.5f)
    }
    val ElectricGuitar = icon {
        // Guitarra Stratocaster (duplo cutaway + captadores + mão inclinada)
        line("M14.2 9.8L19.8 4.2M18.6 2.8l2.6 1.2-1.4 2.4", 1.7f)
        line("M14.5 9.5c-.6-1.1-1.9-1.5-2.8-.6l-.7.7c-.8-.9-2.2-1.1-3.2-.2l-3.4 3.4c-1.3 1.3-1.4 3.5-.1 4.9l1.9 1.9c1.4 1.3 3.6 1.2 4.9-.1l3.2-3.2c1-1 .8-2.5-.2-3.3l.7-.7c.9-.9.6-2.2-.3-2.8Z", 1.6f)
        line("M8.6 13.8l1.6 1.6M7.2 15.2l1.6 1.6", 1.4f)
    }
    val Ukulele = icon {
        // Ukulele compacto (corpo menor, braço mais curto)
        line("M14.2 9.8L18.2 5.8M17 4.6l2.4 2.4", 1.7f)
        line("M14.3 9.7c-1.1-.9-2.6-.7-3.4.3-.4.4-.8.5-1.3.4-1.4-.3-2.9.3-3.6 1.6-.9 1.5-.6 3.5.7 4.7 1.3 1.2 3.3 1.4 4.7.4 1.1-.8 1.6-2.2 1.3-3.5-.1-.5 0-.9.4-1.3.9-.8 1.1-2.3.2-3.3Z", 1.6f)
        line(circle(10.3f, 13.7f, 1.0f), 1.3f)
    }
    val Cavaquinho = icon {
        // Cavaquinho brasileiro (corpo menor acinturado + paleta/cavalete + 4 tarraxas)
        line("M14.6 9.4L19 5M17.8 3.6l2.6 2.6", 1.7f)
        line("M14.6 9.4c-1-.8-2.4-.6-3.2.2-.6.6-1.4.8-2.2.6-1.5-.3-3.1.5-3.8 1.9-.8 1.6-.4 3.6 1 4.8 1.4 1.2 3.4 1.3 4.8.3 1.2-.9 1.7-2.4 1.4-3.8-.2-.8 0-1.6.6-2.2.8-.8 1-2.2.2-3.1Z", 1.6f)
        line(circle(10.6f, 13.4f, 1.1f), 1.3f)
        line("M7.6 15.2l1.4 1.4", 1.5f)
    }
    val Keyboard = lineIcon("M3 6h18v12H3ZM8 6v12M12 6v12M16 6v12M6.5 6v6M10.5 6v6M14.5 6v6M18.5 6v6")
    val Bass = icon {
        // Contra-baixo (braço bem longo, corpo offset com chifre superior longo, 2 captadores)
        line("M13 11L20.5 3.5M19 2.5l2.5 1-1 2.5", 1.7f)
        line("M13.2 10.8c-.5-1.3-1.8-2-3-1.2l-1.3.9c-.9-.6-2.2-.5-3 .3L3.8 13c-1.3 1.3-1.3 3.4 0 4.7l2.4 2.4c1.3 1.3 3.4 1.3 4.7 0l2.4-2.4c.9-.9 1-2.3.2-3.3l.9-1c.7-.8.5-2-.4-2.6Z", 1.6f)
        line("M7.2 14.8l2 2M5.8 16.2l2 2", 1.5f)
    }
}
