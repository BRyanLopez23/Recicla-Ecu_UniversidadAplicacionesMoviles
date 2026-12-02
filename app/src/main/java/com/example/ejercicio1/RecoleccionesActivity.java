package com.example.ejercicio1;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import java.util.ArrayList;
import java.util.List;

/**
 * Módulo 4 (Parte A): Pantalla Principal de Recolecciones de Reciclaje.
 * Permite registrar nuevas recolecciones, visualizar todas las recolecciones
 * registradas directamente en pantalla y navegar a BuscarRecoleccionActivity
 * para buscar, actualizar o eliminar registros.
 */
public class RecoleccionesActivity extends AppCompatActivity {

    EditText txtUsuarioRecoleccion, txtPesoKg, txtFechaRecoleccion;
    Spinner spnPuntoRecoleccion, spnMaterialRecoleccion;
    RadioGroup rgEstadoMaterial;
    TextView tvEcoPuntos, tvSinRecolecciones;
    LinearLayout layoutListaRecolecciones;
    Button btnGuardarRecoleccion, btnIrBuscarRecoleccion, btnLimpiarRecoleccion, btnRegresarRecoleccion;

    DatabaseHelper dbHelper;
    String usuarioSesion = "Grupo02";

    final List<Integer> puntoIds = new ArrayList<>();
    final List<String> puntoNombres = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recolecciones);

        dbHelper = new DatabaseHelper(this);

        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        usuarioSesion = prefs.getString("usuario_actual",
                prefs.getString("usuario", "Grupo02"));

        Toolbar toolbar = findViewById(R.id.toolbarRecolecciones);
        setSupportActionBar(toolbar);

        txtUsuarioRecoleccion = findViewById(R.id.txtUsuarioRecoleccion);
        txtPesoKg = findViewById(R.id.txtPesoKg);
        txtFechaRecoleccion = findViewById(R.id.txtFechaRecoleccion);

        spnPuntoRecoleccion = findViewById(R.id.spnPuntoRecoleccion);
        spnMaterialRecoleccion = findViewById(R.id.spnMaterialRecoleccion);
        rgEstadoMaterial = findViewById(R.id.rgEstadoMaterial);
        tvEcoPuntos = findViewById(R.id.tvEcoPuntos);
        tvSinRecolecciones = findViewById(R.id.tvSinRecolecciones);
        layoutListaRecolecciones = findViewById(R.id.layoutListaRecolecciones);

        btnGuardarRecoleccion = findViewById(R.id.btnGuardarRecoleccion);
        btnIrBuscarRecoleccion = findViewById(R.id.btnIrBuscarRecoleccion);
        btnLimpiarRecoleccion = findViewById(R.id.btnLimpiarRecoleccion);
        btnRegresarRecoleccion = findViewById(R.id.btnRegresarRecoleccion);

        txtUsuarioRecoleccion.setText(usuarioSesion);

        cargarPuntosEnSpinner();
        mostrarRecoleccionesEnPantalla();

        // Actualizar Eco-Puntos estimados mientras se ingresa el peso
        txtPesoKg.addTextChangedListener(new TextWatcher() {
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
        txtFechaRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DatePickerFragment newFragment = DatePickerFragment.newInstance(new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year, int month, int dayOfMonth) {
                        String fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, (month + 1), year);
                        txtFechaRecoleccion.setText(fechaSeleccionada);
                    }
                });
                newFragment.show(getSupportFragmentManager(), "datePicker");
            }
        });

        // CREATE: Registrar recolección y actualizar la lista visible en pantalla
        btnGuardarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!validarCamposRecoleccion()) {
                    return;
                }

                String usuario = txtUsuarioRecoleccion.getText().toString().trim();
                int posPunto = spnPuntoRecoleccion.getSelectedItemPosition();
                Integer puntoId = puntoIds.get(posPunto);
                String puntoNombre = puntoNombres.get(posPunto);
                String material = spnMaterialRecoleccion.getSelectedItem().toString();
                double pesoKg = Double.parseDouble(txtPesoKg.getText().toString().trim());
                RadioButton rbEstado = findViewById(rgEstadoMaterial.getCheckedRadioButtonId());
                String estadoMaterial = rbEstado.getText().toString();
                String fecha = txtFechaRecoleccion.getText().toString().trim();
                int puntosGanados = (int) Math.round(pesoKg * 10);

                long idNuevo = dbHelper.insertarRecoleccion(
                        usuario, puntoId, puntoNombre, material, pesoKg, estadoMaterial, fecha, puntosGanados
                );

                if (idNuevo != -1) {
                    Toast.makeText(RecoleccionesActivity.this,
                            "Recolección #" + idNuevo + " registrada (+ " + puntosGanados + " Eco-Puntos)",
                            Toast.LENGTH_LONG).show();
                    limpiarCampos();
                    mostrarRecoleccionesEnPantalla();
                } else {
                    Toast.makeText(RecoleccionesActivity.this,
                            "Error al registrar la recolección", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Navegar a la pantalla separada de Buscar / Actualizar / Eliminar
        btnIrBuscarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(RecoleccionesActivity.this, BuscarRecoleccionActivity.class));
            }
        });

        btnLimpiarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                limpiarCampos();
                Toast.makeText(RecoleccionesActivity.this, "Campos limpios", Toast.LENGTH_SHORT).show();
            }
        });

        btnRegresarRecoleccion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarPuntosEnSpinner();
        mostrarRecoleccionesEnPantalla();
    }

    private void mostrarRecoleccionesEnPantalla() {
        layoutListaRecolecciones.removeAllViews();

        Cursor cursor = dbHelper.obtenerTodasRecolecciones();
        int cantidad = 0;
        try {
            while (cursor.moveToNext()) {
                cantidad++;
                final int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                String user = cursor.getString(cursor.getColumnIndexOrThrow("usuario"));
                String punto = cursor.getString(cursor.getColumnIndexOrThrow("punto_nombre"));
                String material = cursor.getString(cursor.getColumnIndexOrThrow("tipo_material"));
                double peso = cursor.getDouble(cursor.getColumnIndexOrThrow("peso_kg"));
                String estado = cursor.getString(cursor.getColumnIndexOrThrow("estado_material"));
                String fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha"));
                int pts = cursor.getInt(cursor.getColumnIndexOrThrow("puntos_ganados"));

                CardView itemCard = new CardView(this);
                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                cardParams.setMargins(0, 0, 0, 20);
                itemCard.setLayoutParams(cardParams);
                itemCard.setCardBackgroundColor(Color.WHITE);
                itemCard.setRadius(24f);
                itemCard.setCardElevation(4f);

                TextView tvItem = new TextView(this);
                tvItem.setPadding(32, 24, 32, 24);
                tvItem.setTextColor(Color.parseColor("#1B262C"));
                tvItem.setTextSize(14f);
                tvItem.setLineSpacing(6f, 1.0f);
                tvItem.setText(
                        "ID #" + id + "  •  " + material + " (" + peso + " kg = " + pts + " Eco-Pts)\n"
                                + "Usuario: " + user + "  |  Estado: " + estado + "\n"
                                + "Punto: " + punto + "  |  Fecha: " + fecha
                );

                itemCard.addView(tvItem);
                itemCard.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(RecoleccionesActivity.this, BuscarRecoleccionActivity.class);
                        intent.putExtra("id_recoleccion", id);
                        startActivity(intent);
                    }
                });

                layoutListaRecolecciones.addView(itemCard);
            }
        } finally {
            cursor.close();
        }

        if (cantidad == 0) {
            tvSinRecolecciones.setVisibility(View.VISIBLE);
        } else {
            tvSinRecolecciones.setVisibility(View.GONE);
        }
    }

    private void cargarPuntosEnSpinner() {
        int seleccionPreviaId = -1;
        int posActual = spnPuntoRecoleccion.getSelectedItemPosition();
        if (posActual >= 0 && posActual < puntoIds.size()) {
            seleccionPreviaId = puntoIds.get(posActual);
        }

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
        spnPuntoRecoleccion.setAdapter(adapter);

        if (seleccionPreviaId > 0) {
            int idx = puntoIds.indexOf(seleccionPreviaId);
            if (idx >= 0) {
                spnPuntoRecoleccion.setSelection(idx);
            }
        }
    }

    private void actualizarVistaEcoPuntos(String pesoTexto) {
        if (pesoTexto.isEmpty()) {
            tvEcoPuntos.setText("Eco-Puntos estimados: 0 pts (1 kg = 10 pts)");
            return;
        }
        try {
            double peso = Double.parseDouble(pesoTexto);
            int pts = (int) Math.round(peso * 10);
            tvEcoPuntos.setText("Eco-Puntos estimados: " + pts + " pts (1 kg = 10 pts)");
        } catch (NumberFormatException e) {
            tvEcoPuntos.setText("Eco-Puntos estimados: 0 pts (1 kg = 10 pts)");
        }
    }

    private boolean validarCamposRecoleccion() {
        if (txtUsuarioRecoleccion.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Ingrese el nombre del usuario", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (puntoIds.size() <= 1) {
            Toast.makeText(this, "Registre primero un Punto de Reciclaje", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnPuntoRecoleccion.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione un punto de reciclaje", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnMaterialRecoleccion.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione el tipo de material", Toast.LENGTH_SHORT).show();
            return false;
        }
        String pesoTexto = txtPesoKg.getText().toString().trim();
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
        if (rgEstadoMaterial.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "Seleccione el estado del material", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtFechaRecoleccion.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Seleccione la fecha de recolección", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void limpiarCampos() {
        txtUsuarioRecoleccion.setText(usuarioSesion);
        spnPuntoRecoleccion.setSelection(0);
        spnMaterialRecoleccion.setSelection(0);
        txtPesoKg.setText("");
        rgEstadoMaterial.check(R.id.rbLimpio);
        txtFechaRecoleccion.setText("");
        tvEcoPuntos.setText("Eco-Puntos estimados: 0 pts (1 kg = 10 pts)");
        txtPesoKg.requestFocus();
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
