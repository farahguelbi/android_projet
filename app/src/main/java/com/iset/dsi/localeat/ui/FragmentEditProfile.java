package com.iset.dsi.localeat.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.iset.dsi.localeat.R;

import java.io.InputStream;

public class FragmentEditProfile extends Fragment {

    private ImageView profileImage, btnAddPhoto, backBtn;
    private EditText etUsername, etEmail;
    private Button btnSave;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private Uri selectedImageUri;

    // Launcher pour choisir une image depuis la galerie
    private final ActivityResultLauncher<Intent> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                            selectedImageUri = result.getData().getData();
                            loadSelectedImage();
                        }
                    });

    // Launcher pour demander la permission
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    openGallery();
                } else {
                    Toast.makeText(getContext(),
                            "Permission nécessaire pour accéder aux images",
                            Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    public android.view.View onCreateView(@NonNull android.view.LayoutInflater inflater,
                                          android.view.ViewGroup container, Bundle savedInstanceState) {
        android.view.View view = inflater.inflate(R.layout.fragment_edit_profile, container, false);

        profileImage = view.findViewById(R.id.profileImage);
        btnAddPhoto = view.findViewById(R.id.btnAddPhoto);
        etUsername = view.findViewById(R.id.inputUsername);
        etEmail = view.findViewById(R.id.inputEmail);
        btnSave = view.findViewById(R.id.btnLogin);
        backBtn = view.findViewById(R.id.backBtn);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        loadUserProfile();

        backBtn.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        btnAddPhoto.setOnClickListener(v -> checkPermissionAndOpenGallery());

        btnSave.setOnClickListener(v -> saveProfile());

        return view;
    }

    // Vérifier la permission avant d'ouvrir la galerie
    private void checkPermissionAndOpenGallery() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);
                return;
            }
        } else {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
                return;
            }
        }
        openGallery();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        galleryLauncher.launch(intent);
    }

    // Charger l'image sélectionnée de manière sécurisée
    private void loadSelectedImage() {
        try {
            InputStream inputStream = requireContext().getContentResolver().openInputStream(selectedImageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            profileImage.setImageBitmap(bitmap);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Impossible de charger l'image", Toast.LENGTH_SHORT).show();
        }
    }

    // Charger les infos du profil depuis Firestore
    private void loadUserProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString("name");
                        String email = document.getString("email");
                        String imageUrl = document.getString("imageUrl");

                        etUsername.setText(name != null ? name : "");
                        etEmail.setText(email != null ? email : "");

                        if (imageUrl != null && !imageUrl.isEmpty()) {
                            try {
                                selectedImageUri = Uri.parse(imageUrl);
                                loadSelectedImage();
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(),
                        "Erreur récupération profil: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // Sauvegarder les modifications
    private void saveProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        String newName = etUsername.getText().toString().trim();
        String newEmail = etEmail.getText().toString().trim();

        UserProfileChangeRequest.Builder profileUpdates = new UserProfileChangeRequest.Builder()
                .setDisplayName(newName);

        if (selectedImageUri != null) profileUpdates.setPhotoUri(selectedImageUri);

        user.updateProfile(profileUpdates.build()).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                db.collection("users").document(user.getUid())
                        .update(
                                "name", newName,
                                "email", newEmail,
                                "imageUrl", selectedImageUri != null ? selectedImageUri.toString() : ""
                        )
                        .addOnSuccessListener(aVoid ->
                                Toast.makeText(getContext(), "Profil mis à jour", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e -> Toast.makeText(getContext(),
                                "Erreur Firestore: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }
}
