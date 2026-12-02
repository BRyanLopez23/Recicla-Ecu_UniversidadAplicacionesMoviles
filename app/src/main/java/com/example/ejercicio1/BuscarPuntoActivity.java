package com.example.ejercicio1;

import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Módulo 3 (Admin - Parte B): Pantalla separada para Buscar, Actualizar y Eliminar
 * Puntos de Reciclaje. Exclusiva para rol Administrador.
 */
public class BuscarPuntoActivity extends AppCompatActivity {

    EditText txtIdBuscarPunto, txtNombreEditarPunto, txtDireccionEditarPunto, txtHorarioEditarPunto;
    Spinner spnSectorEditarPunto, spnMaterialEditarPunto;
    CheckBox chkPuntoActivoEditar;
    Button btnBuscarPorIdPunto, btnElegirListaPuntos, btnActualizarPunto,
            btnEliminarPunto, btnLimpiarBuscarPunto, btnRegresarBuscarPunto;

    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!MainActivity.esAdministrador(this)) {
            Toast.makeText(this, "Acceso denegado: solo rol Administrador", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_buscar_punto);

        dbHelper = new DatabaseHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbarBuscarPunto);
        setSupportActionBar(toolbar);

        txtIdBuscarPunto = findViewById(R.id.txtIdBuscarPunto);
        txtNombreEditarPunto = findViewById(R.id.txtNombreEditarPunto);
        txtDireccionEditarPunto = findViewById(R.id.txtDireccionEditarPunto);
        txtHorarioEditarPunto = findViewById(R.id.txtHorarioEditarPunto);

        spnSectorEditarPunto = findViewById(R.id.spnSectorEditarPunto);
        spnMaterialEditarPunto = findViewById(R.id.spnMaterialEditarPunto);
        chkPuntoActivoEditar = findViewById(R.id.chkPuntoActivoEditar);

        btnBuscarPorIdPunto = findViewById(R.id.btnBuscarPorIdPunto);
        btnElegirListaPuntos = findViewById(R.id.btnElegirListaPuntos);
        btnActualizarPunto = findViewById(R.id.btnActualizarPunto);
        btnEliminarPunto = findViewById(R.id.btnEliminarPunto);
        btnLimpiarBuscarPunto = findViewById(R.id.btnLimpiarBuscarPunto);
        btnRegresarBuscarPunto = findViewById(R.id.btnRegresarBuscarPunto);

        int idInicial = getIntent().getIntExtra("id_punto", -1);
        if (idInicial > 0) {
            cargarPuntoPorId(idInicial);
        }

        btnBuscarPorIdPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Integer id = obtenerIdIngresado();
                if (id == null) return;
                cargarPuntoPorId(id);
            }
        });

        btnElegirListaPuntos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mostrarListaPuntos();
            }
        });

        btnActualizarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Integer id = obtenerIdIngresado();
                if (id == null || !validarCamposPunto()) return;

                String nombre = txtNombreEditarPunto.getText().toString().trim();
                String direccion = txtDireccionEditarPunto.getText().toString().trim();
                String sector = spnSectorEditarPunto.getSelectedItem().toString();
                String material = spnMaterialEditarPunto.getSelectedItem().toString();
                String horario = txtHorarioEditarPunto.getText().toString().trim();
                int activo = chkPuntoActivoEditar.isChecked() ? 1 : 0;

                int filas = dbHelper.actualizarPunto(id, nombre, direccion, sector, material, horario, activo);
                if (filas > 0) {
                    Toast.makeText(BuscarPuntoActivity.this,
                            "Punto #" + id + " actualizado correctamente", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(BuscarPuntoActivity.this,
                            "No existe punto con ID " + id, Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnEliminarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final Integer id = obtenerIdIngresado();
                if (id == null) return;

                new AlertDialog.Builder(BuscarPuntoActivity.this)
                        .setTitle("Eliminar Punto de Reciclaje")
                        .setMessage("¿Desea eliminar el punto de reciclaje #" + id + "?")
                        .setPositiveButton("Eliminar", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                int filas = dbHelper.eliminarPunto(id);
                                if (filas > 0) {
                                    limpiarCampos();
                                    Toast.makeText(BuscarPuntoActivity.this,
                                            "Punto eliminado correctamente", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(BuscarPuntoActivity.this,
                                            "No se encontró el punto #" + id, Toast.LENGTH_SHORT).show();
                                }
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });

        btnLimpiarBuscarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                limpiarCampos();
                Toast.makeText(BuscarPuntoActivity.this, "Campos limpios", Toast.LENGTH_SHORT).show();
            }
        });

        btnRegresarBuscarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private Integer obtenerIdIngresado() {
        String idTexto = txtIdBuscarPunto.getText().toString().trim();
        if (idTexto.isEmpty()) {
            Toast.makeText(this, "Ingrese el ID del punto", Toast.LENGTH_SHORT).show();
            return null;
        }
        try {
            return Integer.parseInt(idTexto);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "ID inválido", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private boolean validarCamposPunto() {
        if (txtNombreEditarPunto.getText().toString().trim().isEmpty()
                || txtDireccionEditarPunto.getText().toString().trim().isEmpty()
                || txtHorarioEditarPunto.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Complete nombre, dirección y horario", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnSectorEditarPunto.getSelectedItemPosition() == 0
                || spnMaterialEditarPunto.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione sector y tipo de material", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void cargarPuntoPorId(int id) {
        Cursor cursor = dbHelper.buscarPuntoPorId(id);
        try {
            if (cursor.moveToFirst()) {
                txtIdBuscarPunto.setText(String.valueOf(cursor.getInt(cursor.getColumnIndexOrThrow("id"))));
                txtNombreEditarPunto.setText(cursor.getString(cursor.getColumnIndexOrThrow("nombre")));
                txtDireccionEditarPunto.setText(cursor.getString(cursor.getColumnIndexOrThrow("direccion")));
                txtHorarioEditarPunto.setText(cursor.getString(cursor.getColumnIndexOrThrow("horario")));
                chkPuntoActivoEditar.setChecked(cursor.getInt(cursor.getColumnIndexOrThrow("activo")) == 1);

                seleccionarSpinnerPorTexto(spnSectorEditarPunto,
                        cursor.getString(cursor.getColumnIndexOrThrow("sector")));
                seleccionarSpinnerPorTexto(spnMaterialEditarPunto,
                        cursor.getString(cursor.getColumnIndexOrThrow("tipo_material")));

                Toast.makeText(this, "Punto #" + id + " cargado", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "No existe un punto con ID " + id, Toast.LENGTH_SHORT).show();
            }
        } finally {
            cursor.close();
        }
    }

    private void mostrarListaPuntos() {
        final List<String> resumenes = new ArrayList<>();
        final List<Integer> ids = new ArrayList<>();

        Cursor cursor = dbHelper.obtenerTodosPuntos();
        try {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                String nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
                String sector = cursor.getString(cursor.getColumnIndexOrThrow("sector"));
                String material = cursor.getString(cursor.getColumnIndexOrThrow("tipo_material"));
                int activo = cursor.getInt(cursor.getColumnIndexOrThrow("activo"));

                ids.add(id);
                String estado = activo == 1 ? "Activo" : "Inactivo";
                resumenes.add("#" + id + " - " + nombre + " (" + sector + " | " + material + " | " + estado + ")");
            }
        } finally {
            cursor.close();
        }

        if (resumenes.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Puntos de Reciclaje")
                    .setMessage("No hay puntos registrados.")
                    .setPositiveButton("Cerrar", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Seleccione un punto")
                .setItems(resumenes.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cargarPuntoPorId(ids.get(which));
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

    private void limpiarCampos() {
        txtIdBuscarPunto.setText("");
        txtNombreEditarPunto.setText("");
        txtDireccionEditarPunto.setText("");
        txtHorarioEditarPunto.setText("");
        spnSectorEditarPunto.setSelection(0);
        spnMaterialEditarPunto.setSelection(0);
        chkPuntoActivoEditar.setChecked(true);
        txtIdBuscarPunto.requestFocus();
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
            MainActivity.abrirGestionUsuariosSiEsAdmin(this);
            return true;
        } else if (id == R.id.menu_puntos) {
            finish();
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
