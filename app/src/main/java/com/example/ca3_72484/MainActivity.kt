package com.example.ca3_72484

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import com.google.firebase.firestore.FirebaseFirestore


class MainActivity : ComponentActivity() {

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = FirebaseFirestore.getInstance()

        //Populate the database with the 4 reqired initial customers
        seedInitialCustomers()

        setContent {
            MaterialTheme {

                var showSection2 by remember { mutableStateOf(false) }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (showSection2) {
                        ApiSectionScreen(
                            onBackToSection1 = { showSection2 = false }
                        )
                    } else {
                        DatabaseSectionScreen(
                            db = db,
                            onSeedDefaults = { resetToDefaultCustomers() },
                            onOpenSection2 = { showSection2 = true }
                        )
                    }
                }

            }
        }
    }

    /**
     * Populates the Customers collection in Firestore with 4 required records'#
     * Using document ID "1"..."4" prevents ducplicates when the app restarts.
     */

    private fun seedInitialCustomers() {
        val initialCustomers = listOf(
            Customer(id = 1, name = "ABC", location = "Dublin", balance = 100.00),
            Customer(id = 2, name = "XYZ", location = "Dublin", balance = 200.00),
            Customer(id = 3, name = "DEF", location = "Cork", balance = 50.00),
            Customer(id = 4, name = "HIJ", location = "Limerick", balance = 500.00),
        )

        for (customer in initialCustomers) {
            db.collection("Customers")
                .document(customer.id.toString())
                .set(customer)
                .addOnSuccessListener {
                    Log.d("FirestoreDB", "Saved customer: ${customer.name}")
                }
                .addOnFailureListener { e ->
                    Log.e("FirestoreDB", "Error saving customer", e)
                }
        }
    }

    private fun resetToDefaultCustomers() {
        val defaultIds = setOf("1", "2", "3", "4")
        db.collection("Customers").get().addOnSuccessListener { snapshot ->
            for (doc in snapshot.documents) {
                if (doc.id !in defaultIds) {
                    doc.reference.delete()
                }
            }
            seedInitialCustomers()
        }
    }


    @Composable
    fun DatabaseSectionScreen(
        db: FirebaseFirestore,
        onSeedDefaults: () -> Unit,
        onOpenSection2: () -> Unit
    ) {
        //Real-time list of customers from Firestore
        val customers = remember { mutableStateListOf<Customer>() }

        //Data entry form states
        var idInput by remember { mutableStateOf("") }
        var nameInput by remember { mutableStateOf("") }
        var locationInput by remember { mutableStateOf("") }
        var balanceInput by remember { mutableStateOf("") }
        var validationError by remember { mutableStateOf<String?>(null) }

        //Stores the calculated sum when the user clicks "Calculate total Balance"
        var totalBalanceResult by remember { mutableStateOf<Double?>(null) }

        //Listen to live changes in the "Customers" collection
        DisposableEffect(db) {
            val listener = db.collection("Customers")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("firestoreDB", "Firestore listen error", error)
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        customers.clear()
                        val loadedList = snapshot.documents
                            .mapNotNull { it.toObject(Customer::class.java) }
                            .sortedBy { it.id }
                        customers.addAll(loadedList)
                    }
                }
            onDispose {
                listener.remove()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 48.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customer (Firebase)",
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedButton(onClick = onOpenSection2) {
                    Text("Section 2 (API)")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            //Data entrey form
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = idInput,
                    onValueChange = { idInput = it },
                    label = { Text("ID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Name") },
                    modifier = Modifier.weight(2f),
                    singleLine = true
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = locationInput,
                    onValueChange = { locationInput = it },
                    label = { Text("Location") },
                    modifier = Modifier.weight(1.5f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = balanceInput,
                    onValueChange = { balanceInput = it },
                    label = { Text("Balance") },
                    modifier = Modifier.weight(1.5f),
                    singleLine = true
                )
            }

            //Validation feedback mesage
            if (validationError != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val parsedId = idInput.trim().toIntOrNull()
                        if (parsedId == null || nameInput.isBlank() || locationInput.isBlank()) {
                            validationError = "Enter a valid numeric ID, Name, and Location."
                            return@Button
                        }
                        //Validate that customer balance is both numericc and positive
                        if (!BalanceValidator.isValidBalance(balanceInput)) {
                            validationError = "Balance must be a positive numeric value (> 0)."
                            return@Button
                        }
                        validationError = null
                        val newCustomer = Customer(
                            id = parsedId,
                            name = nameInput.trim(),
                            location = locationInput.trim(),
                            balance = balanceInput.trim().toDouble()
                        )

                        db.collection("Customers")
                            .document(newCustomer.id.toString())
                            .set(newCustomer)
                            .addOnSuccessListener {
                                idInput = ""
                                nameInput = ""
                                locationInput = ""
                                balanceInput = ""
                            }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Add Customer")
                }
                OutlinedButton(onClick = onSeedDefaults) {
                    Text("Reset 4 Defaults")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            //Total customer balance button/output
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = {
                        totalBalanceResult = customers.sumOf { it.balance }
                    }
                ) {
                    Text("Calculate total Balance")
                }

                if (totalBalanceResult != null) {
                    Text(
                        text = "Total: €${"%.2f".format(totalBalanceResult)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            //Customers table list
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(customers) { customer ->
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
                            Text(text = "#${customer.id} | ${customer.name} (${customer.location})")
                            Text(
                                text = "€${"%.2f".format(customer.balance)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }
    }
}



