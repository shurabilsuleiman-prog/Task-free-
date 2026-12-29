package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PolicyScreens(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Policies & Verification Rules", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Standards for authentic proof and automated fraud protection", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item {
            PolicyCard(
                icon = Icons.Default.Shield,
                title = "Task Verification Standards",
                description = "Every micro-task submission undergoes admin verification or automated requirement checks. Ensure you complete all mandatory input fields and attach authentic uncropped screenshots where required."
            )
        }

        item {
            PolicyCard(
                icon = Icons.Default.Security,
                title = "Anti-Rush & Fraud Protection",
                description = "Each task specifies a minimum completion duration (e.g. 30–90 seconds). Submissions completed unnaturally fast are flagged for manual admin inspection. Automated scripts and bot submissions result in permanent account suspension."
            )
        }

        item {
            PolicyCard(
                icon = Icons.Default.CheckCircle,
                title = "Guaranteed Wallet Settlement",
                description = "Approved submissions instantly trigger an atomic wallet credit in Nigerian Naira (₦). Funds can be withdrawn to any verified Nigerian bank account once the minimum ₦2,000 threshold is reached."
            )
        }

        item {
            PolicyCard(
                icon = Icons.Default.Gavel,
                title = "Fair Review & Resubmission Rights",
                description = "If a submission is marked 'More Information Required', the earner has the right to provide additional clarifications or updated screenshots without forfeiting their spot or creating duplicate transactions."
            )
        }
    }
}

@Composable
fun PolicyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, lineHeight = MaterialTheme.typography.bodySmall.lineHeight)
        }
    }
}
