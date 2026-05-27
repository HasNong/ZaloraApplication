package com.example.zaloraapplication.seller

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.zaloraapplication.MainActivity
import com.example.zaloraapplication.R
import com.example.zaloraapplication.utils.FirebaseHelper
import com.example.zaloraapplication.utils.SessionManager
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class SellerProfileFragment : Fragment() {

    private lateinit var tvSellerBusinessName: TextView
    private lateinit var tvSellerJoined: TextView
    private lateinit var tvSellerEmail: TextView
    private lateinit var tvSellerId: TextView
    private lateinit var tvEditSellerProfile: TextView
    private lateinit var ivSellerLogo: ImageView
    private lateinit var btnSellerLogout: Button

    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_seller_profile, container, false)

        sessionManager = SessionManager(requireContext())

        // Bind Views
        tvSellerBusinessName = view.findViewById(R.id.tvSellerBusinessName)
        tvSellerJoined = view.findViewById(R.id.tvSellerJoined)
        tvSellerEmail = view.findViewById(R.id.tvSellerEmail)
        tvSellerId = view.findViewById(R.id.tvSellerId)
        tvEditSellerProfile = view.findViewById(R.id.tvEditSellerProfile)
        ivSellerLogo = view.findViewById(R.id.ivSellerLogo)
        btnSellerLogout = view.findViewById(R.id.btnSellerLogout)

        // Load static details from session initially
        val rawName = sessionManager.getUserName() ?: "Partner Store"
        tvSellerBusinessName.text = rawName.uppercase()
        tvSellerEmail.text = sessionManager.getUserEmail()
        tvSellerId.text = sessionManager.getUserId()

        // Load beautiful store logo from Unsplash
        Glide.with(this)
            .load("https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&w=256&h=256&q=80")
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(ivSellerLogo)

        // Setup actions
        btnSellerLogout.setOnClickListener {
            sessionManager.logout()
            val intent = Intent(requireActivity(), MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish()
        }

        tvEditSellerProfile.setOnClickListener {
            showEditSellerProfileDialog()
        }

        loadSellerData()

        return view
    }

    private fun loadSellerData() {
        val sellerId = sessionManager.getUserId() ?: return

        FirebaseHelper.sellersRef().child(sellerId).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val name = snapshot.child("Sell_BusinessName").value?.toString() ?: ""
                    val email = snapshot.child("Sell_Email").value?.toString() ?: ""
                    val joined = snapshot.child("Sell_JoinedAt").value?.toString() ?: "May 2026"

                    tvSellerBusinessName.text = name.uppercase()
                    tvSellerEmail.text = email
                    tvSellerJoined.text = joined
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun showEditSellerProfileDialog() {
        val ctx = context ?: return
        val sellerId = sessionManager.getUserId() ?: return

        FirebaseHelper.sellersRef().child(sellerId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val currentName = snapshot.child("Sell_BusinessName").value?.toString() ?: ""
                val currentPassword = snapshot.child("Sell_PsswdHash").value?.toString() ?: ""

                val builder = android.app.AlertDialog.Builder(ctx)
                val dialogView = layoutInflater.inflate(R.layout.dialog_edit_seller_profile, null)

                val etDlgSellerName = dialogView.findViewById<EditText>(R.id.etDlgSellerName)
                val etDlgSellerPassword = dialogView.findViewById<EditText>(R.id.etDlgSellerPassword)

                etDlgSellerName.setText(currentName)
                etDlgSellerPassword.setText(currentPassword)

                builder.setView(dialogView)
                val alertDialog = builder.create()

                val btnSave = dialogView.findViewById<Button>(R.id.btnDlgSaveSeller)
                val btnCancel = dialogView.findViewById<Button>(R.id.btnDlgCancelSeller)

                btnSave.setOnClickListener {
                    val newName = etDlgSellerName.text.toString().trim()
                    val newPassword = etDlgSellerPassword.text.toString().trim()

                    if (newName.isEmpty() || newPassword.isEmpty()) {
                        Toast.makeText(ctx, "Please fill in all shop details", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }

                    val sellerUpdate = mapOf(
                        "Sell_BusinessName" to newName,
                        "Sell_PsswdHash" to newPassword
                    )

                    FirebaseHelper.sellersRef().child(sellerId).updateChildren(sellerUpdate)
                        .addOnSuccessListener {
                            Toast.makeText(ctx, "Shop profile updated successfully!", Toast.LENGTH_SHORT).show()
                            sessionManager.setUserName(newName)
                            tvSellerBusinessName.text = newName.uppercase()
                        }
                        .addOnFailureListener {
                            Toast.makeText(ctx, "Failed to update shop profile", Toast.LENGTH_SHORT).show()
                        }

                    alertDialog.dismiss()
                }

                btnCancel.setOnClickListener {
                    alertDialog.dismiss()
                }

                alertDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
                alertDialog.show()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }
}
