package com.iset.dsi.localeat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.iset.dsi.localeat.R;

public class FragmentProfile extends Fragment {

    private ImageView imgProfile, menuBtn;
    private TextView tvUsername, tvEmail;
    private Button btnEditProfile, btnChangePassword;   // <-- 🚀 ajouté

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    public android.view.View onCreateView(@NonNull android.view.LayoutInflater inflater,
                                          android.view.ViewGroup container, Bundle savedInstanceState) {

        android.view.View view = inflater.inflate(R.layout.fragment_profile, container, false);

        imgProfile = view.findViewById(R.id.imgProfile);
        tvUsername = view.findViewById(R.id.tvUsername);
        tvEmail = view.findViewById(R.id.tvEmail);
        btnEditProfile = view.findViewById(R.id.btnEditProfile);
        btnChangePassword = view.findViewById(R.id.btnChangePassword); // <-- 🚀 ajouté
        menuBtn = view.findViewById(R.id.menuBtn);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Drawer setup
        drawerLayout = requireActivity().findViewById(R.id.drawer_layout);
        navigationView = requireActivity().findViewById(R.id.navigation_view);

        menuBtn.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.END));

        navigationView.setNavigationItemSelectedListener(menuItem -> {
            if (menuItem.getItemId() == R.id.menu_logout) {
                auth.signOut();
                Intent intent = new Intent(requireActivity(), LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }
            drawerLayout.closeDrawer(GravityCompat.END);
            return true;
        });

        // BUTTON EDIT PROFILE
        btnEditProfile.setOnClickListener(v -> {
            FragmentEditProfile editFragment = new FragmentEditProfile();
            FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, editFragment);
            transaction.addToBackStack(null);
            transaction.commit();
        });

        // BUTTON CHANGE PASSWORD (AJOUT) 🔥🔥
        btnChangePassword.setOnClickListener(v -> {
            FragmentEditPassword editPasswordFragment = new FragmentEditPassword();
            FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, editPasswordFragment);
            transaction.addToBackStack(null);
            transaction.commit();
        });

        loadUserProfile();

        return view;
    }

    // FETCH PROFILE INFO
    private void loadUserProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        tvEmail.setText(user.getEmail() != null ? user.getEmail() : "email@gmail.com");

        db.collection("users").document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString("name");
                        String imageUrl = document.getString("imageUrl");

                        tvUsername.setText(name != null ? name : "Username");

                        if (imageUrl != null && !imageUrl.isEmpty()) {
                            Glide.with(this).load(imageUrl).into(imgProfile);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                "Erreur récupération profil: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    // UPDATE IMAGE INSTANTLY AFTER EDIT
    public void updateProfileImage(String imageUrl) {
        Glide.with(this).load(imageUrl).into(imgProfile);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUserProfile();
    }
}
