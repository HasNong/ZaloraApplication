package com.example.zaloraapplication.seller

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.models.Brand
import com.example.zaloraapplication.models.Category
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import java.io.ByteArrayOutputStream
import java.util.*

class AddProductActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var etName: EditText
    private lateinit var etPrice: EditText
    private lateinit var etDesc: EditText
    private lateinit var spinnerBrand: Spinner
    private lateinit var spinnerCategory: Spinner
    private lateinit var etImgUrl: EditText
    private lateinit var etSize: EditText
    private lateinit var etColor: EditText
    private lateinit var etStock: EditText
    private lateinit var btnSubmit: Button

    // Gallery Picker UI components
    private lateinit var llSelectImage: LinearLayout
    private lateinit var cvPreview: androidx.cardview.widget.CardView
    private lateinit var ivPreview: ImageView
    private lateinit var tvHint: TextView

    private lateinit var sessionManager: SessionManager

    private val brandsList = ArrayList<Brand>()
    private val categoriesList = ArrayList<Category>()

    private var selectedBrandId: String = ""
    private var selectedCategoryId: String = ""

    // Modern image picker with robust downscaling compression to prevent OutOfMemory and Firebase Payload crashes
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                // Show loading state
                tvHint.text = "COMPRESSING IMAGE..."
                btnSubmit.isEnabled = false

                // Perform safe background-style compression
                val base64Data = getCompressedBase64Image(uri)
                if (base64Data != null) {
                    etImgUrl.setText(base64Data)
                    cvPreview.visibility = View.VISIBLE
                    ivPreview.setImageURI(uri)
                    tvHint.text = "CHANGE PRODUCT IMAGE"
                } else {
                    Toast.makeText(this, "Failed to compress selected image", Toast.LENGTH_SHORT).show()
                    tvHint.text = "+ SELECT FROM GALLERY"
                }
                btnSubmit.isEnabled = true
            } catch (e: Exception) {
                Toast.makeText(this, "Failed to load selected image file", Toast.LENGTH_SHORT).show()
                tvHint.text = "+ SELECT FROM GALLERY"
                btnSubmit.isEnabled = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_product)

        sessionManager = SessionManager(this)

        btnBack = findViewById(R.id.btnBackAddProduct)
        etName = findViewById(R.id.etAddProdName)
        etPrice = findViewById(R.id.etAddProdPrice)
        etDesc = findViewById(R.id.etAddProdDesc)
        spinnerBrand = findViewById(R.id.spinnerAddBrand)
        spinnerCategory = findViewById(R.id.spinnerAddCategory)
        etImgUrl = findViewById(R.id.etAddProdImgUrl)
        etSize = findViewById(R.id.etAddProdSize)
        etColor = findViewById(R.id.etAddProdColor)
        etStock = findViewById(R.id.etAddProdStock)
        btnSubmit = findViewById(R.id.btnSubmitAddProduct)

        // Bind custom Image Pick layouts
        llSelectImage = findViewById(R.id.llSelectProductImage)
        cvPreview = findViewById(R.id.cvAddProdImgPreview)
        ivPreview = findViewById(R.id.ivAddProdImgPreview)
        tvHint = findViewById(R.id.tvAddProdImgHint)

        btnBack.setOnClickListener { finish() }

        llSelectImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnSubmit.setOnClickListener {
            validateAndSubmitProduct()
        }

        loadBrandsAndCategories()
    }

    // Helper method to safely resize and compress image to prevent app crashes and heavy payloads
    private fun getCompressedBase64Image(uri: Uri): String? {
        return try {
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            
            // 1. Decode bounds to determine sample size (scales down giant phone camera photos)
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeStream(inputStream, null, options)
            inputStream.close()

            var scale = 1
            val maxDimension = 480 // Perfect size for quick e-commerce catalog renders
            if (options.outWidth > maxDimension || options.outHeight > maxDimension) {
                val largestSide = Math.max(options.outWidth, options.outHeight)
                scale = Math.round(largestSide.toFloat() / maxDimension.toFloat())
            }

            // 2. Decode bitmap with inSampleSize
            val actualStream = contentResolver.openInputStream(uri) ?: return null
            val actualOptions = BitmapFactory.Options().apply {
                inSampleSize = scale
            }
            val sampledBitmap = BitmapFactory.decodeStream(actualStream, null, actualOptions)
            actualStream.close()

            val srcBitmap = sampledBitmap ?: return null

            // 3. Resize bitmap precisely maintaining aspect ratio
            val ratio = srcBitmap.width.toFloat() / srcBitmap.height.toFloat()
            var targetWidth = maxDimension
            var targetHeight = maxDimension
            if (ratio > 1.0f) {
                targetHeight = (maxDimension / ratio).toInt()
            } else {
                targetWidth = (maxDimension * ratio).toInt()
            }

            val finalBitmap = Bitmap.createScaledBitmap(srcBitmap, targetWidth, targetHeight, true)
            if (finalBitmap != srcBitmap) {
                srcBitmap.recycle()
            }

            // 4. Compress to JPEG with medium-high quality to keep output compact (typically 15KB - 30KB)
            val outputStream = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            val compressedBytes = outputStream.toByteArray()
            finalBitmap.recycle()

            val base64String = android.util.Base64.encodeToString(compressedBytes, android.util.Base64.NO_WRAP)
            "data:image/jpeg;base64,$base64String"
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun loadBrandsAndCategories() {
        // Fetch Brands
        FirebaseHelper.brandsRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                brandsList.clear()
                val brandNames = ArrayList<String>()
                for (child in snapshot.children) {
                    val id = child.child("Brand_Id").value?.toString() ?: child.key ?: ""
                    val name = child.child("Brand_Name").value?.toString() ?: ""
                    if (id.isNotEmpty() && name.isNotEmpty()) {
                        val brand = Brand(id, name)
                        brandsList.add(brand)
                        brandNames.add(name)
                    }
                }

                val brandAdapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_spinner_item, brandNames)
                brandAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerBrand.adapter = brandAdapter

                spinnerBrand.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        selectedBrandId = brandsList[position].Brand_Id
                    }
                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        // Fetch Categories
        FirebaseHelper.categoriesRef().addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                categoriesList.clear()
                val catNames = ArrayList<String>()
                for (child in snapshot.children) {
                    val id = child.child("Ctgry_Id").value?.toString() ?: child.key ?: ""
                    val name = child.child("Ctgry_Name").value?.toString() ?: ""
                    if (id.isNotEmpty() && name.isNotEmpty()) {
                        val cat = Category(id, name)
                        categoriesList.add(cat)
                        catNames.add(name)
                    }
                }

                val catAdapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_spinner_item, catNames)
                catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerCategory.adapter = catAdapter

                spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        selectedCategoryId = categoriesList[position].Ctgry_Id
                    }
                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun validateAndSubmitProduct() {
        val name = etName.text.toString().trim()
        val priceStr = etPrice.text.toString().trim()
        val desc = etDesc.text.toString().trim()
        var imgUrl = etImgUrl.text.toString().trim()
        val size = etSize.text.toString().trim()
        val color = etColor.text.toString().trim()
        val stockStr = etStock.text.toString().trim()

        if (name.isEmpty() || priceStr.isEmpty() || desc.isEmpty() || size.isEmpty() || color.isEmpty() || stockStr.isEmpty()) {
            Toast.makeText(this, "Please fill in all product fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (imgUrl.isEmpty()) {
            Toast.makeText(this, "Please select an image file from gallery", Toast.LENGTH_SHORT).show()
            return
        }

        val price = priceStr.toDoubleOrNull() ?: 0.0
        val stock = stockStr.toIntOrNull() ?: 0

        if (price <= 0 || stock < 0) {
            Toast.makeText(this, "Please enter valid numeric parameters", Toast.LENGTH_SHORT).show()
            return
        }

        val sellerId = sessionManager.getUserId() ?: return

        btnSubmit.isEnabled = false
        btnSubmit.text = "UPLOADING CATALOG..."

        // Generate database push keys
        val productsRef = FirebaseHelper.productsRef()
        val variantsRef = FirebaseHelper.variantsRef()
        val imagesRef = FirebaseHelper.imagesRef()

        val prodKey = productsRef.push().key ?: UUID.randomUUID().toString()
        val variantKey = variantsRef.push().key ?: UUID.randomUUID().toString()
        val imageKey = imagesRef.push().key ?: UUID.randomUUID().toString()

        // 1. Write product entry
        val prodData = hashMapOf(
            "Prod_Id" to prodKey,
            "Prod_Name" to name,
            "Prod_Desc" to desc,
            "Prod_BasePrice" to price.toString(),
            "Prod_IsActive" to 0,
            "Sell_Id" to sellerId,
            "Brand_Id" to selectedBrandId,
            "Ctgry_Id" to selectedCategoryId
        )

        productsRef.child(prodKey).setValue(prodData).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                // 2. Write variant entry
                val variantData = hashMapOf(
                    "PVar_Id" to variantKey,
                    "Prod_Id" to prodKey,
                    "PVar_Size" to size,
                    "PVar_Color" to color,
                    "PVar_StockQuantity" to stock.toString()
                )
                variantsRef.child(variantKey).setValue(variantData)

                // 3. Write image entry
                val imageData = hashMapOf(
                    "PImg_Id" to imageKey,
                    "Prod_Id" to prodKey,
                    "PImg_ImgUrl" to imgUrl,
                    "PImg_IsPrimary" to "1"
                )
                imagesRef.child(imageKey).setValue(imageData)

                Toast.makeText(this, "Product uploaded successfully!", Toast.LENGTH_LONG).show()
                finish()
            } else {
                Toast.makeText(this, "Failed to upload product", Toast.LENGTH_SHORT).show()
                btnSubmit.isEnabled = true
                btnSubmit.text = "UPLOAD PRODUCT"
            }
        }
    }
}
