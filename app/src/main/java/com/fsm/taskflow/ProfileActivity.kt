package com.fsm.taskflow

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.fsm.taskflow.databinding.ActivityProfileBinding
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val user = auth.currentUser
        if (user == null) {
            finish()
            return
        }

        binding.etFullName.setText(user.displayName ?: "")

        binding.btnUpdateName.setOnClickListener {
            val newName = binding.etFullName.text.toString().trim()
            if (newName.isEmpty()) {
                binding.tilFullName.error = "Le nom ne peut pas être vide"
                return@setOnClickListener
            }
            binding.tilFullName.error = null

            val profileUpdates = userProfileChangeRequest {
                displayName = newName
            }
            user.updateProfile(profileUpdates).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Nom mis à jour avec succès", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Erreur : ${task.exception?.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnUpdatePassword.setOnClickListener {
            val oldPass = binding.etOldPassword.text.toString()
            val newPass = binding.etNewPassword.text.toString()

            binding.tilOldPassword.error = null
            binding.tilNewPassword.error = null

            var isValid = true
            if (oldPass.isEmpty()) {
                binding.tilOldPassword.error = "L'ancien mot de passe est requis"
                isValid = false
            }
            if (newPass.length < 8) {
                binding.tilNewPassword.error = "Le nouveau mot de passe doit contenir au moins 8 caractères"
                isValid = false
            }

            if (isValid) {
                val email = user.email ?: ""
                val credential = EmailAuthProvider.getCredential(email, oldPass)
                user.reauthenticate(credential).addOnCompleteListener { reauthTask ->
                    if (reauthTask.isSuccessful) {
                        user.updatePassword(newPass).addOnCompleteListener { passTask ->
                            if (passTask.isSuccessful) {
                                binding.etOldPassword.setText("")
                                binding.etNewPassword.setText("")
                                Toast.makeText(this, "Mot de passe mis à jour avec succès", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this, "Erreur : ${passTask.exception?.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        binding.tilOldPassword.error = "Ancien mot de passe incorrect"
                    }
                }
            }
        }

        binding.btnDeleteAccount.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Supprimer le compte ?")
                .setMessage("Cette action est irréversible et supprimera toutes vos données.")
                .setPositiveButton("Supprimer") { _, _ ->
                    user.delete().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(this, "Compte supprimé", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, LoginActivity::class.java))
                            finishAffinity()
                        } else {
                            Toast.makeText(this, "Erreur : ${task.exception?.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .setNegativeButton("Annuler", null)
                .show()
        }
    }
}
