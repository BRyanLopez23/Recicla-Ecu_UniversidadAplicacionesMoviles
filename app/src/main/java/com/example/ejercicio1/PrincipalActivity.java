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

/**
 * Módulo 1 (Parte B): Panel Principal del Sistema Recicla-Ecu.
 * Controla la visibilidad de Gestión de Usuarios según el rol del usuario,
 * muestra el resumen en tiempo real de SQLite y gestiona SharedPreferences.
 */
public class PrincipalActivity extends AppCompatActivity {

    TextView tvDatosSesion, tvResumenBD;
    Button btnModuloGestionUsuarios, btnModuloPuntos, btnModuloRecolecciones,
            btnModuloUsuarioGeneral, btnModuloPyme, btnIrAcercaDe, btnBorrarDatosPref;

    DatabaseHelper dbHelper;
    SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_principal);

        dbHelper = new DatabaseHelper(this);
        preferences = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);

        Toolbar toolbar = findViewById(R.id.toolbarPrincipal);
        setSupportActionBar(toolbar);

        tvDatosSesion = findViewById(R.id.tvDatosSesion);
        tvResumenBD = findViewById(R.id.tvResumenBD);
        btnModuloGestionUsuarios = findViewById(R.id.btnModuloGestionUsuarios);
        btnModuloPuntos = findViewById(R.id.btnModuloPuntos);
        btnModuloRecolecciones = findViewById(R.id.btnModuloRecolecciones);
        btnModuloUsuarioGeneral = findViewById(R.id.btnModuloUsuarioGeneral);
        btnModuloPyme = findViewById(R.id.btnModuloPyme);
        btnIrAcercaDe = findViewById(R.id.btnIrAcercaDe);
        btnBorrarDatosPref = findViewById(R.id.btnBorrarDatosPref);

        String usuarioGuardado = preferences.getString("usuario_actual",
                preferences.getString("usuario", "Grupo02"));
        String rolGuardado = preferences.getString("rol_actual",
                preferences.getString("rol", MainActivity.ROL_USUARIO));
        boolean sesionGuardada = preferences.getBoolean("mantener_sesion", false);

        if (sesionGuardada) {
            tvDatosSesion.setText("Sesión activa (SharedPreference)\nUsuario: " + usuarioGuardado
                    + " | Rol: " + rolGuardado);
        } else {
            tvDatosSesion.setText("Usuario conectado: " + usuarioGuardado
                    + "\nRol: " + rolGuardado);
        }

        // Mostrar botón de Gestión de Usuarios únicamente si el rol es Administrador
        if (MainActivity.esAdministrador(this)) {
            btnModuloGestionUsuarios.setVisibility(View.VISIBLE);
            btnModuloPuntos.setText("Puntos de Reciclaje (CRUD)");
            btnModuloGestionUsuarios.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(PrincipalActivity.this, GestionUsuariosActivity.class));
                }
            });
        } else {
            btnModuloGestionUsuarios.setVisibility(View.GONE);
            btnModuloPuntos.setText("Consultar Puntos de Reciclaje");
        }

        btnModuloPuntos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PrincipalActivity.this, PuntosReciclajeActivity.class));
            }
        });

        btnModuloRecolecciones.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PrincipalActivity.this, RecoleccionesActivity.class));
            }
        });

        btnModuloUsuarioGeneral.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PrincipalActivity.this, M1HubActivity.class));
            }
        });

        btnModuloPyme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PrincipalActivity.this, M2PymeHubActivity.class));
            }
        });

        btnIrAcercaDe.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PrincipalActivity.this, AcercaDe.class));
            }
        });

        btnBorrarDatosPref.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SharedPreferences.Editor editor = preferences.edit();
                editor.clear();
                editor.apply();

                Toast.makeText(PrincipalActivity.this,
                        "Datos de SharedPreference eliminados",
                        Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(PrincipalActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarResumenBD();
    }

    private void actualizarResumenBD() {
        int totalUsuarios = dbHelper.contarRegistros(DatabaseHelper.TABLA_USUARIOS);
        int totalPuntos = dbHelper.contarRegistros(DatabaseHelper.TABLA_PUNTOS);
        int totalRecolecciones = dbHelper.contarRegistros(DatabaseHelper.TABLA_RECOLECCIONES);
        int ecoPuntos = dbHelper.obtenerTotalEcoPuntos();

        String resumen = "Resumen del Sistema (SQLite)\n"
                + "• Usuarios registrados: " + totalUsuarios + "\n"
                + "• Puntos de Reciclaje: " + totalPuntos + "\n"
                + "• Recolecciones registradas: " + totalRecolecciones + "\n"
                + "• Eco-Puntos acumulados: " + ecoPuntos + " pts";
        tvResumenBD.setText(resumen);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_registro) {
            startActivity(new Intent(PrincipalActivity.this, Registro.class));
            return true;
        } else if (id == R.id.menu_gestion_usuarios) {
            MainActivity.abrirGestionUsuariosSiEsAdmin(PrincipalActivity.this);
            return true;
        } else if (id == R.id.menu_puntos) {
            startActivity(new Intent(PrincipalActivity.this, PuntosReciclajeActivity.class));
            return true;
        } else if (id == R.id.menu_recolecciones) {
            startActivity(new Intent(PrincipalActivity.this, RecoleccionesActivity.class));
            return true;
        } else if (id == R.id.menu_usuario_general) {
            startActivity(new Intent(PrincipalActivity.this, M1HubActivity.class));
            return true;
        } else if (id == R.id.menu_modulo_pyme) {
            startActivity(new Intent(PrincipalActivity.this, M2PymeHubActivity.class));
            return true;
        } else if (id == R.id.menu_acerca_de) {
            startActivity(new Intent(PrincipalActivity.this, AcercaDe.class));
            return true;
        } else if (id == R.id.menu_salir) {
            finishAffinity();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
