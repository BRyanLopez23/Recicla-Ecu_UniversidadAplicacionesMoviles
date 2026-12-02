package com.example.ejercicio1;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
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
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Pantalla exclusiva de Registro de Nuevos Usuarios.
 * Crea la cuenta en SQLite con el rol por defecto "Usuario" y guarda
 * respaldo en memoria externa (datos_registro.txt) y Logcat.
 */
public class Registro extends AppCompatActivity {

    public static final String NOMBRE_ARCHIVO = "datos_registro.txt";

    EditText txtCedula, txtUsuarioRegistro, txtClaveRegistro, txtNombres, txtApellidos, txtEdad, txtFechaNacimiento;
    Button btnRegistrar, btnBorrar, btnCancelar;
    Spinner spnNacionalidad, spnGenero;
    RadioGroup rgEstadoCivil;
    RatingBar rbNivelIngles;

    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        dbHelper = new DatabaseHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbarRegistro);
        setSupportActionBar(toolbar);

        txtCedula = findViewById(R.id.txtCedula);
        txtUsuarioRegistro = findViewById(R.id.txtUsuarioRegistro);
        txtClaveRegistro = findViewById(R.id.txtClaveRegistro);
        txtNombres = findViewById(R.id.txtNombres);
        txtApellidos = findViewById(R.id.txtApellidos);
        txtEdad = findViewById(R.id.txtEdad);
        txtFechaNacimiento = findViewById(R.id.txtFechaNacimiento);

        spnNacionalidad = findViewById(R.id.spnNacionalidad);
        spnGenero = findViewById(R.id.spnGenero);

        rgEstadoCivil = findViewById(R.id.rgEstadoCivil);
        rbNivelIngles = findViewById(R.id.rbNivelIngles);

        btnRegistrar = findViewById(R.id.btnRegistrar);
        btnBorrar = findViewById(R.id.btnBorrar);
        btnCancelar = findViewById(R.id.btnCancelar);

        // Selector de fecha mediante Picker Fragment
        txtFechaNacimiento.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DatePickerFragment newFragment = DatePickerFragment.newInstance(new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year, int month, int dayOfMonth) {
                        String fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, (month + 1), year);
                        txtFechaNacimiento.setText(fechaSeleccionada);
                    }
                });
                newFragment.show(getSupportFragmentManager(), "datePicker");
            }
        });

        // Registrar nueva cuenta con rol común "Usuario"
        btnRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!validarFormulario()) {
                    return;
                }

                String cedula = txtCedula.getText().toString().trim();
                String usuarioReg = txtUsuarioRegistro.getText().toString().trim();
                String claveReg = txtClaveRegistro.getText().toString().trim();
                String nombres = txtNombres.getText().toString().trim();
                String apellidos = txtApellidos.getText().toString().trim();
                int edad = Integer.parseInt(txtEdad.getText().toString().trim());
                String nacionalidad = spnNacionalidad.getSelectedItem().toString();
                String genero = spnGenero.getSelectedItem().toString();
                RadioButton rbEstado = findViewById(rgEstadoCivil.getCheckedRadioButtonId());
                String estadoCivil = rbEstado.getText().toString();
                String fechaNac = txtFechaNacimiento.getText().toString().trim();
                float nivel = rbNivelIngles.getRating();

                long idInsertado = dbHelper.insertarUsuario(
                        cedula, usuarioReg, claveReg, nombres, apellidos,
                        edad, nacionalidad, genero, estadoCivil, fechaNac, nivel,
                        MainActivity.ROL_USUARIO
                );

                if (idInsertado == -1) {
                    Toast.makeText(Registro.this,
                            "Ya existe una cuenta con esa cédula o nombre de usuario",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                Log.i("Registro", "=== NUEVA CUENTA REGISTRADA ===");
                Log.i("Registro", "ID SQLite: " + idInsertado);
                Log.i("Registro", "Cédula: " + cedula);
                Log.i("Registro", "Usuario: " + usuarioReg);
                Log.i("Registro", "Rol: " + MainActivity.ROL_USUARIO);
                Log.i("Registro", "Nombres: " + nombres);
                Log.i("Registro", "Apellidos: " + apellidos);
                Log.i("Registro", "Edad: " + edad);
                Log.i("Registro", "Nacionalidad: " + nacionalidad);
                Log.i("Registro", "Género: " + genero);
                Log.i("Registro", "Estado Civil: " + estadoCivil);
                Log.i("Registro", "Fecha de Nacimiento: " + fechaNac);
                Log.i("Registro", "Nivel de Inglés: " + nivel + " estrellas");
                Log.i("Registro", "===============================");

                String lineaRegistro = cedula + ";" + usuarioReg + ";" + nombres + ";" + apellidos + ";" + edad + ";"
                        + nacionalidad + ";" + genero + ";" + estadoCivil + ";" + fechaNac + ";" + nivel + "\n";
                guardarEnMemoriaExterna(lineaRegistro);

                Toast.makeText(Registro.this,
                        "Cuenta creada con éxito (Rol: Usuario)",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        });

        btnBorrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                limpiarFormulario();
                Toast.makeText(Registro.this, "Campos borrados", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancelar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private boolean validarFormulario() {
        int idSeleccionado = rgEstadoCivil.getCheckedRadioButtonId();
        float nivel = rbNivelIngles.getRating();
        String cedula = txtCedula.getText().toString().trim();

        if (cedula.isEmpty()) {
            Toast.makeText(this, "Por favor, digite su cédula", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (cedula.length() != 10) {
            Toast.makeText(this, "La cédula debe tener 10 dígitos", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtUsuarioRegistro.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, escriba un nombre de usuario", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtClaveRegistro.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, ingrese una contraseña", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtNombres.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, escriba sus nombres", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtApellidos.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, escriba sus apellidos", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtEdad.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, digite su edad", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtFechaNacimiento.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Por favor, seleccione su fecha de nacimiento", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnNacionalidad.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Por favor, seleccione una nacionalidad", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnGenero.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Por favor, seleccione un género", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (idSeleccionado == -1) {
            Toast.makeText(this, "Por favor, seleccione un estado civil", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (nivel == 0) {
            Toast.makeText(this, "Por favor, califique su nivel de inglés", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void limpiarFormulario() {
        txtCedula.setText("");
        txtUsuarioRegistro.setText("");
        txtClaveRegistro.setText("");
        txtNombres.setText("");
        txtApellidos.setText("");
        txtEdad.setText("");
        txtFechaNacimiento.setText("");

        spnNacionalidad.setSelection(0);
        spnGenero.setSelection(0);
        rgEstadoCivil.check(R.id.rbSoltero);
        rbNivelIngles.setRating(0);

        txtCedula.requestFocus();
    }

    private void guardarEnMemoriaExterna(String linea) {
        try {
            File directorioExterno = getExternalFilesDir(null);
            File archivo = new File(directorioExterno, NOMBRE_ARCHIVO);
            FileOutputStream fos = new FileOutputStream(archivo, true);
            fos.write(linea.getBytes(StandardCharsets.UTF_8));
            fos.close();
        } catch (Exception e) {
            Log.e("Registro", "Error al guardar en memoria externa", e);
        }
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
            return true;
        } else if (id == R.id.menu_acerca_de) {
            startActivity(new Intent(Registro.this, AcercaDe.class));
            return true;
        } else if (id == R.id.menu_salir) {
            finishAffinity();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
