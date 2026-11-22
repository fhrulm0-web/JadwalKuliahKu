package com.jadwalkuliahku.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.ui.components.CampusLocationItem
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight

@Composable
fun ChangeLocationDialog(
    searchQuery: String,
    isSearching: Boolean,
    searchResults: List<CampusLocation>,
    onQueryChanged: (String) -> Unit,
    onSelectCampus: (CampusLocation) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCardLight,
            border = BorderStroke(1.dp, OutlineLight),
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pilih Lokasi Kampus Baru",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryLight
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Tutup",
                            tint = TextMutedLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChanged,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Cari nama kampus, kota, atau koordinat (-0.53, 117.12)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedLight
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = SapphireBlue
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceHighlightLight,
                        unfocusedContainerColor = SurfaceHighlightLight,
                        focusedBorderColor = SapphireBlue,
                        unfocusedBorderColor = OutlineLight
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isSearching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.dp,
                            color = SapphireBlue
                        )
                    }
                } else if (searchQuery.trim().length >= 2 && searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tidak ditemukan lokasi yang cocok.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedLight
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchResults, key = { it.id }) { result ->
                            CampusLocationItem(
                                location = result,
                                isSelected = false,
                                onClick = { onSelectCampus(result) }
                            )
                        }
                    }
                }
            }
        }
    }
}
