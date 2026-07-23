package com.example.testapplication.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.testapplication.databinding.ActivityRegisterBinding;
import com.example.testapplication.utils.SupabaseManager;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Firebase;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth auth ;
    private FirebaseFirestore firestore ;
    private HashMap<String, Object > map ;
    private Uri selectedImageUri;


    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();

                    Glide.with(this).load(selectedImageUri).circleCrop().into(binding.ivProfile);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth =FirebaseAuth.getInstance();
        firestore=FirebaseFirestore.getInstance();
        setupCountrySpinner();

        binding.fabPickImage.setOnClickListener(v -> {
            //فتح المعرض لاختيار الصورة
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        binding.btnRegister.setOnClickListener(v -> {
            validateAndRegister();
        });

        binding.tvLogin.setOnClickListener(v -> {
            startActivityToLogin();
        });
    }

    private void setupCountrySpinner() {
        List<String> countries = new ArrayList<>();
        countries.add("USA");
        countries.add("Palestine");
        countries.add("Canada");
        countries.add("UK");
        countries.add("Germany");
        countries.add("France");
        countries.add("Egypt");
        countries.add("Saudi Arabia");
        countries.add("UAE");
        countries.add("Jordan");
        countries.add("Lebanon");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, countries);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCountry.setAdapter(adapter);
    }

    private void validateAndRegister() {
        String name = binding.etName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Valid email is required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        // إظهار مؤشر التحميل وتعطيل الأزرار لمنع الضغط المتكرر
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnRegister.setEnabled(false);
        binding.fabPickImage.setEnabled(false);

        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
            @Override
            public void onComplete(@NonNull Task<AuthResult> task) {
                if (task.isSuccessful()) {
                    String uid = Objects.requireNonNull(task.getResult().getUser()).getUid();
                    

                    if (selectedImageUri != null) {
                        Toast.makeText(RegisterActivity.this, "Uploading image...", Toast.LENGTH_SHORT).show();
                        SupabaseManager.uploadImage(RegisterActivity.this, selectedImageUri, new SupabaseManager.UploadCallback() {
                            @Override
                            public void onSuccess(String imageUrl) {
                                // بعد نجاح الرفع، نحفظ البيانات في Firestore مع رابط الصورة
                                saveUserToFirestore(uid, name, email, imageUrl);
                            }

                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(RegisterActivity.this, "Image upload failed: " + error, Toast.LENGTH_SHORT).show();
                                // حفظ البيانات بدون صورة في حال فشل الرفع
                                saveUserToFirestore(uid, name, email, "");
                            }
                        });
                    } else {
                        // حفظ البيانات بدون صورة إذا لم يختر المستخدم صورة
                        saveUserToFirestore(uid, name, email, "");
                    }

                } else {
                    // إخفاء مؤشر التحميل في حال فشل إنشاء الحساب
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnRegister.setEnabled(true);
                    binding.fabPickImage.setEnabled(true);

                    String error = task.getException() != null ? task.getException().getMessage() : "Unknown error";
                    Toast.makeText(RegisterActivity.this, "Registration Failed: " + error, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void saveUserToFirestore(String uid, String name, String email, String imageUrl) {
        map = new HashMap<>();
        map.put("userId", uid);
        map.put("name", name);
        map.put("email", email);
        map.put("imageUrl", imageUrl);
        map.put("country", binding.spinnerCountry.getSelectedItem().toString());


        firestore.collection("users").document(uid).set(map).addOnCompleteListener(task -> {
          // pb
            binding.progressBar.setVisibility(View.GONE);
            binding.btnRegister.setEnabled(true);
            binding.fabPickImage.setEnabled(true);

            if (task.isSuccessful()) {
                Toast.makeText(RegisterActivity.this, "Welcome " + name, Toast.LENGTH_SHORT).show();
                startActivityToLogin();
            } else {
                Toast.makeText(RegisterActivity.this, "Error saving data", Toast.LENGTH_SHORT).show();
            }
        });
    }
    void startActivityToLogin(){
        startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
        finish();
    }
}
