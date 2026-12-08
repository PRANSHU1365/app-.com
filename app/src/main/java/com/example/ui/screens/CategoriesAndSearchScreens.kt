package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ServiceProvider
import com.example.data.UiState
import com.example.ui.components.CategoryTile
import com.example.ui.components.CenteredLoading
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProviderCard
import com.example.util.Formatters
import com.example.util.LocationHelper
import com.example.viewmodel.LocalProViewModel
import com.example.viewmodel.ProviderSortMode

// Screen 5: Service Categories Directory
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceCategoriesScreen(
    viewModel: LocalProViewModel,
    onSelectCategory: (String) -> Unit,
    onBack: () -> Unit
) {
    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("All Service Categories") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("categories_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            }
        )
        when (val state = categoriesState) {
            is UiState.Loading -> CenteredLoading("Loading all categories...")
            is UiState.Error -> EmptyStateView(
                icon = Icons.Rounded.Search,
                title = "Could not load categories",
                subtitle = state.message
            )
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "No Categories Available",
                        subtitle = "Categories configured by the platform admin appear here."
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.data, key = { it.id }) { cat ->
                            CategoryTile(
                                category = cat,
                                onClick = { onSelectCategory(cat.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Screen 6: Search Results & Multi-Criteria Filters
@Composable
fun SearchResultsScreen(
    viewModel: LocalProViewModel,
    onOpenProvider: (ServiceProvider) -> Unit
) {
    val filter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val filteredProviders by viewModel.filteredProviders.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val selectedLocation by viewModel.selectedLocation.collectAsStateWithLifecycle()

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val favoriteIds = (userProfileState as? UiState.Success)?.data?.favoriteProviderIds.orEmpty()

    var showFilterDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search Input + Filter Trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Search services, pros, areas...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_query_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showFilterDialog = true }
                    .testTag("open_filters_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = "Filters",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Category Filter Ribbon
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filter.categoryId == null,
                    onClick = { viewModel.selectCategoryFilter(null) },
                    label = { Text("All") }
                )
            }
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = filter.categoryId == cat.id,
                    onClick = {
                        viewModel.selectCategoryFilter(if (filter.categoryId == cat.id) null else cat.id)
                    },
                    label = { Text(cat.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        // Active Sort & Result Count Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredProviders.size} professionals • ${filter.sortMode.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (filter.categoryId != null || filter.minRating > 0.0 || filter.availableOnly || filter.maxPrice < 10000L) {
                TextButton(onClick = { viewModel.resetFilters() }) {
                    Text("Reset Filters")
                }
            }
        }

        // Results List
        if (filteredProviders.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Search,
                title = "No matching professionals",
                subtitle = "Try broadening your price range, rating filter, or search term.",
                action = {
                    Button(onClick = { viewModel.resetFilters() }) { Text("Clear All Filters") }
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredProviders, key = { it.id }) { provider ->
                    val dist = LocationHelper.distanceKm(
                        selectedLocation.latitude,
                        selectedLocation.longitude,
                        provider.latitude,
                        provider.longitude
                    )
                    ProviderCard(
                        provider = provider,
                        distanceKm = dist,
                        isFavorite = provider.id in favoriteIds,
                        onFavoriteClick = { viewModel.toggleFavoriteProvider(provider.id) },
                        onClick = { onOpenProvider(provider) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showFilterDialog) {
        var tempMaxPrice by remember { mutableLongStateOf(filter.maxPrice) }
        var tempMinRating by remember { mutableDoubleStateOf(filter.minRating) }
        var tempAvailableOnly by remember { mutableStateOf(filter.availableOnly) }
        var tempSort by remember { mutableStateOf(filter.sortMode) }

        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter & Sort Professionals") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text(
                            text = "Max Starting Price: ${Formatters.formatInr(tempMaxPrice)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = tempMaxPrice.toFloat(),
                            onValueChange = { tempMaxPrice = it.toLong() },
                            valueRange = 200f..10000f
                        )
                    }
                    Column {
                        Text("Minimum Rating", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.0 to "Any", 4.0 to "4.0+", 4.5 to "4.5+", 4.8 to "4.8+").forEach { (r, label) ->
                                FilterChip(
                                    selected = tempMinRating == r,
                                    onClick = { tempMinRating = r },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Available Today Only", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Switch(checked = tempAvailableOnly, onCheckedChange = { tempAvailableOnly = it })
                    }
                    Column {
                        Text("Sort By", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        ProviderSortMode.entries.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { mode ->
                                    FilterChip(
                                        selected = tempSort == mode,
                                        onClick = { tempSort = mode },
                                        label = { Text(mode.label, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateFilters(tempMaxPrice, tempMinRating, tempAvailableOnly, tempSort)
                        showFilterDialog = false
                    },
                    modifier = Modifier.testTag("apply_filters_button")
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) { Text("Cancel") }
            }
        )
    }
}
