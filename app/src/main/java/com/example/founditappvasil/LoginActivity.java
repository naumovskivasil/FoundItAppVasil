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

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        SessionManager session = new SessionManager(this);
        if (session.isLoggedIn()) {
            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
            intent.putExtra("usr_email", session.getUserEmail());
            intent.putExtra("usr_fname", session.getUserFirstName());
            intent.putExtra("usr_lname", session.getUserLastName());
            startActivity(intent);
            finish();
            return;
        }

        Database db = new Database(this);

        EditText email = findViewById(R.id.email_text);
        EditText password = findViewById(R.id.pass_text);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnCreAcc = findViewById(R.id.btnCrAcc);

        btnLogin.setOnClickListener(v -> {
            String Email = email.getText().toString().trim();
            String Password = password.getText().toString().trim();

            if (Email.isEmpty() || Password.isEmpty()) {
                Toast.makeText(LoginActivity.this, "Внесете е-адреса и лозинка!", Toast.LENGTH_SHORT).show();
            } else {
                Database.User user = db.loginUser(Email, Password);
                if (user == null) {
                    Toast.makeText(LoginActivity.this, "Погрешна е-адреса или лозинка!", Toast.LENGTH_SHORT).show();
                    return;
                }

                session.createLoginSession(user.email, user.fname, user.lname);

                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.putExtra("usr_email", user.email);
                intent.putExtra("usr_fname", user.fname);
                intent.putExtra("usr_lname", user.lname);
                startActivity(intent);
                finish();
            }
        });

        btnCreAcc.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, CreAccActivity.class);
            startActivity(intent);
            finish();
        });
    }
}