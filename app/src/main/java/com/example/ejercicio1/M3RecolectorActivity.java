package com.example.ejercicio1;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
public class M3RecolectorActivity extends AppCompatActivity{
    TextView tvDatosSesion;
    Button btnOrdenesActivas, btnRetiroCurso, btnBilletera,
            btnRecompensa, btnBorrarDatosPref;

    SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m3_recolectores);

        // Recupera las preferencias de sesión
        preferences = getSharedPreferences(
                MainActivity.PREFS_NAME,
                Context.MODE_PRIVATE
        );

        // Se verifica que el usuario tenga el rol de Recolector
        String rolGuardado = preferences.getString("rol_actual", "");

        if (!MainActivity.ROL_RECOLECTOR.equalsIgnoreCase(rolGuardado)) {

            Toast.makeText(this,
                    "Acceso denegado: requiere rol de Recolector",
                    Toast.LENGTH_LONG).show();

            startActivity(new Intent(
                    M3RecolectorActivity.this,
                    MainActivity.class
            ));

            finish();
            return;
        }

        // Configurar Toolbar
        Toolbar toolbar = findViewById(R.id.toolbarRecolector);
        setSupportActionBar(toolbar);

        // Se Vincula los componentes de la interfaz
        tvDatosSesion = findViewById(R.id.tvDatosSesion);
        btnOrdenesActivas = findViewById(R.id.btnOrdenes);
        btnRetiroCurso = findViewById(R.id.btnRetiros);
        btnBilletera = findViewById(R.id.btnBilletera);
        btnRecompensa = findViewById(R.id.btnRecompensa);
        btnBorrarDatosPref = findViewById(R.id.btnBorrarDatosPref);

        // Aquí se Recupera la información del recolector
        String usuarioGuardado = preferences.getString(
                "usuario_actual",
                preferences.getString("usuario", "Recolector")
        );

        boolean sesionGuardada =
                preferences.getBoolean("mantener_sesion", false);

        if (sesionGuardada) {
            tvDatosSesion.setText(
                    "Sesión activa (SharedPreferences)\n" +
                            "Recolector: " + usuarioGuardado +
                            "\nRol: Recolector"
            );
        } else {
            tvDatosSesion.setText(
                    "Recolector conectado: " + usuarioGuardado +
                            "\nRol: Recolector"
            );
        }

        // 1. Órdenes activas
        btnOrdenesActivas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(
                        M3RecolectorActivity.this,
                        M3OrdenesActivasActivity.class
                ));
            }
        });

        //2. Retiros en curso
        btnRetiroCurso.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(
                        M3RecolectorActivity.this,
                        M3RetiroCursoActivity.class
                ));
            }
        });

        // 3. Billetera virtual
        btnBilletera.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(
                        M3RecolectorActivity.this,
                        M3BilleteraVirtualActivity.class
                ));
            }
        });

        // 4. Sistema de recompensas
        btnRecompensa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(
                        M3RecolectorActivity.this,
                        M3RecompensaActivity.class
                ));
            }
        });

        btnBorrarDatosPref.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SharedPreferences.Editor editor = preferences.edit();
                editor.clear();
                editor.apply();

                Toast.makeText(M3RecolectorActivity.this,
                        "Datos de SharedPreference eliminados",
                        Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(M3RecolectorActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_m3_recolectores, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.m3_inicio) {
            Intent intent = new Intent(
                    M3RecolectorActivity.this,
                    MainActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP |
                            Intent.FLAG_ACTIVITY_NEW_TASK
            );

            startActivity(intent);
            finish();
            return true;
        } else if (id == R.id.m3_nav_ordenes) {
            startActivity(new Intent(M3RecolectorActivity.this, M3OrdenesActivasActivity.class));
            return true;
        } else if (id == R.id.m3_nav_retiros) {
            startActivity(new Intent(M3RecolectorActivity.this, M3RetiroCursoActivity.class));
            return true;
        } else if (id == R.id.m3_nav_billetera) {
            startActivity(new Intent(M3RecolectorActivity.this, M3BilleteraVirtualActivity.class));
            return true;
        } else if (id == R.id.m3_nav_recompensas) {
            startActivity(new Intent(M3RecolectorActivity.this, M3RecompensaActivity.class));
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}


