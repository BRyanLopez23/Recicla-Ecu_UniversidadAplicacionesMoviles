package com.example.ejercicio1;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Módulo 4 (Parte B): Pantalla separada para Buscar, Actualizar y Eliminar Recolecciones.
 * Permite buscar por ID o elegir desde la lista, editar los datos y eliminar el registro.
 */
public class BuscarRecoleccionActivity extends AppCompatActivity {

    EditText txtIdBuscarRecoleccion, txtUsuarioEditarRecoleccion, txtPesoEditarKg, txtFechaEditarRecoleccion;
    Spinner spnPuntoEditarRecoleccion, spnMaterialEditarRecoleccion;
    RadioGroup rgEstadoMaterialEditar;
    TextView tvEcoPuntosEditar;
    Button btnBuscarPorIdRecoleccion, btnElegirListaRecoleccion,
            btnActualizarRecoleccion, btnEliminarRecoleccion,
            btnLimpiarBuscarRecoleccion, btnRegresarBuscarRecoleccion;

    DatabaseHelper dbHelper;

    final List<Integer> puntoIds = new ArrayList<>();
    final List<String> puntoNombres = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buscar_recoleccion);

        dbHelper = new DatabaseHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbarBuscarRecoleccion);
        setSupportActionBar(toolbar);

        txtIdBuscarRecoleccion = findViewById(R.id.txtIdBuscarRecoleccion);
        txtUsuarioEditarRecoleccion = findViewById(R.id.txtUsuarioEditarRecoleccion);
        txtPesoEditarKg = findViewById(R.id.txtPesoEditarKg);
        txtFechaEditarRecoleccion = findViewById(R.id.txtFechaEditarRecoleccion);

        spnPuntoEditarRecoleccion = findViewById(R.id.spnPuntoEditarRecoleccion);
        spnMaterialEditarRecoleccion = findViewById(R.id.spnMaterialEditarRecoleccion);
        rgEstadoMaterialEditar = findViewById(R.id.rgEstadoMaterialEditar);
        tvEcoPuntosEditar = findViewById(R.id.tvEcoPuntosEditar);

        btnBuscarPorIdRecoleccion = findViewById(R.id.btnBuscarPorIdRecoleccion);
        btnElegirListaRecoleccion = findViewById(R.id.btnElegirListaRecoleccion);
        btnActualizarRecoleccion = findViewById(R.id.btnActualizarRecoleccion);
        btnEliminarRecoleccion = findViewById(R.id.btnEliminarRecoleccion);
        btnLimpiarBuscarRecoleccion = findViewById(R.id.btnLimpiarBuscarRecoleccion);
        btnRegresarBuscarRecoleccion = findViewById(R.id.btnRegresarBuscarRecoleccion);

        cargarPuntosEnSpinner();

        // Actualizar Eco-Puntos al modificar el peso
        txtPesoEditarKg.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                actualizarVistaEcoPuntos(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Selector de fecha mediante Picker Fragment
        txtFechaEditarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DatePickerFragment newFragment = DatePickerFragment.newInstance(new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year, int month, int dayOfMonth) {
                        String fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, (month + 1), year);
                        txtFechaEditarRecoleccion.setText(fechaSeleccionada);
                    }
                });
                newFragment.show(getSupportFragmentManager(), "datePicker");
            }
        });

        // Si viene un ID seleccionado desde la lista principal, cargarlo automáticamente
        int idInicial = getIntent().getIntExtra("id_recoleccion", -1);
        if (idInicial > 0) {
            cargarRecoleccionPorId(idInicial);
        }

        // READ: Buscar recolección por ID
        btnBuscarPorIdRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Integer id = obtenerIdIngresado();
                if (id == null) {
                    return;
                }
                cargarRecoleccionPorId(id);
            }
        });

        // READ ALL: Elegir desde lista en AlertDialog
        btnElegirListaRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mostrarListaRecolecciones();
            }
        });

        // UPDATE: Actualizar la recolección buscada
        btnActualizarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Integer id = obtenerIdIngresado();
                if (id == null || !validarCamposEdicion()) {
                    return;
                }

                int posPunto = spnPuntoEditarRecoleccion.getSelectedItemPosition();
                Integer puntoId = puntoIds.get(posPunto);
                String puntoNombre = puntoNombres.get(posPunto);
                String material = spnMaterialEditarRecoleccion.getSelectedItem().toString();
                double pesoKg = Double.parseDouble(txtPesoEditarKg.getText().toString().trim());
                RadioButton rbEstado = findViewById(rgEstadoMaterialEditar.getCheckedRadioButtonId());
                String estadoMaterial = rbEstado.getText().toString();
                String fecha = txtFechaEditarRecoleccion.getText().toString().trim();
                int puntosGanados = (int) Math.round(pesoKg * 10);

                int filas = dbHelper.actualizarRecoleccion(
                        id, puntoId, puntoNombre, material, pesoKg, estadoMaterial, fecha, puntosGanados
                );

                if (filas > 0) {
                    Toast.makeText(BuscarRecoleccionActivity.this,
                            "Recolección #" + id + " actualizada (" + puntosGanados + " Eco-Puntos)",
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(BuscarRecoleccionActivity.this,
                            "No existe recolección con ID " + id, Toast.LENGTH_SHORT).show();
                }
            }
        });

        // DELETE: Eliminar la recolección buscada
        btnEliminarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final Integer id = obtenerIdIngresado();
                if (id == null) {
                    return;
                }

                new AlertDialog.Builder(BuscarRecoleccionActivity.this)
                        .setTitle("Eliminar Recolección")
                        .setMessage("¿Está seguro de eliminar la recolección #" + id + "?")
                        .setPositiveButton("Eliminar", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                int filas = dbHelper.eliminarRecoleccion(id);
                                if (filas > 0) {
                                    limpiarCampos();
                                    Toast.makeText(BuscarRecoleccionActivity.this,
                                            "Recolección eliminada", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(BuscarRecoleccionActivity.this,
                                            "No se encontró la recolección #" + id, Toast.LENGTH_SHORT).show();
                                }
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });

        btnLimpiarBuscarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                limpiarCampos();
                Toast.makeText(BuscarRecoleccionActivity.this, "Campos limpios", Toast.LENGTH_SHORT).show();
            }
        });

        btnRegresarBuscarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void cargarPuntosEnSpinner() {
        puntoIds.clear();
        puntoNombres.clear();

        List<String> etiquetas = new ArrayList<>();
        puntoIds.add(-1);
        puntoNombres.add("");
        etiquetas.add("Seleccione un punto de reciclaje...");

        Cursor cursor = dbHelper.obtenerTodosPuntos();
        try {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                String nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
                String sector = cursor.getString(cursor.getColumnIndexOrThrow("sector"));

                puntoIds.add(id);
                puntoNombres.add(nombre);
                etiquetas.add(nombre + " (" + sector + ")");
            }
        } finally {
            cursor.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, etiquetas
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnPuntoEditarRecoleccion.setAdapter(adapter);
    }

    private void actualizarVistaEcoPuntos(String pesoTexto) {
        if (pesoTexto.isEmpty()) {
            tvEcoPuntosEditar.setText("Eco-Puntos: 0 pts (1 kg = 10 pts)");
            return;
        }
        try {
            double peso = Double.parseDouble(pesoTexto);
            int pts = (int) Math.round(peso * 10);
            tvEcoPuntosEditar.setText("Eco-Puntos: " + pts + " pts (1 kg = 10 pts)");
        } catch (NumberFormatException e) {
            tvEcoPuntosEditar.setText("Eco-Puntos: 0 pts (1 kg = 10 pts)");
        }
    }

    private Integer obtenerIdIngresado() {
        String idTexto = txtIdBuscarRecoleccion.getText().toString().trim();
        if (idTexto.isEmpty()) {
            Toast.makeText(this, "Ingrese el ID de la recolección", Toast.LENGTH_SHORT).show();
            return null;
        }
        try {
            return Integer.parseInt(idTexto);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "ID inválido", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private boolean validarCamposEdicion() {
        if (puntoIds.size() <= 1 || spnPuntoEditarRecoleccion.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione un punto de reciclaje", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnMaterialEditarRecoleccion.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione el tipo de material", Toast.LENGTH_SHORT).show();
            return false;
        }
        String pesoTexto = txtPesoEditarKg.getText().toString().trim();
        if (pesoTexto.isEmpty()) {
            Toast.makeText(this, "Ingrese el peso en kilogramos", Toast.LENGTH_SHORT).show();
            return false;
        }
        try {
            double peso = Double.parseDouble(pesoTexto);
            if (peso <= 0) {
                Toast.makeText(this, "El peso debe ser mayor a 0", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Peso inválido", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (rgEstadoMaterialEditar.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "Seleccione el estado del material", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtFechaEditarRecoleccion.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Seleccione la fecha de recolección", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void cargarRecoleccionPorId(int id) {
        Cursor cursor = dbHelper.buscarRecoleccionPorId(id);
        try {
            if (cursor.moveToFirst()) {
                txtIdBuscarRecoleccion.setText(String.valueOf(cursor.getInt(cursor.getColumnIndexOrThrow("id"))));
                txtUsuarioEditarRecoleccion.setText(cursor.getString(cursor.getColumnIndexOrThrow("usuario")));
                double peso = cursor.getDouble(cursor.getColumnIndexOrThrow("peso_kg"));
                txtPesoEditarKg.setText(String.valueOf(peso));
                txtFechaEditarRecoleccion.setText(cursor.getString(cursor.getColumnIndexOrThrow("fecha")));

                int colPuntoId = cursor.getColumnIndexOrThrow("punto_id");
                if (!cursor.isNull(colPuntoId)) {
                    int pId = cursor.getInt(colPuntoId);
                    int idx = puntoIds.indexOf(pId);
                    if (idx >= 0) {
                        spnPuntoEditarRecoleccion.setSelection(idx);
                    }
                } else {
                    String pNom = cursor.getString(cursor.getColumnIndexOrThrow("punto_nombre"));
                    int idx = puntoNombres.indexOf(pNom);
                    if (idx >= 0) {
                        spnPuntoEditarRecoleccion.setSelection(idx);
                    }
                }

                seleccionarSpinnerPorTexto(spnMaterialEditarRecoleccion,
                        cursor.getString(cursor.getColumnIndexOrThrow("tipo_material")));
                seleccionarEstadoMaterial(cursor.getString(cursor.getColumnIndexOrThrow("estado_material")));

                Toast.makeText(this, "Recolección #" + id + " cargada", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "No existe recolección con ID " + id, Toast.LENGTH_SHORT).show();
            }
        } finally {
            cursor.close();
        }
    }

    private void mostrarListaRecolecciones() {
        final List<String> resumenes = new ArrayList<>();
        final List<Integer> ids = new ArrayList<>();

        Cursor cursor = dbHelper.obtenerTodasRecolecciones();
        try {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                String user = cursor.getString(cursor.getColumnIndexOrThrow("usuario"));
                String punto = cursor.getString(cursor.getColumnIndexOrThrow("punto_nombre"));
                String material = cursor.getString(cursor.getColumnIndexOrThrow("tipo_material"));
                double peso = cursor.getDouble(cursor.getColumnIndexOrThrow("peso_kg"));
                int pts = cursor.getInt(cursor.getColumnIndexOrThrow("puntos_ganados"));

                ids.add(id);
                resumenes.add("#" + id + " | " + user + " - " + material + " (" + peso + " kg = "
                        + pts + " pts) en " + punto);
            }
        } finally {
            cursor.close();
        }

        if (resumenes.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Recolecciones")
                    .setMessage("Aún no existen recolecciones registradas.")
                    .setPositiveButton("Cerrar", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Seleccione una recolección")
                .setItems(resumenes.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cargarRecoleccionPorId(ids.get(which));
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

    private void seleccionarEstadoMaterial(String estado) {
        if (estado == null) return;
        for (int i = 0; i < rgEstadoMaterialEditar.getChildCount(); i++) {
            View child = rgEstadoMaterialEditar.getChildAt(i);
            if (child instanceof RadioButton) {
                RadioButton rb = (RadioButton) child;
                if (rb.getText().toString().equalsIgnoreCase(estado)) {
                    rb.setChecked(true);
                    return;
                }
            }
        }
    }

    private void limpiarCampos() {
        txtIdBuscarRecoleccion.setText("");
        txtUsuarioEditarRecoleccion.setText("");
        spnPuntoEditarRecoleccion.setSelection(0);
        spnMaterialEditarRecoleccion.setSelection(0);
        txtPesoEditarKg.setText("");
        rgEstadoMaterialEditar.check(R.id.rbLimpioEditar);
        txtFechaEditarRecoleccion.setText("");
        tvEcoPuntosEditar.setText("Eco-Puntos: 0 pts (1 kg = 10 pts)");
        txtIdBuscarRecoleccion.requestFocus();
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
            startActivity(new Intent(this, PuntosReciclajeActivity.class));
            return true;
        } else if (id == R.id.menu_recolecciones) {
            finish();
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
