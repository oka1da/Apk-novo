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
        // Violão: silhueta sólida preenchida na diagonal 45° com corpo em 8 simétrico, braço firme, mão retangular e boca recortada
        shape(
            "M18.6 2.2l3.2 3.2-2.8 2.8-1-1-3.4 3.4c1.3 1.4 1.2 3.4-.1 4.7-.5.5-.6 1-.4 1.7.5 1.7-.1 3.6-1.6 4.7-1.9 1.4-4.7 1.1-6.4-.6-1.7-1.7-2-4.5-.6-6.4 1.1-1.5 3-2.1 4.7-1.6.7.2 1.2.1 1.7-.4 1.3-1.3 3.3-1.4 4.7-.1l3.4-3.4-1-1Z" +
                circle(9.5f, 14.5f, 1.4f),
        )
    }
    val ElectricGuitar = icon {
        // Guitarra elétrica estilo Explorer/pontuda na diagonal com captadores recortados
        shape(
            "M19.8 2.2l2 2-2.6 2-.8-.3-4.6 4.6 2.5 1.5-4.8 8.6-1.8-1.2-6-2.3 7.8-4.5 1-1.4 4.6-4.6-.3-.8Z" +
                "M9.4 13.6l1.8 1.8-.75.75-1.8-1.8Z M8.0 15.0l1.8 1.8-.75.75-1.8-1.8Z",
        )
    }
    val Ukulele = icon {
        // Ukulele compacto preenchido na diagonal com corpo em 8 menor, braço firme, 4 tarraxas e boca recortada
        shape(
            "M17.4 3.4l3.2 3.2-2.4 2.4-.9-.9-2.8 2.8c1.1 1.2 1 3-.1 4.1-.4.4-.5.9-.3 1.5.4 1.4-.1 3-1.4 3.9-1.6 1.2-3.9 1-5.4-.5-1.5-1.5-1.7-3.8-.5-5.4.9-1.3 2.5-1.8 3.9-1.4.6.2 1.1.1 1.5-.3 1.1-1.1 2.9-1.2 4.1-.1l2.8-2.8-.9-.9Z" +
                circle(10.0f, 14.0f, 1.3f),
        )
        line("M16.5 3.6l1.1 1.1 M17.9 2.2l1.1 1.1 M19.4 6.5l1.1 1.1 M20.8 5.1l1.1 1.1", 1.2f)
    }
    val Cavaquinho = icon {
        // Cavaco preenchido na diagonal com corpo acinturado, braço firme, boca recortada e tarraxas
        shape(
            "M18.2 2.8l3.0 3.0-2.5 2.5-.9-.9-3.2 3.2c1.2 1.3 1.1 3.2-.1 4.4-.5.5-.6 1-.4 1.7.4 1.6-.2 3.3-1.5 4.3-1.8 1.3-4.3 1-5.9-.6-1.6-1.6-1.9-4.1-.6-5.9 1-1.3 2.7-1.9 4.3-1.5.7.2 1.2.1 1.7-.4 1.2-1.2 3.1-1.3 4.4-.1l3.2-3.2-.9-.9Z" +
                circle(9.7f, 14.3f, 1.35f),
        )
        line("M17.3 3.0l.9.9 M20.3 6.0l.9.9", 1.15f)
    }
    val Keyboard = icon {
        // Teclado preenchido comercial: moldura arredondada com teclas brancas e 2 teclas pretas grossas
        shape(
            "M4.5 4h15A2.5 2.5 0 0 1 22 6.5v11a2.5 2.5 0 0 1-2.5 2.5h-15A2.5 2.5 0 0 1 2 17.5v-11A2.5 2.5 0 0 1 4.5 4Z" +
                "M4.2 6.2h2.8v7.6h1.3v4H4.2Z" +
                "M9.7 13.8h1.1V6.2h2.4v7.6h1.1v4H9.7Z" +
                "M15.7 13.8h1.3V6.2h2.8v11.6h-4.1Z",
        )
    }
    val Bass = icon {
        // Baixo: headstock clássico preenchido com 4 tarraxas salientes à esquerda
        shape(
            "M14.2 3.2c1.4 0 2.5 1.1 2.4 2.6-.1 1.1-.7 2-.5 3.4.3 2 1.6 4.4 1.6 6.2 0 1.4-.9 2.3-2.2 2.7l-1.3.4V21H9.4v-2.8l-.6-1.1 2.9-11.8c.3-1.3 1.3-2.1 2.5-2.1Z",
        )
        line("M10.4 5.2H8.2 M9.7 8.4H7.5 M9 11.6H6.8 M8.3 14.8H6.1", 1.5f)
        shape(circle(7.6f, 5.2f, 1.0f) + circle(6.9f, 8.4f, 1.0f) + circle(6.2f, 11.6f, 1.0f) + circle(5.5f, 14.8f, 1.0f))
    }
    val ViolaCaipira = icon {
        // Viola Caipira: contorno limpo na diagonal 45° com boca, cavalete e mão vazada
        line("M14.5 9.5l3.3-3.3 M16.8 4.8l2.4-2.4 2.4 2.4-2.4 2.4Z", 1.45f)
        line("M14.6 9.4c-1.3-1.1-3.1-.9-4.1.2-.5.5-1 .6-1.7.4-1.7-.4-3.6.3-4.5 1.9-1.1 1.9-.7 4.4.9 5.9 1.6 1.5 4.1 1.8 5.9.6 1.4-.9 2.1-2.7 1.6-4.3-.2-.7-.1-1.2.4-1.7 1.1-1 1.4-2.8.2-4Z", 1.45f)
        line(circle(9.8f, 14.2f, 1.35f), 1.3f)
        line("M7 15.6l1.5 1.5", 1.4f)
    }
    val Drums = icon {
        // Bateria: bumbo central preenchido, 2 tons, 2 pratos em pedestais e pernas
        shape(circle(12f, 15.6f, 3.6f))
        shape("M6.4 10.6h3.8v2.2H6.4Z M13.8 10.6h3.8v2.2h-3.8Z")
        line("M3.5 5.4l5.2 1.1 M15.5 7.4h5 M6.2 6.2v13.8 M18 7.4v12.6 M4.4 20l1.8-3 1.8 3 M16.2 20l1.8-3 1.8 3 M9.4 18.6l-1 1.4 M14.6 18.6l1 1.4", 1.3f)
    }
    val Violin = icon {
        // Violino preenchido simétrico na diagonal 45° com f-holes recortados, estandarte e braço fino
        shape(
            "M14.3 9.7c1.2 1.2 1.1 2.9 0 4-.6.6-.5 1.3.1 1.9 1.1 1.1 1.2 3-.1 4.3-1.5 1.5-4.1 1.7-5.7.1l-1.6-1.6c-1.6-1.6-1.4-4.2.1-5.7 1.3-1.3 3.2-1.2 4.3-.1.6.6 1.3.7 1.9.1 1.1-1.1 2.8-1.2 4 0Z" +
                "M9.0 13.0l1.4 1.4-.65.65-1.4-1.4Z M11.2 15.2l1.4 1.4-.65.65-1.4-1.4Z",
        )
        line("M13.6 10.4L20.6 3.4 M18.4 3.4l2.2 2.2 M4.6 19.4l2.4-2.4", 1.45f)
    }
    val Flute = icon {
        // Flauta doce preenchida na diagonal com bocal e 4 furinhos recortados
        shape(
            "M18.4 3.2l2.4 2.4-15.2 15.2-2.4-2.4Z" +
                circle(15.2f, 8.8f, 0.7f) +
                circle(13.2f, 10.8f, 0.7f) +
                circle(11.2f, 12.8f, 0.7f) +
                circle(9.2f, 14.8f, 0.7f),
        )
    }
    val Trumpet = icon {
        // Trompete na diagonal com campana aberta, 3 pistões e volta do tubo
        shape("M16.2 4.2c1.2 1.2 2.4 2.4 3.6 3.6-1.4.4-2.7 1.1-3.8 2.2l-1.8-1.8c1.1-1.1 1.8-2.4 2-4Z")
        line("M4.2 18.8L15.4 7.6 M9.6 13.4l3 3c1.2 1.2 3.1 1.2 4.3 0s1.2-3.1 0-4.3l-1.5-1.5 M9.8 9.8l2.4 2.4 M11.4 8.2l2.4 2.4 M8.2 11.4l2.4 2.4 M3.4 18l1.6 1.6", 1.45f)
    }
    val Clarinet = icon {
        // Clarinete na diagonal (topo esquerdo -> campana inferior direita) com chaves recortadas
        shape(
            "M4.2 3.4l1.4-1.4 12.8 12.8 2.4 1.6-2.4 2.4-1.6-2.4Z" +
                circle(9.2f, 8.2f, 0.65f) +
                circle(11.2f, 10.2f, 0.65f) +
                circle(13.2f, 12.2f, 0.65f),
        )
        line("M16.6 18.4l2.2-2.2", 1.5f)
    }
    val Harp = icon {
        // Harpa vertical com coluna, arco superior, caixa de ressonância e cordas
        line("M6.5 3.5L9 20.5 M6.5 3.5c2.6 1.2 5.4 2.4 11 1.4L14.5 20.5 M7.5 20.5h8.5", 1.55f)
        line("M9.8 5.2v14.8 M12.2 5.7v14.3 M14.6 5.5v14.5", 1.1f)
    }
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
