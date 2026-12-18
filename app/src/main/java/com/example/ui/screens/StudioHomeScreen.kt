package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Portrait
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SoftIndigo
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioDivider
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOffWhite
import com.example.ui.theme.StudioSlate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioHomeScreen(
    onEditPhotoClick: () -> Unit,
    onCreateCollageClick: () -> Unit,
    onDemoPortraitClick: () -> Unit,
    onDemoCollageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                // Header Brand Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(ElectricCyan, SoftIndigo))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = StudioObsidian,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = StudioOffWhite
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Hero Studio Visual Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(StudioSlate)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero_backdrop_1797610102794),
                        contentDescription = "Dark studio lighting backdrop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x330A0B0F), Color(0xE60A0B0F))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "OFFLINE ML KIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.home_tagline),
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioOffWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Primary Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioActionCard(
                        title = stringResource(R.string.edit_photo),
                        subtitle = stringResource(R.string.edit_photo_sub),
                        icon = Icons.Rounded.PhotoLibrary,
                        accent = ElectricCyan,
                        onClick = onEditPhotoClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_edit_photo_button")
                    )
                    StudioActionCard(
                        title = stringResource(R.string.create_collage),
                        subtitle = stringResource(R.string.create_collage_sub),
                        icon = Icons.Rounded.DashboardCustomize,
                        accent = SoftIndigo,
                        onClick = onCreateCollageClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_create_collage_button")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Instant Demo Portrait Card (great for testing BG Remove & Crop immediately)
                Surface(
                    onClick = onDemoPortraitClick,
                    shape = RoundedCornerShape(22.dp),
                    color = StudioCard,
                    border = BorderStroke(1.dp, StudioDivider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_demo_portrait_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_studio_demo_portrait_1797610101769),
                            contentDescription = "Studio demo portrait preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.try_demo_photo),
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioOffWhite
                            )
                            Text(
                                text = stringResource(R.string.try_demo_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioMuted
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = ElectricCyan.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Portrait,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    onClick = onDemoCollageClick,
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSlate,
                    border = BorderStroke(1.dp, StudioDivider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_demo_collage_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = SoftIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Preview Sample Collage",
                            style = MaterialTheme.typography.labelLarge,
                            color = StudioOffWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "STUDIO TOOLS",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeatureChip("Crop", Icons.Rounded.Crop)
                    FeatureChip("Photo Collage", Icons.Rounded.GridView)
                    FeatureChip("Add Text", Icons.Rounded.TextFields)
                    FeatureChip("Add Picture", Icons.Rounded.AddPhotoAlternate)
                    FeatureChip("BG Remove & Change", Icons.Rounded.AutoFixHigh)
                }
            }
        }
    }
}

@Composable
private fun StudioActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = StudioCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.height(148.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(46.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(11.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioOffWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioMuted
                )
            }
        }
    }
}

@Composable
private fun FeatureChip(label: String, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSlate,
        border = BorderStroke(1.dp, StudioDivider)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = StudioOffWhite
            )
        }
    }
}
