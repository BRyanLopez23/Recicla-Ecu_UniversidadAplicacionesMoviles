package com.example.ejercicio1;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

/**
 * Módulo 1 (Parte A): Pantalla de Inicio de Sesión (Login).
 * Valida credenciales y rol contra la tabla usuarios en SQLite y gestiona
 * la persistencia de sesión mediante SharedPreferences.
 */
public class MainActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "datos_login";
    public static final String ROL_ADMIN = "Administrador";
    public static final String ROL_USUARIO = "Usuario";
    public static final String ROL_RECOLECTOR = "Recolector";

    EditText txtUsuario, txtClave;
    CheckBox chkMantenerSesion;
    Button btnLogin, btnCrearCuenta;

    DatabaseHelper dbHelper;

    public static boolean esAdministrador(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String rol = prefs.getString("rol_actual", prefs.getString("rol", ""));
        return ROL_ADMIN.equalsIgnoreCase(rol);
    }

    public static void abrirGestionUsuariosSiEsAdmin(Context context) {
        if (esAdministrador(context)) {
            context.startActivity(new Intent(context, GestionUsuariosActivity.class));
        } else {
            Toast.makeText(context,
                    "Acceso denegado: requiere rol de Administrador",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void abrirPantallaPorRol(String rol) {

        Intent intent;

        if (ROL_ADMIN.equalsIgnoreCase(rol)
                || ROL_USUARIO.equalsIgnoreCase(rol)) {

            intent = new Intent(MainActivity.this, PrincipalActivity.class);

        } else if (ROL_RECOLECTOR.equalsIgnoreCase(rol)) {

            intent = new Intent(MainActivity.this, M3RecolectorActivity.class);

        } else {

            Toast.makeText(MainActivity.this,
                    "Rol de usuario no reconocido",
                    Toast.LENGTH_LONG).show();
            return;
        }

        startActivity(intent);
        finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (preferences.getBoolean("mantener_sesion", false)) {
            if (!preferences.contains("rol_actual")) {
                String rolGuardado = preferences.getString("rol", ROL_USUARIO);
                preferences.edit().putString("rol_actual", rolGuardado).apply();
            }
           /* Intent intent = new Intent(MainActivity.this, PrincipalActivity.class);
            startActivity(intent);
            finish(); */
            String rolGuardado = preferences.getString(
                    "rol_actual",
                    preferences.getString("rol", ROL_USUARIO)
            );

            abrirPantallaPorRol(rolGuardado);
            return;
        }

        // Limpiar cualquier sesión temporal previa al mostrar la pantalla de Login
        preferences.edit()
                .remove("usuario_actual")
                .remove("rol_actual")
                .apply();

        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        txtUsuario = findViewById(R.id.txtUsuario);
        txtClave = findViewById(R.id.txtClave);
        chkMantenerSesion = findViewById(R.id.chkMantenerSesion);
        btnLogin = findViewById(R.id.btnLogin);
        btnCrearCuenta = findViewById(R.id.btnCrearCuenta);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String usuarioIngresado = txtUsuario.getText().toString().trim();
                String claveIngresada = txtClave.getText().toString().trim();

                if (usuarioIngresado.isEmpty() || claveIngresada.isEmpty()) {
                    Toast.makeText(MainActivity.this,
                            "Ingrese usuario y contraseña", Toast.LENGTH_SHORT).show();
                    return;
                }

                boolean loginValidoBD = dbHelper.validarLogin(usuarioIngresado, claveIngresada);
                boolean loginPorDefecto = usuarioIngresado.equals("Grupo02") && claveIngresada.equals("1357");
                boolean loginRecolector = usuarioIngresado.equals("Recolector01") && claveIngresada.equals("5678");
                if (loginValidoBD || loginPorDefecto || loginRecolector) {
                    String nombreUsuarioReal = loginValidoBD
                            ? dbHelper.obtenerNombreUsuarioPorCredencial(usuarioIngresado)
                            : usuarioIngresado;
                    String rolUsuario;

                    if (loginRecolector) {
                        rolUsuario = ROL_RECOLECTOR;
                    } else if (loginPorDefecto) {
                        rolUsuario = ROL_ADMIN;
                    } else {
                        rolUsuario = dbHelper.obtenerRolPorCredencial(usuarioIngresado);
                    }

                    SharedPreferences.Editor editor = preferences.edit();
                    editor.putString("usuario_actual", nombreUsuarioReal);
                    editor.putString("rol_actual", rolUsuario);

                    if (chkMantenerSesion.isChecked()) {
                        editor.putString("usuario", nombreUsuarioReal);
                        editor.putString("clave", claveIngresada);
                        editor.putString("rol", rolUsuario);
                        editor.putBoolean("mantener_sesion", true);
                    } else {
                        editor.putBoolean("mantener_sesion", false);
                        editor.remove("clave");
                        editor.remove("rol");
                        editor.putBoolean("mantener_sesion", false);
                    }
                    editor.apply();

                    Toast.makeText(MainActivity.this,
                            "Acceso Concedido (" + rolUsuario + ")",
                            Toast.LENGTH_SHORT).show();

                      abrirPantallaPorRol((rolUsuario));
                     /*Intent intent = new Intent(MainActivity.this, PrincipalActivity.class);
                    startActivity(intent);
                    finish();*/
                } else {
                    Toast.makeText(MainActivity.this, "Datos incorrectos",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnCrearCuenta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, Registro.class);
                startActivity(intent);
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_login, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_registro) {
            startActivity(new Intent(MainActivity.this, Registro.class));
            return true;
        } else if (id == R.id.menu_acerca_de) {
            startActivity(new Intent(MainActivity.this, AcercaDe.class));
            return true;
        } else if (id == R.id.menu_salir) {
            finishAffinity();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
