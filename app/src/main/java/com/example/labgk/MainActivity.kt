package com.example.labgk

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.google.firebase.database.*

class MainActivity : ComponentActivity() {

    private lateinit var database: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        database = FirebaseDatabase.getInstance().getReference("SanPham")

        setContent {
            MaterialTheme {
                MyApp(database)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyApp(database: DatabaseReference) {

    val context = LocalContext.current

    var ten by remember { mutableStateOf("") }
    var loai by remember { mutableStateOf("") }
    var gia by remember { mutableStateOf("") }

    val products = remember { mutableStateListOf<Product>() }
    var productToEdit by remember { mutableStateOf<Product?>(null) }
    var productToDelete by remember { mutableStateOf<Product?>(null) }

    // Firebase listener
    DisposableEffect(Unit) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                products.clear()
                for (child in snapshot.children) {
                    val p = child.getValue(Product::class.java)
                    p?.id = child.key ?: ""
                    p?.let { products.add(it) }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Lỗi Firebase", Toast.LENGTH_SHORT).show()
            }
        }

        database.addValueEventListener(listener)

        onDispose {
            database.removeEventListener(listener)
        }
    }

    Scaffold { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            Text(
                "Dữ liệu sản phẩm",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // INPUT
            OutlinedTextField(
                value = ten,
                onValueChange = { ten = it },
                label = { Text("Tên sản phẩm") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.ShoppingCart, null) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = loai,
                onValueChange = { loai = it },
                label = { Text("Loại sản phẩm") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Category, null) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = gia,
                onValueChange = { gia = it.filter { c -> c.isDigit() } },
                label = { Text("Giá (VND)") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.AttachMoney, null) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // BUTTON
            Button(
                onClick = {
                    if (ten.isBlank() || loai.isBlank() || gia.isBlank()) {
                        Toast.makeText(context, "Nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val giaLong = gia.toLongOrNull() ?: 0L

                    if (productToEdit != null) {
                        val updated = productToEdit!!.copy(
                            tenSanPham = ten,
                            loaiSanPham = loai,
                            gia = giaLong
                        )
                        database.child(updated.id).setValue(updated)
                        productToEdit = null
                    } else {
                        val id = database.push().key ?: return@Button
                        val newProduct = Product(id, ten, loai, giaLong)
                        database.child(id).setValue(newProduct)
                    }

                    ten = ""
                    loai = ""
                    gia = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (productToEdit == null) "THÊM SẢN PHẨM" else "LƯU THAY ĐỔI")
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                "Danh sách sản phẩm (${products.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            // LIST
            LazyColumn {
                items(products, key = { it.id }) { product ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(50.dp)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.tenSanPham, fontWeight = FontWeight.Bold)
                                Text("Loại: ${product.loaiSanPham}")
                                Text("Giá: ${product.gia} VND")
                            }

                            Column {
                                IconButton(onClick = {
                                    productToEdit = product
                                    ten = product.tenSanPham
                                    loai = product.loaiSanPham
                                    gia = product.gia.toString()
                                }) {
                                    Icon(Icons.Default.Edit, null)
                                }

                                IconButton(onClick = {
                                    productToDelete = product
                                }) {
                                    Icon(Icons.Default.Delete, null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // DIALOG XÓA
    if (productToDelete != null) {
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Xác nhận xóa") },
            text = { Text("Xóa \"${productToDelete!!.tenSanPham}\" ?") },
            confirmButton = {
                TextButton(onClick = {
                    database.child(productToDelete!!.id).removeValue()
                    productToDelete = null
                }) {
                    Text("Xóa", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Hủy")
                }
            }
        )
    }
}