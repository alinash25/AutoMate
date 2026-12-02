package com.example.automate.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Палітра AutoMate.
 *
 * Дефолтний фіолетовий шаблон Android Studio замінено на автомобільну схему:
 * графітові поверхні приладової панелі та бірюзовий акцент, який у темній темі
 * читається як підсвітка приладів. Кольори статусів несправності задані окремо
 * від акцентних, бо вони несуть зміст, а не оформлення.
 */

// --- Акцент: бірюзова підсвітка приладової панелі ---
val TealPrimaryLight = Color(0xFF00696E)
val TealOnPrimaryLight = Color(0xFFFFFFFF)
val TealContainerLight = Color(0xFF9CF1F6)
val TealOnContainerLight = Color(0xFF002022)

val TealPrimaryDark = Color(0xFF4FD8E0)
val TealOnPrimaryDark = Color(0xFF00363A)
val TealContainerDark = Color(0xFF004F53)
val TealOnContainerDark = Color(0xFF9CF1F6)

// --- Вторинний: сталевий сірий кузова ---
val SteelSecondaryLight = Color(0xFF4A6366)
val SteelOnSecondaryLight = Color(0xFFFFFFFF)
val SteelContainerLight = Color(0xFFCCE8EB)
val SteelOnContainerLight = Color(0xFF051F22)

val SteelSecondaryDark = Color(0xFFB0CBCE)
val SteelOnSecondaryDark = Color(0xFF1B3437)
val SteelContainerDark = Color(0xFF324B4E)
val SteelOnContainerDark = Color(0xFFCCE8EB)

// --- Третинний: янтарний індикатор ---
val AmberTertiaryLight = Color(0xFF7A590C)
val AmberOnTertiaryLight = Color(0xFFFFFFFF)
val AmberContainerLight = Color(0xFFFFDF9B)
val AmberOnTertiaryContainerLight = Color(0xFF261A00)

val AmberTertiaryDark = Color(0xFFEBC26B)
val AmberOnTertiaryDark = Color(0xFF412D00)
val AmberContainerDark = Color(0xFF5D4200)
val AmberOnTertiaryContainerDark = Color(0xFFFFDF9B)

// --- Поверхні ---
val SurfaceLight = Color(0xFFF5FAFB)
val OnSurfaceLight = Color(0xFF171D1E)
val SurfaceVariantLight = Color(0xFFDBE4E6)
val OnSurfaceVariantLight = Color(0xFF3F484A)
val OutlineLight = Color(0xFF6F797A)

val SurfaceDark = Color(0xFF0E1415)
val OnSurfaceDark = Color(0xFFDDE4E5)
val SurfaceVariantDark = Color(0xFF3F484A)
val OnSurfaceVariantDark = Color(0xFFBFC8CA)
val OutlineDark = Color(0xFF899294)

// --- Помилка ---
val ErrorLight = Color(0xFFBA1A1A)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

val ErrorDark = Color(0xFFFFB4AB)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

/*
 * Кольори рівнів серйозності несправності та статусів обслуговування.
 *
 * Задані поза `ColorScheme` свідомо: вони мають фіксований зміст, бо зелений це
 * «можна їхати», а червоний це «зупинись». Якби вони брались зі схеми,
 * динамічний колір Android 12+ переозначив би їх кольорами шпалер і сигнал
 * зник би.
 */
val SeverityLow = Color(0xFF1B7A3E)
val SeverityLowContainer = Color(0xFFB7F2C9)
val SeverityLowOnContainer = Color(0xFF002110)

val SeverityMedium = Color(0xFF8A5A00)
val SeverityMediumContainer = Color(0xFFFFDF9B)
val SeverityMediumOnContainer = Color(0xFF2A1800)

val SeverityHigh = Color(0xFFBA1A1A)
val SeverityHighContainer = Color(0xFFFFDAD6)
val SeverityHighOnContainer = Color(0xFF410002)

val SeverityUnknown = Color(0xFF5A6366)
val SeverityUnknownContainer = Color(0xFFDBE4E6)
val SeverityUnknownOnContainer = Color(0xFF171D1E)

// Темні варіанти статусних кольорів: контраст на графітовій поверхні
val SeverityLowDark = Color(0xFF8CD6A6)
val SeverityLowContainerDark = Color(0xFF00522A)
val SeverityLowOnContainerDark = Color(0xFFB7F2C9)

val SeverityMediumDark = Color(0xFFEBC26B)
val SeverityMediumContainerDark = Color(0xFF5D4200)
val SeverityMediumOnContainerDark = Color(0xFFFFDF9B)

val SeverityHighDark = Color(0xFFFFB4AB)
val SeverityHighContainerDark = Color(0xFF93000A)
val SeverityHighOnContainerDark = Color(0xFFFFDAD6)

val SeverityUnknownDark = Color(0xFFBFC8CA)
val SeverityUnknownContainerDark = Color(0xFF3F484A)
val SeverityUnknownOnContainerDark = Color(0xFFDDE4E5)
