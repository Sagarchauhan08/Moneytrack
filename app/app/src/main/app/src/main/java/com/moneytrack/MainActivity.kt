
package com.moneytrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF14243A)
private val Green = Color(0xFF16865A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                MoneyTrackApp()
            }
        }
    }
}

@Composable
fun MoneyTrackApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        "Home", "Transactions", "Loans", "Settings"
    )

    Scaffold(
        containerColor = Color(0xFFF5F7FA),
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Text(title.take(1))
                        },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "MONEYTRACK",
                    color = Green,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Text(
                    text = when (selectedTab) {
                        0 -> "My finances"
                        1 -> "Transactions"
                        2 -> "My loans"
                        else -> "Settings"
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }

            if (selectedTab == 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Navy
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp)
                        ) {
                            Text(
                                "Available balance",
                                color = Color.LightGray
                            )

                            Spacer(
                                modifier = Modifier.height(10.dp)
                            )

                            Text(
                                "₹0.00",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Text(
                                "Your records will appear here",
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                item {
                    Row(
                        horizontalArrangement =
                            Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryCard(
                            "Income", "₹0", Modifier.weight(1f)
                        )
                        SummaryCard(
                            "Expenses", "₹0", Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Text(
                        "Recent transactions",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No transactions yet")
                        }
                    }
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (selectedTab) {
                                1 -> "Your transaction history will appear here."
                                2 -> "Your loan records will appear here."
                                else -> "MoneyTrack settings."
                            },
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    heading: String,
    amount: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(heading, color = Color.Gray)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                amount,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
        }
    }
}
