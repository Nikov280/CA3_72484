package com.example.ca3_72484

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun ApiSectionScreen(
    onBackToSection1: () -> Unit
) {
    // Current live temperature read from Open-Meteo API
    var currentTemp by remember { mutableStateOf<Double?>(null) }
    var statusMessage by remember { mutableStateOf("Fetching live temperature...") }

    // Collection storing captured values from the API
    val capturedReadings = remember { mutableStateListOf<Double>() }

    // Computed average of all captured readings
    val averageTemp: Double? = if (capturedReadings.isNotEmpty()) {
        capturedReadings.average()
    } else {
        null
    }

    // Poll the public Open-Meteo API every 10 seconds for real-time Dublin temperature
    LaunchedEffect(Unit) {
        while (true) {
            try {
                val temp = fetchDublinTemperature()
                currentTemp = temp
                statusMessage = "Live update active (Dublin, IE)"
            } catch (e: Exception) {
                statusMessage = "API error: ${e.localizedMessage ?: "Check internet permission"}"
            }
            delay(10_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // Header row with back button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Section 2: Real-Time API",
                style = MaterialTheme.typography.titleLarge
            )
            OutlinedButton(onClick = onBackToSection1) {
                Text("Section 1 (DB)")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live API value card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Live Temperature (Open-Meteo API)",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (currentTemp != null) "${"%.1f".format(currentTemp)} °C" else "-- °C",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Capture and Clear buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    currentTemp?.let { value ->
                        capturedReadings.add(value)
                    }
                },
                enabled = currentTemp != null,
                modifier = Modifier.weight(1f)
            ) {
                Text("Capture Reading")
            }

            OutlinedButton(
                onClick = { capturedReadings.clear() },
                enabled = capturedReadings.isNotEmpty()
            ) {
                Text("Clear")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Average calculation display
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Captured Count: ${capturedReadings.size}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = if (averageTemp != null) {
                        "Average: ${"%.2f".format(averageTemp)} °C"
                    } else {
                        "Average: N/A"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        // List of captured API values
        Text(
            text = "Captured Readings List:",
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(capturedReadings) { index, reading ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Reading #${index + 1}")
                        Text(
                            text = "${"%.1f".format(reading)} °C",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}

/**
 * Queries the public Open-Meteo REST API on an IO thread and extracts current temperature_2m.
 */
private suspend fun fetchDublinTemperature(): Double = withContext(Dispatchers.IO) {
    val apiUrl = "https://api.open-meteo.com/v1/forecast?latitude=53.3498&longitude=-6.2603&current=temperature_2m"
    val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8000
        readTimeout = 8000
    }

    try {
        val responseText = connection.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(responseText)
        val currentObject = json.getJSONObject("current")
        currentObject.getDouble("temperature_2m")
    } finally {
        connection.disconnect()
    }
}