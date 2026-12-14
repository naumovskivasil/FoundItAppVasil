package com.example.founditappvasil;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class CreAccActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_cre_acc);


        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Database db = new Database(this);
        SessionManager session = new SessionManager(this);

        EditText fname = findViewById(R.id.fname_text);
        EditText lname = findViewById(R.id.lname_text);
        EditText email = findViewById(R.id.email_text);
        EditText password = findViewById(R.id.pass_text);
        EditText password2 = findViewById(R.id.pass_text2);

        Button btnCreAcc = findViewById(R.id.btnCrAcc2);
        Button btnGoLogin = findViewById(R.id.btnGoLogin);

        btnCreAcc.setOnClickListener(v -> {
            String Email = email.getText().toString().trim();
            String Password = password.getText().toString().trim();
            String Fname = fname.getText().toString().trim();
            String Lname = lname.getText().toString().trim();
            String Password2 = password2.getText().toString().trim();

            if (!Password.equals(Password2)) {
                Toast.makeText(CreAccActivity.this, "Лозинките не се совпаѓаат!", Toast.LENGTH_SHORT).show();
            } else if (Email.isEmpty() || Password.isEmpty() || Fname.isEmpty() || Lname.isEmpty()) {
                Toast.makeText(CreAccActivity.this, "Внесете ги Вашите лични податоци!", Toast.LENGTH_SHORT).show();
            } else if (db.isEmailExists(Email)) {
                Toast.makeText(CreAccActivity.this, "Веќе постои сметка со оваа е-адреса!", Toast.LENGTH_SHORT).show();
            } else {
                long rowId = db.registerUser(Fname, Lname, Email, Password);
                if (rowId == -1) {
                    Toast.makeText(CreAccActivity.this, "Грешка при креирање на сметката!", Toast.LENGTH_SHORT).show();
                    return;
                }

                session.createLoginSession(Email, Fname, Lname);

                Intent intent = new Intent(CreAccActivity.this, MainActivity.class);
                intent.putExtra("usr_fname", Fname);
                intent.putExtra("usr_lname", Lname);
                intent.putExtra("usr_email", Email);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });

        if (btnGoLogin != null) {
            btnGoLogin.setOnClickListener(v -> {
                Intent intent = new Intent(CreAccActivity.this, LoginActivity.class);
                startActivity(intent);
                finish();
            });
        }
    }
}