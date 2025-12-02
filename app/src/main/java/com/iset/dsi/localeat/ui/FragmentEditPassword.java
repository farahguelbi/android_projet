package com.iset.dsi.localeat.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.iset.dsi.localeat.R;

public class FragmentEditPassword extends Fragment {

    private EditText etOldPassword, etNewPassword;
    private Button btnSavePassword;
    private ImageView backBtn; // ← ajout du back button

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_edit_password, container, false);

        // Initialisation des vues
        etOldPassword = view.findViewById(R.id.inputOldPassword);
        etNewPassword = view.findViewById(R.id.inputNewPassword);
        btnSavePassword = view.findViewById(R.id.btnSavePassword);
        backBtn = view.findViewById(R.id.backBtnPassword); // ← back button depuis le layout

        // Listener pour revenir au fragment précédent
        backBtn.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        // Listener pour mettre à jour le mot de passe
        btnSavePassword.setOnClickListener(v -> changePassword());

        return view;
    }

    private void changePassword() {
        String oldPass = etOldPassword.getText().toString().trim();
        String newPass = etNewPassword.getText().toString().trim();

        if (TextUtils.isEmpty(oldPass) || TextUtils.isEmpty(newPass)) {
            Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (newPass.length() < 6) {
            Toast.makeText(getContext(), "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseAuth auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) return;

        auth.getCurrentUser().reauthenticate(
                EmailAuthProvider.getCredential(auth.getCurrentUser().getEmail(), oldPass)
        ).addOnSuccessListener(aVoid -> {

            auth.getCurrentUser().updatePassword(newPass)
                    .addOnSuccessListener(unused -> {

                        Toast.makeText(getContext(), "Password updated successfully", Toast.LENGTH_SHORT).show();

                        // Retour automatique à l'écran précédent après succès
                        getParentFragmentManager().popBackStack();

                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                    );

        }).addOnFailureListener(e ->
                Toast.makeText(getContext(), "Old password incorrect", Toast.LENGTH_SHORT).show()
        );
    }
}
