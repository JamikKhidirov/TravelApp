package com.example.gotravel.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.gotravel.common.GotravelAccents

/**
 * Цвета и иконка для типа билета — общие для ленты, списка билетов и фильтров.
 */
data class TicketAccent(
    val tint: Color,
    val soft: Color,
    val icon: ImageVector
)

@Composable
fun ticketAccent(type: String?): TicketAccent = when (type) {
    "train" -> TicketAccent(
        tint = GotravelAccents.Violet,
        soft = GotravelAccents.VioletSoft,
        icon = Icons.Outlined.Train
    )

    "bus" -> TicketAccent(
        tint = GotravelAccents.Amber,
        soft = GotravelAccents.AmberSoft,
        icon = Icons.Outlined.DirectionsBus
    )

    else -> TicketAccent(
        tint = GotravelAccents.Blue,
        soft = GotravelAccents.BlueSoft,
        icon = Icons.Outlined.Flight
    )
}

/** Цвета статуса заказа: фон плашки и цвет текста. */
data class StatusAccent(
    val content: Color,
    val container: Color
)

@Composable
fun orderStatusAccent(status: String?): StatusAccent = when (status) {
    "paid" -> StatusAccent(GotravelAccents.Green, GotravelAccents.GreenSoft)
    "completed" -> StatusAccent(GotravelAccents.Blue, GotravelAccents.BlueSoft)
    "cancelled" -> StatusAccent(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.surfaceVariant
    )
    else -> StatusAccent(GotravelAccents.Amber, GotravelAccents.AmberSoft)
}
