package com.example.ejercicio1;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Módulo 2 (Admin - Parte A): Registrar Usuarios y Ver Lista en Pantalla.
 * Exclusivo para rol Administrador. Para Buscar, Actualizar o Eliminar
 * navega a BuscarUsuarioActivity.
 */
public class GestionUsuariosActivity extends AppCompatActivity {

    EditText txtCedulaAdmin, txtUsuarioAdmin, txtClaveAdmin, txtNombresAdmin,
            txtApellidosAdmin, txtEdadAdmin, txtFechaNacimientoAdmin;
    Spinner spnRolAdmin, spnNacionalidadAdmin, spnGeneroAdmin;
    RadioGroup rgEstadoCivilAdmin;
    RatingBar rbNivelInglesAdmin;
    LinearLayout layoutListaUsuariosAdmin;
    TextView tvSinUsuariosAdmin;
    Button btnCrearUsuarioAdmin, btnIrBuscarUsuarioAdmin, btnRecuperarArchivoAdmin,
            btnLimpiarAdmin, btnRegresarAdmin;

    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!MainActivity.esAdministrador(this)) {
            Toast.makeText(this,
                    "Acceso denegado: solo rol Administrador",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_gestion_usuarios);

        dbHelper = new DatabaseHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbarGestionUsuarios);
        setSupportActionBar(toolbar);

        txtCedulaAdmin = findViewById(R.id.txtCedulaAdmin);
        txtUsuarioAdmin = findViewById(R.id.txtUsuarioAdmin);
        txtClaveAdmin = findViewById(R.id.txtClaveAdmin);
        txtNombresAdmin = findViewById(R.id.txtNombresAdmin);
        txtApellidosAdmin = findViewById(R.id.txtApellidosAdmin);
        txtEdadAdmin = findViewById(R.id.txtEdadAdmin);
        txtFechaNacimientoAdmin = findViewById(R.id.txtFechaNacimientoAdmin);

        spnRolAdmin = findViewById(R.id.spnRolAdmin);
        spnNacionalidadAdmin = findViewById(R.id.spnNacionalidadAdmin);
        spnGeneroAdmin = findViewById(R.id.spnGeneroAdmin);
        rgEstadoCivilAdmin = findViewById(R.id.rgEstadoCivilAdmin);
        rbNivelInglesAdmin = findViewById(R.id.rbNivelInglesAdmin);

        layoutListaUsuariosAdmin = findViewById(R.id.layoutListaUsuariosAdmin);
        tvSinUsuariosAdmin = findViewById(R.id.tvSinUsuariosAdmin);

        btnCrearUsuarioAdmin = findViewById(R.id.btnCrearUsuarioAdmin);
        btnIrBuscarUsuarioAdmin = findViewById(R.id.btnIrBuscarUsuarioAdmin);
        btnRecuperarArchivoAdmin = findViewById(R.id.btnRecuperarArchivoAdmin);
        btnLimpiarAdmin = findViewById(R.id.btnLimpiarAdmin);
        btnRegresarAdmin = findViewById(R.id.btnRegresarAdmin);

        mostrarUsuariosEnPantalla();

        txtFechaNacimientoAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DatePickerFragment newFragment = DatePickerFragment.newInstance(new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year, int month, int dayOfMonth) {
                        String fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, (month + 1), year);
                        txtFechaNacimientoAdmin.setText(fechaSeleccionada);
                    }
                });
                newFragment.show(getSupportFragmentManager(), "datePicker");
            }
        });

        // CREATE: Registrar usuario con rol seleccionado
        btnCrearUsuarioAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!validarFormulario()) {
                    return;
                }

                String cedula = txtCedulaAdmin.getText().toString().trim();
                String usuario = txtUsuarioAdmin.getText().toString().trim();
                String clave = txtClaveAdmin.getText().toString().trim();
                String rol = spnRolAdmin.getSelectedItem().toString();
                String nombres = txtNombresAdmin.getText().toString().trim();
                String apellidos = txtApellidosAdmin.getText().toString().trim();
                int edad = Integer.parseInt(txtEdadAdmin.getText().toString().trim());
                String nacionalidad = spnNacionalidadAdmin.getSelectedItem().toString();
                String genero = spnGeneroAdmin.getSelectedItem().toString();
                RadioButton rbEstado = findViewById(rgEstadoCivilAdmin.getCheckedRadioButtonId());
                String estadoCivil = rbEstado.getText().toString();
                String fechaNac = txtFechaNacimientoAdmin.getText().toString().trim();
                float nivel = rbNivelInglesAdmin.getRating();

                long idInsertado = dbHelper.insertarUsuario(
                        cedula, usuario, clave, nombres, apellidos,
                        edad, nacionalidad, genero, estadoCivil, fechaNac, nivel, rol
                );

                if (idInsertado == -1) {
                    Toast.makeText(GestionUsuariosActivity.this,
                            "Ya existe un usuario con esa cédula o nombre de usuario",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                Toast.makeText(GestionUsuariosActivity.this,
                        "Usuario registrado (ID: " + idInsertado + " | Rol: " + rol + ")",
                        Toast.LENGTH_LONG).show();
                limpiarFormulario();
                mostrarUsuariosEnPantalla();
            }
        });

        // Ir a la pantalla separada de Buscar / Actualizar / Eliminar
        btnIrBuscarUsuarioAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(GestionUsuariosActivity.this, BuscarUsuarioActivity.class));
            }
        });

        btnRecuperarArchivoAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mostrarDatosEnVentanaModal();
            }
        });

        btnLimpiarAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                limpiarFormulario();
                Toast.makeText(GestionUsuariosActivity.this, "Campos borrados", Toast.LENGTH_SHORT).show();
            }
        });

        btnRegresarAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarUsuariosEnPantalla();
    }

    private void mostrarUsuariosEnPantalla() {
        layoutListaUsuariosAdmin.removeAllViews();

        Cursor cursor = dbHelper.obtenerTodosUsuarios();
        int cantidad = 0;
        try {
            while (cursor.moveToNext()) {
                cantidad++;
                final String cedula = cursor.getString(cursor.getColumnIndexOrThrow("cedula"));
                String user = cursor.getString(cursor.getColumnIndexOrThrow("usuario"));
                String rol = cursor.getString(cursor.getColumnIndexOrThrow("rol"));
                String nom = cursor.getString(cursor.getColumnIndexOrThrow("nombres"));
                String ape = cursor.getString(cursor.getColumnIndexOrThrow("apellidos"));
                String nac = cursor.getString(cursor.getColumnIndexOrThrow("nacionalidad"));

                CardView itemCard = new CardView(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, 0, 20);
                itemCard.setLayoutParams(params);
                itemCard.setCardBackgroundColor(Color.WHITE);
                itemCard.setRadius(24f);
                itemCard.setCardElevation(4f);

                TextView tvItem = new TextView(this);
                tvItem.setPadding(32, 24, 32, 24);
                tvItem.setTextColor(Color.parseColor("#1B262C"));
                tvItem.setTextSize(14f);
                tvItem.setLineSpacing(6f, 1.0f);
                tvItem.setText(
                        "[" + rol + "] " + nom + " " + ape + "\n"
                                + "Usuario: @" + user + "  |  CI: " + cedula + "\n"
                                + "Nacionalidad: " + nac
                );

                itemCard.addView(tvItem);
                itemCard.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(GestionUsuariosActivity.this, BuscarUsuarioActivity.class);
                        intent.putExtra("cedula_usuario", cedula);
                        startActivity(intent);
                    }
                });

                layoutListaUsuariosAdmin.addView(itemCard);
            }
        } finally {
            cursor.close();
        }

        tvSinUsuariosAdmin.setVisibility(cantidad == 0 ? View.VISIBLE : View.GONE);
    }

    private boolean validarFormulario() {
        int idSeleccionado = rgEstadoCivilAdmin.getCheckedRadioButtonId();
        float nivel = rbNivelInglesAdmin.getRating();
        String cedula = txtCedulaAdmin.getText().toString().trim();

        if (cedula.isEmpty()) {
            Toast.makeText(this, "Por favor, digite la cédula", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (cedula.length() != 10) {
            Toast.makeText(this, "La cédula debe tener 10 dígitos", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtUsuarioAdmin.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, escriba un nombre de usuario", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtClaveAdmin.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, ingrese una contraseña", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnRolAdmin.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Por favor, seleccione un rol", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtNombresAdmin.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, escriba los nombres", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtApellidosAdmin.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, escriba los apellidos", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtEdadAdmin.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, digite la edad", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtFechaNacimientoAdmin.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, seleccione la fecha de nacimiento", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnNacionalidadAdmin.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Por favor, seleccione una nacionalidad", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnGeneroAdmin.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Por favor, seleccione un género", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (idSeleccionado == -1) {
            Toast.makeText(this, "Por favor, seleccione un estado civil", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (nivel == 0) {
            Toast.makeText(this, "Por favor, califique el nivel de inglés", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void limpiarFormulario() {
        txtCedulaAdmin.setText("");
        txtUsuarioAdmin.setText("");
        txtClaveAdmin.setText("");
        spnRolAdmin.setSelection(0);
        txtNombresAdmin.setText("");
        txtApellidosAdmin.setText("");
        txtEdadAdmin.setText("");
        txtFechaNacimientoAdmin.setText("");
        spnNacionalidadAdmin.setSelection(0);
        spnGeneroAdmin.setSelection(0);
        rgEstadoCivilAdmin.check(R.id.rbSolteroAdmin);
        rbNivelInglesAdmin.setRating(0);
        txtCedulaAdmin.requestFocus();
    }

    private void mostrarDatosEnVentanaModal() {
        StringBuilder contenidoFormateado = new StringBuilder();
        try {
            File directorioExterno = getExternalFilesDir(null);
            File archivo = new File(directorioExterno, Registro.NOMBRE_ARCHIVO);

            if (!archivo.exists()) {
                contenidoFormateado.append("Aún no existen registros almacenados en el archivo.");
            } else {
                FileInputStream fis = new FileInputStream(archivo);
                BufferedReader reader = new BufferedReader(new InputStreamReader(fis, StandardCharsets.UTF_8));
                String linea;
                int contador = 1;

                while ((linea = reader.readLine()) != null) {
                    if (linea.trim().isEmpty()) continue;
                    String[] campos = linea.split(";");

                    String nombres = "";
                    String apellidos = "";

                    if (campos.length >= 10) {
                        nombres = campos[2];
                        apellidos = campos[3];
                    } else if (campos.length >= 3) {
                        nombres = campos[1];
                        apellidos = campos[2];
                    }

                    contenidoFormateado.append(contador++).append(". ")
                            .append(nombres).append(" ").append(apellidos).append("\n");
                }
                reader.close();
                fis.close();
            }
        } catch (Exception e) {
            contenidoFormateado.append("Error al leer el archivo: ").append(e.getMessage());
        }

        new AlertDialog.Builder(this)
                .setTitle("Usuarios Registrados (Memoria Externa)")
                .setMessage(contenidoFormateado.toString())
                .setPositiveButton("Cerrar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .setCancelable(true)
                .show();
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
            startActivity(new Intent(this, Registro.class));
            return true;
        } else if (id == R.id.menu_gestion_usuarios) {
            return true;
        } else if (id == R.id.menu_puntos) {
            startActivity(new Intent(this, PuntosReciclajeActivity.class));
            return true;
        } else if (id == R.id.menu_recolecciones) {
            startActivity(new Intent(this, RecoleccionesActivity.class));
            return true;
        } else if (id == R.id.menu_acerca_de) {
            startActivity(new Intent(this, AcercaDe.class));
            return true;
        } else if (id == R.id.menu_salir) {
            finishAffinity();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
