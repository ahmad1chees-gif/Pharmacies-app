package com.example.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Centralized shape language for Pharmaceutical Ecosystem (Premium Healthcare SaaS).
 * Tighter, cleaner radii suited to data-dense ERP interfaces without toy-like pilliness.
 */
val PharmaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // Status badges, tiny accents
    small = RoundedCornerShape(8.dp),        // Inputs, inner rows, mini icon badges
    medium = RoundedCornerShape(12.dp),      // Standard cards, tables, sections
    large = RoundedCornerShape(16.dp),       // Dialogs, document vouchers
    extraLarge = RoundedCornerShape(22.dp)   // Modal bottom sheets
)
