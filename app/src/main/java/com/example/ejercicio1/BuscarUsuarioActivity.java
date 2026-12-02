package com.example.ejercicio1;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Módulo 2 (Admin - Parte B): Pantalla separada para Buscar, Actualizar y Eliminar Usuarios.
 * Accesible exclusivamente para rol Administrador.
 */
public class BuscarUsuarioActivity extends AppCompatActivity {

    EditText txtCedulaBuscar, txtUsuarioEditar, txtClaveEditar, txtNombresEditar,
            txtApellidosEditar, txtEdadEditar, txtFechaNacimientoEditar;
    Spinner spnRolEditar, spnNacionalidadEditar, spnGeneroEditar;
    RadioGroup rgEstadoCivilEditar;
    RatingBar rbNivelInglesEditar;
    Button btnBuscarCedula, btnElegirListaUsuarios, btnActualizarUsuario,
            btnEliminarUsuario, btnLimpiarBuscarUsuario, btnRegresarBuscarUsuario;

    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!MainActivity.esAdministrador(this)) {
            Toast.makeText(this, "Acceso denegado: solo rol Administrador", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_buscar_usuario);

        dbHelper = new DatabaseHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbarBuscarUsuario);
        setSupportActionBar(toolbar);

        txtCedulaBuscar = findViewById(R.id.txtCedulaBuscar);
        txtUsuarioEditar = findViewById(R.id.txtUsuarioEditar);
        txtClaveEditar = findViewById(R.id.txtClaveEditar);
        txtNombresEditar = findViewById(R.id.txtNombresEditar);
        txtApellidosEditar = findViewById(R.id.txtApellidosEditar);
        txtEdadEditar = findViewById(R.id.txtEdadEditar);
        txtFechaNacimientoEditar = findViewById(R.id.txtFechaNacimientoEditar);

        spnRolEditar = findViewById(R.id.spnRolEditar);
        spnNacionalidadEditar = findViewById(R.id.spnNacionalidadEditar);
        spnGeneroEditar = findViewById(R.id.spnGeneroEditar);
        rgEstadoCivilEditar = findViewById(R.id.rgEstadoCivilEditar);
        rbNivelInglesEditar = findViewById(R.id.rbNivelInglesEditar);

        btnBuscarCedula = findViewById(R.id.btnBuscarCedula);
        btnElegirListaUsuarios = findViewById(R.id.btnElegirListaUsuarios);
        btnActualizarUsuario = findViewById(R.id.btnActualizarUsuario);
        btnEliminarUsuario = findViewById(R.id.btnEliminarUsuario);
        btnLimpiarBuscarUsuario = findViewById(R.id.btnLimpiarBuscarUsuario);
        btnRegresarBuscarUsuario = findViewById(R.id.btnRegresarBuscarUsuario);

        txtFechaNacimientoEditar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DatePickerFragment newFragment = DatePickerFragment.newInstance(new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year, int month, int dayOfMonth) {
                        String fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, (month + 1), year);
                        txtFechaNacimientoEditar.setText(fechaSeleccionada);
                    }
                });
                newFragment.show(getSupportFragmentManager(), "datePicker");
            }
        });

        String cedulaInicial = getIntent().getStringExtra("cedula_usuario");
        if (cedulaInicial != null && !cedulaInicial.trim().isEmpty()) {
            cargarUsuarioPorCedula(cedulaInicial.trim());
        }

        btnBuscarCedula.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String cedula = txtCedulaBuscar.getText().toString().trim();
                if (cedula.isEmpty()) {
                    Toast.makeText(BuscarUsuarioActivity.this,
                            "Ingrese la cédula a buscar", Toast.LENGTH_SHORT).show();
                    return;
                }
                cargarUsuarioPorCedula(cedula);
            }
        });

        btnElegirListaUsuarios.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mostrarListaUsuariosSQLite();
            }
        });

        btnActualizarUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!validarFormulario()) {
                    return;
                }

                String cedula = txtCedulaBuscar.getText().toString().trim();
                String usuario = txtUsuarioEditar.getText().toString().trim();
                String clave = txtClaveEditar.getText().toString().trim();
                String rol = spnRolEditar.getSelectedItem().toString();
                String nombres = txtNombresEditar.getText().toString().trim();
                String apellidos = txtApellidosEditar.getText().toString().trim();
                int edad = Integer.parseInt(txtEdadEditar.getText().toString().trim());
                String nacionalidad = spnNacionalidadEditar.getSelectedItem().toString();
                String genero = spnGeneroEditar.getSelectedItem().toString();
                RadioButton rbEstado = findViewById(rgEstadoCivilEditar.getCheckedRadioButtonId());
                String estadoCivil = rbEstado.getText().toString();
                String fechaNac = txtFechaNacimientoEditar.getText().toString().trim();
                float nivel = rbNivelInglesEditar.getRating();

                try {
                    int filas = dbHelper.actualizarUsuario(
                            cedula, usuario, clave, nombres, apellidos,
                            edad, nacionalidad, genero, estadoCivil, fechaNac, nivel, rol
                    );
                    if (filas > 0) {
                        Toast.makeText(BuscarUsuarioActivity.this,
                                "Usuario actualizado correctamente", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(BuscarUsuarioActivity.this,
                                "No se encontró usuario con cédula " + cedula, Toast.LENGTH_SHORT).show();
                    }
                } catch (SQLiteConstraintException e) {
                    Toast.makeText(BuscarUsuarioActivity.this,
                            "El nombre de usuario ya pertenece a otro registro", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnEliminarUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String cedula = txtCedulaBuscar.getText().toString().trim();
                if (cedula.isEmpty()) {
                    Toast.makeText(BuscarUsuarioActivity.this,
                            "Ingrese o busque la cédula a eliminar", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (esUsuarioSesionActual(cedula)) {
                    Toast.makeText(BuscarUsuarioActivity.this,
                            "No puede eliminar la cuenta con la que inició sesión",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                new AlertDialog.Builder(BuscarUsuarioActivity.this)
                        .setTitle("Eliminar Usuario")
                        .setMessage("¿Está seguro de eliminar al usuario con cédula " + cedula + "?")
                        .setPositiveButton("Eliminar", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                int filas = dbHelper.eliminarUsuario(cedula);
                                if (filas > 0) {
                                    limpiarFormulario();
                                    Toast.makeText(BuscarUsuarioActivity.this,
                                            "Usuario eliminado de SQLite", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(BuscarUsuarioActivity.this,
                                            "No se encontró esa cédula", Toast.LENGTH_SHORT).show();
                                }
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });

        btnLimpiarBuscarUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                limpiarFormulario();
                Toast.makeText(BuscarUsuarioActivity.this, "Campos borrados", Toast.LENGTH_SHORT).show();
            }
        });

        btnRegresarBuscarUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private boolean esUsuarioSesionActual(String cedula) {
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String usuarioActual = prefs.getString("usuario_actual", "");
        if (usuarioActual.isEmpty()) {
            return false;
        }
        Cursor cursor = dbHelper.buscarUsuarioPorCedula(cedula);
        try {
            if (cursor.moveToFirst()) {
                String usuarioFila = cursor.getString(cursor.getColumnIndexOrThrow("usuario"));
                return usuarioActual.equalsIgnoreCase(usuarioFila);
            }
            return false;
        } finally {
            cursor.close();
        }
    }

    private boolean validarFormulario() {
        String cedula = txtCedulaBuscar.getText().toString().trim();
        if (cedula.length() != 10) {
            Toast.makeText(this, "La cédula debe tener 10 dígitos", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtUsuarioEditar.getText().toString().trim().isEmpty()
                || txtClaveEditar.getText().toString().trim().isEmpty()
                || txtNombresEditar.getText().toString().trim().isEmpty()
                || txtApellidosEditar.getText().toString().trim().isEmpty()
                || txtEdadEditar.getText().toString().trim().isEmpty()
                || txtFechaNacimientoEditar.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Complete todos los campos antes de actualizar", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnRolEditar.getSelectedItemPosition() == 0
                || spnNacionalidadEditar.getSelectedItemPosition() == 0
                || spnGeneroEditar.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione rol, nacionalidad y género", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (rgEstadoCivilEditar.getCheckedRadioButtonId() == -1 || rbNivelInglesEditar.getRating() == 0) {
            Toast.makeText(this, "Seleccione estado civil y nivel de inglés", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void cargarUsuarioPorCedula(String cedula) {
        Cursor cursor = dbHelper.buscarUsuarioPorCedula(cedula);
        try {
            if (cursor.moveToFirst()) {
                txtCedulaBuscar.setText(cursor.getString(cursor.getColumnIndexOrThrow("cedula")));
                txtUsuarioEditar.setText(cursor.getString(cursor.getColumnIndexOrThrow("usuario")));
                txtClaveEditar.setText(cursor.getString(cursor.getColumnIndexOrThrow("clave")));
                txtNombresEditar.setText(cursor.getString(cursor.getColumnIndexOrThrow("nombres")));
                txtApellidosEditar.setText(cursor.getString(cursor.getColumnIndexOrThrow("apellidos")));
                txtEdadEditar.setText(String.valueOf(cursor.getInt(cursor.getColumnIndexOrThrow("edad"))));
                txtFechaNacimientoEditar.setText(cursor.getString(cursor.getColumnIndexOrThrow("fecha_nacimiento")));
                rbNivelInglesEditar.setRating(cursor.getFloat(cursor.getColumnIndexOrThrow("nivel_ingles")));

                seleccionarSpinnerPorTexto(spnRolEditar, cursor.getString(cursor.getColumnIndexOrThrow("rol")));
                seleccionarSpinnerPorTexto(spnNacionalidadEditar, cursor.getString(cursor.getColumnIndexOrThrow("nacionalidad")));
                seleccionarSpinnerPorTexto(spnGeneroEditar, cursor.getString(cursor.getColumnIndexOrThrow("genero")));
                seleccionarEstadoCivil(cursor.getString(cursor.getColumnIndexOrThrow("estado_civil")));

                Toast.makeText(this, "Usuario cargado", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "No existe usuario con cédula " + cedula, Toast.LENGTH_SHORT).show();
            }
        } finally {
            cursor.close();
        }
    }

    private void mostrarListaUsuariosSQLite() {
        final List<String> items = new ArrayList<>();
        final List<String> cedulas = new ArrayList<>();

        Cursor cursor = dbHelper.obtenerTodosUsuarios();
        try {
            while (cursor.moveToNext()) {
                String ced = cursor.getString(cursor.getColumnIndexOrThrow("cedula"));
                String user = cursor.getString(cursor.getColumnIndexOrThrow("usuario"));
                String rol = cursor.getString(cursor.getColumnIndexOrThrow("rol"));
                String nom = cursor.getString(cursor.getColumnIndexOrThrow("nombres"));
                String ape = cursor.getString(cursor.getColumnIndexOrThrow("apellidos"));
                cedulas.add(ced);
                items.add("[" + rol + "] " + nom + " " + ape + " (@" + user + " - CI: " + ced + ")");
            }
        } finally {
            cursor.close();
        }

        if (items.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Usuarios en SQLite")
                    .setMessage("No hay usuarios registrados.")
                    .setPositiveButton("Cerrar", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Seleccione un usuario")
                .setItems(items.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cargarUsuarioPorCedula(cedulas.get(which));
                    }
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void seleccionarSpinnerPorTexto(Spinner spinner, String valor) {
        if (valor == null) return;
        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i).toString().equalsIgnoreCase(valor)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void seleccionarEstadoCivil(String estadoCivil) {
        if (estadoCivil == null) return;
        for (int i = 0; i < rgEstadoCivilEditar.getChildCount(); i++) {
            View child = rgEstadoCivilEditar.getChildAt(i);
            if (child instanceof RadioButton) {
                RadioButton rb = (RadioButton) child;
                if (rb.getText().toString().equalsIgnoreCase(estadoCivil)) {
                    rb.setChecked(true);
                    return;
                }
            }
        }
    }

    private void limpiarFormulario() {
        txtCedulaBuscar.setText("");
        txtUsuarioEditar.setText("");
        txtClaveEditar.setText("");
        spnRolEditar.setSelection(0);
        txtNombresEditar.setText("");
        txtApellidosEditar.setText("");
        txtEdadEditar.setText("");
        txtFechaNacimientoEditar.setText("");
        spnNacionalidadEditar.setSelection(0);
        spnGeneroEditar.setSelection(0);
        rgEstadoCivilEditar.check(R.id.rbSolteroEditar);
        rbNivelInglesEditar.setRating(0);
        txtCedulaBuscar.requestFocus();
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
            finish();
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
